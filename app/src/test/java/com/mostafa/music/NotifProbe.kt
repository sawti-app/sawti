package com.mostafa.music

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h738dp-xhdpi")
class NotifProbe {
  private var pass = 0
  private var fail = 0
  private fun check(n: String, ok: Boolean, d: String) {
    if (ok) pass++ else fail++
    println((if (ok) "PASS  " else "FAIL  ") + n + "  |  " + d)
  }

  @Test fun shade() {
    val app = org.robolectric.RuntimeEnvironment.getApplication()
    T.init(app); Store.init(app); Art.init(app); Lib.seed(); Lib.loaded = true
    val svc = Robolectric.buildService(PlaybackService::class.java).create().get()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(300, java.util.concurrent.TimeUnit.MILLISECONDS)

    val song = Lib.songs[2]
    Engine.fakeCurrent = song
    Engine.fakePlaying = true
    svc.post()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)

    val sh = Shadows.shadowOf(svc)
    val n = sh.lastForegroundNotification
    check("startForeground was called with a notification", n != null, "n=" + (n != null))
    check("foreground id is the player's", sh.lastForegroundNotificationId == PlaybackService.NID,
      "id=" + sh.lastForegroundNotificationId)
    if (n != null) {
      val title = n.extras?.getCharSequence("android.title")?.toString() ?: ""
      check("notification title is the current track", title == Lib.displayTitle(song),
        "title=[" + title + "] want=[" + Lib.displayTitle(song) + "]")
      val text = n.extras?.getCharSequence("android.text")?.toString() ?: ""
      check("notification text is the artist", text == Lib.subtitle(song), "text=[" + text + "]")
      check("notification has the three transport actions and a like",
        (n.actions?.size ?: 0) == 4, "actions=" + (n.actions?.size ?: 0))
      check("notification uses the app channel", n.channelId == PlaybackService.CHANNEL, "channel=" + n.channelId)
      check("notification is a MediaStyle", (n.extras?.getString("android.template") ?: "").contains("MediaStyle"),
        "template=" + (n.extras?.getString("android.template") ?: "-"))
    }
    // paused: the same notification, not ongoing
    Engine.fakePlaying = false
    svc.post()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val nm = svc.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val posted = Shadows.shadowOf(nm).allNotifications
    check("paused keeps a notification in the shade", posted.isNotEmpty(), "posted=" + posted.size)

    // one notification: media3's provider must return ours, not a second one of its own
    val sess = svc.sessionForTest()
    check("the service has a session", sess != null,
      "session=" + (sess != null) + " faults=" + Faults.list().map { it.where + ": " + it.message })
    if (sess != null) {
      val made = Notif.Provider().createNotification(
        sess, com.google.common.collect.ImmutableList.of<androidx.media3.session.CommandButton>(),
        NotifHelper.factory(), NotifHelper.callback()
      )
      check("the provider posts the same id as the service", made.notificationId == Notif.ID,
        "provider=" + made.notificationId + " service=" + Notif.ID)
      val t = made.notification.extras?.getCharSequence("android.title")?.toString() ?: ""
      check("the provider posts the same title", t == Lib.displayTitle(song), "title=[" + t + "]")
      check("the provider posts the same four actions", made.notification.actions?.size == 4,
        "actions=" + (made.notification.actions?.size ?: 0))
    }
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }

  /**
   * The order inside the service. This is the check that matters most: the platform kills the
   * process if startForeground does not happen within five seconds of the service being started,
   * so it must come before the player, the session, and anything that can take time.
   */
  @Test fun order() {
    val app = org.robolectric.RuntimeEnvironment.getApplication()
    T.init(app); Store.init(app); Art.init(app); Lib.seed(); Lib.loaded = true
    Engine.steps.clear()
    val svc = Robolectric.buildService(PlaybackService::class.java).create().get()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val steps = Engine.steps.toList()
    check("the foreground call is the first thing the service does",
      steps.isNotEmpty() && steps[0] == "foreground", "steps=" + steps)
    check("the player is built after the foreground call",
      steps.indexOf("player") > steps.indexOf("foreground"), "steps=" + steps)
    check("the session is built after the player",
      steps.indexOf("session") > steps.indexOf("player"), "steps=" + steps)
    val sh = Shadows.shadowOf(svc)
    check("foreground is held as soon as the service exists", sh.lastForegroundNotificationId == Notif.ID,
      "id=" + sh.lastForegroundNotificationId)
    check("the first notification is on the app's channel",
      sh.lastForegroundNotification?.channelId == Notif.CHANNEL,
      "channel=" + (sh.lastForegroundNotification?.channelId ?: "none"))
    svc.onStartCommand(android.content.Intent(app, PlaybackService::class.java), 0, 2)
    check("a second start is answered with a foreground notification",
      Shadows.shadowOf(svc).lastForegroundNotificationId == Notif.ID,
      "id=" + Shadows.shadowOf(svc).lastForegroundNotificationId)
    // release this service so the next test's session can take the id
    svc.onDestroy()
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }
}

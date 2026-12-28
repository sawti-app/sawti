package com.mostafa.music

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/**
 * One notification, one id, one builder.
 *
 * Both callers go through [build]: the service posts it itself on every state change (so a paused
 * player keeps a foreground service), and media3's provider returns the same object, so the two can
 * never disagree about what the shade says or show two players at once.
 */
object Notif {
  const val ID = 1101
  const val CHANNEL = "sawti.playback"
  const val ACT_TOGGLE = "com.mostafa.music.ACT_TOGGLE"
  const val ACT_NEXT = "com.mostafa.music.ACT_NEXT"
  const val ACT_PREV = "com.mostafa.music.ACT_PREV"
  const val ACT_LIKE = "com.mostafa.music.ACT_LIKE"

  private var svc: PlaybackService? = null

  fun attach(s: PlaybackService) {
    svc = s
    try { channel(s) } catch (t: Throwable) { Faults.record("notification channel", t) }
  }

  fun detach() { svc = null }

  fun channel(c: Context) {
    if (Build.VERSION.SDK_INT < 26) return
    val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (nm.getNotificationChannel(CHANNEL) != null) return
    nm.createNotificationChannel(
      NotificationChannel(CHANNEL, "Sawti", NotificationManager.IMPORTANCE_LOW).apply {
        description = "Playback controls"
        setShowBadge(false)
      }
    )
  }

  /**
   * What goes up in the first milliseconds of the service, before there is a player to describe.
   * It exists so the platform's five seconds are always met, whatever happens next.
   */
  fun placeholder(c: Context): Notification {
    val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    return Notification.Builder(c, CHANNEL)
      .setSmallIcon(R.drawable.ic_stat)
      .setContentTitle(appName(c))
      .setContentText(L.t("Getting ready", "بيجهز"))
      .setContentIntent(open)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .build()
  }

  /** The app's own name, and never a reason to fail: a notification that throws is worse than a title. */
  private fun appName(c: Context): String =
    try { c.getString(R.string.app_name) } catch (t: Throwable) { "Sawti" }

  /** The shade, built from the session and the current item. Null only when there is no context. */
  fun build(c: Context, s: Song?, playing: Boolean): Notification {
    fun action(a: String, icon: Int, label: String): Notification.Action {
      val i = Intent(a).setPackage(c.packageName)
      val pi = PendingIntent.getBroadcast(c, a.hashCode(), i,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
      return Notification.Action.Builder(Icon.createWithResource(c, icon), label, pi).build()
    }
    val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val title = if (s != null) Lib.displayTitle(s) else appName(c)
    val text = if (s != null) Lib.subtitle(s) else ""
    // where it came from, when that is not the same as the artist: a recording says so, an album
    // says which one. The shade used to show only the artist and leave it at that.
    val sub = when {
      s == null -> null
      Lib.isRecording(s) -> null
      s.album.isNotBlank() && s.album != "Unknown album" -> s.album
      else -> null
    }
    val liked = s != null && Store.fav(s.id)
    val b = Notification.Builder(c, CHANNEL)
      .setSmallIcon(R.drawable.ic_stat)
      .setContentTitle(title)
      .setContentText(text)
      .setContentIntent(open)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setOngoing(playing)
      .setOnlyAlertOnce(true)
      .addAction(action(ACT_PREV, R.drawable.ic_w_prev, L.t("Previous", "السابق")))
      .addAction(
        action(ACT_TOGGLE, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play,
          if (playing) L.t("Pause", "إيقاف") else L.t("Play", "تشغيل"))
      )
      .addAction(action(ACT_NEXT, R.drawable.ic_w_next, L.t("Next", "التالي")))
      .addAction(action(ACT_LIKE, if (liked) R.drawable.ic_w_liked else R.drawable.ic_w_like,
        if (liked) L.t("Liked", "في المفضلة") else L.t("Like", "أضف للمفضلة")))
      .setStyle(
        Notification.MediaStyle()
          .setMediaSession(Engine.session?.platformToken)
          .setShowActionsInCompactView(0, 1, 2)
      )
    if (sub != null) b.setSubText(sub)
    // the cover, so the shade looks like the app rather than a grey square
    if (s != null) {
      try {
        val art = Art.coverFor(s, 512)
        if (art != null) b.setLargeIcon(art)
      } catch (t: Throwable) {
        Faults.record("notification art", t)
      }
    }
    return b.build()
  }

  /** Keep the shade in step. Foreground whenever a session exists, playing or not. */
  fun post(s: PlaybackService) {
    // nothing queued means nothing to say in the shade: an empty player gets no notification
    if (Engine.current() == null) return
    try {
      s.startForeground(ID, build(s, Engine.current(), Engine.playing()))
    } catch (t: Throwable) {
      Faults.record("notification", t)
      // the platform's window does not care why the real notification failed: something must go up
      try { s.startForeground(ID, placeholder(s)) } catch (t2: Throwable) { Faults.record("notification placeholder", t2) }
    }
  }

  fun stop(s: PlaybackService) {
    try {
      s.stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
      val nm = s.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.cancel(ID)
    } catch (t: Throwable) {
      Faults.record("notification stop", t)
    }
  }

  /** media3 posts and updates through this, so its copy is the same notification, not a second one. */
  class Provider : MediaNotification.Provider {
    override fun createNotification(
      session: MediaSession,
      customLayout: ImmutableList<androidx.media3.session.CommandButton>,
      actionFactory: MediaNotification.ActionFactory,
      onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
      val c = svc ?: throw IllegalStateException("the service is gone")
      return MediaNotification(ID, build(c, Engine.current(), Engine.playing()))
    }

    override fun handleCustomCommand(session: MediaSession, action: String, extras: android.os.Bundle): Boolean =
      false

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
      MediaNotification.Provider.NotificationChannelInfo(CHANNEL, "Sawti")
  }
}

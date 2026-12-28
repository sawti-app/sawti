package com.mostafa.music

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Hosts the session. It owns no state of its own: the player, the queue and the shade belong to
 * [Engine] and [Notif]. If any part of setup fails, the failure is recorded and the service steps
 * aside instead of taking the app with it.
 */
class PlaybackService : MediaSessionService() {
  private var session: MediaSession? = null

  /**
   * A home screen widget is a picture: it only moves when someone sends a new one. While the music
   * plays, this sends one every few seconds so the progress line on both sizes stays honest
   * instead of freezing at the moment the track started.
   */
  private val widgetTick = object : Runnable {
    override fun run() {
      if (Engine.playing()) {
        try { WidgetBase.pushAll(this@PlaybackService) } catch (t: Throwable) { Faults.record("widget tick", t) }
        Engine.handler.postDelayed(this, 5_000L)
      }
    }
  }

  companion object {
    const val CHANNEL = Notif.CHANNEL
    const val NID = Notif.ID
    const val ACT_TOGGLE = Notif.ACT_TOGGLE
    const val ACT_NEXT = Notif.ACT_NEXT
    const val ACT_PREV = Notif.ACT_PREV
    const val ACT_LIKE = Notif.ACT_LIKE
  }

  /** The three buttons in the shade land here, because the service is the only live receiver. */
  private val rx = object : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context?, i: Intent?) {
      when (i?.action) {
        ACT_TOGGLE -> Engine.toggle()
        ACT_NEXT -> Engine.next()
        ACT_PREV -> Engine.prev()
        ACT_LIKE -> Engine.current()?.let { Store.toggleFav(it.id) }
      }
      post()
    }
  }

  override fun onCreate() {
    super.onCreate()
    // 1. the channel, because a notification cannot reference one that does not exist yet
    Notif.attach(this)
    // 2. the foreground call, before the player, before the session, before anything that can take
    //    time. The platform gives a started service five seconds to get here and kills the process
    //    if it does not; a placeholder now is worth more than a perfect notification later.
    Engine.step("foreground")
    startForeground(Notif.ID, Notif.placeholder(this))

    val player = try { buildPlayer() } catch (t: Throwable) {
      Faults.record("player", t)
      stopSelf()
      return
    }
    Engine.step("player")
    val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val s = try {
      MediaSession.Builder(this, player).setSessionActivity(pi).build()
    } catch (t: Throwable) {
      Faults.record("session", t)
      player.release()
      stopSelf()
      return
    }
    session = s
    Engine.step("session")
    Engine.attach(this, player, s)

    // the shade is ours; media3 posts the same object rather than one of its own
    try { setMediaNotificationProvider(Notif.Provider()) } catch (t: Throwable) { Faults.record("notification provider", t) }
    try { setShowNotificationForIdlePlayer(SHOW_NOTIFICATION_FOR_IDLE_PLAYER_ALWAYS) } catch (t: Throwable) { Faults.record("notification idle", t) }
    // a paused player is still a session: keep the service in the foreground while it exists
    try { setForegroundServiceTimeoutMs(6L * 60L * 60L * 1000L) } catch (t: Throwable) { Faults.record("foreground timeout", t) }

    try {
      val f = android.content.IntentFilter().apply {
        addAction(ACT_TOGGLE); addAction(ACT_NEXT); addAction(ACT_PREV); addAction(ACT_LIKE)
      }
      if (android.os.Build.VERSION.SDK_INT >= 33)
        registerReceiver(rx, f, Context.RECEIVER_NOT_EXPORTED)
      else registerReceiver(rx, f)
    } catch (t: Throwable) {
      Faults.record("notification buttons", t)
    }
    // 3. now the real shade, if there is anything real to show
    post()
    Engine.handler.postDelayed(widgetTick, 5_000L)
    if (Engine.current() == null && Engine.pending == null) {
      // started with nothing to play: leave no trace in his shade
      Notif.stop(this)
      stopSelf()
    }
  }

  /**
   * Every start is answered here as well as in onCreate: a widget tap or a notification button can
   * start the service again, and the platform expects a foreground notification for each start.
   */
  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (Engine.current() != null) post() else startForeground(Notif.ID, Notif.placeholder(this))
    return super.onStartCommand(intent, flags, startId)
  }

  private fun buildPlayer(): ExoPlayer {
    val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val audioSession = try { am.generateAudioSessionId() } catch (t: Throwable) {
      Faults.record("audio session", t); 0
    }
    val p = ExoPlayer.Builder(this)
      .setAudioAttributes(
        AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
        true
      )
      .setHandleAudioBecomingNoisy(true)
      .setWakeMode(C.WAKE_MODE_LOCAL)
      .build()
    try { p.setAudioSessionId(audioSession) } catch (t: Throwable) { Faults.record("audio session id", t) }
    Engine.sid = audioSession
    try { Engine.applyEq() } catch (t: Throwable) { Faults.record("equalizer", t) }
    return p
  }

  /** Keep the shade in step; the engine calls this from its own listener. */
  fun post() { Notif.post(this) }

  /** The harness needs the session to prove what the shade would show. */
  fun sessionForTest(): MediaSession? = session

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

  override fun onTaskRemoved(rootIntent: Intent?) {
    if (!isPlaybackOngoing) stopSelf()
  }

  override fun onDestroy() {
    Engine.handler.removeCallbacks(widgetTick)
    // where he was, before the player that knows it goes away
    Engine.persistPosition()
    try { unregisterReceiver(rx) } catch (_: Throwable) { }
    Notif.detach()
    Engine.detach()
    session?.let {
      try { it.player.release() } catch (_: Throwable) { }
      try { it.release() } catch (_: Throwable) { }
    }
    session = null
    super.onDestroy()
  }
}

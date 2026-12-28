package com.mostafa.music

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession

/**
 * The one owner of playback.
 *
 * The player, the queue and the session all live here. The service only hosts them: it builds the
 * player, hands it over with [attach], and does nothing else on its own. Everything the UI can
 * change (shuffle, repeat, speed, volume) is written to the player at the moment it changes, not
 * when the service happens to be created.
 *
 * The queue keeps its own identity. Every song that enters the queue is remembered in [known], and
 * [q] reads the player's items back in their own order, so a rescan that renames, filters or drops
 * rows cannot make the sheet's index point at a different track.
 */
object Engine {
  /** The player, when there is one. Readable from the UI, owned here. */
  var exo: ExoPlayer? = null
    private set
  var session: MediaSession? = null
    private set
  var sid = 0
  var eq: Equalizer? = null
  var bassBoost: BassBoost? = null
  var virt: Virtualizer? = null

  var sleepDeadline = 0L
  var sleepAtEnd = false
  var sleepSetFor = 0

  /** Tracks that failed in a row. Three in a row means the files are the problem, not the queue. */
  private var fails = 0
  private var failLogged = false
  private const val SLEEP_ALARM = 4201

  val handler = Handler(Looper.getMainLooper())
  private val listeners = mutableListOf<() -> Unit>()
  private var svc: PlaybackService? = null

  /** What the queue knows about every song it has ever held, so a rescan cannot blank it. */
  private val known = HashMap<Long, Song>(256)

  var fakeMode = false
  var fakeCurrent: Song? = null
  var fakePlaying = false
  var fakePos = 74_000L

  class Req(val songs: List<Song>, val at: Int, val shuffle: Boolean)

  /**
   * The order the service sets itself up in: "foreground", then "player", then "session". The
   * harness asserts on it, because the one thing that must never move is the foreground call.
   * Nothing in the app reads this list.
   */
  val steps = ArrayList<String>()
  fun step(name: String) { steps.add(name) }

  /** A transport press that arrived before there was a player to give it to. */
  private var pendingAction = 0

  /** A play request that arrived before the player existed. */
  var pending: Req? = null
    private set

  fun add(l: () -> Unit) { if (!listeners.contains(l)) listeners.add(l) }
  fun remove(l: () -> Unit) { listeners.remove(l) }
  fun fire() { for (l in listeners.toList()) l() }

  // ---------------------------------------------------------------- lifecycle

  fun start(c: Context) {
    if (fakeMode || exo != null) return
    try {
      val i = Intent(c, PlaybackService::class.java)
      if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
    } catch (t: Throwable) {
      // no service means no player, no shade and no Now Playing: worth a record, never a crash
      Faults.record("service start", t)
    }
  }

  /** The service hands its player and session over once, here. */
  fun attach(s: PlaybackService, p: ExoPlayer, ms: MediaSession) {
    svc = s
    exo = p
    session = ms
    p.addListener(listener)
    applyState()
    val req = pending
    if (req != null) {
      pending = null
      play(s, req.songs, req.at, req.shuffle)
    }
    // whatever was pressed before the player existed is pressed again now
    val a = pendingAction
    pendingAction = 0
    when (a) {
      1 -> toggle()
      2 -> next()
      3 -> prev()
    }
  }

  fun detach() {
    // The audio effects are bound to the player's session id. They go before the player does, or
    // they stay attached to a session nothing owns any more and leak for the life of the process.
    try { eq?.release() } catch (_: Throwable) { }
    try { bassBoost?.release() } catch (_: Throwable) { }
    try { virt?.release() } catch (_: Throwable) { }
    eq = null
    bassBoost = null
    virt = null
    sid = 0
    exo?.let { try { it.removeListener(listener) } catch (_: Throwable) { } }
    session = null
    exo = null
    svc = null
  }

  /** Where he was, written down before the service goes away. */
  fun persistPosition() {
    val p = exo ?: return
    val s = current() ?: return
    try {
      Store.setPos(s.id, p.currentPosition)
      Store.lastSong = s.id
      Store.lastPos = p.currentPosition
    } catch (t: Throwable) {
      Faults.record("position", t)
    }
  }

  private fun applyState() {
    val p = exo ?: return
    try { p.repeatMode = Store.repeat } catch (t: Throwable) { Faults.record("repeat", t) }
    try { p.shuffleModeEnabled = Store.shuffle } catch (t: Throwable) { Faults.record("shuffle", t) }
    try { p.playbackParameters = PlaybackParameters(Store.speed, 1f) } catch (t: Throwable) { Faults.record("speed", t) }
  }

  // ---------------------------------------------------------------- the player's own listener

  private val listener = object : Player.Listener {
    override fun onEvents(p: Player, events: Player.Events) {
      if (Store.resumeOnStart) Store.lastPos = p.currentPosition
      WidgetBase.pushAll(svc ?: T.ctx)
      fire()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
      val id = mediaItem?.mediaId?.toLongOrNull() ?: return
      // one play is counted here and nowhere else, and replacing the queue is not a play
      if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
      Store.played(id)
      Store.lastSong = id
      Store.lastPos = 0
      // if he turned it on, the cover for what is playing is fetched in the background once
      known[id]?.let { Art.fetchCoverAsync(it) }
      if (sleepAtEnd) {
        sleepAtEnd = false
        exo?.pause()
      }
      fire()
    }

    override fun onPlayerError(error: PlaybackException) {
      val s = current()
      fails++
      // One line in the log for the streak, not one per file: the same fault twenty times is noise
      // he has to scroll past, and it hides the first one that mattered.
      if (!failLogged) {
        Faults.record("playback", error.errorCodeName + " " + (error.message ?: "") +
          (if (s != null) " · " + Lib.displayTitle(s) else ""))
        failLogged = true
      }
      val p = exo
      // Three in a row will not play. Stop and say it once, instead of running through the rest of
      // the queue failing on every file, which is what it used to do with no end.
      if (fails >= 3) {
        try { p?.pause() } catch (t: Throwable) { Faults.record("playback pause", t) }
        try {
          Ui.toast(L.t("Three tracks in a row would not play. Stopped.",
            "تلات أغاني ورا بعض مش اشتغلوا. وقفت."))
        } catch (_: Throwable) { }
        fire()
        return
      }
      // a failure he can see, once per streak, at the moment it happens
      if (fails == 1) {
        try {
          Ui.toast(L.t("Can't play this file", "الملف ده مش بيتشغل"))
        } catch (_: Throwable) { }
      }
      // one bad file must not end the queue
      try {
        if (p != null && p.hasNextMediaItem()) p.seekToNextMediaItem() else p?.pause()
      } catch (t: Throwable) {
        Faults.record("playback skip", t)
      }
    }

    override fun onPlaybackStateChanged(state: Int) {
      if (state == Player.STATE_ENDED) fire()
      // the shade follows the session: it stays while the player is paused or finished, and it goes
      // when the service does. Only "nothing to play at all" removes it early.
      svc?.let { Notif.post(it) }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
      // something played, so the streak is over
      if (isPlaying) {
        fails = 0
        failLogged = false
      }
      // remember the place in this track, so coming back to it later resumes where he stopped
      if (!isPlaying) {
        val p = exo
        val s = current()
        if (p != null && s != null) Store.setPos(s.id, p.currentPosition)
      }
      svc?.let { Notif.post(it) }
    }

    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { svc?.let { Notif.post(it) } }
  }

  // ---------------------------------------------------------------- the queue

  private fun item(s: Song): MediaItem = MediaItem.Builder()
    .setMediaId(s.id.toString())
    .setUri(s.uri)
    .setMediaMetadata(
      MediaMetadata.Builder()
        .setTitle(Lib.displayTitle(s))
        .setArtist(Lib.subtitle(s))
        .setAlbumTitle(s.album)
        .setArtworkUri(Art.albumUri(s.albumId))
        .build()
    ).build()

  /** The queue as the player holds it, in the player's own order, so index i is item i. */
  fun q(): List<Song> {
    val p = exo ?: return emptyList()
    val out = ArrayList<Song>(p.mediaItemCount)
    for (i in 0 until p.mediaItemCount) {
      out.add(songOf(p.getMediaItemAt(i).mediaId.toLongOrNull() ?: -1L))
    }
    return out
  }

  private fun songOf(id: Long): Song =
    Lib.song(id) ?: known[id] ?: Song(id, L.t("Missing file", "الملف مش موجود"), "", "", 0, 0, 0, 0, 0,
      "", "", "", 0, 0, Why.MUSIC)

  fun current(): Song? {
    fakeCurrent?.let { return it }
    val p = exo ?: return null
    val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
    return songOf(id)
  }

  fun playing(): Boolean = fakeCurrent?.let { fakePlaying } ?: (exo?.isPlaying == true)
  fun position(): Long = if (fakeCurrent != null) fakePos else (exo?.currentPosition ?: 0L)
  fun duration(): Long = exo?.duration?.takeIf { it > 0 } ?: (current()?.dur ?: 0L)
  fun buffered(): Float {
    val p = exo ?: return 0f
    val d = p.duration
    if (d <= 0) return 0f
    return (p.bufferedPosition.toFloat() / d).coerceIn(0f, 1f)
  }

  // ---------------------------------------------------------------- transport

  fun play(c: Context, songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = Store.shuffle) {
    fails = 0
    failLogged = false
    if (songs.isEmpty()) return
    val at = startIndex.coerceIn(0, songs.size - 1)
    for (s in songs) known[s.id] = s
    val p = exo
    if (p == null) {
      pending = Req(songs, at, shuffle)
      Store.lastSong = songs[at].id
      start(c)
      return
    }
    // shuffle first, then the items: the order ExoPlayer picks is then the one we asked for
    p.shuffleModeEnabled = shuffle
    p.repeatMode = Store.repeat
    p.setMediaItems(songs.map { item(it) }, at, resumeFor(songs[at]))
    p.playbackParameters = PlaybackParameters(Store.speed, 1f)
    p.prepare()
    p.play()
    Store.shuffle = shuffle
    Store.lastSong = songs[at].id
    fire()
  }

  /** Where he was in this track the last time, if he had not finished it. */
  private fun resumeFor(s: Song): Long {
    val saved = Store.posOf(s.id)
    val pos = if (saved > 0) saved else if (s.id == Store.lastSong) Store.lastPos else 0L
    if (pos <= 1000) return 0L
    if (s.dur > 0 && pos > s.dur - 3000) return 0L
    return pos
  }

  fun toggle() {
    val p = exo ?: run { pendingAction = 1; return }
    if (p.isPlaying) p.pause() else {
      if (p.playbackState == Player.STATE_IDLE) p.prepare()
      p.play()
    }
  }

  fun next() {
    val p = exo ?: run { pendingAction = 2; return }
    p.seekToNextMediaItem()
  }

  fun prev() {
    val p = exo ?: run { pendingAction = 3; return }
    if (p.currentPosition > 4000) p.seekTo(0) else p.seekToPreviousMediaItem()
  }

  fun seekTo(ms: Long) { exo?.seekTo(ms.coerceAtLeast(0)) }
  fun seekFrac(f: Float) { exo?.seekTo((duration() * f.coerceIn(0f, 1f)).toLong()) }
  fun skip(ms: Long) {
    val p = exo ?: return
    p.seekTo((p.currentPosition + ms).coerceIn(0, duration()))
  }

  fun playNext(songs: List<Song>) {
    val p = exo ?: return
    val at = (p.currentMediaItemIndex + 1).coerceAtMost(p.mediaItemCount)
    songs.forEachIndexed { i, s ->
      known[s.id] = s
      p.addMediaItem(at + i, item(s))
    }
  }

  fun addToQueue(songs: List<Song>) {
    val p = exo ?: return
    for (s in songs) {
      known[s.id] = s
      p.addMediaItem(item(s))
    }
  }

  fun playAt(index: Int) {
    val p = exo ?: return
    if (index !in 0 until p.mediaItemCount) return
    p.seekToDefaultPosition(index)
    p.play()
  }

  fun removeAt(index: Int) {
    val p = exo ?: return
    if (p.mediaItemCount <= 1) return
    if (index !in 0 until p.mediaItemCount) return
    p.removeMediaItem(index)
  }

  fun move(from: Int, to: Int) {
    val p = exo ?: return
    if (from !in 0 until p.mediaItemCount || to !in 0 until p.mediaItemCount) return
    p.moveMediaItem(from, to)
  }

  fun setShuffle(on: Boolean) {
    Store.shuffle = on
    exo?.shuffleModeEnabled = on
    fire()
  }

  fun setRepeat(mode: Int) {
    Store.repeat = mode
    exo?.repeatMode = mode
    fire()
  }

  fun setSpeed(s: Float) {
    Store.speed = s
    exo?.playbackParameters = PlaybackParameters(s, 1f)
    fire()
  }

  fun volume(v: Float) { exo?.volume = v.coerceIn(0f, 1f) }

  // ---------------------------------------------------------------- sleep timer

  fun sleepIn(min: Int) {
    sleepAtEnd = false
    sleepSetFor = min
    sleepDeadline = System.currentTimeMillis() + min * 60_000L
    handler.removeCallbacks(sleepRunnable)
    handler.postDelayed(sleepRunnable, min * 60_000L)
    scheduleSleepAlarm(sleepDeadline)
    fire()
  }

  /**
   * Doze freezes handlers and a killed process forgets them, so the deadline is also an alarm.
   * The handler stays as the in-process fast path; whichever fires first wins, because firing is
   * idempotent and both paths call the same function.
   */
  private fun scheduleSleepAlarm(at: Long) {
    try {
      val am = T.ctx.getSystemService(android.app.AlarmManager::class.java) ?: return
      val pi = android.app.PendingIntent.getBroadcast(T.ctx, SLEEP_ALARM,
        Intent(T.ctx, SleepReceiver::class.java).setAction(SleepReceiver.ACTION_SLEEP),
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
      val exact = android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
      if (exact) am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
      else am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at, pi)
    } catch (t: Throwable) {
      Faults.record("sleep alarm", t)
    }
  }

  private fun cancelSleepAlarm() {
    try {
      val am = T.ctx.getSystemService(android.app.AlarmManager::class.java) ?: return
      val pi = android.app.PendingIntent.getBroadcast(T.ctx, SLEEP_ALARM,
        Intent(T.ctx, SleepReceiver::class.java).setAction(SleepReceiver.ACTION_SLEEP),
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
      am.cancel(pi)
    } catch (t: Throwable) {
      Faults.record("sleep alarm cancel", t)
    }
  }

  /** The alarm and the in-process timer both land here, and landing here twice is harmless. */
  fun onSleepFired() {
    if (sleepDeadline == 0L && !sleepAtEnd) return
    try { exo?.pause() } catch (t: Throwable) { Faults.record("sleep pause", t) }
    handler.removeCallbacks(sleepRunnable)
    cancelSleepAlarm()
    sleepDeadline = 0
    sleepSetFor = 0
    sleepAtEnd = false
    svc?.let { Notif.post(it) }
    fire()
  }

  fun sleepAtTrackEnd() {
    sleepAtEnd = true
    sleepDeadline = 0
    sleepSetFor = 0
    handler.removeCallbacks(sleepRunnable)
    cancelSleepAlarm()
    fire()
  }

  fun cancelSleep() {
    sleepDeadline = 0
    sleepAtEnd = false
    sleepSetFor = 0
    handler.removeCallbacks(sleepRunnable)
    cancelSleepAlarm()
    fire()
  }

  fun sleepLeft(): Long =
    if (sleepDeadline > 0) (sleepDeadline - System.currentTimeMillis()).coerceAtLeast(0) else 0

  private val sleepRunnable = Runnable { onSleepFired() }

  // ---------------------------------------------------------------- equalizer

  fun applyEq() {
    val p = exo ?: return
    if (sid == 0) return
    try {
      if (eq == null) {
        eq = Equalizer(0, sid).apply { enabled = false }
        bassBoost = BassBoost(0, sid)
        virt = Virtualizer(0, sid)
      }
      val e = eq ?: return
      e.enabled = Store.eqOn
      val n = e.numberOfBands.toInt()
      val range = e.bandLevelRange
      val bands = Store.eqBands
      for (i in 0 until minOf(n, 5)) {
        val level = (bands[i] * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort()
        try { e.setBandLevel(i.toShort(), level) } catch (_: Exception) { }
      }
      bassBoost?.let {
        it.enabled = Store.bass > 0
        it.setStrength(Store.bass.toShort())
      }
      virt?.let {
        it.enabled = Store.virt > 0
        it.setStrength(Store.virt.toShort())
      }
    } catch (t: Throwable) {
      Faults.record("equalizer", t)
    }
  }

  /** The harness reads the session this way; nothing in the app needs it. */
  fun sessionForTest(): MediaSession? = session
}

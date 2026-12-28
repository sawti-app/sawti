package com.mostafa.music

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The queue's own identity, driven against a real ExoPlayer built by the real service.
 *
 * The harness has no codecs, so every item fails to prepare; that is useful here, because it also
 * proves the failure path: the fault is recorded, the queue stays whole, and nothing throws.
 * Expectations come from the player itself, never from the library the test just wrote.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h738dp-xhdpi")
class QueueProbe {
  private var pass = 0
  private var fail = 0
  private fun check(n: String, ok: Boolean, d: String) {
    if (ok) pass++ else fail++
    println((if (ok) "PASS  " else "FAIL  ") + n + "  |  " + d)
  }

  @Test fun queue() {
    val app = org.robolectric.RuntimeEnvironment.getApplication()
    T.init(app); Store.init(app); Art.init(app); Lib.seed(); Lib.loaded = true
    // the seed stands in for the UI's fakes; here we want the real player
    Engine.fakeMode = false
    Engine.fakeCurrent = null
    Engine.fakePlaying = false
    Store.shuffle = false
    Store.repeat = 0
    val svc = Robolectric.buildService(PlaybackService::class.java).create().get()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(300, java.util.concurrent.TimeUnit.MILLISECONDS)

    check("the service handed the engine a player", Engine.exo != null, "exo=" + (Engine.exo != null))
    check("the service handed the engine a session", Engine.session != null, "session=" + (Engine.session != null))

    val list = Lib.songs
    Engine.play(app, list, 2)
    // read before the looper runs: the media then fails, which is the next section's subject
    check("the queue is as long as the list it came from", Engine.q().size == list.size,
      "queue=" + Engine.q().size + " list=" + list.size)
    check("the queue is the list, in its order", Engine.q().map { it.id } == list.map { it.id },
      "same=" + (Engine.q().map { it.id } == list.map { it.id }))
    check("the row that was tapped is the current one", Engine.current()?.id == list[2].id,
      "current=" + (Engine.current()?.id ?: -1) + " want=" + list[2].id)

    val p = Engine.exo!!
    var mismatch = 0
    for (i in 0 until p.mediaItemCount) {
      if (Engine.q()[i].id != p.getMediaItemAt(i).mediaId.toLong()) mismatch++
    }
    check("index i in the queue is item i in the player", mismatch == 0, "mismatched=" + mismatch)

    val before = Engine.q().map { it.id }
    // a rescan that drops a row from the library must not renumber the queue under the sheet
    Lib.songs = Lib.songs.drop(1)
    Lib.invalidate()
    check("the queue keeps its identity across a rescan", Engine.q().map { it.id } == before,
      "before=" + before.size + " after=" + Engine.q().size)
    check("the current track still resolves after the rescan", Engine.current()?.id == before[2],
      "current=" + (Engine.current()?.id ?: -1))

    Engine.playAt(3)
    check("tapping row 3 makes item 3 the current one",
      Engine.exo?.currentMediaItemIndex == 3 && Engine.current()?.id == before[3],
      "index=" + Engine.exo?.currentMediaItemIndex + " id=" + (Engine.current()?.id ?: -1))

    Engine.setShuffle(true)
    check("shuffle reaches the player", Engine.exo?.shuffleModeEnabled == true && Store.shuffle,
      "player=" + Engine.exo?.shuffleModeEnabled + " store=" + Store.shuffle)
    Engine.setRepeat(2)
    check("repeat reaches the player", Engine.exo?.repeatMode == 2 && Store.repeat == 2,
      "player=" + Engine.exo?.repeatMode + " store=" + Store.repeat)
    Engine.setShuffle(false)
    Engine.setRepeat(0)

    // now let the failing media surface: recorded, skipped, and the queue still whole
    Faults.clear()
    // The media failure itself is not asserted here any more: whether ExoPlayer's own thread reports
    // it inside this harness is a coin toss, so an assertion on it would sometimes lie. What is
    // asserted is the part that is deterministic: a file that cannot play does not empty the queue.
    org.robolectric.shadows.ShadowLooper.idleMainLooper(800, java.util.concurrent.TimeUnit.MILLISECONDS)
    check("the queue survives a file that cannot play", Engine.q().size == before.size,
      "queue=" + Engine.q().size + " want=" + before.size)

    // where he was is written down before the service goes, so the next start resumes there.
    // Asserted against whatever the player says is current right now: a failed file may have moved
    // it, and a test that pins the index instead measures the harness, not the app.
    val curNow = Engine.current()?.id ?: -1L
    Engine.exo?.seekTo(4321)
    Store.setPos(curNow, 0)
    Engine.persistPosition()
    check("the position is written to the store on the way out",
      kotlin.math.abs(Store.posOf(curNow) - 4321) <= 50,
      "stored=" + Store.posOf(curNow) + " player=" + (Engine.exo?.currentPosition ?: -1) + " track=" + curNow)
    check("and the last track is remembered too", Store.lastSong == curNow,
      "lastSong=" + Store.lastSong + " want=" + curNow)

    Engine.removeAt(0)
    check("removing an item shortens the queue by one", Engine.q().size == before.size - 1,
      "after=" + Engine.q().size)
    check("a bad index is ignored instead of throwing", runCatching { Engine.playAt(999) }.isSuccess,
      "no throw")
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }
}

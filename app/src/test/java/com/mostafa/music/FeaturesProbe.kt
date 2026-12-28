package com.mostafa.music

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The controls that existed and could not be reached: equalizer, speed, lyrics and the queue in
 * Settings, albums and artists in search, and a queue sheet whose buttons really move the queue.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class FeaturesProbe {
  private var pass = 0
  private var fail = 0
  private fun check(n: String, ok: Boolean, d: String) {
    if (ok) pass++ else fail++
    println((if (ok) "PASS  " else "FAIL  ") + n + "  |  " + d)
  }

  private fun byTag(v: View, tag: String): View? {
    if (v.tag == tag) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) byTag(v.getChildAt(i), tag)?.let { return it }
    return null
  }

  private fun anyTagStarting(v: View, prefix: String): View? {
    if ((v.tag as? String)?.startsWith(prefix) == true) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) anyTagStarting(v.getChildAt(i), prefix)?.let { return it }
    return null
  }

  private fun lay(v: View, w: Int = 720, h: Int = 1600) {
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
  }

  @Test fun features() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act); Store.init(act); Art.init(act); Lib.seed(); Lib.loaded = true
    Engine.fakeMode = true
    Engine.fakeCurrent = Lib.songs.firstOrNull()
    Engine.fakePlaying = true

    // ---- Settings: the four playback controls are reachable ----
    val settings = softSettings(act)
    lay(settings)
    check("Settings has an Equalizer row", byTag(settings, "value.Equalizer") != null,
      "found=" + (byTag(settings, "value.Equalizer") != null))
    check("Settings has a playback speed row", byTag(settings, "value.Playback speed") != null,
      "found=" + (byTag(settings, "value.Playback speed") != null))
    check("Settings has a lyrics row", byTag(settings, "value.Lyrics") != null,
      "found=" + (byTag(settings, "value.Lyrics") != null))
    check("Settings has a queue row", byTag(settings, "value.Queue") != null,
      "found=" + (byTag(settings, "value.Queue") != null))

    // the speed row actually changes the speed the player is given
    Store.speed = 1f
    val speedRow = byTag(settings, "value.Playback speed")!!.parent as View
    speedRow.performClick()
    check("tapping the speed row advances the speed", kotlin.math.abs(Store.speed - 1.25f) < 0.01f,
      "speed=" + Store.speed)

    // ---- Search: albums and artists beside the songs ----
    val q = Lib.songs.firstOrNull { it.artist.isNotBlank() && it.artist != "Unknown artist" }?.artist ?: ""
    check("the fixture has an artist to search for", q.isNotBlank(), "artist=" + q)
    val hit = Lib.search(q)
    val search = softSearch(act, q)
    lay(search)
    check("the search for an artist name returns artists to show", hit.artists.isNotEmpty(),
      "artists=" + hit.artists.size)
    if (hit.artists.isNotEmpty()) {
      val first = hit.artists.first()
      check("an artist result is on the screen", anyTagStarting(search, "search.artist.") != null,
        "artist=" + first.name)
    }
    val albumHit = Lib.search(Lib.songs.firstOrNull { it.album.isNotBlank() }?.album ?: "")
    if (albumHit.albums.isNotEmpty()) {
      check("an album result is on the screen", anyTagStarting(search, "search.album.") != null,
        "album=" + albumHit.albums.first().title)
    } else {
      println("SKIP  album section  |  no album matched the query")
    }

    // ---- the queue sheet: remove and reorder really move the player's queue ----
    // the queue lives in a real player, so this part leaves fake mode and builds the real service
    Engine.fakeMode = false
    Engine.fakeCurrent = null
    Engine.fakePlaying = false
    Robolectric.buildService(PlaybackService::class.java).create().get()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(250, java.util.concurrent.TimeUnit.MILLISECONDS)
    Engine.play(act, Lib.songs, 0)
    val before = Engine.q().map { it.id }
    softQueueSheet(act)
    val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
    check("the queue sheet opens", dlg != null, "dialog=" + (dlg != null))
    val dv = dlg?.window?.decorView
    if (dv != null) {
      lay(dv)
      check("the sheet lists the queue", anyTagStarting(dv, "queue.row.") != null,
        "rows found")
      byTag(dv, "queue.remove.0")?.performClick()
      check("remove takes one item out of the queue", Engine.q().size == before.size - 1,
        "queue=" + Engine.q().size + " want=" + (before.size - 1))
      val order = Engine.q().map { it.id }
      byTag(dv, "queue.down.0")?.performClick()
      check("down moves the first item one place later", Engine.q().map { it.id } != order &&
        Engine.q()[1].id == order[0], "first=" + Engine.q().first().id + " second=" + Engine.q()[1].id)
      byTag(dv, "queue.up.1")?.performClick()
      check("up puts it back", Engine.q().first().id == order[0], "first=" + Engine.q().first().id)
    } else {
      check("the queue sheet has a view tree", false, "no decor view")
    }
    dlg?.dismiss()
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }
}

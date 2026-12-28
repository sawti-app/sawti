package com.mostafa.music

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The library at the size he actually has, not the twenty tracks the frames are built from.
 *
 * 3,300 tracks: the page must be one RecyclerView holding the whole library, not a window of it,
 * the rows must be the library's own order with nothing skipped or repeated, the end of the list
 * must be reachable, and the page must not hold a bitmap per track.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class LibScale {
  private fun findTag(v: View, tag: String): View? {
    if (v.tag == tag) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) findTag(v.getChildAt(i), tag)?.let { return it }
    return null
  }

  private fun firstText(v: View): String? {
    if (v is android.widget.TextView) return v.text?.toString()
    if (v is ViewGroup) for (i in 0 until v.childCount) firstText(v.getChildAt(i))?.let { return it }
    return null
  }

  @Test fun theWholeLibraryIsOneList() {
    val a = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(a); Store.init(a); Art.init(a); Lib.seed()
    Engine.fakeMode = true
    Engine.fakeCurrent = null
    val n = 3300
    val many = (0 until n).map { i ->
      Song(100_000L + i, "Track %04d".format(i), "Artist %02d".format(i % 40),
        "Album %03d".format(i % 200), 200_000L + i, 0, 180_000L + (i % 60) * 1000L, 1, 2020,
        "/storage/emulated/0/Music/A/f$i.mp3", "/storage/emulated/0/Music/A", "audio/mpeg",
        4_000_000L, 1_600_000_000L + i)
    }
    Lib.songs = many; Lib.buildGroups(); Lib.invalidate()
    val v = softLibrary(a)
    fun lay() {
      v.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, 720, 1600)
    }
    lay()

    val rv = findTag(v, "page.list") as? RecyclerView
    assertNotNull("the library page is a list, not a column of views", rv)
    val adapter = rv!!.adapter
    assertNotNull("the list has an adapter", adapter)
    assertEquals("the whole library is in the list, plus the header row", n + 1, adapter!!.itemCount)
    assertNull("there is no Show more chip any more: the list is the whole library",
      findTag(v, "lib.more"))

    val expected = Lib.sortedSongs().map { Lib.displayTitle(it) }

    // the top of the list is the top of the library
    val firstRow = rv.findViewHolderForAdapterPosition(1)
    assertEquals("the first row is the first track", expected.first(), firstText(firstRow!!.itemView))

    // the end of the list is reachable and is the end of the library
    rv.scrollToPosition(n)
    lay()
    val last = rv.findViewHolderForAdapterPosition(n)
    assertNotNull("the last track has a row when the list is scrolled to it", last)
    assertEquals("the last row is the last track", expected.last(), firstText(last!!.itemView))

    // rows are recycled: the page holds a screenful, not three thousand views
    val attached = rv.childCount
    println("LIBSCALE rows=$n attached=$attached header+rows=" + adapter.itemCount)
    org.junit.Assert.assertTrue("the list keeps only a screenful of rows alive, not $n",
      attached < 80)

    // and it costs almost no bitmaps, because a row without real art is drawn, not decoded
    var bytes = 0L; var pics = 0
    fun weigh(x: View) {
      if (x is android.widget.ImageView) x.drawable?.let { d ->
        val b = (d as? android.graphics.drawable.BitmapDrawable)?.bitmap
        if (b != null) { bytes += b.allocationByteCount.toLong(); pics++ }
      }
      if (x is ViewGroup) for (i in 0 until x.childCount) weigh(x.getChildAt(i))
    }
    weigh(v)
    println("LIBSCALE bitmaps=$pics mb=" + (bytes / (1024 * 1024)))
    org.junit.Assert.assertTrue("a 3,300 track page must not hold a bitmap per track (pics=$pics)",
      pics < 120)
    println("LIBSCALE OK")
  }
}

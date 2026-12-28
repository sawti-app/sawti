package com.mostafa.music

import android.app.Activity
import android.provider.MediaStore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class CrashProbe {
  private fun act(): Activity {
    val a = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(a); Store.init(a); Art.init(a)
    return a
  }

  /** nasty data straight into the model: null-ish columns, empty strings, zero ids */
  @Test fun badModel() {
    val a = act()
    Lib.fakeMode = true
    Lib.songs = listOf(
      Song(1, "", "", "", 0, 0, 0, 0, 0, "", "", "", 0, 0),
      Song(2, "_download.tvquran.com_dow", "<unknown>", "", 0, 0, 0, 0, 0, "/x/", "/x", "", 0, 0),
      Song(3, "لا يوجد", "غير معروف", "ألبوم", 5, 5, 45000, 0, 0, "/a/b.mp3", "/a", "audio/mpeg", 1, 0),
      Song(4, "01 - track", "", "", 0, 0, 120000, 0, 0, "/a/c", "/a", "", 0, 1)
    )
    Lib.buildGroups(); Lib.invalidate()
    val v = softLibrary(a)
    v.measure(android.view.View.MeasureSpec.makeMeasureSpec(824, android.view.View.MeasureSpec.EXACTLY),
      android.view.View.MeasureSpec.makeMeasureSpec(1830, android.view.View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 824, 1830)
    println("BADMODEL ok songs=" + Lib.songs.size + " albums=" + Lib.albums.size + " artists=" + Lib.artists.size)
  }

  /** an empty library after filtering */
  @Test fun emptyModel() {
    val a = act()
    Lib.fakeMode = true
    Lib.songs = emptyList(); Lib.buildGroups(); Lib.invalidate()
    val v = softLibrary(a)
    v.measure(android.view.View.MeasureSpec.makeMeasureSpec(824, android.view.View.MeasureSpec.EXACTLY),
      android.view.View.MeasureSpec.makeMeasureSpec(1830, android.view.View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 824, 1830)
    println("EMPTY ok")
  }

  /** the real scan path against a MediaStore that holds junk rows */
  @Test fun scanJunk() {
    val a = act()
    Lib.fakeMode = false
    val cr = a.contentResolver
    fun put(title: String?, artist: String?, album: String?, dur: Long, data: String?, music: Int) {
      val v = android.content.ContentValues()
      v.put(MediaStore.Audio.Media.TITLE, title)
      v.put(MediaStore.Audio.Media.ARTIST, artist)
      v.put(MediaStore.Audio.Media.ALBUM, album)
      v.put(MediaStore.Audio.Media.DURATION, dur)
      v.put(MediaStore.Audio.Media.DATA, data)
      v.put(MediaStore.Audio.Media.DISPLAY_NAME, data)
      v.put(MediaStore.Audio.Media.MIME_TYPE, "audio/opus")
      v.put(MediaStore.Audio.Media.IS_MUSIC, music)
      v.put(MediaStore.Audio.Media.ALBUM_ID, 0L)
      v.put(MediaStore.Audio.Media.ARTIST_ID, 0L)
      v.put(MediaStore.Audio.Media.TRACK, 0)
      v.put(MediaStore.Audio.Media.YEAR, 0)
      v.put(MediaStore.Audio.Media.SIZE, 100L)
      v.put(MediaStore.Audio.Media.DATE_ADDED, 0L)
      cr.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v)
    }
    put(null, null, null, 0, null, 1)
    put("", "<unknown>", "", 1000, "/storage/emulated/0/Ringtones/x.opus", 1)
    put("لا يوجد", "", "", 45000, "/storage/emulated/0/WhatsApp Audio/a.opus", 1)
    put("AUD-20240101-WA0001", "realme", "", 45000, "/storage/emulated/0/Alarms/b.opus", 1)
    val ok = Lib.scan(a)
    println("SCAN ok=$ok songs=${Lib.songs.size} hidden=${Lib.hidden} albums=${Lib.albums.size} artists=${Lib.artists.size}")
    val v = softLibrary(a)
    v.measure(android.view.View.MeasureSpec.makeMeasureSpec(824, android.view.View.MeasureSpec.EXACTLY),
      android.view.View.MeasureSpec.makeMeasureSpec(1830, android.view.View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 824, 1830)
    println("SCANJUNK ok")
  }
}

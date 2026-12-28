package com.mostafa.music

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h738dp-xhdpi")
class LongProbe {
  private fun shot(v: View, name: String) {
    val w = 720; val h = 1476
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    repeat(3) {
      v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, w, h)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp); cv.drawColor(T.pal.bg); v.draw(cv)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name")
  }

  @Test fun long() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act); Store.init(act); Art.init(act); Lib.seed(); Lib.loaded = true
    T.apply(true, false); L.ar = false; T.init(act)
    org.robolectric.RuntimeEnvironment.setQualifiers("en-rUS-w360dp-h738dp-xhdpi")
    T.init(act)
    Lib.songs = Lib.songs.sortedByDescending { it.title.length }
    println("longest: " + Lib.songs.first().title + " / " + Lib.songs.first().artist + " / " + Lib.songs.first().album)
    shot(com.mostafa.music.softHome(act), "home_long")
    shot(com.mostafa.music.softLibrary(act), "lib_artists")
    println("artists: " + Lib.artists.take(8).map { it.name + "(" + it.songs + ")" })
    println("albums: " + Lib.albums.take(8).map { it.title + "(" + it.count + ")" })
  }
}

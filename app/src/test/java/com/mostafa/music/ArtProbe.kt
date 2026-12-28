package com.mostafa.music

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a cover actually contains: the drawn plate, the bitmap, and what colour it really is. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class ArtProbe {
  @Test fun cover() {
    val a = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(a); Store.init(a); Art.init(a); Lib.seed(); Lib.loaded = true
    Art.fakeMode = true
    val s = Lib.songs.first()
    val plate = artPlate(s, 200, 200)
    println("PROBE plate=" + plate.width + "x" + plate.height + " px=" + Integer.toHexString(plate.getPixel(100, 100)))
    val v = artView(a, s, 200, 200, 12f, false, 0, 2)
    println("PROBE cover children=" + v.childCount)
    for (i in 0 until v.childCount) {
      val c = v.getChildAt(i)
      val extra = if (c is ImageView) " bitmap=" + (c.drawable != null) else ""
      println("PROBE  child$i " + c.javaClass.simpleName + " vis=" + c.visibility + extra)
    }
    v.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 400, 400)
    org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS)
    for (i in 0 until v.childCount) {
      val c = v.getChildAt(i)
      val extra = if (c is ImageView) " bitmap=" + (c.drawable != null) else ""
      println("PROBE  after child$i " + c.javaClass.simpleName + " vis=" + c.visibility +
        " size=" + c.width + "x" + c.height + extra)
    }
    val bmp = android.graphics.Bitmap.createBitmap(400, 400, android.graphics.Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    v.draw(cv)
    println("PROBE drawn px=" + Integer.toHexString(bmp.getPixel(200, 200)))
    // and through the same path a frame uses
    // and through the async path the app now uses
    var asyncPx = -1
    Art.plateAsync(s, 200, 200, false, 0, 2, -1, 24f) { bm ->
      asyncPx = bm.getPixel(100, 100)
      println("PROBE async plate px=" + Integer.toHexString(asyncPx) + " " + bm.width + "x" + bm.height)
    }
    var waited = 0
    while (asyncPx == -1 && waited < 40) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS)
      Thread.sleep(100); waited++
    }
    println("PROBE async waited=" + waited + " px=" + Integer.toHexString(asyncPx))

    val page = softHome(a)
    page.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY))
    page.layout(0, 0, 720, 1600)
    org.robolectric.shadows.ShadowLooper.idleMainLooper(300, java.util.concurrent.TimeUnit.MILLISECONDS)
    val b2 = android.graphics.Bitmap.createBitmap(720, 1600, android.graphics.Bitmap.Config.ARGB_8888)
    val c2 = android.graphics.Canvas(b2)
    page.draw(c2)
    println("PROBE home hero px=" + Integer.toHexString(b2.getPixel(360, 380)) +
      " shelf px=" + Integer.toHexString(b2.getPixel(180, 1000)))
    // what the cover boxes in the real page actually contain
    fun findPlates(x: View, out: MutableList<String> = ArrayList()): List<String> {
      if (x is ImageView) {
        val b = (x.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        out.add("ImageView vis=" + x.visibility + " size=" + x.width + "x" + x.height +
          " bmp=" + (b != null) + (if (b != null) " px=" + Integer.toHexString(b.getPixel(b.width / 2, b.height / 2)) else ""))
      }
      if (x.javaClass.simpleName == "PlateView") {
        out.add("PlateView vis=" + x.visibility + " size=" + x.width + "x" + x.height)
      }
      if (x is ViewGroup) for (i in 0 until x.childCount) findPlates(x.getChildAt(i), out)
      return out
    }
    findPlates(page).take(6).forEach { println("PROBE page: " + it) }
  }
}

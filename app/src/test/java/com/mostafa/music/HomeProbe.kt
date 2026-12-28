package com.mostafa.music

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.TextView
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
class HomeProbe {
  private fun shot(v: View, name: String) {
    val w = 720; val h = 1476
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    repeat(3) {
      v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, w, h)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    cv.drawColor(T.pal.bg)
    v.draw(cv)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name")
  }

  @Test fun filters() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act); Store.init(act); Art.init(act); Lib.seed(); Lib.loaded = true
    T.apply(true, false); L.ar = false; T.init(act)
    org.robolectric.RuntimeEnvironment.setQualifiers("en-rUS-w360dp-h738dp-xhdpi")
    T.init(act)
    for (f in listOf(0, 1, 2, 3)) {
      HomeFilter.on = f
      val list = HomeFilter.list()
      println("filter $f -> " + list.size + " songs; first=" + (list.firstOrNull()?.title ?: "-"))
      val v = com.mostafa.music.softHome(act)
      var headings = 0
      var cards = 0
      fun walk(x: View) {
        if (x is TextView && x.text != null && (x.text.toString() == "Recently played" || x.text.toString() == "Your recordings")) headings++
        if (x.javaClass.simpleName == "FrameLayout" && x.tag == "art") cards++
        if (x is android.view.ViewGroup) for (i in 0 until x.childCount) walk(x.getChildAt(i))
      }
      walk(v)
      println("   headings=$headings artViews=$cards")
      shot(v, "home_filter" + f)
    }
  }
}

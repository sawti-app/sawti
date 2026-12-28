package com.mostafa.music

import android.app.Activity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class Oom {
  @Test fun plateSize() {
    val a = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(a); Store.init(a); Art.init(a); Lib.seed()
    // 40 tracks, the shape a real phone has
    val base = Lib.songs
    val many = ArrayList<Song>()
    for (i in 0 until 40) many.add(base[i % base.size].copy(id = 1000L + i, title = base[i % base.size].title + " " + i))
    Lib.songs = many; Lib.buildGroups(); Lib.invalidate()
    val v = softLibrary(a)
    val dm = T.ctx.resources.displayMetrics
    val w = (412 * dm.density).toInt(); val h = (915 * dm.density).toInt()
    v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
      android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    var worst = 0L; var worstDesc = ""
    fun walk(x: android.view.View) {
      val bg = x.background
      if (bg is Mat && bg.direct()) {
        val pad = T.dp(if (bg.shadow > 0f) 30f * bg.shadow else 0f)
        val bytes = (x.width + pad * 2).toLong() * (x.height + pad * 2).toLong() * 4
        if (bytes > worst) { worst = bytes; worstDesc = bg.name() + " " + x.width + "x" + x.height + "px" }
      }
      if (bg is Mat && !bg.direct()) {
        val bw = x.width; val bh = x.height
        val pad = T.dp(if (bg.shadow > 0f) 30f * bg.shadow else 0f)
        val bytes = (bw + pad * 2).toLong() * (bh + pad * 2).toLong() * 4
        if (bytes > worst) { worst = bytes; worstDesc = bg.name() + " " + bw + "x" + bh + "px" }
      }
      if (x is android.view.ViewGroup) for (i in 0 until x.childCount) walk(x.getChildAt(i))
    }
    walk(v)
    println("OOM density=" + dm.density + " largestBitmap=" + (worst / 1024 / 1024) + "MB (" + worstDesc + ")")
  }
}

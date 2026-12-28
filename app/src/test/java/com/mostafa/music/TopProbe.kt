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

/**
 * Paints the Library page onto a colour that is nowhere in the app, so anything that covers the
 * ground with a shape of its own - a rectangle where a pill should be, a band across the top -
 * shows up instead of hiding in two near-whites.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class TopProbe {
  private fun shot(v: View, name: String, w: Int, h: Int, ground: Int, crop: Int = 0, scale: Float = 1f) {
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    repeat(3) {
      v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, w, h)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp); cv.drawColor(ground); v.draw(cv)
    var out = bmp
    if (crop > 0) out = Bitmap.createBitmap(bmp, 0, 0, w, crop)
    if (scale != 1f) out = Bitmap.createScaledBitmap(out, (out.width * scale).toInt(), (out.height * scale).toInt(), false)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name")
  }

  private fun tagged(v: View, tag: String): View? {
    if (v.tag == tag) return v
    if (v is android.view.ViewGroup) for (i in 0 until v.childCount) tagged(v.getChildAt(i), tag)?.let { return it }
    return null
  }

  @Test fun probe() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act); Store.init(act); Art.init(act)
    Art.fakeMode = true; Lib.seed(); Lib.loaded = true
    T.apply(false, false); L.ar = false; T.init(act)
    Lib.songs.take(4).forEachIndexed { i, s -> Store.played(s.id) }
    Engine.fakeCurrent = Lib.songs[1]; Engine.fakePlaying = true
    Store.routeFolder = ""

    val magenta = android.graphics.Color.rgb(255, 0, 255)
    val lib = softLibrary(act)
    shot(lib, "probe_top_magenta", 720, 1600, magenta, crop = 220, scale = 3f)

    // the same page with the two top controls stripped: if the patch goes with them it is theirs
    val lib2 = softLibrary(act)
    tagged(lib2, "lib.count")?.background = null
    tagged(lib2, "lib.search")?.background = null
    shot(lib2, "probe_top_stripped", 720, 1600, magenta, crop = 220, scale = 3f)

    // ground colour of the page itself, for comparison
    println("ground=" + Integer.toHexString(Soft.ground) + " bg=" + Integer.toHexString(T.pal.bg))
  }
}

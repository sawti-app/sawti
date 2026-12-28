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
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class Frames {
  /** What attaching to a window does in the app: every view learns the direction it lays out in. */
  private var forceRtl = false

  private fun direction(v: View) {
    v.layoutDirection = if (forceRtl || T.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    if (v is android.view.ViewGroup) for (i in 0 until v.childCount) direction(v.getChildAt(i))
  }

  private fun shot(v: View, name: String, w: Int, h: Int) {
    direction(v)
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    repeat(3) {
      v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, w, h)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper(250, java.util.concurrent.TimeUnit.MILLISECONDS)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp); cv.drawColor(T.pal.bg); v.draw(cv)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name ${w}x$h")
  }

  private fun findScroll(v: View): android.widget.ScrollView? {
    if (v is android.widget.ScrollView) return v
    if (v is android.view.ViewGroup) for (i in 0 until v.childCount) findScroll(v.getChildAt(i))?.let { return it }
    return null
  }

  /** Lay the tree out again, then draw it at the scroll position it already holds. */
  private fun shotAfterScroll(v: View, name: String, w: Int, h: Int) {
    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, w, h)
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp); cv.drawColor(T.pal.bg); v.draw(cv)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name ${w}x$h scrolled")
  }

  private fun allTagged(v: View, tag: String): View? {
    if (v.tag == tag) return v
    if (v is android.view.ViewGroup) for (i in 0 until v.childCount) allTagged(v.getChildAt(i), tag)?.let { return it }
    return null
  }

  /** A close look at one band of a screen, enlarged, so an edge can be judged. */
  private fun shotCrop(v: View, name: String, w: Int, h: Int, top: Int, bottom: Int, scale: Float) {
    direction(v)
    repeat(3) {
      v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
      v.layout(0, 0, w, h)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper(200, java.util.concurrent.TimeUnit.MILLISECONDS)
    val full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(full); cv.drawColor(T.pal.bg); v.draw(cv)
    val band = Bitmap.createBitmap(full, 0, top.coerceAtLeast(0), w, (bottom - top).coerceAtMost(h - top))
    val out = Bitmap.createScaledBitmap(band, (w * scale).toInt(), (band.height * scale).toInt(), true)
    val f = File("shots/$name.png"); f.parentFile?.mkdirs()
    java.io.FileOutputStream(f).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    println("SHOT $name crop ${out.width}x${out.height}")
  }

  private fun scrollEnd(v: View) {
    if (v is android.widget.ScrollView) v.scrollTo(0, 10000)
    if (v is android.view.ViewGroup) for (i in 0 until v.childCount) scrollEnd(v.getChildAt(i))
  }

  @Test fun frames() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act); Store.init(act); Art.init(act)
    // this harness has no media provider: ask for the drawn plates, not for a decode that will
    // hand back an empty bitmap
    Art.fakeMode = true; Lib.seed(); Lib.loaded = true
    T.apply(false, false); L.ar = false; T.init(act)
    Lib.songs.take(4).forEachIndexed { i, s -> Store.played(s.id) }
    Engine.fakeCurrent = Lib.songs[1]; Engine.fakePlaying = true
    Store.shuffle = true
    Store.repeat = 1
    Store.routeFolder = ""
    println("music=" + Lib.songs.size + " recordings=" + Lib.recordings.size +
      " byFolder=" + Lib.recByFolder + " byName=" + Lib.recByName + " byTitle=" + Lib.recByTitle)

    val h = 1600
    // English, light
    val home = softHome(act)
    shot(home, "his_home_$h", 720, h)
    scrollEnd(home)
    shot(home, "his_home_bottom_$h", 720, h)
    val lib = softLibrary(act)
    shot(lib, "his_library_$h", 720, h)
    // the folders grid, where a long folder name and a short one share a row
    shot(softLibrary(act, 1), "his_library_folders_$h", 720, h)
    shot(softLibrary(act, 2), "his_library_albums_$h", 720, h)
    // the tab he is on is remembered across launches, so a frame must not leave one set behind
    Store.routeLibTab = 0
    val folder = Lib.folders.firstOrNull { it.count > 1 } ?: Lib.folders.first()
    Store.routeFolder = folder.path
    shot(softLibrary(act), "his_folder_$h", 720, h)
    Store.routeFolder = ""
    shot(softSearch(act, "الش"), "his_search_$h", 720, h)
    // All songs after one Show more, and the same page scrolled into the list
    val libAll = softLibrary(act)
    allTagged(libAll, "lib.more")?.performClick()
    shot(libAll, "his_library_all_$h", 720, h)
    val sv = findScroll(libAll)
    if (sv != null) {
      sv.scrollTo(0, T.dp(1500f))
      shotAfterScroll(libAll, "his_library_scrolled_$h", 720, h)
    } else println("SCROLL FRAME SKIPPED: no ScrollView")
    // the state before he types: it must not be the library again
    shot(softSearch(act, ""), "his_search_empty_$h", 720, h)
    // a chip on: the recently played shelf is gone and the chip's own shelf is the page
    HomeFilter.on = 1
    shot(softHome(act), "his_home_recent_$h", 720, h)
    HomeFilter.on = 3
    shot(softHome(act), "his_home_liked_$h", 720, h)
    HomeFilter.on = 2
    shot(softHome(act), "his_home_playlists_$h", 720, h)
    HomeFilter.on = 0
    val nowView = softNow(act, Lib.songs[1])
    shot(nowView, "his_now_$h", 720, h)
    // the transport row, close enough to judge an edge
    shotCrop(nowView, "his_transport_$h", 720, h, 1360, 1600, 1.5f)
    val set = softSettings(act)
    shot(set, "his_settings_$h", 720, h)
    scrollEnd(set)
    shot(set, "his_settings_bottom_$h", 720, h)

    // Arabic, right to left: the same screens, mirrored
    L.ar = true
    T.apply(false, true)
    T.init(act)
    forceRtl = true
    println("RTL t.rtl=" + T.rtl + " l.ar=" + L.ar)
    // does this environment mirror at all? a two-child row, asked to be RTL
    val probe = android.widget.LinearLayout(act)
    probe.orientation = android.widget.LinearLayout.HORIZONTAL
    probe.layoutDirection = View.LAYOUT_DIRECTION_RTL
    val pa = View(act); pa.layoutParams = android.widget.LinearLayout.LayoutParams(100, 100)
    val pb = View(act); pb.layoutParams = android.widget.LinearLayout.LayoutParams(100, 100)
    probe.addView(pa); probe.addView(pb)
    probe.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY))
    probe.layout(0, 0, 400, 100)
    println("PROBE asked=RTL got=" + probe.layoutDirection + " a.left=" + pa.left + " b.left=" + pb.left)

    val arHome = softHome(act)
    shot(arHome, "ar_home_$h", 720, h)
    // the mechanism, measured: what direction the views resolved to and where they ended up
    val avatar = allTagged(arHome, "nav.profile")
    println("RTL root=" + arHome.layoutDirection + " barRow=" + (avatar?.parent as? View)?.layoutDirection +
      " avatarLeft=" + avatar?.left + " avatarRight=" + avatar?.right)
    val mini = allTagged(arHome, "dock.mini")
    println("RTL mini=" + mini?.layoutDirection + " miniLeft=" + mini?.left +
      " firstChildLeft=" + (mini as? android.view.ViewGroup)?.getChildAt(0)?.left)
    val arLib = softLibrary(act)
    shot(arLib, "ar_library_$h", 720, h)
    shot(softNow(act, Lib.songs[1]), "ar_now_$h", 720, h)

    // the queue and sleep sheet, drawn from the dialog it opens
    try {
      softMoreSheet(act)
      val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
      val dv = dlg?.window?.decorView
      if (dv != null) shot(dv, "sheet_$h", 720, h) else println("SHEET FRAME SKIPPED: no dialog")
      dlg?.dismiss()
    } catch (t: Throwable) { println("SHEET FRAME SKIPPED: " + t.message) }

    // the splash, and the two widgets as the launcher would inflate them
    shot(softSplash(act), "splash_$h", 720, h)
    // the launcher's layouts cannot be inflated here (no compiled resource table), so a widget
    // frame is attempted and skipped rather than faked
    try { for ((layout, name) in listOf(R.layout.widget_4x1 to "widget_4x1", R.layout.widget_4x2 to "widget_4x2")) {
      val rv = android.widget.RemoteViews(act.packageName, layout)
      val host = android.widget.FrameLayout(act)
      val wv = rv.apply(act, host)
      val song = Lib.songs[1]
      (wv.findViewById<android.widget.TextView>(R.id.w_title))?.text = Lib.displayTitle(song)
      (wv.findViewById<android.widget.TextView>(R.id.w_artist))?.text = Lib.subtitle(song)
      (wv.findViewById<android.widget.ImageView>(R.id.w_art))?.setImageBitmap(
        roundBitmap(artPlate(song, 200, 200, false), T.dp(14f).toFloat()))
      (wv.findViewById<android.widget.ProgressBar>(R.id.w_progress))?.progress = 42
      shot(wv, name, 720, if (name.endsWith("4x1")) 200 else 420)
    } } catch (t: Throwable) { println("WIDGET FRAME SKIPPED: " + t.message) }

    // dark, English
    L.ar = false
    forceRtl = false
    T.apply(true, false)
    T.init(act)
    Soft.theme(true)
    shot(softHome(act), "dark_home_$h", 720, h)
    shot(softNow(act, Lib.songs[1]), "dark_now_$h", 720, h)
    T.apply(false, false)
    Soft.theme(false)
  }
}

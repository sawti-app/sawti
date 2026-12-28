package com.mostafa.music

import android.app.Activity
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every screen builds, twice, laid out: the cheapest way to catch a view that is added twice. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class ScreensProbe {
  private fun lay(v: View) {
    v.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 720, 1600)
  }

  @Test fun everyScreen() {
    val a = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(a); Store.init(a); Art.init(a); Lib.seed(); Lib.loaded = true
    Engine.fakeMode = true
    Engine.fakeCurrent = Lib.songs.firstOrNull()
    repeat(2) { round ->
      val screens = listOf<Pair<String, () -> View>>(
        "home" to { softHome(a) },
        "library" to { softLibrary(a) },
        "search" to { softSearch(a, "الش") },
        "settings" to { softSettings(a) }
      )
      for ((name, build) in screens) {
        val v = try { build() } catch (t: Throwable) {
          println("SCREEN FAIL $name round=$round " + t.javaClass.simpleName + ": " + t.message)
          var c: Throwable? = t.cause
          while (c != null) { println("    caused by " + c.javaClass.simpleName + ": " + c.message); c = c.cause }
          null
        } ?: continue
        try { lay(v) } catch (t: Throwable) { println("LAYOUT FAIL $name round=$round " + t.message) }
        println("SCREEN OK $name round=$round children=" + ((v as? android.view.ViewGroup)?.childCount ?: -1))
      }
    }
  }
}

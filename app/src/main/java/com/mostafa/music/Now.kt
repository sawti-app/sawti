package com.mostafa.music

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView

/** Now Playing: the expanded player, on the same material and the same dock as the rest of the app. */
class NowActivity : LocaleActivity() {
  private lateinit var root: FrameLayout
  private val tick = Handler(Looper.getMainLooper())
  private var running = false
  private var lastSong = -1L

  override fun onCreate(s: Bundle?) {
    super.onCreate(s)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
    try { androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false) } catch (t: Throwable) { }
    if (android.os.Build.VERSION.SDK_INT >= 30) {
      val bars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
        android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
      try { window.insetsController?.setSystemBarsAppearance(if (!T.dark) bars else 0, bars) } catch (t: Throwable) { }
    }
    root = FrameLayout(this)
    root.layoutDirection = if (T.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    setContentView(root)
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
      val b = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
      root.setPadding(0, b.top, 0, 0)
      Shell.bottomInset = b.bottom
      insets
    }
    build()
    running = true
    Engine.add(::onTick)
    // the player does not report its position every second, so the page keeps its own clock: it
    // moves while something is playing, and it stops the moment the player does
    tick.post(clock)
  }

  override fun onDestroy() {
    running = false
    Engine.remove(::onTick)
    tick.removeCallbacks(clock)
    super.onDestroy()
  }

  private val clock = object : Runnable {
    override fun run() {
      if (!running) return
      val s = Engine.current()
      if (s == null) {
        if (lastSong != -1L) build()
      } else if (s.id != lastSong) {
        build()
      } else if (Engine.playing()) {
        updateProgress()
      }
      tick.postDelayed(this, 500)
    }
  }

  /** A change on this page redraws this page, not the activity behind it. */
  private fun onTick() {
    if (!running) return
    val s = Engine.current() ?: return
    if (s.id != lastSong) build() else updateProgress()
  }

  private fun build() {
    val s = Engine.current()
    if (s == null) {
      // the page always opens: if the player has not caught up yet, say so instead of vanishing
      root.removeAllViews()
      Soft.theme(T.dark)
      root.addView(softNowEmpty(this), FrameLayout.LayoutParams(-1, -1))
      return
    }
    lastSong = s.id
    root.removeAllViews()
    Soft.theme(T.dark)
    root.addView(softNow(this, s) { build() }, FrameLayout.LayoutParams(-1, -1))
    updateProgress()
  }

  private fun updateProgress() {
    val d = Engine.duration()
    val f = if (d > 0) Engine.position().toFloat() / d else 0f
    // one number for the bar and for the two labels: they cannot drift apart
    (root.findViewWithTag<View>("ctl.seek") as? SeekView)?.setFraction(f)
    root.findViewWithTag<TextView>("pos")?.text = W.fmt(if (d > 0) (d * f).toLong() else 0L)
    root.findViewWithTag<TextView>("dur")?.text = W.fmt(if (d > 0) d else 0L)
  }
}

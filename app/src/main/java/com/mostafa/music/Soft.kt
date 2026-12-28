package com.mostafa.music

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * The soft system from the reference: pale mint-grey ground, every control a pill or a large-radius
 * card, subtle vertical gradients with a lit top rim, big low-opacity shadows, two button kinds.
 * Chrome is monochrome; the covers are the only colour.
 */
object Soft {
  var dark = false
  var ground = Color.rgb(0xF0, 0xF1, 0xF0)
  var plate = Color.rgb(0xF6, 0xF8, 0xF7)
  var ink = Color.rgb(0x5A, 0x60, 0x5F)
  var ink2 = Color.rgb(0x7E, 0x86, 0x84)
  var ink3 = Color.rgb(0x9A, 0xA2, 0xA0)
  var hair = Color.rgb(0x82, 0x86, 0x85)
  var rim = Color.rgb(0xE8, 0xEA, 0xE9)

  // surface ramps, top to bottom
  var plateRamp = intArrayOf(Color.rgb(0xFD, 0xFE, 0xFE), Color.rgb(0xF2, 0xF5, 0xF4), Color.rgb(0xE2, 0xE7, 0xE5))
  var primaryRamp = intArrayOf(Color.rgb(0xD2, 0xD6, 0xD7), Color.rgb(0xA9, 0xB2, 0xB1), Color.rgb(0x7E, 0x8E, 0x8D))
  var deepRamp = intArrayOf(Color.rgb(0x86, 0x92, 0x8E), Color.rgb(0x6C, 0x78, 0x74), Color.rgb(0x52, 0x5E, 0x5A))
  var bandRamp = intArrayOf(Color.rgb(0xB0, 0xB4, 0xB3), Color.rgb(0x9B, 0xA2, 0xA1), Color.rgb(0x86, 0x90, 0x8F))
  var whiteRamp = intArrayOf(Color.rgb(0xFF, 0xFF, 0xFF), Color.rgb(0xFA, 0xFD, 0xFC), Color.rgb(0xF1, 0xF5, 0xF4))
  var shadowTint = Color.rgb(0x40, 0x4F, 0x4A)
  var shadowAlpha = 1f

  /** Light is the measured sheet; dark is the same system inverted, same ramps, same shadow shape. */
  fun theme(d: Boolean) {
    dark = d
    if (!d) {
      ground = Color.rgb(0xF0, 0xF1, 0xF0); plate = Color.rgb(0xF6, 0xF8, 0xF7)
      ink = Color.rgb(0x5A, 0x60, 0x5F); ink2 = Color.rgb(0x7E, 0x86, 0x84); ink3 = Color.rgb(0x9A, 0xA2, 0xA0)
      hair = Color.rgb(0x82, 0x86, 0x85); rim = Color.rgb(0xE8, 0xEA, 0xE9)
      plateRamp = intArrayOf(Color.rgb(0xFD, 0xFE, 0xFE), Color.rgb(0xF2, 0xF5, 0xF4), Color.rgb(0xE2, 0xE7, 0xE5))
      primaryRamp = intArrayOf(Color.rgb(0xD2, 0xD6, 0xD7), Color.rgb(0xA9, 0xB2, 0xB1), Color.rgb(0x7E, 0x8E, 0x8D))
      deepRamp = intArrayOf(Color.rgb(0x86, 0x92, 0x8E), Color.rgb(0x6C, 0x78, 0x74), Color.rgb(0x52, 0x5E, 0x5A))
      bandRamp = intArrayOf(Color.rgb(0xB0, 0xB4, 0xB3), Color.rgb(0x9B, 0xA2, 0xA1), Color.rgb(0x86, 0x90, 0x8F))
      whiteRamp = intArrayOf(Color.rgb(0xFF, 0xFF, 0xFF), Color.rgb(0xFA, 0xFD, 0xFC), Color.rgb(0xF1, 0xF5, 0xF4))
      shadowTint = Color.rgb(0x1F, 0x50, 0x4B); shadowAlpha = 1f
    } else {
      ground = Color.rgb(0x14, 0x17, 0x16); plate = Color.rgb(0x1C, 0x20, 0x1E)
      ink = Color.rgb(0xE4, 0xE9, 0xE7); ink2 = Color.rgb(0x9C, 0xA5, 0xA2); ink3 = Color.rgb(0x6E, 0x78, 0x75)
      hair = Color.rgb(0x36, 0x3D, 0x3A); rim = Color.rgb(0x3A, 0x42, 0x3F)
      plateRamp = intArrayOf(Color.rgb(0x27, 0x2D, 0x2B), Color.rgb(0x1D, 0x22, 0x20), Color.rgb(0x16, 0x1A, 0x18))
      primaryRamp = intArrayOf(Color.rgb(0x5E, 0x6A, 0x66), Color.rgb(0x47, 0x53, 0x50), Color.rgb(0x30, 0x3A, 0x37))
      deepRamp = intArrayOf(Color.rgb(0x45, 0x51, 0x4D), Color.rgb(0x33, 0x3D, 0x3A), Color.rgb(0x22, 0x2A, 0x28))
      bandRamp = intArrayOf(Color.rgb(0x3C, 0x45, 0x42), Color.rgb(0x2E, 0x36, 0x33), Color.rgb(0x24, 0x2B, 0x29))
      whiteRamp = intArrayOf(Color.rgb(0x2A, 0x30, 0x2E), Color.rgb(0x20, 0x25, 0x23), Color.rgb(0x18, 0x1C, 0x1A))
      shadowTint = Color.rgb(0x00, 0x0A, 0x08); shadowAlpha = 1f
    }
  }
}

/** kind 0 plate, 1 primary gradient, 2 white pill with a hairline, 3 grey band */
class SoftMat(radiusDp: Float, val kind: Int, shadow: Float = 1f, private val rim: Boolean = true) : Mat(radiusDp, false, shadow) {
  override fun name(): String = "soft$kind" + (if (Soft.dark) "d" else "l")

  override fun direct(): Boolean = true

  override fun paint(cv: Canvas, w: Float, h: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = Path()
    val rad = T.dp(radiusDp).toFloat().coerceAtMost(w / 2f).coerceAtMost(h / 2f)
    path.addRoundRect(RectF(0f, 0f, w, h), rad, rad, Path.Direction.CW)
    p.style = Paint.Style.FILL
    if (shadow > 0f) {
      // Shadow measured off the sheet, as dp from the shape's bottom edge:
      //   0dp 45%, 1.7dp 31%, 5dp 15%, 8.3dp 8%, 11.7dp 4%, 18dp 1%, nothing above the shape.
      // Offset down 5dp. Rings are laid outermost-first and each ring's alpha is derived from the
      // cumulative target at that radius, so the rendered profile matches the sampled one.
      fun target(r: Float): Float =
        (0.386f * kotlin.math.exp(-Math.pow((r / 3.4f).toDouble(), 1.15).toFloat()) + 0.09f * kotlin.math.exp(-r / 13f)) * (1f - Math.pow((r / 19f).toDouble(), 4.0).toFloat()).coerceAtLeast(0f) * shadow.coerceAtMost(1f)
      // Filled rings, outermost first: each ring's alpha is the difference between the sampled
      // profile at its own radius and the next smaller one, so the composited result is exactly
      // the measured falloff with no stepping.
      // Every ring is drawn inside the rounded envelope of the widest one. A shadow that could
      // reach past its own shape as a rectangle is the patch he saw behind the top pills.
      val outerEx = T.dp(18f / 1.85f).toFloat()
      val envelope = Path()
      envelope.addRoundRect(RectF(-outerEx, -outerEx, w + outerEx, h + outerEx + outerEx * 0.85f),
        rad + outerEx, rad + outerEx, Path.Direction.CW)
      cv.save()
      cv.clipPath(envelope)
      var prevA = 0f
      var carry = 0f
      var r = 18f
      while (r >= 0f) {
        val a = target(r)
        val alphaF = (1f - (1f - a) / (1f - prevA)) * 255f + carry
        val alpha = alphaF.toInt()
        carry = alphaF - alpha
        prevA = a
        if (alpha > 0) {
          val ex = T.dp(r / 1.85f).toFloat()
          val off = ex * 0.85f
          p.color = Color.argb(alpha.coerceAtMost(255), Color.red(Soft.shadowTint), Color.green(Soft.shadowTint), Color.blue(Soft.shadowTint))
          val rr = RectF(-ex, -ex + off, w + ex, h + ex + off)
          cv.drawRoundRect(rr, rad + ex, rad + ex, p)
        }
        r -= 0.5f
      }
      cv.restore()
      p.style = Paint.Style.FILL
    }
    val ramp = when (kind) {
      1 -> Soft.primaryRamp
      4 -> Soft.deepRamp
      2 -> Soft.whiteRamp
      3 -> Soft.bandRamp
      else -> Soft.plateRamp
    }
    cv.save(); cv.clipPath(path)
    p.style = Paint.Style.FILL
    val n = 64
    for (i in 0 until n) {
      val t = i / (n - 1f)
      val seg = if (t < 0.5f) 0 else 1
      val lt = if (t < 0.5f) t * 2f else (t - 0.5f) * 2f
      val c0 = ramp[seg]; val c1 = ramp[seg + 1]
      p.color = Color.rgb(
        (Color.red(c0) + (Color.red(c1) - Color.red(c0)) * lt).toInt(),
        (Color.green(c0) + (Color.green(c1) - Color.green(c0)) * lt).toInt(),
        (Color.blue(c0) + (Color.blue(c1) - Color.blue(c0)) * lt).toInt())
      cv.drawRect(0f, h * i / n, w, h * (i + 1) / n + 1f, p)
    }
    cv.restore()
    // The bright top edge belongs on pills and buttons, not on cards: on a pale card it read as a
    // white border drawn round the card, which is the stray outline he pointed at.
    if (rim && kind != 0) {
      Mat.edge(cv, p, path, w, h, true, T.dp(1f).coerceAtLeast(1),
        intArrayOf(if (kind == 4) Color.argb(170, 255, 255, 255) else Soft.rim))
    }
    if (kind == 2) {
      cv.save(); cv.clipPath(path); p.style = Paint.Style.STROKE; p.strokeWidth = 1f
      p.color = Soft.hair; cv.drawPath(path, p); cv.restore()
    }
  }
}

internal fun loose(v: android.view.View) {
  if (v is android.view.ViewGroup) { v.clipChildren = false; v.clipToPadding = false }
}

internal fun soften(v: android.view.View) {
  if (v is android.view.ViewGroup) {
    v.clipChildren = false
    v.clipToPadding = false
    for (i in 0 until v.childCount) soften(v.getChildAt(i))
  }
}

private fun softBase(a: Activity): FrameLayout {
  val root = FrameLayout(a)
  root.setBackgroundColor(Soft.ground)
  // Nothing is laid over the top of a page. There used to be a gradient band there: a rectangle at
  // the page's own colour, which on a phone whose window is a shade off read as a translucent bar
  // lying across the title, the counter and the top controls, and it ate the first rows of anything
  // that scrolled under it. The page's ground already reaches the status bar.
  return root
}

private fun txt(a: Activity, s: String, size: Float, color: Int, weight: Int, caps: Boolean = false): android.widget.TextView {
  val t = titleTv(a, s, size, color, weight)
  if (caps) t.letterSpacing = 0.10f
  return t
}

private fun sub(a: Activity, s: String, size: Float, color: Int, weight: Int = 500): android.widget.TextView =
  W.tv1(s, size, color, weight)

/**
 * One chip, used by the Home filters and the Library sub-tabs. Fixed height, the label centred in
 * it on both axes, and an active state that is a deep band with white text rather than a pale one
 * with white text - the old pair was nearly invisible.
 */
private fun softChip(act: Activity, label: String, on: Boolean, onClick: () -> Unit): FrameLayout {
  val pill = FrameLayout(act)
  // one elevation for every tab: the selected one used to cast a deeper shadow than the rest, and
  // at four tabs to a screen the inner padding squeezed the label against both edges.
  pill.background = SoftMat(17f, if (on) 4 else 2, 0.55f)
  pill.minimumHeight = T.dp(34f)
  pill.minimumWidth = T.dp(34f)
  pill.setPadding(0, 0, 0, 0)
  pill.isClickable = true
  pill.setOnClickListener { onClick() }
  val t = sub(act, label, 11.5f, if (on) Color.WHITE else Soft.ink, if (on) 600 else 500)
  t.gravity = Gravity.CENTER
  t.maxLines = 1
  t.ellipsize = android.text.TextUtils.TruncateAt.END
  pill.addView(t, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
  return pill
}

/** one pill: primary gradient with a white label, or white with a hairline and grey label */
private fun pillButton(a: Activity, label: String, primary: Boolean, h: Float, w: Float = -2f, deep: Boolean = false): FrameLayout {
  val f = FrameLayout(a)
  f.background = SoftMat(h / 2f, if (!primary) 2 else if (deep) 4 else 1, if (deep) 1.2f else 0.8f)
  f.isClickable = true
  val t = sub(a, label, if (primary) 14.5f else 14f, if (primary) Color.WHITE else Soft.ink, if (primary) 600 else 500)
  t.gravity = Gravity.CENTER
  f.addView(t, FrameLayout.LayoutParams(-1, -1))
  f.minimumWidth = T.dp(w)
  f.minimumHeight = T.dp(h)
  return f
}

/** A press he can see: the control dims under his thumb before it does anything. */
private fun pressed(v: View) {
  v.setOnTouchListener { x, e ->
    when (e.actionMasked) {
      android.view.MotionEvent.ACTION_DOWN -> x.alpha = 0.60f
      android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> x.alpha = 1f
    }
    false
  }
}

/**
 * A control with two states he can tell apart: off is a white pill with a grey glyph, on is the
 * deep band with a white glyph. Shuffle and repeat used to look identical in both states.
 */
private fun stateIcon(a: Activity, glyph: String, size: Float, on: Boolean, tag: String, onClick: () -> Unit): FrameLayout {
  val f = FrameLayout(a)
  // a round control gets no bright top rim and half the shadow: both read as a stray ring on a
  // light ground, which is what he saw around the transport buttons
  // raised, as he liked them: the soft shadow is back, the bright top rim is still gone, because
  // that rim is what read as a stray ring on the light ground
  f.background = SoftMat(size / 2f, if (on) 4 else 2, 0.7f, rim = false)
  f.isClickable = true
  f.tag = tag
  f.setOnClickListener { onClick() }
  pressed(f)
  f.addView(Line.view(a, glyph, size * 0.42f, if (on) Color.WHITE else Soft.ink, if (on) 2.2f else 2.0f),
    FrameLayout.LayoutParams(T.dp(size * 0.42f), T.dp(size * 0.42f), Gravity.CENTER))
  return f
}

/** A control in a top bar: it sits on the page's own ground, so it casts nothing behind it. */
private fun flat(v: View): View { (v.background as? Mat)?.shadow = 0f; return v }

private fun circleIcon(a: Activity, glyph: String, size: Float, primary: Boolean, icon: Int): FrameLayout {
  val f = FrameLayout(a)
  f.background = SoftMat(size / 2f, if (primary) 1 else 2, 0.7f, rim = false)
  f.isClickable = true
  pressed(f)
  val g = Line.view(a, glyph, size * 0.42f, icon, 2.0f)
  f.addView(g, FrameLayout.LayoutParams(T.dp(size * 0.42f), T.dp(size * 0.42f), Gravity.CENTER))
  return f
}

/**
 * The first thing he sees while the library is read: the app's own name, not a line of text on a
 * blank page. The reading happens on a thread behind this.
 */
fun softSplash(a: Activity): View {
  val root = softBase(a)
  val col = W.col()
  col.gravity = Gravity.CENTER_HORIZONTAL
  val mark = txt(a, "Sawti", 34f, Soft.ink, 500)
  mark.gravity = Gravity.CENTER
  col.addView(mark, W.lp(-2f, -2f))
  val ar = sub(a, "صوتي", 15f, Soft.ink3, 500)
  ar.gravity = Gravity.CENTER
  col.addView(ar, W.lp(-2f, -2f, 0f, 2f, 0f, 0f))
  val line = object : View(a) {
    private val pt = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
      val h = height.toFloat()
      pt.shader = android.graphics.LinearGradient(0f, 0f, width.toFloat(), 0f,
        intArrayOf(Color.TRANSPARENT, Soft.deepRamp[1], Color.TRANSPARENT), floatArrayOf(0f, 0.5f, 1f),
        android.graphics.Shader.TileMode.CLAMP)
      c.drawRoundRect(0f, 0f, width.toFloat(), h, h / 2f, h / 2f, pt)
    }
  }
  col.addView(line, W.lp(96f, 2f, 0f, 18f, 0f, 0f))
  val what = sub(a, L.t("Reading your library", "بيقرا مكتبتك"), 12f, Soft.ink3, 500)
  what.gravity = Gravity.CENTER
  col.addView(what, W.lp(-2f, -2f, 0f, 10f, 0f, 0f))
  root.addView(col, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
  return root
}

/** Nothing playing: the player page still opens and says so. */
internal fun softNowEmpty(a: Activity): View {
  val root = softBase(a)
  val col = W.col()
  col.gravity = Gravity.CENTER
  col.setPadding(T.dp(30f), T.dp(30f), T.dp(30f), T.dp(30f))
  col.addView(circleIcon(a, Line.PLAY, 64f, true, Color.WHITE), LinearLayout.LayoutParams(T.dp(64f), T.dp(64f)))
  col.addView(txt(a, L.t("Nothing playing yet", "مفيش حاجة بتشتغل"), 19f, Soft.ink, 600), W.lp(-1f, -2f, 0f, 14f, 0f, 0f))
  col.addView(sub(a, L.t("Pick a track and it plays here.", "اختار أغنية وهتشتغل هنا."), 13f, Soft.ink2), W.lp(-1f, -2f))
  root.addView(col, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
  val back = pillButton(a, L.t("Back", "رجوع"), true, 44f)
  back.setOnClickListener { a.finish() }
  root.addView(back, FrameLayout.LayoutParams(T.dp(120f), T.dp(44f), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = T.dp(40f) })
  return root
}

/** Whether the OS will let us post: below 33 there is no runtime permission, only the app toggle. */
internal fun notifGranted(a: Activity): Boolean = try {
  if (android.os.Build.VERSION.SDK_INT < 33) {
    androidx.core.app.NotificationManagerCompat.from(a).areNotificationsEnabled()
  } else a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
    android.content.pm.PackageManager.PERMISSION_GRANTED
} catch (t: Throwable) { true }

/** The state and the API level, so one screenshot says which kind of phone this is. */
private fun notifPermission(): String {
  val sdk = android.os.Build.VERSION.SDK_INT
  val state = try {
    if (sdk < 33) {
      if (androidx.core.app.NotificationManagerCompat.from(T.ctx).areNotificationsEnabled())
        L.t("notifications on", "الإشعارات مفتوحة")
      else L.t("blocked · tap to open", "مقفولة · دوس لفتح الإعدادات")
    } else if (T.ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
      android.content.pm.PackageManager.PERMISSION_GRANTED) L.t("granted", "مسموح")
    else L.t("denied · tap to open", "مرفوض · دوس لفتح الإعدادات")
  } catch (t: Throwable) { "-" }
  return state + " · SDK " + sdk
}

/** Whether a notification of ours is actually in the shade right now, as the OS sees it. */
private fun notifPosted(a: Activity): String = try {
  val nm = a.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
  val mine = nm.activeNotifications?.count { it.id == 1101 || it.tag?.contains("sawti") == true } ?: 0
  if (mine > 0) "yes" else "no"
} catch (t: Throwable) { "-" }

/** Re-read the library off the main thread, then put the screen back together. */
internal fun rescan(act: Activity, done: () -> Unit = { Shell.onTab?.invoke(-4) }) {
  Thread {
    try { Lib.scan(act) } catch (t: Throwable) { Faults.record("scan", t) }
    Lib.invalidate()
    act.runOnUiThread { done() }
  }.start()
}

/** Play a track and open it. Playback failing must never swallow the tap. */
internal fun playAndOpen(act: Activity, list: List<Song>, i: Int) {
  // remember when what he played is a playlist, so the Playlists page can lead with it later
  try {
    val ids = list.map { it.id }
    Store.playlists().firstOrNull { it.ids.size == ids.size && it.ids.containsAll(ids) }
      ?.let { Store.lastPlaylist = it.id }
  } catch (t: Throwable) { }
  // open first: a slow or failing player must never be the reason the page does not appear
  try { act.startActivity(Intent(act, NowActivity::class.java)) } catch (t: Throwable) { Faults.record(Faults.here(), t) }
  try { Engine.play(act, list, i) } catch (t: Throwable) { Faults.record(Faults.here(), t) }
}

/** a cover in a rounded plate: the only colour on the screen */
/**
 * A cover, built at the shape it is drawn in. It used to be built square whatever the box was, so a
 * wide hero cropped a rounded square and lost its corners - which is the broken framing he saw.
 */
private fun cover(a: Activity, s: Song, wPx: Int, hPx: Int, r: Float, idx: Int, kind: Int): View =
  artView(a, s, wPx, hPx, r, false, idx, kind).also { it.tag = "art" }

/**
 * A cover that sits inside a card. The plate is already clipped to its own radius, so the frame's
 * own shadow ring is dropped here: two rings on one card - the card's and the cover's - is the
 * doubled edge and the corner that did not line up. One surface, one shadow.
 */
private fun flatCover(a: Activity, s: Song, wPx: Int, hPx: Int, r: Float, idx: Int, kind: Int): View =
  cover(a, s, wPx, hPx, r, idx, kind).also { it.background = null }

/** The fade above the dock: content dissolves into the ground instead of being cut by the dock. */
private fun softFade(act: Activity, root: FrameLayout) {
  val h = T.dp(24f)
  val v = object : View(act) {
    private val pt = android.graphics.Paint()
    override fun onDraw(c: Canvas) {
      pt.shader = android.graphics.LinearGradient(0f, 0f, 0f, height.toFloat(),
        intArrayOf(Color.TRANSPARENT, Soft.ground, Soft.ground), floatArrayOf(0f, 0.45f, 1f),
        android.graphics.Shader.TileMode.CLAMP)
      c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), pt)
    }
  }
  val lp = FrameLayout.LayoutParams(-1, h, Gravity.BOTTOM)
  lp.bottomMargin = T.dp(130f) + Shell.bottomInset
  root.addView(v, lp)
}

/** Let every group paint its children's shadows outside their bounds, except groups holding cover
 *  art, which is deliberately oversized and needs its parent's clip. */
internal fun looseAll(v: android.view.View) {
  if (v !is android.view.ViewGroup) return
  var hasArt = false
  for (i in 0 until v.childCount) if (v.getChildAt(i).tag == "art") hasArt = true
  if (!hasArt) { v.clipChildren = false; v.clipToPadding = false }
  for (i in 0 until v.childCount) looseAll(v.getChildAt(i))
}

/**
 * The bottom of every screen: the navigation pill, and - when something is playing - the mini
 * player as its own floating card above it, with its own margins, corners and shadow. They are two
 * cards, not one card with a divider: the player is not part of the navigation.
 */
private fun softDock(a: Activity, root: FrameLayout, cur: Song?, tab: Int) {
  val nav = W.col()
  nav.background = SoftMat(30f, 0, 0.6f)
  val row = W.row()
  row.gravity = Gravity.CENTER_VERTICAL
  row.setPadding(T.dp(10f), T.dp(9f), T.dp(10f), T.dp(9f))
  listOf(Line.HOME to 0, Line.LIBRARY to 1, Line.SEARCH to 2, Line.SETTINGS to 3).forEach { (g, i) ->
    val cell = W.col()
    cell.gravity = Gravity.CENTER
    cell.isClickable = true
    cell.tag = "nav.tab." + i
    cell.setOnClickListener { Shell.onTab?.invoke(i) }
    val on = i == tab
    cell.addView(Line.view(a, g, 25f, if (on) Soft.ink else Soft.ink3, if (on) 2.4f else 2.0f, on),
      LinearLayout.LayoutParams(T.dp(25f), T.dp(25f)))
    val navLabel = sub(a, listOf(L.t("Home", "الرئيسية"), L.t("Library", "المكتبة"), L.t("Search", "بحث"), L.t("Settings", "الإعدادات"))[i],
      10.5f, if (on) Soft.ink else Soft.ink3, if (on) 600 else 500)
    navLabel.gravity = Gravity.CENTER
    cell.addView(navLabel, W.lp(-1f, -2f, 0f, 5f, 0f, 0f))
    row.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
  }
  nav.addView(row, W.lp(-1f, -2f))
  // the strip under the pill is page, not content: without it a shelf's chips show below the bar
  val stop = View(a)
  stop.setBackgroundColor(Soft.ground)
  val stopLp = FrameLayout.LayoutParams(-1, T.dp(16f) + Shell.bottomInset, Gravity.BOTTOM)
  root.addView(stop, stopLp)
  val navLp = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
  navLp.setMargins(T.dp(14f), 0, T.dp(14f), T.dp(14f) + Shell.bottomInset)
  root.addView(nav, navLp)

  if (cur == null) return
  val mini = W.row()
  mini.gravity = Gravity.CENTER_VERTICAL
  mini.background = SoftMat(24f, 0, 1.5f)
  mini.setPadding(T.dp(10f), T.dp(10f), T.dp(10f), T.dp(10f))
  mini.isClickable = true
  mini.tag = "dock.mini"
  mini.setOnClickListener { Shell.onTab?.invoke(-1) }

  // The dock is the one thing that must follow the player live, so it keeps its own references and
  // changes them in place. Before this, every engine event rebuilt the whole page under it.
  val artSlot = FrameLayout(a)
  fun putArt(song: Song) {
    artSlot.removeAllViews()
    artSlot.addView(flatCover(a, song, 88, 88, 10f, 0, 2), FrameLayout.LayoutParams(-1, -1))
    artSlot.tag = song.id
  }
  putArt(cur)
  mini.addView(artSlot, LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)).apply { marginEnd = T.dp(12f) })
  val mt = W.col()
  val titleTv = txt(a, Lib.displayTitle(cur), 13.5f, Soft.ink, 600)
  titleTv.maxLines = 1
  titleTv.ellipsize = android.text.TextUtils.TruncateAt.END
  titleTv.tag = "dock.title"
  val artistTv = sub(a, Lib.subtitle(cur), 11.5f, Soft.ink2)
  artistTv.maxLines = 1
  artistTv.ellipsize = android.text.TextUtils.TruncateAt.END
  artistTv.tag = "dock.artist"
  mt.addView(titleTv, W.lp(-1f, -2f))
  mt.addView(artistTv, W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
  mini.addView(mt, W.lpW(1f, -2f))

  val playSlot = FrameLayout(a)
  var shownPlaying = Engine.playing()
  fun putPlay(playing: Boolean) {
    playSlot.removeAllViews()
    val b = circleIcon(a, if (playing) Line.PAUSE else Line.PLAY, 40f, true, Color.WHITE)
    b.tag = "ctl.play"
    b.setOnClickListener { Engine.toggle() }
    playSlot.addView(b, FrameLayout.LayoutParams(-1, -1))
    shownPlaying = playing
  }
  putPlay(shownPlaying)
  mini.addView(playSlot, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginEnd = T.dp(8f) })
  val next = circleIcon(a, Line.NEXT, 40f, true, Color.WHITE)
  next.tag = "ctl.next"
  next.setOnClickListener { Engine.next() }
  mini.addView(next, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))

  // The hairline that used to run along the card's bottom edge is gone: it read as a second, thin
  // bar under the player, and its ends clipped against the rounded corners. Now Playing owns the
  // progress bar; the dock shows the track, the artwork and the controls.
  val card = W.col()
  card.background = SoftMat(24f, 0, 0.7f)
  card.isClickable = true
  card.setOnClickListener { Shell.onTab?.invoke(-1) }
  mini.background = null
  card.addView(mini, W.lp(-1f, -2f))
  val miniLp = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
  // clear of the navigation pill: 14dp of margin, the pill, and a gap of its own
  miniLp.setMargins(T.dp(14f), 0, T.dp(14f), T.dp(14f + 62 + 10) + Shell.bottomInset)
  root.addView(card, miniLp)

  // one hook, and the only thing an engine event does to a built page
  val live = {
    val s = Engine.current()
    if (s != null) {
      titleTv.text = Lib.displayTitle(s)
      artistTv.text = Lib.subtitle(s)
      if (artSlot.tag != s.id) putArt(s)
      if (shownPlaying != Engine.playing()) putPlay(Engine.playing())
    }
  }
  Shell.liveUpdate = live
  card.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
    override fun onViewAttachedToWindow(v: View) { }
    override fun onViewDetachedFromWindow(v: View) {
      if (Shell.liveUpdate === live) Shell.liveUpdate = null
    }
  })
}

/** Home in the soft system: wordmark, pill search, chips, hero card with a band, shelves, dock. */
fun softHome(act: Activity): View {
  // On the Playlists chip the hero is the playlist itself: the one he played from last, or the
  // newest one with tracks in it. A track from the rest of the library on a page called Playlists
  // was the "unrelated recent track" he pointed at.
  val heroList = if (HomeFilter.on == 2) HomeFilter.playlist() else null
  val cur = HomeFilter.list().firstOrNull { !Lib.isSystemSound(it) && !Lib.isRecording(it) }
    ?: Lib.songs.firstOrNull { !Lib.isSystemSound(it) && !Lib.isRecording(it) }
    ?: Lib.songs.firstOrNull() ?: return softBase(act)
  val root = softBase(act)
  val scroll = ScrollView(act)
  scroll.isFillViewport = true
  val col = W.col()
  scroll.addView(col, FrameLayout.LayoutParams(-1, -2))
  root.addView(scroll, FrameLayout.LayoutParams(-1, -1))

  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(22f), T.dp(14f), T.dp(18f), T.dp(6f))
  bar.addView(txt(act, "Sawti", 21f, Soft.ink, 500), W.lpW(1f, -2f))
  val searchBtn = circleIcon(act, Line.SEARCH, 40f, true, Color.WHITE)
  searchBtn.tag = "nav.search"
  searchBtn.setOnClickListener { Shell.onTab?.invoke(2) }
  bar.addView(flat(searchBtn), LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginEnd = T.dp(8f) })
  val av = FrameLayout(act)
  av.background = SoftMat(20f, 1, 0.6f)
  av.addView(sub(act, "M", 14f, Color.WHITE, 600).apply { gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-1, -1))
  av.tag = "nav.profile"
  av.setOnClickListener { Shell.onTab?.invoke(3) }
  bar.addView(flat(av), LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
  col.addView(bar, W.lp(-1f, -2f))

  val chips = W.row()
  chips.gravity = Gravity.CENTER_VERTICAL
  chips.setPadding(T.dp(18f), T.dp(6f), T.dp(18f), T.dp(18f))
  listOf(L.t("All", "الكل") to 0, L.t("Recent", "حديث") to 1, L.t("Playlists", "قوائم التشغيل") to 2, L.t("Liked", "المفضلة") to 3).forEach { (n, i) ->
    val pill = softChip(act, n, HomeFilter.on == i) { HomeFilter.on = i; Shell.onTab?.invoke(-4) }
    pill.tag = "chip.home." + i
    chips.addView(pill, LinearLayout.LayoutParams(-2, T.dp(34f)).apply { marginEnd = T.dp(8f) })
  }
  val cs = android.widget.HorizontalScrollView(act)
  cs.isHorizontalScrollBarEnabled = false
  cs.clipToPadding = false
  cs.clipChildren = false
  loose(chips)
  cs.addView(chips)
  col.addView(cs, W.lp(-1f, -2f))

  // hero: cover plate, then a grey band carrying the label, the title and the Play pill
  val hero = W.col()
  hero.background = SoftMat(30f, 0, 1.2f)
  hero.setPadding(T.dp(8f), T.dp(8f), T.dp(8f), 0)
  hero.addView(cover(act, cur, 660, 340, 24f, 0, 2), W.lp(-1f, 162f))
  val band = W.row()
  band.gravity = Gravity.CENTER_VERTICAL
  band.background = SoftMat(22f, 4, 0f)
  band.setPadding(T.dp(16f), T.dp(12f), T.dp(12f), T.dp(12f))
  val bc = W.col()
  // what this card is for, in one line, because a cover with a Play button does not say
  val heroLabel = when {
    heroList != null -> L.t("PLAYLIST", "قائمة تشغيل")
    Store.last(cur.id) > 0 -> L.t("CONTINUE LISTENING", "كمّل اللي كنت بتسمعه")
    else -> L.t("FEATURED TRACK", "أغنية مقترحة")
  }
  val heroName = heroList?.name ?: Lib.displayTitle(cur)
  val heroSub = heroList?.let { Lib.countLabel(it.ids.size, L.t("track", "مقطع"), L.t("tracks", "مقاطع")) }
    ?: Lib.subtitle(cur)
  val hl = sub(act, heroLabel, 9.5f, Color.argb(190, 255, 255, 255), 600)
  hl.letterSpacing = 0.10f
  hl.maxLines = 1
  hl.ellipsize = android.text.TextUtils.TruncateAt.END
  bc.addView(hl, W.lp(-1f, -2f))
  val heroTitle = W.tv(heroName, 17f, Color.WHITE, 600)
  heroTitle.isSingleLine = false
  heroTitle.maxLines = 2
  heroTitle.ellipsize = android.text.TextUtils.TruncateAt.END
  heroTitle.setHorizontallyScrolling(false)
  bc.addView(heroTitle, W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
  val hs = sub(act, heroSub, 11.5f, Color.argb(215, 255, 255, 255))
  hs.maxLines = 1
  hs.ellipsize = android.text.TextUtils.TruncateAt.END
  bc.addView(hs, W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
  band.addView(bc, W.lpW(1f, -2f, 0f, 0f, 10f, 0f))
  val playPill = pillButton(act, L.t("Play", "شغّل"), false, 40f)
  playPill.tag = "hero.play"
  // the pill plays the track the card is showing, from its place in the list it belongs to
  playPill.setOnClickListener {
    if (heroList != null) {
      // a playlist plays as a playlist, and it is remembered as the one he played from
      val songs = heroList.ids.mapNotNull { Lib.song(it) }
      Store.lastPlaylist = heroList.id
      if (songs.isNotEmpty()) playAndOpen(act, songs, 0)
    } else {
      val list = HomeFilter.list()
      val at = list.indexOfFirst { it.id == cur.id }.coerceAtLeast(0)
      playAndOpen(act, list, at)
    }
  }
  band.addView(playPill, LinearLayout.LayoutParams(T.dp(78f), T.dp(40f)))
  hero.addView(band, W.lp(-1f, -2f, 6f, 10f, 6f, 6f))
  col.addView(hero, W.lp(-1f, -2f, 18f, 0f, 18f, 0f))

  val list = HomeFilter.list()
  // With no chip on, Home leads with what he played last. With a chip on, that shelf goes:
  // otherwise picking Liked showed liked tracks and recently played tracks on the same screen,
  // which is what he read as recent items leaking into Liked.
  if (HomeFilter.on == 0) {
    val recents = Store.recent(12).mapNotNull { Lib.song(it) }.filter { !Lib.isRecording(it) }
    shelfSoft(act, col, L.t("Recently played", "اتشغّلت قريب"), recents, 1,
      L.t("Nothing played yet. The last track you play shows up here.",
        "لسه مفيش حاجة اتشغّلت. آخر أغنية تشغّلها هتظهر هنا."))
  } else if (HomeFilter.on == 2 && Store.playlists().isEmpty()) {
    // no playlists yet: one card that says so, and the one action worth offering
    val card = W.col()
    card.background = SoftMat(24f, 0, 1.0f)
    card.setPadding(T.dp(18f), T.dp(16f), T.dp(18f), T.dp(16f))
    card.addView(txt(act, L.t("No playlists yet", "لسه مفيش قوائم تشغيل"), 14f, Soft.ink, 500), W.lp(-1f, -2f))
    card.addView(sub(act, L.t("Make one and it shows up here.", "اعمل واحدة وهتظهر هنا."), 12f, Soft.ink2),
      W.lp(-1f, -2f, 0f, 4f, 0f, 12f))
    val make = softChip(act, L.t("Create playlist", "اعمل قائمة"), true) {
      Screens.newPlaylist(act) { Shell.onTab?.invoke(-4) }
    }
    make.tag = "home.playlists.create"
    card.addView(make, LinearLayout.LayoutParams(-2, T.dp(34f)))
    col.addView(card, W.lp(-1f, -2f, 18f, 8f, 18f, 0f))
    looseAll(card)
  } else {
    val chipName = when (HomeFilter.on) {
      1 -> L.t("Recent", "حديث")
      2 -> HomeFilter.playlist()?.name ?: L.t("Playlists", "قوائم التشغيل")
      else -> L.t("Liked", "المفضلة")
    }
    // "More" on this shelf used to land on whatever Library tab he had last opened, which is how
    // managing a playlist ended up on the Artists list. It goes to the tracks, where the actions are.
    shelfSoft(act, col, chipName, list, 4, emptyLine(false)) {
      libTab = 0
      Shell.onTab?.invoke(1)
    }
  }
  // Your recordings belongs to the All page. On every other chip it was the same shelf again,
  // under Liked, Recent and Playlists, which is what read as recordings leaking between tabs.
  if (HomeFilter.on == 0 && Lib.recordings.isNotEmpty()) {
    shelfSoft(act, col, L.t("Your recordings", "تسجيلاتك"), Lib.recordings, 4,
      L.t("No voice notes or recordings on this phone", "مفيش تسجيلات صوتية على التليفون"))
  }
  col.addView(W.space(1f, 196f))
  softDock(act, root, Engine.current(), 0)
  looseAll(root)
  return root
}

/** What an empty shelf says, given the chip that is on and which shelf it is. */
private fun emptyLine(recent: Boolean): String = when (HomeFilter.on) {
  1 -> if (recent) L.t("Nothing recent has a name to show yet", "لسه مفيش حاجة حديثة")
  else L.t("No recordings yet", "لسه مفيش تسجيلات")
  2 -> if (recent) L.t("No playlist tracks have been played yet", "لسه مفيش حاجة من القوائم اتشغّلت")
  else L.t("Nothing in your playlists yet", "لسه مفيش حاجة في قوائم التشغيل")
  3 -> if (recent) L.t("Nothing liked has been played yet", "لسه مفيش حاجة من المفضلة اتشغّلت")
  else L.t("Nothing liked yet. Tap the heart on a track.", "لسه مفيش حاجة في المفضلة. دوس القلب على أي أغنية.")
  else -> if (recent) L.t("Nothing played yet. The last track you play shows up here.",
    "لسه مفيش حاجة اتشغّلت. آخر أغنية تشغّلها هتظهر هنا.")
  else L.t("No recordings yet", "لسه مفيش تسجيلات")
}

/** one shelf: soft cards, cover on top, a band under it with the title and a duration pill */
private fun shelfSoft(act: Activity, col: LinearLayout, title: String, songs: List<Song>, kind: Int,
                      emptyShelf: String = L.t("Nothing here yet", "مفيش حاجة هنا لسه"), more: (() -> Unit)? = null) {
  val head = W.row()
  head.gravity = Gravity.CENTER_VERTICAL
  head.setPadding(T.dp(22f), T.dp(16f), T.dp(18f), T.dp(10f))
  // one line each, and never on top of each other: in Arabic the two used to collide
  val ht = txt(act, title, 15f, Soft.ink, 500)
  ht.maxLines = 1
  ht.ellipsize = android.text.TextUtils.TruncateAt.END
  ht.gravity = Gravity.START or Gravity.CENTER_VERTICAL
  ht.textAlignment = View.TEXT_ALIGNMENT_GRAVITY
  head.addView(ht, W.lpW(1f, -2f, 0f, 0f, 10f, 0f))
  val moreLabel = sub(act, L.t("More", "المزيد"), 12.5f, Soft.ink2, 500)
  moreLabel.maxLines = 1
  head.addView(moreLabel, LinearLayout.LayoutParams(-2, -2))
  head.isClickable = true
  head.setOnClickListener { more?.invoke() ?: Shell.onTab?.invoke(1) }
  col.addView(head, W.lp(-1f, -2f))
  if (songs.isEmpty()) {
    val line = W.tv(emptyShelf, 12.5f, Soft.ink2, 500)
    line.isSingleLine = false
    line.maxLines = 2
    line.ellipsize = android.text.TextUtils.TruncateAt.END
    col.addView(line, W.lp(-1f, -2f, 22f, 6f, 22f, 22f))
    return
  }
  val rail = W.row()
  rail.setPadding(T.dp(18f), T.dp(2f), T.dp(18f), T.dp(16f))
  songs.take(6).forEachIndexed { i, s ->
    // full bleed: the cover runs to the card's own edge. The 6dp of white card that used to sit
    // around it is the "stray border" he saw on every card.
    val card = W.col()
    // one radius for the whole card, the artwork included: the cover used to run to a 24dp corner
    // while the strip under it was a 16dp box on a darker ramp, which is the grey band and the
    // mismatched corner he kept seeing.
    card.background = SoftMat(22f, 0, 0.55f)
    card.setPadding(0, 0, 0, T.dp(9f))
    card.clipChildren = false
    card.clipToPadding = false
    card.isClickable = true
    card.setOnClickListener { playAndOpen(act, songs, i) }
    val artBox = FrameLayout(act)
    artBox.clipChildren = false
    artBox.addView(flatCover(act, s, 288, 288, 22f, i, kind), FrameLayout.LayoutParams(-1, -1))
    // the duration sits inside the artwork, inset from every edge, on its own dark pill with no
    // shadow: at the box's edge it hung over the strip below it and clipped against the corner.
    val badge = FrameLayout(act)
    badge.background = android.graphics.drawable.GradientDrawable().apply {
      cornerRadius = T.dp(10f).toFloat()
      setColor(Color.argb(190, 12, 16, 15))
    }
    badge.setPadding(T.dp(8f), T.dp(3f), T.dp(8f), T.dp(3f))
    badge.addView(sub(act, W.fmt(s.dur), 10f, Color.WHITE, 600), LinearLayout.LayoutParams(-2, -2))
    artBox.addView(badge, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, T.dp(10f), T.dp(10f)) })
    card.addView(artBox, W.lp(144f, 144f))
    val foot = W.col()
    foot.setPadding(T.dp(11f), T.dp(8f), T.dp(11f), T.dp(2f))
    foot.addView(txt(act, Lib.displayTitle(s), 12.5f, Soft.ink, 600), W.lp(-1f, -2f))
    foot.addView(sub(act, Lib.subtitle(s), 11f, Soft.ink2), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
    card.addView(foot, W.lp(-1f, -2f))
    rail.addView(card, LinearLayout.LayoutParams(T.dp(144f), -2).apply { marginEnd = T.dp(12f) })
  }
  val hs = android.widget.HorizontalScrollView(act)
  hs.isHorizontalScrollBarEnabled = false
  hs.clipChildren = false
  hs.clipToPadding = false
  loose(rail)
  hs.addView(rail)
  col.addView(hs, W.lp(-1f, -2f))
}


/** The soft bottom sheet: the queue (real Engine queue, tap to play) and the sleep timer (real Engine timer). */
/**
 * The whole queue, not the first six rows of it: every item can be played, moved up or down, or
 * removed. The sheet rebuilds its own list after each change, so what he sees is the queue as the
 * player holds it, never a copy that drifts.
 */
fun softQueueSheet(a: Activity) {
  val d = android.app.Dialog(a)
  d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
  val wrap = android.widget.FrameLayout(a)
  wrap.setBackgroundColor(android.graphics.Color.argb(64, 26, 34, 32))
  wrap.setOnClickListener { d.dismiss() }
  val card = W.col()
  card.background = SoftMat(30f, 0, 1.0f)
  // the last row was sitting in the corner arc, which is what read as a clipped border
  card.setPadding(T.dp(18f), T.dp(20f), T.dp(18f), T.dp(28f))
  card.isClickable = true
  val title = W.row()
  title.gravity = android.view.Gravity.CENTER_VERTICAL
  val head = txt(a, L.t("Queue", "القائمة"), 17f, Soft.ink, 500)
  head.tag = "queue.count"
  title.addView(head, W.lpW(1f, -2f))
  card.addView(title, W.lp(-1f, -2f, 2f, 0f, 2f, 10f))

  val box = W.col()
  fun rebuild() {
    box.removeAllViews()
    val q = Engine.q()
    head.text = L.t("Queue", "القائمة") + " · " + q.size
    if (q.isEmpty()) {
      box.addView(sub(a, L.t("Nothing queued yet", "مفيش حاجة في القائمة"), 13f, Soft.ink2),
        W.lp(-1f, -2f, 2f, 0f, 2f, 8f))
      return
    }
    q.forEachIndexed { i, s ->
      val row = W.row()
      row.gravity = android.view.Gravity.CENTER_VERTICAL
      row.setPadding(T.dp(4f), T.dp(8f), T.dp(4f), T.dp(8f))
      row.isClickable = true
      row.tag = "queue.row." + i
      row.setOnClickListener { Engine.playAt(i); d.dismiss() }
      val now = i == (Engine.exo?.currentMediaItemIndex ?: 0)
      row.addView(txt(a, Lib.displayTitle(s), 13.5f, if (now) Soft.ink else Soft.ink2, if (now) 600 else 500),
        W.lpW(1f, -2f))
      fun small(label: String, tag: String, onTap: () -> Unit) {
        val v = sub(a, label, 13f, Soft.ink2, 600)
        v.gravity = android.view.Gravity.CENTER
        v.setPadding(T.dp(9f), T.dp(5f), T.dp(9f), T.dp(5f))
        v.background = SoftMat(12f, 1, 0.5f)
        v.isClickable = true
        v.tag = tag
        v.setOnClickListener { onTap(); rebuild() }
        row.addView(v, LinearLayout.LayoutParams(T.dp(30f), T.dp(28f)).apply { marginStart = T.dp(6f) })
      }
      small("↑", "queue.up." + i) { if (i > 0) Engine.move(i, i - 1) }
      small("↓", "queue.down." + i) { if (i < q.size - 1) Engine.move(i, i + 1) }
      small("×", "queue.remove." + i) { Engine.removeAt(i) }
      box.addView(row, W.lp(-1f, -2f))
      val hair = android.view.View(a)
      hair.setBackgroundColor(Soft.hair)
      box.addView(hair, W.lp(-1f, 1f))
    }
  }
  rebuild()
  val sc = android.widget.ScrollView(a)
  sc.isVerticalScrollBarEnabled = false
  sc.addView(box)
  card.addView(sc, W.lp(-1f, -2f))
  wrap.addView(card, android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.BOTTOM)
    .apply { setMargins(T.dp(22f), 0, T.dp(22f), T.dp(22f)) })
  d.setContentView(wrap)
  d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
  d.show()
  d.window?.setLayout(-1, -1)
  looseAll(card)
}

fun softMoreSheet(a: Activity) {
  val d = android.app.Dialog(a)
  d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
  val wrap = FrameLayout(a)
  wrap.setBackgroundColor(Color.argb(64, 26, 34, 32))
  wrap.setOnClickListener { d.dismiss() }
  val card = W.col()
  card.background = SoftMat(30f, 0, 1.0f)
  // the sleep chips sat in the corner arc; the card now ends below them
  card.setPadding(T.dp(18f), T.dp(20f), T.dp(18f), T.dp(28f))
  card.isClickable = true

  card.addView(txt(a, L.t("Queue", "القائمة"), 17f, Soft.ink, 500), W.lp(-1f, -2f, 2f, 0f, 2f, 10f))
  val q = Engine.q()
  if (q.isEmpty()) {
    card.addView(sub(a, L.t("Nothing queued yet", "مفيش حاجة في القائمة"), 13f, Soft.ink2), W.lp(-1f, -2f, 2f, 0f, 2f, 8f))
  }
  q.take(6).forEachIndexed { i, s ->
    val row = W.row()
    row.gravity = Gravity.CENTER_VERTICAL
    row.setPadding(T.dp(4f), T.dp(9f), T.dp(4f), T.dp(9f))
    row.isClickable = true
    row.setOnClickListener { Engine.playAt(i); d.dismiss() }
    row.addView(txt(a, Lib.displayTitle(s), 13.5f, if (i == 0) Soft.ink else Soft.ink2, 500), W.lpW(1f, -2f))
    row.addView(sub(a, W.fmt(s.dur), 11.5f, Soft.ink3), LinearLayout.LayoutParams(-2, -2))
    card.addView(row, W.lp(-1f, -2f))
    val hair = View(a)
    hair.setBackgroundColor(Soft.hair)
    card.addView(hair, W.lp(-1f, 1f))
  }

  card.addView(txt(a, L.t("Sleep timer", "مؤقت النوم"), 15f, Soft.ink, 500), W.lp(-1f, -2f, 2f, 16f, 2f, 10f))
  card.addView(sub(a, if (Engine.sleepDeadline > 0) L.t("Stopping in " + (Engine.sleepLeft() / 60000 + 1) + " minutes",
    "هيوقف بعد " + (Engine.sleepLeft() / 60000 + 1) + " دقيقة") else L.t("Off", "متوقف"), 11.5f, Soft.ink3),
    W.lp(-1f, -2f, 2f, 0f, 2f, 8f))
  // six chips do not fit one row in a card this wide, so they get two rows of three that divide
  // the width evenly. Before this the last chip ran off the card and only its first digit showed.
  val sleepOn = if (Engine.sleepDeadline > 0) Engine.sleepSetFor else 0
  fun sleepChip(min: Int, label: String): android.view.View {
    val pill = softChip(a, label, sleepOn == min) {
      if (min == 0) Engine.cancelSleep() else Engine.sleepIn(min)
      d.dismiss()
      Shell.onTab?.invoke(-3)
    }
    pill.tag = "sleep." + min
    return pill
  }
  val custom = softChip(a, L.t("Custom", "مخصص"), false) { d.dismiss(); Sheets.sleep(a) }
  custom.tag = "sleep.custom"
  listOf(
    listOf<Pair<Int, String>>(0 to L.t("Off", "إيقاف"), 15 to "15", 30 to "30"),
    listOf<Pair<Int, String>>(45 to "45", 60 to "60")
  ).forEachIndexed { rowIndex, row ->
    val line = W.row()
    line.gravity = Gravity.CENTER_VERTICAL
    row.forEach { (min, label) ->
      line.addView(sleepChip(min, label),
        LinearLayout.LayoutParams(0, T.dp(34f), 1f).apply { marginEnd = T.dp(8f) })
    }
    if (rowIndex == 1) {
      line.addView(custom, LinearLayout.LayoutParams(0, T.dp(34f), 1f))
    } else {
      val filler = android.view.View(a)
      line.addView(filler, LinearLayout.LayoutParams(0, T.dp(34f), 1f))
    }
    card.addView(line, W.lp(-1f, -2f, 0f, if (rowIndex == 0) 0f else 8f, 0f, 0f))
  }

  wrap.addView(card, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(T.dp(22f), 0, T.dp(22f), T.dp(22f)) })
  d.setContentView(wrap)
  d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
  d.show()
  d.window?.setLayout(-1, -1)
}

/**
 * The progress bar. It draws one fraction - the same one the two labels are formatted from - so the
 * thumb and the times cannot disagree the way they did when the thumb was placed from a hardcoded
 * width and the labels from the player.
 */
class SeekView(a: Activity) : View(a) {
  private val pt = Paint(Paint.ANTI_ALIAS_FLAG)
  var fraction = 0f
    private set

  fun setFraction(f: Float) {
    fraction = f.coerceIn(0f, 1f)
    invalidate()
  }

  override fun onDraw(c: Canvas) {
    val h = T.dp(6f).toFloat()
    val cy = height / 2f
    val r = h / 2f
    pt.style = Paint.Style.FILL
    // the track is the light band, the part played is the deep one: the two must be far apart
    pt.color = Soft.bandRamp[0]
    c.drawRoundRect(0f, cy - r, width.toFloat(), cy + r, r, r, pt)
    val w = width * fraction
    val from = if (T.rtl) width - w else 0f
    pt.color = Soft.deepRamp[1]
    if (w > 0.5f) c.drawRoundRect(from, cy - r, from + w, cy + r, r, r, pt)
    pt.color = Soft.whiteRamp[1]
    c.drawCircle(if (T.rtl) width - w else w, cy, T.dp(8f).toFloat(), pt)
    pt.style = Paint.Style.STROKE
    pt.strokeWidth = T.dp(1f).toFloat()
    pt.color = Soft.deepRamp[1]
    c.drawCircle(if (T.rtl) width - w else w, cy, T.dp(8f).toFloat(), pt)
    pt.style = Paint.Style.FILL
  }
}

/** Now Playing in the soft system. */
private fun flexSpace(act: Activity): View = android.widget.Space(act).apply {
  layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
}

fun softNow(act: Activity, s: Song, onChange: () -> Unit = { Shell.onTab?.invoke(-3) }): View {
  val root = softBase(act)
  val col = W.col()
  root.addView(col, FrameLayout.LayoutParams(-1, -1))

  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(18f), T.dp(14f), T.dp(18f), T.dp(6f))
  val down = circleIcon(act, Line.DOWN, 40f, true, Color.WHITE)
  down.setOnClickListener { act.finish() }
  bar.addView(down, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
  val mid = W.col()
  mid.gravity = Gravity.CENTER
  mid.setPadding(T.dp(12f), 0, T.dp(12f), 0)
  mid.addView(sub(act, L.t("PLAYING FROM SAWTI", "بيشتغل من صوتي"), 10f, Soft.ink2, 600).apply { letterSpacing = 0.10f }, W.lp(-1f, -2f))
  bar.addView(mid, W.lpW(1f, -2f))
  val more = circleIcon(act, Line.MORE, 40f, true, Color.WHITE)
  more.tag = "nav.more"
  more.setOnClickListener { softMoreSheet(act) }
  bar.addView(more, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
  col.addView(bar, W.lp(-1f, -2f))
  // the square is a fixed size, so the block below the bar is balanced against the page instead
  col.addView(flexSpace(act))

  // Square, and full bleed: no frame, no padding, no letterboxing. The artwork spins inside the
  // square while the player is running and stops dead when it pauses.
  val art = SpinningCover(act, cover(act, s, 660, 660, 12f, 0, 2))
  art.tag = "now.art"
  col.addView(art, LinearLayout.LayoutParams(-1, -2).apply { setMargins(T.dp(22f), T.dp(12f), T.dp(22f), 0) })

  val tr = W.row()
  tr.gravity = Gravity.CENTER_VERTICAL
  tr.setPadding(T.dp(28f), T.dp(18f), T.dp(22f), T.dp(2f))
  val tc = W.col()
  tc.addView(txt(act, Lib.displayTitle(s), 22f, Soft.ink, 600), W.lp(-1f, -2f))
  tc.addView(sub(act, Lib.subtitle(s), 12.5f, Soft.ink2), W.lp(-1f, -2f, 0f, 4f, 0f, 0f))
  tr.addView(tc, W.lpW(1f, -2f))
  val heart = circleIcon(act, Line.HEART, 40f, Store.fav(s.id), if (Store.fav(s.id)) Color.WHITE else Soft.ink2)
  heart.tag = "ctl.fav"
  // optimistic: the heart fills now, the store keeps it, and every page that shows likes is redrawn
  heart.setOnClickListener {
    Store.toggleFav(s.id)
    refreshAll()
  }
  tr.addView(heart, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
  // adding this track to a playlist, from the screen he is already looking at
  val add = circleIcon(act, Line.PLAYLIST_ADD, 40f, false, Soft.ink2)
  add.tag = "ctl.playlist.add"
  add.setOnClickListener { Actions.addToPlaylist(act, listOf(s)) }
  tr.addView(add, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginStart = T.dp(8f) })
  col.addView(tr, W.lp(-1f, -2f))

  val durNow = if (Engine.duration() > 0) Engine.duration() else s.dur
  val fracNow = if (durNow > 0) Engine.position().toFloat() / durNow else 0f
  val prog = SeekView(act)
  prog.tag = "ctl.seek"
  prog.setFraction(fracNow)
  prog.setOnTouchListener { v, e ->
    if (e.actionMasked == android.view.MotionEvent.ACTION_UP || e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
      val f = if (T.rtl) 1f - e.x / v.width.coerceAtLeast(1) else e.x / v.width.coerceAtLeast(1)
      Engine.seekFrac(f.coerceIn(0f, 1f))
    }
    true
  }
  col.addView(prog, W.lp(-1f, 18f, 30f, 14f, 30f, 0f))

  val times = W.row()
  times.setPadding(T.dp(30f), T.dp(8f), T.dp(30f), 0)
  val pos = sub(act, W.fmt((durNow * fracNow).toLong()), 11.5f, Soft.ink2, 600)
  pos.tag = "pos"
  times.addView(pos, W.lpW(1f, -2f))
  val dur = sub(act, W.fmt(durNow), 11.5f, Soft.ink2, 600)
  dur.tag = "dur"
  times.addView(dur, LinearLayout.LayoutParams(-2, -2))
  col.addView(times, W.lp(-1f, -2f))

  val ctl = W.row()
  ctl.gravity = Gravity.CENTER
  ctl.setPadding(T.dp(16f), T.dp(10f), T.dp(16f), T.dp(10f))
  val sh = stateIcon(act, Line.SHUFFLE, 46f, Store.shuffle, "ctl.shuffle") {
    Engine.setShuffle(!Store.shuffle)
    onChange()
  }
  ctl.addView(sh, LinearLayout.LayoutParams(T.dp(46f), T.dp(46f)))
  val prev = circleIcon(act, Line.PREV, 54f, true, Color.WHITE)
  prev.tag = "ctl.prev"
  prev.setOnClickListener { Engine.prev(); onChange() }
  ctl.addView(prev, LinearLayout.LayoutParams(T.dp(54f), T.dp(54f)).apply { marginStart = T.dp(14f) })
  val play = circleIcon(act, if (Engine.playing()) Line.PAUSE else Line.PLAY, 76f, true, Color.WHITE)
  play.tag = "ctl.play.big"
  fun showPlayIcon(playing: Boolean) {
    play.removeAllViews()
    play.addView(Line.view(act, if (playing) Line.PAUSE else Line.PLAY, 76f * 0.42f, Color.WHITE, 2.0f),
      FrameLayout.LayoutParams(T.dp(76f * 0.42f), T.dp(76f * 0.42f), Gravity.CENTER))
  }
  play.setOnClickListener { Engine.toggle(); onChange() }
  ctl.addView(play, LinearLayout.LayoutParams(T.dp(76f), T.dp(76f)).apply { marginStart = T.dp(14f); marginEnd = T.dp(14f) })
  val next = circleIcon(act, Line.NEXT, 54f, true, Color.WHITE)
  next.tag = "ctl.next.big"
  next.setOnClickListener { Engine.next(); onChange() }
  ctl.addView(next, LinearLayout.LayoutParams(T.dp(54f), T.dp(54f)))
  val rp = stateIcon(act, Line.REPEAT, 46f, Store.repeat != 0, "ctl.repeat") {
    Engine.setRepeat((Store.repeat + 1) % 3)
    onChange()
  }
  ctl.addView(rp, LinearLayout.LayoutParams(T.dp(46f), T.dp(46f)).apply { marginStart = T.dp(14f) })
  col.addView(ctl, W.lp(-1f, -2f))
  col.addView(flexSpace(act))
  // The button and the spin answer the player itself, not the tap that asked for it: a track that
  // ends, a call that pauses, a headset button - all of them land here.
  var shownPlaying = Engine.playing()
  Shell.listLive = {
    val p = Engine.playing()
    if (p != shownPlaying) { shownPlaying = p; showPlayIcon(p) }
    art.spin(p)
    if (Engine.current()?.id != s.id) onChange()
  }
  art.spin(shownPlaying)
  looseAll(root)
  return root
}

/**
 * The Now Playing cover: a square window with the artwork laid out larger than the window and
 * turned inside it, so the square is full at every angle and no corner ever shows the page behind.
 */
internal class SpinningCover(a: Activity, content: View) : FrameLayout(a) {
  private var anim: android.animation.ObjectAnimator? = null

  init {
    clipChildren = true
    clipToPadding = true
    addView(content, LayoutParams(-1, -1))
    // 1.42x: a square turned by any angle still covers the square it sits in
    content.scaleX = 1.42f
    content.scaleY = 1.42f
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val side = MeasureSpec.getSize(widthMeasureSpec)
    super.onMeasure(MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY))
  }

  override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
    getChildAt(0)?.layout(0, 0, r - l, b - t)
  }

  /**
   * The page turns clipping off everywhere so shadows can fall outside their cards, and that would
   * let the overscaled cover spill over the bar above it. The square is enforced here instead.
   */
  override fun dispatchDraw(canvas: Canvas) {
    val save = canvas.save()
    canvas.clipRect(0f, 0f, width.toFloat(), height.toFloat())
    super.dispatchDraw(canvas)
    canvas.restoreToCount(save)
  }

  fun spin(on: Boolean) {
    val c = getChildAt(0) ?: return
    if (on) {
      if (anim == null) {
        anim = android.animation.ObjectAnimator.ofFloat(c, View.ROTATION, 0f, 360f).apply {
          duration = 24000L
          repeatCount = android.animation.ValueAnimator.INFINITE
          interpolator = android.view.animation.LinearInterpolator()
        }
      }
      anim?.let { a ->
        if (a.isPaused) a.resume() else if (!a.isStarted) a.start()
      }
    } else {
      anim?.pause()
    }
  }
}

// ---------------------------------------------------------------- Library / Search / Settings

private var libTab: Int
  get() = Store.routeLibTab
  set(v) { Store.routeLibTab = v }
private var libFolder: String?
  get() = Store.routeFolder.ifBlank { null }
  set(v) { Store.routeFolder = v ?: "" }
private var searchText = ""

/** Run one section of a page; a failure is recorded and the rest of the page still renders. */
/**
 * Content changed under a page that is already built: a like, a playlist edit, a hidden track, a
 * new order. The kept screens are dropped and the open one is drawn again, so nothing he sees is
 * a copy of a list that has already moved on.
 */
internal fun refreshAll() {
  Shell.invalidateAll?.invoke()
  Shell.onTab?.invoke(-3)
}

internal fun section(name: String, body: () -> Unit) {
  try { body() } catch (t: Throwable) {
    Faults.record(name, t)
    Faults.dump(T.ctx, Faults.describe(t))
  }
}

private fun softPageBar(act: Activity, col: LinearLayout, title: String, actions: List<Pair<String, () -> Unit>>) {
  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(18f), T.dp(18f), T.dp(18f), T.dp(6f))
  val pt = txt(act, title, 21f, Soft.ink, 500)
  pt.maxLines = 1
  pt.ellipsize = android.text.TextUtils.TruncateAt.END
  bar.addView(pt, W.lpW(1f, -2f, 0f, 0f, 8f, 0f))
  actions.forEach { (glyph, act2) ->
    val c = circleIcon(act, glyph, 40f, true, Color.WHITE)
    c.setOnClickListener { act2() }
    bar.addView(c, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginStart = T.dp(8f) })
  }
  col.addView(bar, W.lp(-1f, -2f))
}

private fun softChipRow(act: Activity, col: LinearLayout, labels: List<String>, sel: Int, onPick: (Int) -> Unit) {
  // four tabs that fit: equal shares of the width, so none of them is ever cut by the screen edge
  val chips = W.row()
  chips.gravity = Gravity.CENTER_VERTICAL
  chips.setPadding(T.dp(18f), T.dp(6f), T.dp(18f), T.dp(18f))
  labels.forEachIndexed { i, n ->
    val pill = softChip(act, n, sel == i) { onPick(i) }
    pill.tag = "chip.lib." + i
    pill.setPadding(T.dp(4f), 0, T.dp(4f), 0)
    chips.addView(pill, LinearLayout.LayoutParams(0, T.dp(34f), 1f).apply {
      if (i < labels.size - 1) marginEnd = T.dp(6f)
    })
  }
  // the row used to clip its children, so every tab's shadow was cut off along the bottom edge
  loose(chips)
  col.addView(chips, W.lp(-1f, -2f))
}

/**
 * The generated cover, drawn straight onto a row's thumbnail instead of baked into a bitmap.
 *
 * Same palette, same seed, same shapes as artPlate, so a row looks the way it always did; the
 * difference is that a thousand of them cost nothing. Only rows whose file carries no artwork use
 * this, which is the case for most of an untagged library.
 */
private fun softTrackRow(act: Activity, s: Song, idx: Int, onTap: () -> Unit): View {
  // long press hides a track by hand; it is a rule he set, so it survives a rescan
  val row = W.row()
  row.gravity = Gravity.CENTER_VERTICAL
  row.setPadding(T.dp(10f), T.dp(9f), T.dp(12f), T.dp(9f))
  row.isClickable = true
  row.tag = "row.track"
  row.setOnClickListener { onTap() }
  row.setOnLongClickListener {
    Store.hiddenIds = Store.hiddenIds + s.id
    Lib.refilter()
    Ui.toast(L.t("Hidden", "اتخفت") + " · " + Lib.displayTitle(s))
    Shell.onTab?.invoke(-4)
    true
  }
  // A row with no real artwork is drawn, not decoded: a generated plate on the view costs no
  // bitmap at all, and a 3,300 row page used to hold one per row. A row that does have real art
  // keeps the bitmap path, because that is the picture he wants to see.
  val thumb: View = if (Art.hasArt(s)) cover(act, s, 44, 44, 9f, idx, (idx + 1) % 3)
  else PlateView(act, s, idx, (idx + 1) % 3, 9f)
  row.addView(thumb, LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)).apply { marginEnd = T.dp(12f) })
  val c = W.col()
  // the row that is playing says so, in place: the dock was the only thing that ever told him
  val playing = Engine.current()?.id == s.id
  val titleRow = W.row()
  titleRow.gravity = Gravity.CENTER_VERTICAL
  if (playing) {
    val mark = Line.view(act, Line.EQ, 12f, Soft.ink, 2.0f)
    mark.tag = "row.playing"
    titleRow.addView(mark, LinearLayout.LayoutParams(T.dp(12f), T.dp(12f)).apply { marginEnd = T.dp(6f) })
  }
  val title = txt(act, Lib.displayTitle(s), 13.5f, Soft.ink, if (playing) 600 else 500)
  title.maxLines = 1
  title.ellipsize = android.text.TextUtils.TruncateAt.END
  titleRow.addView(title, W.lpW(1f, -2f))
  val artist = sub(act, Lib.subtitle(s), 11.5f, Soft.ink2)
  artist.maxLines = 1
  artist.ellipsize = android.text.TextUtils.TruncateAt.END
  c.addView(titleRow, W.lp(-1f, -2f))
  c.addView(artist, W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
  row.addView(c, W.lpW(1f, -2f, 0f, 0f, 8f, 0f))
  val dur = sub(act, W.fmt(s.dur), 11.5f, Soft.ink3)
  dur.gravity = Gravity.END or Gravity.CENTER_VERTICAL
  row.addView(dur, LinearLayout.LayoutParams(T.dp(44f), -2))
  // the row's own actions: add to a playlist, queue it, read its info. Adding a track to a playlist
  // had no direct route from a track at all, which is what made managing playlists confusing.
  val more = FrameLayout(act)
  more.isClickable = true
  more.tag = "row.more"
  more.setOnClickListener { Actions.song(act, s) }
  more.addView(Line.view(act, Line.MORE, 18f, Soft.ink2, 1.8f),
    FrameLayout.LayoutParams(T.dp(18f), T.dp(18f), Gravity.CENTER))
  row.addView(more, LinearLayout.LayoutParams(T.dp(34f), T.dp(44f)))
  return row
}

/** Library in the soft system: chips, folder cards, then every recording in one plate. */
fun softLibrary(act: Activity, startTab: Int = -1): View {
  if (startTab >= 0) { libTab = startTab; libFolder = null }
  val all = Lib.sortedSongs()
  val shown = if (Lib.filter == 0) all else Lib.shown()
  val cur = Engine.current() ?: all.firstOrNull { it.artist != "Unknown artist" } ?: all.firstOrNull()
  val root = softBase(act)
  // The page is a RecyclerView with this column as its header. 3,300 rows cannot be 3,300 views.
  val col = W.col()

  // The counter at the top is the way into the filters, and it now carries the number it stands
  // for, so "how much is in here" is answered before he opens anything.
  val libBar = W.row()
  libBar.gravity = Gravity.CENTER_VERTICAL
  libBar.setPadding(T.dp(18f), T.dp(18f), T.dp(18f), T.dp(6f))
  val libTitle = txt(act, L.t("Library", "المكتبة"), 21f, Soft.ink, 500)
  libTitle.maxLines = 1
  libTitle.ellipsize = android.text.TextUtils.TruncateAt.END
  libBar.addView(libTitle, W.lpW(1f, -2f, 0f, 0f, 8f, 0f))
  val counter = W.row()
  counter.gravity = Gravity.CENTER_VERTICAL
  // the counter, the sort and the search are one set of controls, so they share one surface,
  // one height, one corner family and one elevation (none) instead of a pale pill beside two dark
  // circles.
  counter.background = SoftMat(20f, 1, 0f)
  counter.setPadding(T.dp(13f), 0, T.dp(15f), 0)
  counter.isClickable = true
  counter.tag = "lib.count"
  counter.setOnClickListener { Sheets.filters(act, libFolder) }
  counter.addView(Line.view(act, Line.EQ, 15f, Color.argb(230, 255, 255, 255), 1.7f),
    LinearLayout.LayoutParams(T.dp(15f), T.dp(15f)).apply { marginEnd = T.dp(5f) })
  val libShown = if (libFolder != null) Lib.songsIn(libFolder!!).size
    else if (Lib.filter == 0) all.size else Lib.shown().size
  counter.addView(sub(act, java.text.NumberFormat.getIntegerInstance().format(libShown.toLong()), 12f, Color.WHITE, 600),
    LinearLayout.LayoutParams(-2, -2))
  libBar.addView(flat(counter), LinearLayout.LayoutParams(-2, T.dp(40f)).apply { marginEnd = T.dp(8f) })
  // an order control wherever there is a list to order: the songs list and the folders grid, and
  // never twice on one page. The songs list is ordered by the same setting the sheet writes, so
  // without this control the only way to change its order was Settings.
  if ((libTab == 0 || libTab == 1) && libFolder == null) {
    val sortBtn = circleIcon(act, Line.SORT, 40f, true, Color.WHITE)
    sortBtn.tag = "lib.sort"
    sortBtn.setOnClickListener { Sheets.sort(act) }
    libBar.addView(flat(sortBtn), LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginEnd = T.dp(8f) })
  }
  val libSearch = circleIcon(act, Line.SEARCH, 40f, true, Color.WHITE)
  libSearch.tag = "lib.search"
  libSearch.setOnClickListener { Shell.onTab?.invoke(2) }
  libBar.addView(flat(libSearch), LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
  col.addView(libBar, W.lp(-1f, -2f))
  // inside a folder the tabs would only take him away from it: the folder page has a way back
  if (libFolder == null) {
    softChipRow(act, col, listOf(L.t("All songs", "كل الأغاني"), L.t("Folders", "المجلدات"),
      L.t("Albums", "الألبومات"), L.t("Artists", "الفنانون")), libTab) {
      libTab = it; libFolder = null; Shell.onTab?.invoke(-4)
    }
  }

  fun emptyState(title: String, body: String) {
    val card = W.col()
    card.background = SoftMat(28f, 0, 1.1f)
    card.setPadding(T.dp(20f), T.dp(22f), T.dp(20f), T.dp(22f))
    card.addView(txt(act, title, 16f, Soft.ink, 500), W.lp(-1f, -2f))
    card.addView(sub(act, body, 12.5f, Soft.ink2), W.lp(-1f, -2f, 0f, 8f, 0f, 0f))
    col.addView(card, W.lp(-1f, -2f, 18f, 4f, 18f, 0f))
  }

  /**
   * The strip under a folder or album cover. "snaptube audio" and "1Tvideoshow" are real folders on
   * his phone: the name gets two lines and the strip keeps one height, so a row of cards lines up
   * and nothing is squeezed against the count.
   */
  fun cardFoot(act2: Activity, foot: LinearLayout, name: String, count: String) {
    foot.setPadding(T.dp(11f), T.dp(8f), T.dp(11f), T.dp(2f))
    val nm = txt(act2, name, 12f, Soft.ink, 500)
    nm.maxLines = 2
    nm.ellipsize = android.text.TextUtils.TruncateAt.END
    nm.setLineSpacing(0f, 0.95f)
    foot.addView(nm, W.lp(-1f, -2f))
    val ct = sub(act2, count, 10.5f, Soft.ink2)
    ct.maxLines = 1
    ct.ellipsize = android.text.TextUtils.TruncateAt.END
    foot.addView(ct, W.lp(-1f, -2f, 0f, 3f, 0f, 0f))
  }

  fun heading(title: String, count: String) {
    val head = W.row()
    head.gravity = Gravity.CENTER_VERTICAL
    head.setPadding(T.dp(22f), T.dp(20f), T.dp(18f), T.dp(10f))
    val ht = txt(act, title, 15f, Soft.ink, 500)
    ht.maxLines = 1
    ht.ellipsize = android.text.TextUtils.TruncateAt.END
    head.addView(ht, W.lpW(1f, -2f, 0f, 0f, 10f, 0f))
    val cnt = sub(act, count, 12f, Soft.ink2)
    cnt.maxLines = 1
    head.addView(cnt, LinearLayout.LayoutParams(-2, -2))
    col.addView(head, W.lp(-1f, -2f))
  }

  /** The rows belong to the list, not to the column: they are built as they come into view, so a
   *  3,300 track library costs what one screen costs. */
  var pageSongs: List<Song> = emptyList()
  fun trackPlate(list: List<Song>) {
    pageSongs = list
  }

  section("lib-empty") {
  if (libFolder != null && all.isNotEmpty()) {
    // one folder, its own page: the grid it came from is not still sitting above it
    val open = libFolder!!
    val list = Lib.songsIn(open)
    val bar = W.row()
    bar.gravity = Gravity.CENTER_VERTICAL
    bar.setPadding(T.dp(14f), T.dp(18f), T.dp(18f), T.dp(10f))
    val back = circleIcon(act, Line.CHEVRON, 40f, true, Color.WHITE)
    back.rotation = if (T.rtl) 0f else 180f
    back.tag = "folder.back"
    back.setOnClickListener { libFolder = null; libTab = 1; Shell.onTab?.invoke(-4) }
    bar.addView(back, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)).apply { marginEnd = T.dp(10f) })
    val nm = W.col()
    val nt = txt(act, open.substringAfterLast('/'), 19f, Soft.ink, 500)
    nt.maxLines = 1
    nt.ellipsize = android.text.TextUtils.TruncateAt.END
    nm.addView(nt, W.lp(-1f, -2f))
    nm.addView(sub(act, Lib.countLabel(list.size, L.t("track", "مقطع"), L.t("tracks", "مقاطع")), 12f, Soft.ink2),
      W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
    bar.addView(nm, W.lpW(1f, -2f))
    val sortHere = circleIcon(act, Line.SORT, 40f, true, Color.WHITE)
    sortHere.tag = "folder.sort"
    sortHere.setOnClickListener { Sheets.sort(act) }
    bar.addView(sortHere, LinearLayout.LayoutParams(T.dp(40f), T.dp(40f)))
    col.addView(bar, W.lp(-1f, -2f))
    if (list.isEmpty()) {
      emptyState(L.t("This folder is empty", "المجلد ده فاضي"),
        L.t("Nothing playable is left in it.", "مفيش حاجة تتشغّل فيه."))
    } else trackPlate(list)
  } else if (all.isEmpty()) {
    emptyState(L.t("Nothing here yet", "مفيش حاجة لسه"),
      L.t("No audio files were found on this phone. Record something, or move music onto it, then reopen Sawti.",
        "مفيش ملفات صوت على الموبايل. سجّل حاجة أو انقل مزيكتك عليه وبعدين افتح صوتي تاني."))
  } else when (libTab) {
    1 -> {
      val folders = Lib.folders
      heading(L.t("Folders", "المجلدات"), folders.size.toString())
      val g = W.col()
      g.setPadding(T.dp(18f), T.dp(2f), T.dp(18f), 0)
      folders.chunked(2).forEachIndexed { ri, pair ->
        val r = W.row()
        pair.forEachIndexed { ci, f ->
          val cell = W.col()
          cell.background = SoftMat(22f, 0, 0.55f)
          cell.setPadding(0, 0, 0, T.dp(10f))
          cell.clipChildren = false
          cell.isClickable = true
          cell.setOnClickListener { libFolder = f.path; Shell.onTab?.invoke(-4) }
          val first = Lib.songsIn(f.path).firstOrNull()
          if (first != null) cell.addView(SquareBox(act, flatCover(act, first, 320, 320, 22f, ri * 2 + ci, 1)), W.lp(-1f, -2f))
          val foot = W.col()
          cardFoot(act, foot, f.name, Lib.countLabel(f.count, L.t("track", "مقطع"), L.t("tracks", "مقاطع")))
          cell.addView(foot, W.lp(-1f, 58f))
          r.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { if (ci == 0) marginEnd = T.dp(12f) })
        }
        g.addView(r, W.lp(-1f, -2f, 0f, if (ri == 0) 0f else 12f, 0f, 0f))
      }
      col.addView(g, W.lp(-1f, -2f))
    }
    2 -> {
      heading(L.t("Albums", "الألبومات"), Lib.albums.size.toString())
      val g = W.col()
      g.setPadding(T.dp(18f), T.dp(2f), T.dp(18f), 0)
      Lib.albums.take(24).chunked(2).forEachIndexed { ri, pair ->
        val r = W.row()
        pair.forEachIndexed { ci, al ->
          val cell = W.col()
          cell.background = SoftMat(22f, 0, 0.55f)
          cell.setPadding(0, 0, 0, T.dp(10f))
          cell.clipChildren = false
          cell.isClickable = true
          cell.setOnClickListener {
            val list = all.filter { it.albumId == al.id }
            if (list.isNotEmpty()) {
              Engine.play(act, list, 0)
              act.startActivity(Intent(act, NowActivity::class.java))
            }
          }
          val first = all.firstOrNull { it.albumId == al.id }
          if (first != null) cell.addView(SquareBox(act, flatCover(act, first, 320, 320, 22f, ri * 2 + ci, 1)), W.lp(-1f, -2f))
          val foot = W.col()
          cardFoot(act, foot, al.title, Lib.countLabel(al.count, L.t("track", "مقطع"), L.t("tracks", "مقاطع")))
          cell.addView(foot, W.lp(-1f, 58f))
          r.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { if (ci == 0) marginEnd = T.dp(12f) })
        }
        g.addView(r, W.lp(-1f, -2f, 0f, if (ri == 0) 0f else 12f, 0f, 0f))
      }
      col.addView(g, W.lp(-1f, -2f))
    }
    3 -> {
      heading(L.t("Artists", "الفنانون"), Lib.artists.size.toString())
      val plate = W.col()
      plate.background = SoftMat(26f, 0, 1.2f)
      plate.setPadding(T.dp(4f), T.dp(4f), T.dp(4f), T.dp(4f))
      Lib.artists.take(40).forEachIndexed { i, ar ->
        val row = W.row()
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(T.dp(14f), T.dp(14f), T.dp(14f), T.dp(14f))
        row.isClickable = true
        row.setOnClickListener {
          val list = all.filter { it.artist == ar.name }
          if (list.isNotEmpty()) {
            Engine.play(act, list, 0)
            act.startActivity(Intent(act, NowActivity::class.java))
          }
        }
        row.addView(txt(act, ar.name, 13.5f, Soft.ink, 500), W.lpW(1f, -2f))
        row.addView(sub(act, Lib.countLabel(ar.songs, L.t("track", "مقطع"), L.t("tracks", "مقاطع")), 12f, Soft.ink2), LinearLayout.LayoutParams(-2, -2))
        plate.addView(row, W.lp(-1f, -2f))
        if (i < Lib.artists.size - 1) {
          val hr = View(act)
          hr.setBackgroundColor(Soft.hair)
          plate.addView(hr, W.lp(-1f, 1f, 14f, 0f, 14f, 0f))
        }
      }
      col.addView(plate, W.lp(-1f, -2f, 18f, 0f, 18f, 0f))
    }
    else -> {
      val name = listOf(L.t("All songs", "كل الأغاني"), L.t("Recordings", "تسجيلات"),
        L.t("Recitations", "تلاوات"), L.t("Video audio", "صوت من فيديو"))[Lib.filter.coerceIn(0, 3)]
      heading(name, shown.size.toString())
      if (shown.isEmpty()) {
        emptyState(L.t("Nothing here", "مفيش حاجة هنا"),
          L.t("Nothing matches this filter right now.", "مفيش حاجة في الفلتر ده دلوقتي."))
      } else trackPlate(shown)
    }
  }

  }
  softDock(act, root, Engine.current(), 1)
  if (pageSongs.isEmpty()) {
    // a grid or an empty state is one short column: it scrolls as a page
    col.addView(W.space(1f, 196f))
    val sc = android.widget.ScrollView(act)
    sc.isVerticalScrollBarEnabled = false
    sc.clipToPadding = false
    sc.addView(col, FrameLayout.LayoutParams(-1, -2))
    root.addView(sc, 0, FrameLayout.LayoutParams(-1, -1))
    looseAll(root)
    return root
  }
  return softListPage(act, root, col, pageSongs) { i -> playAndOpen(act, pageSongs, i) }
}

/**
 * A scrolling page: the column he was looking at, then the rows, recycled. The adapter is a plain
 * one with two view types rather than a ListAdapter, because these rows carry their own click
 * closures and a diff on a library that only changes when a scan finishes buys nothing.
 */
private class TrackPageAdapter(
  private val act: Activity,
  private val header: View,
  var songs: List<Song>,
  private val onTap: (Int) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<androidx.recyclerview.widget.RecyclerView.ViewHolder>() {
  /** New rows without a new page: the search field types into this. */
  fun replaceSongs(list: List<Song>) {
    songs = list
    notifyDataSetChanged()
  }

  companion object { private const val HEAD = 0; private const val ROW = 1 }
  override fun getItemCount(): Int = songs.size + 1
  override fun getItemViewType(position: Int): Int = if (position == 0) HEAD else ROW
  override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): androidx.recyclerview.widget.RecyclerView.ViewHolder {
    val w = FrameLayout(act)
    w.layoutParams = androidx.recyclerview.widget.RecyclerView.LayoutParams(-1, -2)
    return object : androidx.recyclerview.widget.RecyclerView.ViewHolder(w) {}
  }
  override fun onBindViewHolder(h: androidx.recyclerview.widget.RecyclerView.ViewHolder, position: Int) {
    val cell = h.itemView as FrameLayout
    cell.removeAllViews()
    if (position == 0) {
      (header.parent as? android.view.ViewGroup)?.removeView(header)
      cell.addView(header, FrameLayout.LayoutParams(-1, -2))
    } else {
      val i = position - 1
      cell.addView(softTrackRow(act, songs[i], i) { onTap(i) }, FrameLayout.LayoutParams(-1, -2))
    }
  }
}

private fun softListPage(
  act: Activity, root: FrameLayout, header: View, songs: List<Song>, onTap: (Int) -> Unit
): View {
  val rv = androidx.recyclerview.widget.RecyclerView(act)
  rv.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(act)
  rv.itemAnimator = null
  rv.setHasFixedSize(false)
  rv.clipToPadding = false
  // clear of the floating dock, which sits over the page
  rv.setPadding(0, 0, 0, T.dp(206f) + Shell.bottomInset)
  rv.tag = "page.list"
  rv.adapter = TrackPageAdapter(act, header, songs, onTap)
  // the open list hears about the player: the row that is playing marks itself, and nothing else
  // on the page is rebuilt
  Shell.listLive = {
    try { rv.adapter?.notifyDataSetChanged() } catch (t: Throwable) { }
  }
  root.addView(rv, 0, FrameLayout.LayoutParams(-1, -1))
  looseAll(rv)
  return root
}

/** Search in the soft system: the sheet's inset field, live results as he types. */
fun softSearch(act: Activity, query: String = ""): View {
  val all = Lib.sortedSongs()
  val cur = Engine.current() ?: all.firstOrNull { it.artist != "Unknown artist" } ?: all.firstOrNull()
  searchText = query
  val root = softBase(act)
  // the field and the heading stay where they are; the results are the part that scrolls
  val col = W.col()

  softPageBar(act, col, L.t("Search", "بحث"), listOf())

  // One pill, pale, with a hairline: the dark band that used to ring it read as a border drawn
  // round the field, and it was the "search edges" he pointed at.
  val field = FrameLayout(act)
  field.background = SoftMat(23f, 2, 0f)
  field.setPadding(T.dp(18f), 0, T.dp(16f), 0)
  val et = android.widget.EditText(act)
  et.setText(query)
  et.hint = null
  et.setTextSize(13.5f)
  et.setTextColor(Soft.ink)
  et.setHintTextColor(Soft.ink3)
  et.background = null
  et.setSingleLine()
  et.setPadding(0, 0, 0, 0)
  val srow = W.row()
  srow.gravity = Gravity.CENTER_VERTICAL
  srow.addView(Line.view(act, Line.SEARCH, 17f, Soft.ink3, 1.8f),
    LinearLayout.LayoutParams(T.dp(17f), T.dp(17f)).apply { marginEnd = T.dp(10f) })
  val stack = FrameLayout(act)
  stack.addView(et, FrameLayout.LayoutParams(-1, T.dp(44f), Gravity.CENTER_VERTICAL))
  val ph = txt(act, L.t("Search songs, albums, artists", "دوّر على أغاني أو ألبومات أو فنانين"), 13.5f, Soft.ink3, 400)
  ph.maxLines = 1
  ph.ellipsize = android.text.TextUtils.TruncateAt.END
  ph.tag = "search.hint"
  stack.addView(ph, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
  ph.visibility = if (query.isEmpty()) View.VISIBLE else View.GONE
  et.addTextChangedListener(object : android.text.TextWatcher {
    override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
    override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
    override fun afterTextChanged(c: android.text.Editable?) {
      ph.visibility = if (c.isNullOrEmpty()) View.VISIBLE else View.GONE
    }
  })
  srow.addView(stack, W.lpW(1f, -2f))
  field.addView(srow, FrameLayout.LayoutParams(-1, T.dp(44f), Gravity.CENTER_VERTICAL))
  col.addView(field, W.lp(-1f, 46f, 18f, 6f, 18f, 16f))

  val head = W.row()
  head.setPadding(T.dp(22f), T.dp(10f), T.dp(18f), T.dp(10f))
  val headTitle = txt(act, L.t("Start with these", "ابدأ بدول"), 15f, Soft.ink, 500)
  head.addView(headTitle, W.lpW(1f, -2f))
  col.addView(head, W.lp(-1f, -2f))

  val box = W.col()
  col.addView(box, W.lp(-1f, -2f))

  var pageSongs: List<Song> = emptyList()
  val pageRv = softListPage(act, root, col, emptyList()) { i ->
    if (i in pageSongs.indices) playAndOpen(act, pageSongs, i)
  }
  val listRv = pageRv.findViewWithTag<androidx.recyclerview.widget.RecyclerView>("page.list")
  val adapter = listRv?.adapter as? TrackPageAdapter

  fun fill(q: String) {
    box.removeAllViews()
    // the library search already answers with albums and artists as well as songs; the screen used
    // to throw two thirds of that answer away
    val hit = if (q.isBlank()) null else Lib.search(q)
    // an empty field used to show the first eight songs of the sorted library, which is the
    // library again. It shows what he played last instead, and says so.
    val hits = hit?.songs ?: Store.recent(8).mapNotNull { Lib.song(it) }
    headTitle.text = if (q.isBlank()) L.t("Recently played", "اتشغّلت قريب") else L.t("Results", "النتايج")
    if (hits.isEmpty()) {
      val plate = W.col()
      plate.background = SoftMat(26f, 0, 1.2f)
      plate.setPadding(T.dp(4f), T.dp(4f), T.dp(4f), T.dp(4f))
      plate.addView(sub(act, if (q.isBlank()) L.t("Nothing played yet. Type to search your library.",
          "لسه مفيش حاجة اتشغّلت. اكتب عشان تدوّر في مكتبتك.")
        else L.t("Nothing matched that", "مفيش نتايج للكلمة دي"), 13f, Soft.ink2),
        W.lp(-1f, -2f, 12f, 14f, 12f, 16f))
      box.addView(plate, W.lp(-1f, -2f, 18f, 0f, 18f, 0f))
      looseAll(plate)
    }
    pageSongs = hits
    adapter?.replaceSongs(hits)

    fun heading(t: String) {
      val h = W.row()
      h.setPadding(T.dp(22f), T.dp(14f), T.dp(18f), T.dp(8f))
      h.addView(txt(act, t, 15f, Soft.ink, 500), W.lpW(1f, -2f))
      box.addView(h, W.lp(-1f, -2f))
    }
    if (hit != null && hit.albums.isNotEmpty()) {
      heading(L.t("Albums", "الألبومات"))
      val ap = W.col()
      ap.background = SoftMat(26f, 0, 1.2f)
      ap.setPadding(T.dp(4f), T.dp(4f), T.dp(4f), T.dp(4f))
      hit.albums.take(8).forEach { al ->
        val row = W.row()
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(T.dp(10f), T.dp(9f), T.dp(12f), T.dp(9f))
        row.isClickable = true
        row.tag = "search.album." + al.id
        row.setOnClickListener {
          val list = Lib.songs.filter { it.albumId == al.id }
          if (list.isNotEmpty()) playAndOpen(act, list, 0)
        }
        row.addView(txt(act, al.title, 13.5f, Soft.ink, 500), W.lpW(1f, -2f))
        row.addView(sub(act, Lib.countLabel(al.count, L.t("track", "مقطع"), L.t("tracks", "مقاطع")),
          11.5f, Soft.ink3), LinearLayout.LayoutParams(-2, -2))
        ap.addView(row, W.lp(-1f, -2f))
      }
      box.addView(ap, W.lp(-1f, -2f, 18f, 0f, 18f, 0f))
      looseAll(ap)
    }
    if (hit != null && hit.artists.isNotEmpty()) {
      heading(L.t("Artists", "الفنانون"))
      val ap = W.col()
      ap.background = SoftMat(26f, 0, 1.2f)
      ap.setPadding(T.dp(4f), T.dp(4f), T.dp(4f), T.dp(4f))
      hit.artists.take(8).forEach { ar ->
        val row = W.row()
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(T.dp(10f), T.dp(9f), T.dp(12f), T.dp(9f))
        row.isClickable = true
        row.tag = "search.artist." + ar.id
        row.setOnClickListener {
          val list = Lib.songs.filter { it.artist == ar.name }
          if (list.isNotEmpty()) playAndOpen(act, list, 0)
        }
        row.addView(txt(act, ar.name, 13.5f, Soft.ink, 500), W.lpW(1f, -2f))
        row.addView(sub(act, Lib.countLabel(ar.songs, L.t("track", "مقطع"), L.t("tracks", "مقاطع")),
          11.5f, Soft.ink3), LinearLayout.LayoutParams(-2, -2))
        ap.addView(row, W.lp(-1f, -2f))
      }
      box.addView(ap, W.lp(-1f, -2f, 18f, 8f, 18f, 0f))
      looseAll(ap)
    }
  }
  fill(query)
  et.addTextChangedListener(object : android.text.TextWatcher {
    override fun afterTextChanged(s: android.text.Editable?) { searchText = s?.toString() ?: ""; fill(searchText) }
    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
  })

  // no trailing spacer here: the header is item 0 of the page list now, so a spacer at the end
  // of it lands between the heading and the first result. The list's own 206dp bottom padding
  // is what clears the dock.
  softDock(act, root, Engine.current(), 2)
  looseAll(root)
  return root
}

/** The five orders, in one place, so the row and the label can never disagree. */
internal fun sortNames(): List<String> = listOf(
  L.t("Title", "العنوان"), L.t("Artist", "الفنان"), L.t("Album", "الألبوم"),
  L.t("Newest", "الأحدث"), L.t("Longest", "الأطول")
)

fun softSettings(act: Activity): View {
  val cur = Lib.songs.firstOrNull()
  val root = softBase(act)
  val sc = android.widget.ScrollView(act)
  sc.isVerticalScrollBarEnabled = false
  root.addView(sc, FrameLayout.LayoutParams(-1, -1))
  val col = W.col()
  sc.addView(col, FrameLayout.LayoutParams(-1, -2))

  softPageBar(act, col, L.t("Settings", "الإعدادات"), listOf())

  fun group(title: String, rows: List<Triple<String, String, (() -> Unit)?>>) {
    val t = W.row()
    t.setPadding(T.dp(24f), T.dp(14f), T.dp(18f), T.dp(8f))
    t.addView(sub(act, title, 10.5f, Soft.ink3, 600).apply { letterSpacing = 0.10f }, W.lpW(1f, -2f))
    col.addView(t, W.lp(-1f, -2f))
    val plate = W.col()
    plate.background = SoftMat(26f, 0, 1.2f)
    plate.setPadding(T.dp(4f), T.dp(4f), T.dp(4f), T.dp(4f))
    rows.forEachIndexed { i, (label, value, onTap) ->
      val row = W.row()
      row.gravity = Gravity.CENTER_VERTICAL
      row.setPadding(T.dp(14f), T.dp(14f), T.dp(14f), T.dp(14f))
      row.isClickable = onTap != null
      if (onTap != null) row.setOnClickListener { onTap() }
      row.addView(txt(act, label, 13.5f, Soft.ink, 500), W.lpW(1f, -2f))
      val valTv = sub(act, value, 12.5f, Soft.ink2)
      valTv.tag = "value." + label
      row.addView(valTv, LinearLayout.LayoutParams(-2, -2))
      plate.addView(row, W.lp(-1f, -2f))
      if (i < rows.size - 1) {
        val hr = View(act)
        hr.setBackgroundColor(Soft.hair)
        plate.addView(hr, W.lp(-1f, 1f, 14f, 0f, 14f, 0f))
      }
    }
    col.addView(plate, W.lp(-1f, -2f, 18f, 0f, 18f, 0f))
  }

  group(L.t("APPEARANCE", "المظهر"), listOf(
    Triple(L.t("Theme", "السمة"), if (T.dark) L.t("Dark", "داكن") else L.t("Light", "فاتح"), {
      val next = !T.dark
      Store.themeMode = if (next) 1 else 0
      T.apply(next, L.ar)
      Shell.onTab?.invoke(-2)
    }),
    Triple(L.t("Language", "اللغة"), if (L.ar) "العربية" else "English", {
      val next = !L.ar
      L.ar = next
      Store.langMode = if (next) 1 else 0
      T.apply(T.dark, next)
      Shell.onTab?.invoke(-2)
    }),
    ))
  // The controls that existed and could not be reached: the equalizer, the speed, the lyrics and
  // the queue. The sleep timer still sets from the player sheet's chips.
  group(L.t("PLAYBACK", "التشغيل"), listOf(
    Triple(L.t("Equalizer", "إيكولايزر"),
      if (Store.eqOn) L.t("On", "مفعّل") else L.t("Off", "متوقف"),
      { Sheets.equalizer(act) } as (() -> Unit)?),
    Triple(L.t("Playback speed", "سرعة التشغيل"),
      (if (Store.speed == Store.speed.toInt().toFloat()) Store.speed.toInt().toString() else Store.speed.toString()) + "×",
      {
        val steps = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        val at = steps.indexOfFirst { kotlin.math.abs(it - Store.speed) < 0.01f }
        val next = steps[(if (at < 0) 1 else at + 1) % steps.size]
        Store.speed = next
        Engine.setSpeed(next)
        Shell.onTab?.invoke(-2)
      } as (() -> Unit)?),
    Triple(L.t("Lyrics", "الكلمات"), if (Engine.current() != null) L.t("open", "افتح") else L.t("nothing playing", "مفيش حاجة شغالة"),
      {
        val s = Engine.current()
        if (s != null) Sheets.lyrics(act, s) else Ui.toast(L.t("Nothing playing", "مفيش حاجة شغالة"))
      } as (() -> Unit)?),
    Triple(L.t("Queue", "القائمة"), Engine.q().size.toString() + " · " + L.t("edit", "تعديل"),
      { softQueueSheet(act) } as (() -> Unit)?),
    Triple(L.t("Online artwork", "كوفرات من النت"),
      if (Store.artOnline) L.t("On", "مفعّل") else L.t("Off", "متوقف"),
      {
        Store.artOnline = !Store.artOnline
        Engine.current()?.let { Art.fetchCoverAsync(it) }
        Shell.onTab?.invoke(-2)
      } as (() -> Unit)?)
  ))
  group(L.t("LIBRARY", "المكتبة"), listOf(
    Triple(L.t("Found on device", "الموجود على الجهاز"), Lib.seenTotal.toString(), null as (() -> Unit)?),
    Triple(L.t("Dropped · too short", "مستبعد · قصير"), Lib.dropShort.toString(), null as (() -> Unit)?),
    Triple(L.t("Dropped · system sound", "مستبعد · صوت نظام"), Lib.dropSystem.toString(), null as (() -> Unit)?),
    Triple(L.t("Sound flags", "علامات الصوت"),
      if (Lib.flagCols < 0) L.t("not scanned", "لسه مفحصتش") else Lib.flagCols.toString() + "/4",
      null as (() -> Unit)?),
    Triple(L.t("Dropped · folder", "مستبعد · مجلد"), Lib.dropFolder.toString(), null as (() -> Unit)?),
    Triple(L.t("Music", "مزيكا"), Lib.songs.size.toString(), null as (() -> Unit)?),
    Triple(L.t("Recordings", "تسجيلات"), Lib.recordings.size.toString(), null as (() -> Unit)?),
    Triple(L.t("Player", "المشغّل"),
      if (Engine.exo != null) L.t("ready", "جاهز")
      else if (Engine.pending != null) L.t("starting", "بيبدأ")
      else L.t("not running", "متوقف"), null as (() -> Unit)?),
    Triple(L.t("Notifications", "الإشعارات"), notifPermission(),
      if (notifGranted(act)) null as (() -> Unit)? else ({
        try {
          act.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, act.packageName))
        } catch (t: Throwable) {
          try { act.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(android.net.Uri.parse("package:" + act.packageName))) } catch (t2: Throwable) { Faults.record(Faults.here(), t2) }
        }
      })),
    Triple(L.t("Notification posted", "الإشعار ظاهر"), notifPosted(act), null as (() -> Unit)?),
    Triple(L.t("Recordings · by folder", "تسجيلات · بالمجلد"), Lib.recByFolder.toString(), null as (() -> Unit)?),
    Triple(L.t("Recordings · by file name", "تسجيلات · باسم الملف"), Lib.recByName.toString(), null as (() -> Unit)?),
    Triple(L.t("Recordings · by title", "تسجيلات · بالعنوان"), Lib.recByTitle.toString(), null as (() -> Unit)?),
    Triple(L.t("Hidden", "المخفي"), Lib.hidden.toString(), null as (() -> Unit)?),
    Triple(L.t("Dropped · by me", "مستبعد · بإيدي"), Lib.dropUser.toString(), null as (() -> Unit)?),
    Triple(L.t("Rescan", "إعادة الفحص"), "", { rescan(act) }),
    Triple(L.t("Sort order", "الترتيب"), sortNames()[Store.sortSongs.coerceIn(0, 4)], {
      Store.sortSongs = (Store.sortSongs + 1) % 5
      Lib.invalidate()
      // the row updates itself: rebuilding the page was what threw him back to the top
      col.findViewWithTag<android.widget.TextView>("value." + L.t("Sort order", "الترتيب"))?.text =
        sortNames()[Store.sortSongs]
    })))
  // the library rules: what he leaves out, and how to put it back
  group(L.t("LIBRARY RULES", "قواعد المكتبة"), listOf(
    Triple(L.t("Folders I leave out", "مجلدات مستبعدة"),
      if (Store.hiddenFolders.isEmpty()) L.t("none", "مفيش") else Store.hiddenFolders.size.toString(),
      { Sheets.libraryRules(act) } as (() -> Unit)?),
    Triple(L.t("Video audio", "صوت من فيديو"),
      if (Store.hideVideoAudio) L.t("left out", "مستبعد") else L.t("included", "موجود"),
      ({
        Store.hideVideoAudio = !Store.hideVideoAudio
        rescan(act)
      }) as (() -> Unit)?),
    Triple(L.t("Tracks I hid", "مقاطع مخفية"),
      if (Store.hiddenIds.isEmpty()) L.t("none", "مفيش") else Store.hiddenIds.size.toString(),
      ({
        if (Store.hiddenIds.isNotEmpty()) { Store.hiddenIds = emptySet(); rescan(act) }
        else Ui.toast(L.t("Nothing hidden by hand", "مفيش حاجة مخفية بإيدك"))
      }) as (() -> Unit)?)
  ))

  // the error strategy, on a screen he can read: what failed, when, and a way to clear it.
  // Nothing here decides whether the app opens; the launch path never looks at this list.
  val problems = ArrayList<Triple<String, String, (() -> Unit)?>>()
  problems.add(Triple(L.t("Recorded", "المسجّل"),
    if (Faults.count() == 0) L.t("none", "مفيش") else Faults.count().toString(), {
      Sheets.problems(act)
    }))
  if (Faults.count() > 0) problems.add(Triple(L.t("Clear", "امسح"), "", {
    Faults.clear()
    Shell.onTab?.invoke(-4)
  }))
  group(L.t("PROBLEMS", "المشاكل"), problems)
  // the build's own constants first: a package manager that answers nothing must not blank the row
  val vn = Build.NAME + " (" + Build.CODE + ")"
  group(L.t("ABOUT", "حول"), listOf(
    Triple(L.t("Version", "الإصدار"), if (vn.isBlank()) "1.0.6 (7)" else vn, null as (() -> Unit)?),
    Triple(L.t("Source", "المصدر"), "", null as (() -> Unit)?)))

  col.addView(W.space(1f, 196f))
  softDock(act, root, Engine.current(), 3)
  looseAll(root)
  return root
}

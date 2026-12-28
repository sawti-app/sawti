package com.mostafa.music

import com.mostafa.music.Liquid.fieldView
import com.mostafa.music.Liquid.ground
import com.mostafa.music.Liquid.ink
import com.mostafa.music.Liquid.ink2
import com.mostafa.music.Liquid.ink3

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * Liquid glass, copied from the reference: a silver ground, glass defined by light rather than
 * fill, a magnified sample of the backdrop inside every control, a bright top rim, a dark bottom
 * edge and a soft cool shadow. Light is the reference build; dark is the same material inverted.
 */
object Liquid {

  // ---------------------------------------------------------------- palette
  private fun dark(): Boolean = T.dark

  fun ground(d: Boolean): Int = if (d) Color.rgb(11, 11, 12) else Color.rgb(235, 235, 235)
  fun ink(d: Boolean): Int = if (d) Color.rgb(246, 246, 247) else Color.rgb(42, 45, 44)
  fun ink2(d: Boolean): Int = if (d) Color.rgb(168, 168, 172) else Color.rgb(106, 109, 108)
  fun ink3(d: Boolean): Int = if (d) Color.rgb(120, 120, 126) else Color.rgb(150, 152, 151)
  /** the reference's shadow is cool, slightly green-grey, not neutral black */
  fun shade(d: Boolean): Int = if (d) Color.rgb(0, 0, 0) else Color.rgb(96, 118, 116)

  fun a(c: Int, alpha: Float): Int =
    Color.argb((255 * alpha).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

  fun mix(c1: Int, c2: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    return Color.rgb(
      (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * k).toInt(),
      (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * k).toInt(),
      (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * k).toInt())
  }

  // ---------------------------------------------------------------- backdrop
  private val fieldCache = HashMap<String, Bitmap>()
  var activeField: Bitmap? = null
    private set

  fun screenW(): Int = T.ctx.resources.displayMetrics.widthPixels
  fun screenH(): Int = T.ctx.resources.displayMetrics.heightPixels

  /** The silver ground: a flat field with one soft light behind the top of the page. */
  fun field(seed: String, d: Boolean): Bitmap {
    val w = screenW(); val h = screenH()
    val key = "$seed-$w-$h-$d"
    fieldCache[key]?.let { return it }
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
      if (d) Color.rgb(20, 20, 22) else Color.rgb(240, 240, 240),
      ground(d), Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    // one soft pool of light behind the header, as in the reference
    p.shader = RadialGradient(w * 0.5f, h * 0.12f, w * 0.95f,
      if (d) Color.argb(70, 90, 90, 100) else Color.argb(120, 255, 255, 255),
      Color.TRANSPARENT, Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    p.alpha = 255
    fieldCache[key] = bmp
    return bmp
  }

  fun fieldView(act: Activity, seed: String, d: Boolean): ImageView {
    val b = field(seed, d)
    activeField = b
    val iv = ImageView(act)
    iv.scaleType = ImageView.ScaleType.FIT_XY
    iv.setImageBitmap(b)
    return iv
  }

}

// ------------------------------------------------------------------ materials
/** The glossy black sphere from the reference: one bright specular at the top-left, dark rim below. */
class BlackSphere(val sizeDp: Float = 44f) : View(T.ctx) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  override fun onDraw(cv: Canvas) {
    val w = width.toFloat(); val h = height.toFloat()
    val cx = w / 2f; val cy = h / 2f
    val rad = minOf(w, h) / 2f * 0.92f
    p.style = Paint.Style.FILL
    p.shader = null
    for (i in 5 downTo 1) {
      p.color = Color.argb(12, 0, 0, 0)
      cv.drawCircle(cx, cy + rad * (0.30f + i * 0.06f), rad * (0.90f - i * 0.04f), p)
    }
    val steps = 30
    val edge = Color.rgb(62, 64, 66)
    val core = Color.rgb(5, 5, 6)
    for (i in steps downTo 1) {
      val t = i / steps.toFloat()
      p.color = Liquid.mix(edge, core, (1f - t).let { it * it * 0.6f + it * 0.4f })
      cv.drawCircle(cx - rad * 0.30f * (1f - t), cy - rad * 0.34f * (1f - t), rad * t, p)
    }
    p.color = Color.argb(240, 255, 255, 255)
    cv.drawCircle(cx - rad * 0.34f, cy - rad * 0.42f, rad * 0.16f, p)
    p.color = Color.argb(46, 255, 255, 255)
    cv.drawCircle(cx - rad * 0.30f, cy - rad * 0.38f, rad * 0.30f, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = T.dp(1.3f).toFloat()
    p.color = Color.argb(120, 255, 255, 255)
    cv.drawCircle(cx, cy, rad * 0.99f, p)
    p.color = Color.argb(160, 0, 0, 0)
    cv.drawCircle(cx, cy + T.dp(0.8f).toFloat(), rad * 0.99f, p)
    p.style = Paint.Style.FILL
  }
}

/**
 * The chrome sphere. Metal, not a soft gradient ball: the body falls from white at the top left to
 * near-black at the bottom right with a hard transition, one tight specular, a bright rim arc where
 * the light catches the top left and a dark arc under the bottom right.
 */
class ChromeSphere(val sizeDp: Float = 44f, val d: Boolean = false) : View(T.ctx) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  override fun onDraw(cv: Canvas) {
    val w = width.toFloat(); val h = height.toFloat()
    val cx = w / 2f; val cy = h / 2f
    val rad = minOf(w, h) / 2f * 0.94f
    p.style = Paint.Style.FILL
    p.shader = null
    // reflection under it
    for (i in 5 downTo 1) {
      p.color = Liquid.a(Liquid.shade(d), 0.06f)
      cv.drawCircle(cx, cy + rad * (0.26f + i * 0.05f), rad * (0.86f - i * 0.05f), p)
    }
    // body: light gathers at the top left, the bottom right drops to black
    val steps = 40
    val hi = if (d) Color.rgb(226, 230, 231) else Color.rgb(255, 255, 255)
    val mid = if (d) Color.rgb(96, 100, 102) else Color.rgb(198, 203, 202)
    val lo = if (d) Color.rgb(6, 8, 10) else Color.rgb(58, 68, 67)
    for (i in steps downTo 1) {
      val t = i / steps.toFloat()
      // a steep curve: the metal turns dark fast past the halfway point
      val k = if (t > 0.58f) Liquid.mix(mid, hi, ((t - 0.58f) / 0.42f).let { it * it * it * 0.7f + it * 0.3f })
              else Liquid.mix(lo, mid, (t / 0.58f).let { it * it })
      p.color = k
      cv.drawCircle(cx - rad * 0.46f * (1f - t), cy - rad * 0.52f * (1f - t), rad * t, p)
    }
    // the hard edge: a dark crescent on the lower right
    p.color = if (d) Color.argb(120, 0, 0, 0) else Color.argb(90, 30, 42, 42)
    cv.drawCircle(cx + rad * 0.10f, cy + rad * 0.14f, rad * 0.86f, p)
    // rebuild the lit body over the crescent
    for (i in (steps - 6) downTo 1) {
      val t = i / steps.toFloat()
      val k = if (t > 0.58f) Liquid.mix(mid, hi, ((t - 0.58f) / 0.42f).let { it * it * it * 0.7f + it * 0.3f })
              else Liquid.mix(lo, mid, (t / 0.58f).let { it * it })
      p.color = k
      cv.drawCircle(cx - rad * 0.46f * (1f - t), cy - rad * 0.52f * (1f - t), rad * t * 0.94f, p)
    }
    // specular: a small elongated highlight, not a dot
    p.color = Color.argb(120, 255, 255, 255)
    cv.drawOval(android.graphics.RectF(cx - rad * 0.66f, cy - rad * 0.58f, cx - rad * 0.14f, cy - rad * 0.30f), p)
    p.color = Color.argb(235, 255, 255, 255)
    cv.drawOval(android.graphics.RectF(cx - rad * 0.58f, cy - rad * 0.52f, cx - rad * 0.24f, cy - rad * 0.36f), p)
    // rim: bright where the light catches, dark underneath
    p.style = Paint.Style.STROKE
    p.strokeWidth = T.dp(1.6f).toFloat()
    p.color = Color.argb(if (d) 170 else 240, 255, 255, 255)
    cv.drawCircle(cx, cy, rad * 0.99f, p)
    p.color = if (d) Color.argb(200, 0, 0, 0) else Color.argb(170, 22, 34, 34)
    cv.drawCircle(cx + T.dp(0.8f).toFloat(), cy + T.dp(1.1f).toFloat(), rad * 0.99f, p)
    p.style = Paint.Style.FILL
  }
}

// ------------------------------------------------------------------ composition
/** white waveform bars on a transparent bitmap, so they can sit inside a dark plate */
fun waveBars(s: Song, w: Int, h: Int): Bitmap {
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val cv = Canvas(bmp)
  val p = Paint(Paint.ANTI_ALIAS_FLAG)
  val e = if (Ui.plainLists) Wave.fake(Lib.displayTitle(s)) else Wave.peaks(s)
  val n = e.size
  val bw = w / (n * 1.55f)
  val gap = (w - n * bw) / (n + 1).toFloat()
  val seed = Lib.displayTitle(s).hashCode()
  val base = h * (0.48f + 0.07f * (kotlin.math.abs(seed % 5) / 5f))
  val maxH = h * (0.30f + 0.08f * (kotlin.math.abs(seed % 3) / 3f))
  p.color = Color.argb(150, 255, 255, 255)
  for (i in 0 until n) {
    val wob = 0.62f + 0.38f * kotlin.math.abs(kotlin.math.sin(i * (0.17f + (seed % 7) * 0.013f) + (seed % 11)))
    val hh = (0.08f + e[i] * 0.92f * wob) * maxH
    val l = gap + i * (bw + gap)
    cv.drawRoundRect(l, base - hh, l + bw, base + hh, bw / 2f, bw / 2f, p)
  }
  p.color = Color.argb(240, 255, 255, 255)
  for (i in 0 until n) {
    if (e[i] < 0.56f) continue
    val wob = 0.62f + 0.38f * kotlin.math.abs(kotlin.math.sin(i * (0.17f + (seed % 7) * 0.013f) + (seed % 11)))
    val hh = (0.08f + e[i] * 0.92f * wob) * maxH
    val l = gap + i * (bw + gap)
    cv.drawRoundRect(l, base - hh, l + bw, base - hh + hh * 0.28f, bw / 2f, bw / 2f, p)
  }
  return bmp
}

private fun card(a: Activity, radius: Float = 28f, shadow: Float = 1f): FrameLayout {
  val f = FrameLayout(a)
  f.background = CardMat(radius, T.dark, shadow)
  return f
}

private fun hair(a: Activity): View {
  val v = View(a)
  v.setBackgroundColor(if (T.dark) Color.argb(34, 255, 255, 255) else Color.argb(26, 70, 84, 84))
  v.layoutParams = LinearLayout.LayoutParams(T.dp(1f), T.dp(26f)).apply { gravity = Gravity.CENTER_VERTICAL }
  return v
}

private fun label(a: Activity, txt: String, size: Float, color: Int, weight: Int = 400, centre: Boolean = false): android.widget.TextView {
  val t = W.tv(txt, size, color, weight)
  if (centre) t.gravity = Gravity.CENTER
  return t
}

private fun label1(a: Activity, txt: String, size: Float, color: Int, weight: Int = 400, centre: Boolean = false): android.widget.TextView {
  val t = W.tv1(txt, size, color, weight)
  if (centre) t.gravity = Gravity.CENTER
  return t
}

private fun title1(a: Activity, txt: String, size: Float, color: Int, weight: Int = 700, centre: Boolean = false): android.widget.TextView =
  label1(a, txt, size, color, weight, centre).apply { typeface = T.title(weight) }

internal fun titleTv(a: Activity, txt: CharSequence, size: Float, color: Int, weight: Int = 700): android.widget.TextView =
  W.tv1(txt, size, color, weight).apply { typeface = T.title(weight) }

private fun circleBtn(a: Activity, glyph: String, size: Float, dark: Boolean, tint: Int): FrameLayout {
  val box = FrameLayout(a)
  box.background = CardMat(size / 2f, dark, 0.5f)
  box.addView(Line.view(a, glyph, size * 0.42f, tint), FrameLayout.LayoutParams(T.dp(size * 0.42f), T.dp(size * 0.42f), Gravity.CENTER))
  box.layoutParams = LinearLayout.LayoutParams(T.dp(size), T.dp(size))
  return box
}

private fun sphereGlyph(a: Activity, glyph: String, sizeDp: Float, glyphDp: Float, black: Boolean = true): FrameLayout {
  val box = FrameLayout(a)
  box.addView(if (black) BlackSphere(sizeDp) else ChromeSphere(sizeDp, T.dark), FrameLayout.LayoutParams(-1, -1))
  box.addView(Line.view(a, glyph, glyphDp, if (black) Color.WHITE else Liquid.ink(T.dark)),
    FrameLayout.LayoutParams(T.dp(glyphDp), T.dp(glyphDp), Gravity.CENTER))
  box.layoutParams = LinearLayout.LayoutParams(T.dp(sizeDp), T.dp(sizeDp))
  return box
}

private fun chromeButton(a: Activity, text: String, w: Float, h: Float, onClick: () -> Unit = {}): FrameLayout {
  val box = FrameLayout(a)
  box.background = ChromeMat(h / 2f, T.dark)
  val t = label(a, text, 15.5f, if (T.dark) Color.rgb(238, 238, 240) else Color.rgb(38, 42, 44), 600, true)
  box.addView(t, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
  box.isClickable = true
  box.setOnClickListener { onClick() }
  box.layoutParams = LinearLayout.LayoutParams(T.dp(w), T.dp(h))
  return box
}

/**
 * A generated cover. Three compositions, spread across the library, so a shelf has rhythm:
 * typographic (big index, thin waveform strip), duotone (waveform inside a circle), and
 * waveform-led (the wave fills the plate). Monochrome; only the value changes between tracks.
 * Painted into a bitmap with a real gradient shader, so the ramp is smooth, not banded.
 */
/**
 * The cover for a track whose file carries no artwork.
 *
 * It used to be a dark field: a deep green or near-black ground with coloured light on it, which
 * read as a broken photograph next to the pale cards, and eight of them in a row read as a wall of
 * dark blocks. This is the alternative he asked for: the theme's own surface, one soft wash of the
 * track's colour so two tracks still differ, and a single mark. Calm, and it belongs on the page.
 */
internal fun cleanPlate(cv: Canvas, p: Paint, s: Song, idx: Int, w: Float, h: Float, dark: Boolean, strength: Float = 1f) {
  // the family's own colour, carried at a low strength: a pale tint in the light theme, a deep
  // one in the dark, so two tracks still look different without any of them going black
  fun mix(base: Int, over: Int, k: Float): Int = Color.rgb(
    (Color.red(base) + (Color.red(over) - Color.red(base)) * k).toInt().coerceIn(0, 255),
    (Color.green(base) + (Color.green(over) - Color.green(base)) * k).toInt().coerceIn(0, 255),
    (Color.blue(base) + (Color.blue(over) - Color.blue(base)) * k).toInt().coerceIn(0, 255))
  val pal0 = Cover.palettes[Cover.palIndex(s, idx)]
  // strength > 1 is the hero's own cover: the same family colour, carried far enough that the
  // card leads the page instead of reading as a pale wash
  val k1 = (if (dark) 0.26f else 0.16f) * strength
  val k2 = (if (dark) 0.16f else 0.30f) * strength
  val top = if (dark) mix(Color.rgb(0x1D, 0x21, 0x1F), pal0[1], k1.coerceAtMost(0.9f)) else mix(Color.rgb(0xFB, 0xFB, 0xF9), pal0[1], k1.coerceAtMost(0.9f))
  val bot = if (dark) mix(Color.rgb(0x15, 0x18, 0x17), pal0[1], k2.coerceAtMost(0.95f)) else mix(Color.rgb(0xF4, 0xF4, 0xF0), pal0[1], k2.coerceAtMost(0.95f))
  p.style = Paint.Style.FILL
  p.shader = android.graphics.LinearGradient(0f, 0f, 0f, h, top, bot, android.graphics.Shader.TileMode.CLAMP)
  cv.drawRect(0f, 0f, w, h, p)
  val rnd = java.util.Random(kotlin.math.abs(Lib.displayTitle(s).hashCode()).toLong() * 2654435761L + idx)
  p.shader = android.graphics.RadialGradient(
    w * (0.16f + rnd.nextFloat() * 0.68f), h * (0.14f + rnd.nextFloat() * 0.60f),
    minOf(w, h) * 0.95f,
    Cover.alpha(pal0[2], ((if (dark) 0.16f else 0.20f) * strength).coerceAtMost(0.55f)), Color.TRANSPARENT,
    android.graphics.Shader.TileMode.CLAMP)
  cv.drawRect(0f, 0f, w, h, p)
  p.shader = null
  noteMark(cv, p, w, h, if (dark) Color.argb(64, 255, 255, 255) else Color.argb(52, 0x2E, 0x34, 0x32))
}

/** One mark, drawn from primitives: a note, centred, at 30% of the tile. */
internal fun noteMark(cv: Canvas, p: Paint, w: Float, h: Float, color: Int) {
  val side = minOf(w, h)
  val cx = w / 2f
  val cy = h / 2f
  val headR = side * 0.115f
  val hx = cx - side * 0.045f
  val hy = cy + side * 0.145f
  p.style = Paint.Style.FILL
  p.color = color
  val save = cv.save()
  cv.rotate(-22f, hx, hy)
  cv.drawOval(android.graphics.RectF(hx - headR, hy - headR * 0.78f, hx + headR, hy + headR * 0.78f), p)
  cv.restoreToCount(save)
  val stemW = side * 0.032f
  cv.drawRect(hx + headR - stemW, cy - side * 0.30f, hx + headR, hy, p)
  val flag = android.graphics.Path()
  flag.moveTo(hx + headR, cy - side * 0.30f)
  flag.quadTo(hx + headR + side * 0.20f, cy - side * 0.21f, hx + headR + side * 0.10f, cy - side * 0.02f)
  flag.quadTo(hx + headR + side * 0.13f, cy - side * 0.17f, hx + headR, cy - side * 0.19f)
  flag.close()
  cv.drawPath(flag, p)
}

fun artPlate(s: Song, w: Int, h: Int, dark: Boolean = false, idx: Int = 0, kind: Int = -1, palIdx: Int = -1): Bitmap {
  // a cover is the same picture at the same shape every time it is asked for: one cache, one look
  val key = "p" + s.id + "-" + w + "x" + h + "-" + (if (dark) 1 else 0) + "-" + kind + "-" + palIdx
  Art.plate(key)?.let { return it }
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val cv = Canvas(bmp)
  val p = Paint(Paint.ANTI_ALIAS_FLAG)
  // the file's own cover first: a drawn one is what we show when the file has none, not the rule
  val real = try { Art.coverFor(s, maxOf(w, h)) } catch (t: Throwable) { null }
  if (real != null && real.width > 0 && real.height > 0) {
    val side = minOf(real.width, real.height)
    val sx = (real.width - side) / 2
    val sy = (real.height - side) / 2
    val src = android.graphics.Rect(sx, sy, sx + side, sy + side)
    val dst = android.graphics.Rect(0, 0, w, h)
    p.isFilterBitmap = true
    cv.drawBitmap(real, src, dst, p)
    Art.putPlate(key, bmp)
    return bmp
  }
  // no artwork on the file: the clean surface, the same one PlateView draws, so the placeholder
  // and the finished plate can never look like two different designs
  cleanPlate(cv, p, s, idx, w.toFloat(), h.toFloat(), dark, if (kind == 2) 2.6f else 1f)
  Art.putPlate(key, bmp)
  return bmp
}

/** The curated cover palettes: two field tones, a form tone and one accent, per family. */
object Cover {
  /** the palette a track lands on, before any neighbour de-duplication */
  // One track, one palette, on every screen: the position it happens to sit at no longer changes
  // how it looks, which is why the same song could be blue on Home and red in the queue.
  fun palIndex(s: Song, idx: Int): Int =
    kotlin.math.abs(Lib.displayTitle(s).hashCode() * 31 + s.albumId.toInt()) % palettes.size

  fun alpha(c: Int, a: Float): Int =
    Color.argb((255 * a).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

  val palettes: List<IntArray> = listOf(
    intArrayOf(Color.rgb(42, 26, 8), Color.rgb(138, 90, 24), Color.rgb(255, 192, 97), Color.rgb(200, 121, 31)),
    intArrayOf(Color.rgb(36, 6, 12), Color.rgb(122, 18, 38), Color.rgb(242, 85, 111), Color.rgb(168, 21, 47)),
    intArrayOf(Color.rgb(8, 24, 15), Color.rgb(16, 80, 47), Color.rgb(82, 217, 152), Color.rgb(23, 112, 63)),
    intArrayOf(Color.rgb(10, 12, 46), Color.rgb(34, 38, 126), Color.rgb(138, 150, 255), Color.rgb(48, 56, 176)),
    intArrayOf(Color.rgb(12, 20, 24), Color.rgb(36, 72, 92), Color.rgb(166, 214, 236), Color.rgb(47, 106, 134)),
    intArrayOf(Color.rgb(36, 12, 4), Color.rgb(138, 46, 12), Color.rgb(255, 138, 60), Color.rgb(184, 74, 18)),
    intArrayOf(Color.rgb(8, 8, 10), Color.rgb(38, 38, 44), Color.rgb(200, 200, 212), Color.rgb(58, 58, 68)),
    intArrayOf(Color.rgb(28, 6, 24), Color.rgb(94, 20, 80), Color.rgb(224, 112, 192), Color.rgb(138, 26, 110))
  )
}

/** Round the corners into the bitmap itself: a square bitmap over a rounded card shows its corners. */
fun roundBitmap(src: Bitmap, r: Float): Bitmap {
  val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
  val c = Canvas(out)
  val path = Path()
  path.addRoundRect(RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), r, r, Path.Direction.CW)
  c.clipPath(path)
  c.drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
  return out
}

/** A box that is always square: a cover thumbnail must not depend on how wide its cell turned out. */
internal class SquareBox(a: Activity, content: View) : FrameLayout(a) {
  init { addView(content, LayoutParams(-1, -1)) }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val side = MeasureSpec.getSize(widthMeasureSpec)
    super.onMeasure(MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY))
  }
}

internal fun artView(a: Activity, s: Song, w: Int, h: Int, radius: Float, dark: Boolean, idx: Int = 0, kind: Int = -1, palIdx: Int = -1): FrameLayout {
  val box = FrameLayout(a)
  box.background = CardMat(radius, dark, 0.6f, rim = false)
  // The drawn plate goes in first and costs nothing, so nothing on screen waits for a decode or a
  // drawing pass. The bitmap replaces it when the background pool is done with it.
  val drawn = PlateView(a, s, idx, kind, radius)
  box.addView(drawn, FrameLayout.LayoutParams(-1, -1))
  val iv = ImageView(a)
  // Visible from the start, with nothing in it: a view that is GONE while the parent is measured
  // gets no size, and a bitmap that arrives after layout would then be drawn into a 0x0 box - a
  // blank cover that never comes back. Empty and visible costs nothing and needs no layout pass.

  // The plate is built at the box's own shape, so it should fill the box exactly. CENTER_CROP
  // cropped it whenever the caller's pixel size and the laid-out box differed by a few pixels,
  // and the first thing a crop eats on a rounded plate is the rounding: that is the clipped
  // corner he saw. FIT_XY cannot crop, and it cannot distort a plate already built at this shape.
  iv.scaleType = ImageView.ScaleType.FIT_XY
  box.addView(iv, FrameLayout.LayoutParams(-1, -1))
  Art.plateAsync(s, w, h, dark, idx, kind, palIdx, T.dp(radius).toFloat()) { bmp ->
    iv.setImageBitmap(bmp)
    iv.visibility = View.VISIBLE
    drawn.visibility = View.GONE
  }
  return box
}

/**
 * The generated cover, drawn straight onto the view instead of baked into a bitmap: the instant
 * placeholder a cover shows while the real plate is being made, and the whole thumbnail for rows
 * whose file carries no artwork.
 */
internal class PlateView(
  private val act: Activity,
  private val song: Song,
  private val idx: Int,
  private val kind: Int,
  private val radius: Float
) : View(act) {
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  private val path = android.graphics.Path()

  override fun onDraw(cv: Canvas) {
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return
    val r = T.dp(radius).toFloat()
    path.reset()
    path.addRoundRect(android.graphics.RectF(0f, 0f, w, h), r, r, android.graphics.Path.Direction.CW)
    cv.save()
    cv.clipPath(path)
    cleanPlate(cv, p, song, idx, w, h, Soft.dark)
    cv.restore()
  }
}

/** The fade under the floating dock: no list sliver below it, and no hard edge on the page. */
internal fun bottomFade(act: Activity, root: FrameLayout) {
  val h = T.dp(48f)
  val v = object : View(act) {
    private val sh = LinearGradient(0f, 0f, 0f, h.toFloat(),
      intArrayOf(Color.TRANSPARENT, ground(T.dark), ground(T.dark)),
      floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    private val pt = Paint()
    override fun onDraw(c: Canvas) {
      pt.shader = sh
      c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), pt)
    }
  }
  root.addView(v, FrameLayout.LayoutParams(-1, h, Gravity.BOTTOM))
}


/** The primary action: flat, solid, confident. No gradient, no glow, no shadow. */
private fun solidButton(act: Activity, text: String, w: Float, h: Float): FrameLayout {
  val box = FrameLayout(act)
  val fill = View(act)
  fill.setBackgroundColor(if (T.dark) Color.rgb(244, 244, 246) else Color.rgb(20, 20, 23))
  val bg = android.graphics.drawable.GradientDrawable()
  bg.cornerRadius = T.dp(h / 2f).toFloat()
  bg.setColor(if (T.dark) Color.rgb(244, 244, 246) else Color.rgb(20, 20, 23))
  box.background = bg
  val t = label(act, text, 15f, if (T.dark) Color.rgb(14, 14, 16) else Color.WHITE, 700, true)
  box.addView(t, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
  return box
}

/** section header: bold title, chevron affordance, the whole row is the target */
private fun shelfHead(act: Activity, col: LinearLayout, title: String) {
  val head = W.row()
  head.gravity = Gravity.CENTER_VERTICAL
  head.setPadding(T.dp(20f), T.dp(14f), T.dp(16f), T.dp(10f))
  head.addView(title1(act, title, 21f, ink(T.dark), 700), W.lpW(1f, -2f))
  head.addView(label1(act, L.t("More", "المزيد"), 12.5f, ink2(T.dark), 600), LinearLayout.LayoutParams(-2, -2))
  head.addView(Line.view(act, Line.CHEVRON, 14f, ink2(T.dark), 2.0f).apply { if (T.rtl) rotation = 180f },
    LinearLayout.LayoutParams(T.dp(14f), T.dp(14f)).apply { marginStart = T.dp(2f) })
  col.addView(head, W.lp(-1f, -2f))
}

/** the featured card: landscape art with the chrome pill as the primary action */
private fun featured(act: Activity, col: LinearLayout, s: Song) {
  val c = card(act, 26f)
  val art = artView(act, s, 900, 460, 18f, T.dark, 0, 0)
  c.addView(art, FrameLayout.LayoutParams(-1, T.dp(176f)).apply { setMargins(T.dp(10f), T.dp(10f), T.dp(10f), 0) })
  val meta = W.row()
  meta.gravity = Gravity.CENTER_VERTICAL
  meta.setPadding(T.dp(18f), T.dp(14f), T.dp(16f), T.dp(18f))
  val mc = W.col()
  mc.addView(label1(act, L.t("PICK UP WHERE YOU LEFT OFF", "كمّل من حيث وقفت"), 11f, ink2(T.dark), 700), W.lp(-2f, -2f))
  mc.addView(label1(act, Lib.displayTitle(s), 16f, ink(T.dark), 700), W.lp(-2f, -2f, 0f, 3f, 0f, 0f))
  mc.addView(label1(act, Lib.subtitle(s) + " · " + W.fmt(s.dur), 12.5f, ink2(T.dark), 500), W.lp(-2f, -2f, 0f, 2f, 0f, 0f))
  meta.addView(mc, W.lpW(1f, -2f))
  meta.addView(solidButton(act, L.t("Play", "شغّل"), 104f, 44f), LinearLayout.LayoutParams(T.dp(104f), T.dp(44f)))
  c.addView(meta, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { topMargin = T.dp(176f + 10f) })
  col.addView(c, W.lp(-1f, 176f + 10f + 92f, 16f, 16f, 16f, 0f))
}

/** horizontal shelf of square cards */
private fun shelfCards(act: Activity, col: LinearLayout, title: String, songs: List<Song>, avoid: Int = -1) {
  shelfHead(act, col, title)
  val rail = W.row()
  rail.setPadding(T.dp(16f), 0, T.dp(16f), 0)
  var prev = -1
  songs.take(2).forEachIndexed { i, s ->
    val card = W.col()
    var pi = Cover.palIndex(s, i)
    while (pi == avoid || pi == prev) pi = (pi + 1) % Cover.palettes.size
    prev = pi
    val art = artView(act, s, 360, 360, 16f, T.dark, i, (i + 1) % 3, pi)
    val dur = label1(act, W.fmt(s.dur), 10.5f, Color.WHITE, 700)
    val chip = W.row()
    chip.background = CardMat(999f, true, 0f, rim = false)
    chip.setPadding(T.dp(7f), T.dp(2f), T.dp(7f), T.dp(2f))
    chip.addView(dur, LinearLayout.LayoutParams(-2, -2))
    art.addView(chip, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, T.dp(7f), T.dp(7f)) })
    card.addView(art, W.lp(142f, 142f))
    val t = titleTv(act, Lib.displayTitle(s), 15f, ink(T.dark), 600)
    t.maxLines = 1
    card.addView(t, W.lp(142f, -2f, 0f, 9f, 0f, 0f))
    card.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(142f, -2f, 0f, 2f, 0f, 0f))
    rail.addView(card, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = T.dp(14f) })
  }
  // the peeking card: artwork only, cut by the rail edge, so a shelf that continues never cuts a word
  val third = songs.getOrNull(2)
  if (third != null) {
    val win = FrameLayout(act)
    win.clipChildren = true
    var p3 = Cover.palIndex(third, 2)
    while (p3 == avoid || p3 == prev) p3 = (p3 + 1) % Cover.palettes.size
    val art = artView(act, third, 360, 360, 16f, T.dark, 2, 0, p3)
    val dur = label1(act, W.fmt(third.dur), 10.5f, Color.WHITE, 700)
    val chip = W.row()
    chip.background = CardMat(999f, true, 0f, rim = false)
    chip.setPadding(T.dp(7f), T.dp(2f), T.dp(7f), T.dp(2f))
    chip.addView(dur, LinearLayout.LayoutParams(-2, -2))
    art.addView(chip, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, T.dp(7f), T.dp(7f)) })
    win.addView(art, FrameLayout.LayoutParams(T.dp(142f), T.dp(142f)))
    rail.addView(win, LinearLayout.LayoutParams(T.dp(62f), T.dp(142f)))
  }
  val rs = android.widget.HorizontalScrollView(act)
  rs.isHorizontalScrollBarEnabled = false
  rs.clipToPadding = false
  rs.addView(rail)
  col.addView(rs, W.lp(-1f, -2f))
}

/** full-width rows: plate on the left, meta on the right */
private fun shelfRows(act: Activity, col: LinearLayout, title: String, songs: List<Song>) {
  shelfHead(act, col, title)
  val list = W.col()
  list.setPadding(T.dp(16f), 0, T.dp(16f), 0)
  songs.take(4).forEachIndexed { i, s ->
    val row = W.row()
    row.gravity = Gravity.CENTER_VERTICAL
    row.background = CardMat(18f, T.dark, 0.5f)
    row.setPadding(T.dp(9f), T.dp(9f), T.dp(16f), T.dp(9f))
    row.addView(artView(act, s, 200, 200, 12f, T.dark, i + 1, 2), LinearLayout.LayoutParams(T.dp(54f), T.dp(54f)).apply { marginEnd = T.dp(14f) })
    val c = W.col()
    c.addView(title1(act, Lib.displayTitle(s), 15f, ink(T.dark), 600), W.lp(-1f, -2f))
    c.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
    row.addView(c, W.lpW(1f, -2f))
    row.addView(label1(act, W.fmt(s.dur), 12.5f, ink3(T.dark), 500), LinearLayout.LayoutParams(-2, -2))
    list.addView(row, W.lp(-1f, -2f, 0f, 0f, 0f, 8f))
  }
  col.addView(list, W.lp(-1f, -2f))
}

/** compact rows: no artwork, just index, title, artist, duration */
private fun shelfCompact(act: Activity, col: LinearLayout, title: String, songs: List<Song>) {
  shelfHead(act, col, title)
  val list = W.col()
  list.setPadding(T.dp(20f), 0, T.dp(20f), 0)
  songs.take(5).forEachIndexed { i, s ->
    val row = W.row()
    row.gravity = Gravity.CENTER_VERTICAL
    row.setPadding(0, T.dp(10f), 0, T.dp(10f))
    row.addView(label1(act, (i + 1).toString().padStart(2, '0'), 12.5f, ink3(T.dark), 600), LinearLayout.LayoutParams(T.dp(28f), -2))
    val c = W.col()
    c.addView(title1(act, Lib.displayTitle(s), 15f, ink(T.dark), 600), W.lp(-1f, -2f))
    c.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
    row.addView(c, W.lpW(1f, -2f))
    row.addView(label1(act, W.fmt(s.dur), 12.5f, ink3(T.dark), 500), LinearLayout.LayoutParams(-2, -2))
    list.addView(row, W.lp(-1f, -2f))
    if (i < 4) {
      val hr = View(act)
      hr.setBackgroundColor(if (T.dark) Color.argb(30, 255, 255, 255) else Color.argb(28, 40, 48, 48))
      list.addView(hr, W.lp(-1f, 1f))
    }
  }
  col.addView(list, W.lp(-1f, -2f))
}

/** Home: YouTube Music structure, Chromify material, four different rhythms. */
/** The shell hooks the app sets: dock taps, and how far the system bar intrudes at the bottom. */
object HomeFilter {
  var on = 0

  /** Chip 2 is his playlists: the one he played from last, else the one he made last. */
  fun playlist(): Playlist? {
    val all = Store.playlists().filter { it.ids.isNotEmpty() }
    val last = Store.lastPlaylist
    return all.firstOrNull { it.id == last } ?: all.lastOrNull()
  }

  fun list(): List<Song> = when (on) {
    // chip 1 is play history, newest first. It used to sort by the date the file was added,
    // which is why its order looked arbitrary and disagreed with the shelf above it.
    1 -> Store.lasts().let { l ->
      Lib.sortedSongs().filter { (l[it.id] ?: 0L) > 0L }.sortedByDescending { l[it.id] ?: 0L }
    }
    2 -> playlist()?.ids?.mapNotNull { Lib.song(it) } ?: emptyList()
    // one read of the liked set, not one per song: with 3,300 tracks that was 3,300 reads
    3 -> Store.favs().let { f -> Lib.sortedSongs().filter { f.contains(it.id) } }
    else -> Lib.sortedSongs()
  }
}

object Shell {
  var onTab: ((Int) -> Unit)? = null
  /** Clears the kept tab screens, for content that changed under a screen that is already built. */
  var invalidateAll: (() -> Unit)? = null
  /** The open page's own live hook: rows that mark the playing track, controls that follow the
   *  player. Separate from liveUpdate so the dock and the page can both listen. */
  var listLive: (() -> Unit)? = null
  /** Where a picked cover image goes. Set before the picker opens, read when it returns. */
  var pickCoverKey: String? = null
  /** What the current screen wants to hear about when the player changes: the dock and its
   *  progress, not a reason to rebuild the page. Cleared when a screen is replaced. */
  var liveUpdate: (() -> Unit)? = null
  var bottomInset: Int = 0
  var topInset: Int = 0
}

fun liquidHome(act: Activity): View {
  val cur = Lib.songs.firstOrNull() ?: return W.col()
  T.useAccent(if (T.dark) Color.rgb(214, 214, 218) else Color.rgb(58, 58, 62))
  val root = FrameLayout(act)
  root.setBackgroundColor(ground(T.dark))
  root.addView(fieldView(act, Lib.displayTitle(cur), T.dark), FrameLayout.LayoutParams(-1, -1))

  val scroll = ScrollView(act)
  scroll.isFillViewport = true
  val col = W.col()
  scroll.addView(col, FrameLayout.LayoutParams(-1, -2))

  // docked top bar: wordmark, search, avatar
  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(20f), T.dp(16f), T.dp(16f), T.dp(10f))
  val word = titleTv(act, "Sawti", 25f, ink(T.dark), 700)
  word.letterSpacing = -0.025f
  bar.addView(word, W.lpW(1f, -2f))
  bar.addView(circleBtn(act, Line.SEARCH, 42f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)).apply { marginEnd = T.dp(8f) })
  val av = FrameLayout(act)
  av.addView(BlackSphere(42f), FrameLayout.LayoutParams(-1, -1))
  av.addView(label(act, "M", 15f, Color.WHITE, 700, true), FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
  bar.addView(av, LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)))
  col.addView(bar, W.lp(-1f, -2f))

  // filter chips: the active one is solid black with white text
  val chips = W.row()
  chips.setPadding(T.dp(16f), T.dp(6f), T.dp(16f), T.dp(4f))
  listOf(L.t("All", "الكل") to true, L.t("Recent", "حديث") to false,
    L.t("Playlists", "قوائم التشغيل") to false, L.t("Liked", "المفضلة") to false).forEach { (n, on) ->
    val pill = W.row()
    pill.gravity = Gravity.CENTER_VERTICAL
    pill.background = when {
      on && T.dark -> CardMat(999f, false, 0.5f)
      on -> CardMat(999f, true, 0.6f)
      else -> CardMat(999f, T.dark, 0.5f)
    }
    pill.setPadding(T.dp(16f), T.dp(9f), T.dp(16f), T.dp(9f))
    val chipInk = when { on && T.dark -> Color.rgb(16, 16, 18); on -> Color.WHITE; else -> ink2(T.dark) }
    pill.addView(label1(act, n, 12.5f, chipInk, if (on) 700 else 500),
      LinearLayout.LayoutParams(-2, -2))
    chips.addView(pill, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = T.dp(8f) })
  }
  val cs = android.widget.HorizontalScrollView(act)
  cs.isHorizontalScrollBarEnabled = false
  cs.addView(chips)
  col.addView(cs, W.lp(-1f, -2f))

  featured(act, col, cur)
  shelfCards(act, col, L.t("Recently played", "اتشغّلت قريب"), Lib.songs.drop(1).take(7), Cover.palIndex(cur, 0))
  shelfRows(act, col, L.t("Your recordings", "تسجيلاتك"), Lib.songs.drop(2).take(4))
  shelfCompact(act, col, L.t("Longest first", "الأطول"), Lib.songs.sortedByDescending { it.dur }.take(5))
  col.addView(W.space(1f, 215f))
  root.addView(scroll, FrameLayout.LayoutParams(-1, -1))

  // dock: the mini player and the nav are two separate floating objects over the page
  dockBar(act, root, cur, 0)
  return root
}

/** Now Playing: same material, docked top bar, artwork card, docked transport. */
fun liquidNow(act: Activity, s: Song): View {
  T.useAccent(if (T.dark) Color.rgb(214, 214, 218) else Color.rgb(58, 58, 62))
  val root = FrameLayout(act)
  root.setBackgroundColor(ground(T.dark))
  root.addView(fieldView(act, Lib.displayTitle(s), T.dark), FrameLayout.LayoutParams(-1, -1))
  val col = W.col()
  root.addView(col, FrameLayout.LayoutParams(-1, -1))

  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(16f), T.dp(14f), T.dp(16f), T.dp(6f))
  val closeBtn = circleBtn(act, Line.DOWN, 42f, T.dark, ink(T.dark))
  closeBtn.isClickable = true
  closeBtn.setOnClickListener { act.finish() }
  bar.addView(closeBtn, LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)))
  val tc = W.col()
  tc.gravity = Gravity.CENTER
  tc.addView(label1(act, L.t("PLAYING FROM SAWTI", "بيشتغل من صوتي"), 10f, ink2(T.dark), 600, true), W.lp(-1f, -2f))
  bar.addView(tc, W.lpW(1f, -2f))
  bar.addView(circleBtn(act, Line.MORE, 42f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)))
  col.addView(bar, W.lp(-1f, -2f))

  // the cover is the player's face: the track's own palette, so the expanded view matches the shelf
  val dm = act.resources.displayMetrics
  val artWpx = dm.widthPixels - T.dp(76f)
  val artHpx = (artWpx * 1.32f).toInt()
  val artBox = FrameLayout(act)
  artBox.addView(artView(act, s, artWpx, artHpx, 26f, T.dark), FrameLayout.LayoutParams(-1, -1))
  col.addView(artBox, LinearLayout.LayoutParams(-1, 0, 1f).apply {
    setMargins(T.dp(38f), T.dp(20f), T.dp(38f), 0)
  })

  val tr = W.row()
  tr.gravity = Gravity.CENTER_VERTICAL
  tr.setPadding(T.dp(30f), T.dp(22f), T.dp(24f), T.dp(2f))
  val tc2 = W.col()
  val t = titleTv(act, Lib.displayTitle(s), 24f, ink(T.dark), 700)
  t.letterSpacing = -0.02f
  t.maxLines = 1
  tc2.addView(t, W.lp(-1f, -2f))
  tc2.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 4f, 0f, 0f))
  tr.addView(tc2, W.lpW(1f, -2f))
  tr.addView(circleBtn(act, Line.HEART, 42f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)))
  col.addView(tr, W.lp(-1f, -2f))

  // scrubber: the only metal below the sphere is the knob
  val prog = FrameLayout(act)
  val track = View(act)
  track.background = CardMat(999f, T.dark, 0f)
  track.tag = "track"
  prog.addView(track, FrameLayout.LayoutParams(-1, T.dp(4f), Gravity.CENTER_VERTICAL))
  val fill = View(act)
  fill.background = ChromeMat(2f, T.dark)
  fill.tag = "fill"
  prog.addView(fill, FrameLayout.LayoutParams(T.dp(150f), T.dp(4f), Gravity.CENTER_VERTICAL or Gravity.START))
  val kn = FrameLayout(act)
  kn.addView(ChromeSphere(18f, T.dark), FrameLayout.LayoutParams(-1, -1))
  kn.tag = "knob"
  prog.addView(kn, FrameLayout.LayoutParams(T.dp(18f), T.dp(18f), Gravity.CENTER_VERTICAL or Gravity.START).apply { marginStart = T.dp(141f) })
  prog.setOnTouchListener { v, e ->
    if (e.actionMasked == android.view.MotionEvent.ACTION_UP || e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
      val f = if (T.rtl) 1f - e.x / v.width.coerceAtLeast(1) else e.x / v.width.coerceAtLeast(1)
      Engine.seekFrac(f.coerceIn(0f, 1f))
    }
    true
  }
  col.addView(prog, W.lp(-1f, 20f, 34f, 16f, 34f, 0f))

  val times = W.row()
  times.setPadding(T.dp(34f), T.dp(9f), T.dp(34f), T.dp(4f))
  val posTv = label(act, W.fmt(Engine.position()), 11.5f, ink3(T.dark), 500)
  posTv.tag = "pos"
  times.addView(posTv, W.lpW(1f, -2f))
  val durTv = label(act, W.fmt(if (Engine.duration() > 0) Engine.duration() else s.dur), 11.5f, ink3(T.dark), 500)
  durTv.tag = "dur"
  times.addView(durTv, LinearLayout.LayoutParams(-2, -2))
  col.addView(times)

  // the same single floating dock as Home: secondary actions, hairline, transport
  val dock = W.col()
  dock.background = CardMat(34f, T.dark, 3.2f)
  val acts = W.row()
  acts.gravity = Gravity.CENTER
  acts.setPadding(T.dp(8f), T.dp(12f), T.dp(8f), T.dp(4f))
  listOf(Line.LYRICS to L.t("Lyrics", "الكلمات"), Line.QUEUE to L.t("Queue", "القائمة"),
    Line.EQ to L.t("Equalizer", "المعادل"), Line.SLEEP to L.t("Sleep", "النوم")).forEach { (g, n) ->
    val cell = W.col()
    cell.gravity = Gravity.CENTER
    cell.addView(Line.view(act, g, 21f, ink2(T.dark), 1.8f), LinearLayout.LayoutParams(T.dp(21f), T.dp(21f)))
    cell.addView(label(act, n, 10.5f, ink2(T.dark), 600, true), W.lp(-1f, -2f, 0f, 6f, 0f, 0f))
    acts.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
  }
  dock.addView(acts, W.lp(-1f, -2f))

  val hair = View(act)
  hair.setBackgroundColor(if (T.dark) Color.argb(40, 255, 255, 255) else Color.argb(30, 40, 48, 48))
  dock.addView(hair, W.lp(-1f, 1f))

  val ctl = W.row()
  ctl.gravity = Gravity.CENTER_VERTICAL
  ctl.setPadding(T.dp(12f), T.dp(10f), T.dp(12f), T.dp(12f))
  ctl.addView(circleBtn(act, Line.SHUFFLE, 44f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)))
  val mid = W.row()
  mid.gravity = Gravity.CENTER
  val prevBtn = circleBtn(act, Line.PREV, 50f, T.dark, ink(T.dark))
  prevBtn.isClickable = true
  prevBtn.setOnClickListener { Engine.prev() }
  mid.addView(prevBtn, LinearLayout.LayoutParams(T.dp(50f), T.dp(50f)).apply { marginEnd = T.dp(14f) })
  val playBtn = sphereGlyph(act, if (Engine.playing()) Line.PAUSE else Line.PLAY, 68f, 26f)
  playBtn.isClickable = true
  playBtn.setOnClickListener { Engine.toggle() }
  mid.addView(playBtn, LinearLayout.LayoutParams(T.dp(68f), T.dp(68f)))
  val nextBtn = circleBtn(act, Line.NEXT, 50f, T.dark, ink(T.dark))
  nextBtn.isClickable = true
  nextBtn.setOnClickListener { Engine.next() }
  mid.addView(nextBtn, LinearLayout.LayoutParams(T.dp(50f), T.dp(50f)).apply { marginStart = T.dp(14f) })
  ctl.addView(mid, W.lpW(1f, -2f))
  ctl.addView(circleBtn(act, Line.REPEAT, 44f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)))
  dock.addView(ctl, W.lp(-1f, -2f))

  col.addView(W.space(1f, 196f))
  bottomFade(act, root)
  val dlp = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
  dlp.setMargins(T.dp(16f), 0, T.dp(16f), T.dp(16f))
  root.addView(dock, dlp)
  return root
}

/** The materials sheet: one of each primitive, big, so the metal can be judged on its own. */
fun materials(act: Activity): View {
  val root = FrameLayout(act)
  root.setBackgroundColor(ground(T.dark))
  root.addView(fieldView(act, "materials", T.dark), FrameLayout.LayoutParams(-1, -1))
  val col = W.col()
  col.gravity = Gravity.CENTER_HORIZONTAL
  col.setPadding(T.dp(24f), T.dp(28f), T.dp(24f), T.dp(28f))
  root.addView(col, FrameLayout.LayoutParams(-1, -2))

  col.addView(label(act, "Chrome UI elements", 12f, ink2(T.dark), 500, true), W.lp(-1f, -2f, 0f, 0f, 0f, 22f))

  // grouped pill: black sphere, name tile, sparkle, arrow
  val head = W.row()
  head.gravity = Gravity.CENTER_VERTICAL
  head.background = CardMat(999f, T.dark, 1.2f)
  head.setPadding(T.dp(10f), T.dp(10f), T.dp(10f), T.dp(10f))
  head.addView(sphereGlyph(act, Line.STAR, 52f, 22f), LinearLayout.LayoutParams(T.dp(52f), T.dp(52f)))
  head.addView(hair(act))
  head.addView(circleBtn(act, Line.SHUFFLE, 52f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(52f), T.dp(52f)).apply { marginStart = T.dp(8f) })
  head.addView(hair(act))
  head.addView(circleBtn(act, Line.SEARCH, 52f, T.dark, ink(T.dark)), LinearLayout.LayoutParams(T.dp(52f), T.dp(52f)).apply { marginStart = T.dp(8f) })
  col.addView(head, LinearLayout.LayoutParams(-2, -2))

  col.addView(W.space(1f, 26f))
  val row2 = W.row()
  row2.gravity = Gravity.CENTER_VERTICAL
  row2.addView(BlackSphere(64f), LinearLayout.LayoutParams(T.dp(64f), T.dp(64f)))
  row2.addView(W.space(1f, 1f).apply { layoutParams = LinearLayout.LayoutParams(T.dp(22f), T.dp(1f)) })
  row2.addView(ChromeSphere(64f, T.dark), LinearLayout.LayoutParams(T.dp(64f), T.dp(64f)))
  col.addView(row2, LinearLayout.LayoutParams(-2, -2))

  col.addView(W.space(1f, 26f))
  val c1 = FrameLayout(act)
  c1.background = ChromeMat(42f, T.dark)
  c1.addView(label(act, "Generate", 17f, if (T.dark) Color.rgb(238, 238, 240) else Color.rgb(38, 42, 44), 600, true), FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
  col.addView(c1, W.lp(300f, 84f, 0f, 0f, 0f, 26f))

  // light card
  val card1 = FrameLayout(act)
  card1.background = CardMat(28f, T.dark, 1f)
  col.addView(card1, W.lp(300f, 150f, 0f, 0f, 0f, 20f))

  // dark plate
  val p1 = FrameLayout(act)
  p1.background = PlateMat(22f, T.dark)
  col.addView(p1, W.lp(300f, 150f))
  return root
}

/** keeps the artwork square: height follows the measured width */
class SquareFrame(a: Activity) : FrameLayout(a) {
  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    super.onMeasure(widthMeasureSpec, widthMeasureSpec)
  }
}

// ---------------------------------------------------------------- shared dock

/** mini player over the labelled nav; tab 0..3 is the active destination */
private fun dockBar(act: Activity, root: FrameLayout, cur: Song?, tab: Int) {
  val stack = W.col()
  stack.background = CardMat(34f, T.dark, 3.2f)
  if (cur != null) {
    val miniCol = W.col()
    val progRow = FrameLayout(act)
    val trackBg = View(act)
    trackBg.background = CardMat(999f, T.dark, 0f)
    progRow.addView(trackBg, FrameLayout.LayoutParams(-1, T.dp(3f)))
    val fillBar = View(act)
    fillBar.background = ChromeMat(1.5f, T.dark)
    progRow.addView(fillBar, FrameLayout.LayoutParams(T.dp(168f), T.dp(3f)))
    val mini = W.row()
    mini.gravity = Gravity.CENTER_VERTICAL
    mini.setPadding(T.dp(12f), T.dp(14f), T.dp(12f), T.dp(6f))
    mini.isClickable = true
    mini.setOnClickListener { Shell.onTab?.invoke(-1) }
    mini.addView(artView(act, cur, 160, 160, 12f, T.dark, 0, 2),
      LinearLayout.LayoutParams(T.dp(46f), T.dp(46f)).apply { marginEnd = T.dp(12f) })
    val mt = W.col()
    mt.addView(label1(act, Lib.displayTitle(cur), 14.5f, ink(T.dark), 600), W.lp(-1f, -2f))
    mt.addView(label1(act, Lib.subtitle(cur), 12f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 1f, 0f, 0f))
    mini.addView(mt, W.lpW(1f, -2f))
    mini.addView(sphereGlyph(act, if (Engine.playing()) Line.PAUSE else Line.PLAY, 46f, 18f),
      LinearLayout.LayoutParams(T.dp(46f), T.dp(46f)).apply { marginEnd = T.dp(10f) })
    mini.addView(Line.view(act, Line.NEXT, 24f, ink(T.dark), 2.2f), LinearLayout.LayoutParams(T.dp(24f), T.dp(24f)))
    miniCol.addView(mini, W.lp(-1f, -2f))
    miniCol.addView(progRow, W.lp(-1f, 3f, 26f, 0f, 26f, 10f))
    stack.addView(miniCol, W.lp(-1f, -2f))
    val hair = View(act)
    hair.setBackgroundColor(if (T.dark) Color.argb(40, 255, 255, 255) else Color.argb(30, 40, 48, 48))
    stack.addView(hair, W.lp(-1f, 1f))
  }

  val nav = W.row()
  nav.gravity = Gravity.CENTER_VERTICAL
  nav.setPadding(T.dp(10f), T.dp(10f), T.dp(10f), T.dp(12f))
  listOf(Line.HOME to 0, Line.LIBRARY to 1, Line.SEARCH to 2, Line.SETTINGS to 3).forEach { (g, i) ->
    val cell = W.col()
    cell.gravity = Gravity.CENTER
    cell.isClickable = true
    cell.setOnClickListener { Shell.onTab?.invoke(i) }
    val on = i == tab
    val off = if (T.dark) ink2(T.dark) else ink3(T.dark)
    cell.addView(Line.view(act, g, 26f, if (on) ink(T.dark) else off, if (on) 2.6f else 2.2f, on),
      LinearLayout.LayoutParams(T.dp(26f), T.dp(26f)))
    cell.addView(label1(act, listOf(L.t("Home", "الرئيسية"), L.t("Library", "المكتبة"), L.t("Search", "بحث"), L.t("Settings", "الإعدادات"))[i],
      11.5f, if (on) ink(T.dark) else off, if (on) 700 else 600, true), W.lp(-1f, -2f, 0f, 6f, 0f, 0f))
    nav.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
  }
  stack.addView(nav, W.lp(-1f, -2f))
  bottomFade(act, root)
  val dlp = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
  dlp.setMargins(T.dp(16f), 0, T.dp(16f), T.dp(16f) + Shell.bottomInset)
  root.addView(stack, dlp)
}

/** the docked wordmark bar: title on the leading edge, round actions on the trailing edge */
private fun topBar(act: Activity, col: LinearLayout, title: String, actions: List<String>) {
  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(20f), T.dp(16f), T.dp(16f), T.dp(10f))
  val word = W.tv1(title, 24f, ink(T.dark), 700)
  word.letterSpacing = -0.025f
  bar.addView(word, W.lpW(1f, -2f))
  actions.forEachIndexed { i, g ->
    bar.addView(circleBtn(act, g, 42f, T.dark, ink(T.dark)),
      LinearLayout.LayoutParams(T.dp(42f), T.dp(42f)).apply { if (i < actions.size - 1) marginEnd = T.dp(8f) })
  }
  col.addView(bar, W.lp(-1f, -2f))
}

/** filter chips: solid black when active, a white card when not */
private fun chips(act: Activity, col: LinearLayout, labels: List<String>, active: Int) {
  val row = W.row()
  row.setPadding(T.dp(16f), T.dp(6f), T.dp(16f), T.dp(4f))
  labels.forEachIndexed { i, n ->
    val on = i == active
    val pill = W.row()
    pill.gravity = Gravity.CENTER_VERTICAL
    pill.background = if (on) CardMat(999f, true, 0.6f) else CardMat(999f, T.dark, 0.5f)
    pill.setPadding(T.dp(16f), T.dp(9f), T.dp(16f), T.dp(9f))
    pill.addView(label1(act, n, 12.5f, if (on) Color.WHITE else ink2(T.dark), if (on) 700 else 500),
      LinearLayout.LayoutParams(-2, -2))
    row.addView(pill, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = T.dp(8f) })
  }
  val cs = android.widget.HorizontalScrollView(act)
  cs.isHorizontalScrollBarEnabled = false
  cs.addView(row)
  col.addView(cs, W.lp(-1f, -2f))
}

private fun scroller(act: Activity, root: FrameLayout): LinearLayout {
  val scroll = ScrollView(act)
  scroll.isFillViewport = true
  val col = W.col()
  scroll.addView(col, FrameLayout.LayoutParams(-1, -2))
  root.addView(scroll, FrameLayout.LayoutParams(-1, -1))
  return col
}

private fun base(act: Activity, seed: String): FrameLayout {
  T.useAccent(if (T.dark) Color.rgb(214, 214, 218) else Color.rgb(58, 58, 62))
  val root = FrameLayout(act)
  root.setBackgroundColor(ground(T.dark))
  root.addView(fieldView(act, seed, T.dark), FrameLayout.LayoutParams(-1, -1))
  return root
}

// ---------------------------------------------------------------- states

private fun resultsLabel(n: Int): String =
  if (L.ar) (if (n == 1) "نتيجة واحدة" else "$n نتيجة") else (if (n == 1) "1 result" else "$n results")

private fun tracksLabel(n: Int): String =
  if (L.ar) (if (n == 1) "مقطع واحد" else "$n مقاطع") else (if (n == 1) "1 track" else "$n tracks")

/** One state, centred: a glyph, a title, a line of body. */
private fun stateBlock(act: Activity, col: LinearLayout, glyph: String, title: String, body: String, h: Float = 340f) {
  val box = W.col()
  box.setPadding(T.dp(34f), T.dp(46f), T.dp(34f), T.dp(20f))
  box.addView(Line.view(act, glyph, 34f, ink3(T.dark), 1.7f),
    W.lp(34f, 34f).apply { gravity = Gravity.CENTER_HORIZONTAL })
  val t = title1(act, title, 19f, ink(T.dark), 700)
  t.gravity = Gravity.CENTER
  box.addView(t, W.lp(-1f, -2f, 0f, 16f, 0f, 0f))
  val bodyTv = W.tv(body, 13.5f, ink2(T.dark), 500)
  bodyTv.gravity = Gravity.CENTER
  bodyTv.maxLines = 4
  box.addView(bodyTv, W.lp(-1f, -2f, 0f, 8f, 0f, 0f))
  col.addView(box, W.lp(-1f, h))
}

/** The library is still being read: a real state, not a blank screen. */
fun liquidLoading(act: Activity): View {
  val root = base(act, "loading")
  val col = scroller(act, root)
  topBar(act, col, "Sawti", listOf())
  stateBlock(act, col, Line.LIBRARY, L.t("Reading your music", "بنجهّز مزيكتك"),
    L.t("Looking through the audio files on this phone.", "بندور على ملفات الصوت على الموبايل."))
  dockBar(act, root, null, 0)
  return root
}

/** Something failed: say what, and give one way forward. */
fun liquidError(act: Activity, detail: String): View {
  val root = base(act, "error")
  val col = scroller(act, root)
  topBar(act, col, "Sawti", listOf())
  stateBlock(act, col, Line.MORE, L.t("Something went wrong", "حصلت مشكلة"), detail.take(160), 300f)
  val btn = solidButton(act, L.t("Try again", "حاول تاني"), 160f, 46f)
  btn.isClickable = true
  btn.setOnClickListener { Shell.onTab?.invoke(-2) }
  col.addView(btn, W.lp(160f, 46f, 34f, 0f, 0f, 0f).apply { gravity = Gravity.CENTER_HORIZONTAL })
  dockBar(act, root, null, 0)
  return root
}

// ---------------------------------------------------------------- library

/** Library: filter chips, a folder grid, then every recording as a row. */
fun liquidLibrary(act: Activity): View {
  val cur = Lib.songs.firstOrNull()
  val root = base(act, "library")
  val col = scroller(act, root)
  topBar(act, col, L.t("Library", "المكتبة"), listOf(Line.SEARCH))
  chips(act, col, listOf(L.t("All songs", "كل الأغاني"), L.t("Folders", "المجلدات"),
    L.t("Albums", "الألبومات"), L.t("Artists", "الفنانون")), 0)

  val songs = Lib.sortedSongs()
  if (songs.isEmpty()) {
    stateBlock(act, col, Line.LIBRARY, L.t("Nothing here yet", "مفيش حاجة لسه"),
      L.t("No audio files were found on this phone. Record something, or move music onto it, then reopen Sawti.",
        "مفيش ملفات صوت على الموبايل. سجّل حاجة أو انقل مزيكتك عليه وبعدين افتح صوتي تاني."))
    col.addView(W.space(1f, 196f))
    dockBar(act, root, cur, 1)
    return root
  }
  // folder grid: two columns, each a cover plus a count
  val folders = Lib.folders.take(4)
  if (folders.isNotEmpty()) {
    val g = W.col()
    g.setPadding(T.dp(20f), T.dp(10f), T.dp(20f), 0)
    folders.chunked(2).forEachIndexed { ri, pair ->
      val r = W.row()
      pair.forEachIndexed { ci, f ->
        val cell = card(act, 20f)
        val inner = W.col()
        inner.setPadding(T.dp(10f), T.dp(10f), T.dp(10f), T.dp(12f))
        val first = Lib.songsIn(f.path).firstOrNull()
        if (first != null) inner.addView(artView(act, first, 300, 300, 12f, T.dark, ri * 2 + ci, 1), W.lp(-1f, 104f))
        inner.addView(label1(act, f.name, 14f, ink(T.dark), 600), W.lp(-1f, -2f, 0f, 9f, 0f, 0f))
        inner.addView(label1(act, tracksLabel(Lib.songsIn(f.path).size),
          12f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
        cell.addView(inner, FrameLayout.LayoutParams(-1, -2))
        r.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply {
          if (ci == 0) marginEnd = T.dp(12f)
        })
      }
      g.addView(r, W.lp(-1f, -2f, 0f, if (ri == 0) 0f else 12f, 0f, 0f))
    }
    col.addView(g, W.lp(-1f, -2f))
  }

  // every recording, numbered
  shelfHead(act, col, L.t("All recordings", "كل التسجيلات"))
  val list = W.col()
  list.setPadding(T.dp(20f), 0, T.dp(20f), 0)
  songs.take(80).forEachIndexed { i, s ->
    val row = W.row()
    row.gravity = Gravity.CENTER_VERTICAL
    row.setPadding(0, T.dp(11f), 0, T.dp(11f))
    row.addView(artView(act, s, 120, 120, 10f, T.dark, i, (i + 1) % 3),
      LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)).apply { marginEnd = T.dp(14f) })
    val c = W.col()
    c.addView(title1(act, Lib.displayTitle(s), 15f, ink(T.dark), 600), W.lp(-1f, -2f))
    c.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
    row.addView(c, W.lpW(1f, -2f))
    row.addView(label1(act, W.fmt(s.dur), 12.5f, ink3(T.dark), 500), LinearLayout.LayoutParams(-2, -2))
    list.addView(row, W.lp(-1f, -2f))
    if (i < songs.size - 1) {
      val hr = View(act)
      hr.setBackgroundColor(if (T.dark) Color.argb(30, 255, 255, 255) else Color.argb(28, 40, 48, 48))
      list.addView(hr, W.lp(-1f, 1f))
    }
  }
  col.addView(list, W.lp(-1f, -2f))
  col.addView(W.space(1f, 196f))
  dockBar(act, root, cur, 1)
  return root
}

// ---------------------------------------------------------------- search

/** Search: a real field, recent queries as chips, and results as rows. */
fun liquidSearch(act: Activity, query: String = ""): View {
  val cur = Lib.songs.firstOrNull()
  val root = base(act, "search")
  val col = scroller(act, root)

  val bar = W.row()
  bar.gravity = Gravity.CENTER_VERTICAL
  bar.setPadding(T.dp(20f), T.dp(22f), T.dp(20f), T.dp(6f))
  val field = W.row()
  field.gravity = Gravity.CENTER_VERTICAL
  field.background = CardMat(999f, T.dark, 1.0f)
  field.setPadding(T.dp(16f), 0, T.dp(16f), 0)
  field.addView(Line.view(act, Line.SEARCH, 20f, ink2(T.dark), 1.9f),
    LinearLayout.LayoutParams(T.dp(20f), T.dp(20f)).apply { marginEnd = T.dp(10f) })
  val hint = if (query.isEmpty()) L.t("Songs, artists, folders", "أغاني، فنانين، مجلدات") else query
  field.addView(label1(act, hint, 14f, if (query.isEmpty()) ink3(T.dark) else ink(T.dark), 500), W.lpW(1f, -2f))
  bar.addView(field, W.lpW(1f, -2f))
  col.addView(bar, W.lp(-1f, -2f))

  if (query.isEmpty()) {
    shelfHead(act, col, L.t("Recent searches", "أحدث عمليات البحث"))
    chips(act, col, listOf(L.t("WhatsApp Audio", "واتساب"), L.t("ليل", "ليل"),
      L.t("مسار إجباري", "مسار إجباري"), L.t("طويل", "طويل")), -1)
    shelfCards(act, col, L.t("Browse by folder", "تصفح بالمجلد"), Lib.songs.take(6))
  } else {
    val hits = Lib.search(query).songs
    if (hits.isNotEmpty()) shelfHead(act, col, resultsLabel(hits.size))
    if (hits.isEmpty()) {
      stateBlock(act, col, Line.SEARCH, L.t("No results", "مفيش نتايج"),
        L.t("Nothing matches \"$query\". Try a shorter word, or a folder name.", "مفيش حاجة اسمها \"$query\". جرّب كلمة أقصر أو اسم مجلد."))
    }
    val list = W.col()
    list.setPadding(T.dp(20f), 0, T.dp(20f), 0)
    hits.take(12).forEachIndexed { i, s ->
      val row = W.row()
      row.gravity = Gravity.CENTER_VERTICAL
      row.setPadding(0, T.dp(11f), 0, T.dp(11f))
      row.addView(artView(act, s, 120, 120, 10f, T.dark, i, (i + 2) % 3),
        LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)).apply { marginEnd = T.dp(14f) })
      val c = W.col()
      c.addView(title1(act, Lib.displayTitle(s), 15f, ink(T.dark), 600), W.lp(-1f, -2f))
      c.addView(label1(act, Lib.subtitle(s), 12.5f, ink2(T.dark), 500), W.lp(-1f, -2f, 0f, 2f, 0f, 0f))
      row.addView(c, W.lpW(1f, -2f))
      row.addView(label1(act, W.fmt(s.dur), 12.5f, ink3(T.dark), 500), LinearLayout.LayoutParams(-2, -2))
      list.addView(row, W.lp(-1f, -2f))
    }
    col.addView(list, W.lp(-1f, -2f))
  }
  col.addView(W.space(1f, 160f))
  dockBar(act, root, cur, 2)
  return root
}

// ---------------------------------------------------------------- settings

private fun settingRow(act: Activity, label: String, value: String, first: Boolean, last: Boolean): View {
  val row = W.row()
  row.gravity = Gravity.CENTER_VERTICAL
  row.setPadding(T.dp(16f), T.dp(15f), T.dp(14f), T.dp(15f))
  row.addView(label1(act, label, 15f, ink(T.dark), 500), W.lpW(1f, -2f))
  if (value.isNotEmpty()) row.addView(label1(act, value, 13f, ink2(T.dark), 500),
    LinearLayout.LayoutParams(-2, -2).apply { marginEnd = T.dp(6f) })
  row.addView(Line.view(act, Line.CHEVRON, 13f, ink3(T.dark), 1.9f).apply { if (T.rtl) rotation = 180f },
    LinearLayout.LayoutParams(T.dp(13f), T.dp(13f)))
  val wrap = W.col()
  wrap.addView(row, W.lp(-1f, -2f))
  if (!last) {
    val hr = View(act)
    hr.setBackgroundColor(if (T.dark) Color.argb(30, 255, 255, 255) else Color.argb(26, 40, 48, 48))
    wrap.addView(hr, W.lp(-1f, 1f).apply { leftMargin = T.dp(16f) })
  }
  return wrap
}

private fun settingGroup(act: Activity, col: LinearLayout, title: String, rows: List<Pair<String, String>>) {
  val t = label1(act, title, 12.5f, ink2(T.dark), 700)
  t.letterSpacing = 0.06f
  col.addView(t, W.lp(-1f, -2f, 22f, 22f, 20f, 8f))
  val c = card(act, 22f)
  val inner = W.col()
  rows.forEachIndexed { i, (l, v) ->
    inner.addView(settingRow(act, l, v, i == 0, i == rows.size - 1), W.lp(-1f, -2f))
  }
  c.addView(inner, FrameLayout.LayoutParams(-1, -2))
  val wrap = W.col()
  wrap.setPadding(T.dp(20f), 0, T.dp(20f), 0)
  wrap.addView(c, W.lp(-1f, -2f))
  col.addView(wrap, W.lp(-1f, -2f))
}

/** Settings: grouped cards, one line per decision, values on the trailing edge. */
fun liquidSettings(act: Activity): View {
  val cur = Lib.songs.firstOrNull()
  val root = base(act, "settings")
  val col = scroller(act, root)
  topBar(act, col, L.t("Settings", "الإعدادات"), listOf())
  settingGroup(act, col, L.t("APPEARANCE", "المظهر"), listOf(
    L.t("Theme", "السمة") to L.t("Dark", "داكن"),
    L.t("Language", "اللغة") to L.t("English", "العربية"),
    L.t("Accent", "لون التمييز") to L.t("Silver", "فضي")))
  settingGroup(act, col, L.t("PLAYBACK", "التشغيل"), listOf(
    L.t("Equalizer", "المعادل") to L.t("Flat", "مسطح"),
    L.t("Crossfade", "الانتقال") to L.t("Off", "إيقاف"),
    L.t("Gapless", "بدون فجوات") to L.t("On", "تشغيل"),
    L.t("Sleep timer", "مؤقت النوم") to L.t("Off", "إيقاف")))
  settingGroup(act, col, L.t("LIBRARY", "المكتبة"), listOf(
    L.t("Folders to scan", "مجلدات البحث") to "1",
    L.t("Rescan", "إعادة الفحص") to "",
    L.t("Sort order", "الترتيب") to L.t("Title", "العنوان")))
  val vn = try {
    val pi = act.packageManager.getPackageInfo(act.packageName, 0)
    (pi.versionName ?: "") + " (" + pi.versionCode + ")"
  } catch (t: Throwable) { "" }
  settingGroup(act, col, L.t("ABOUT", "حول"), listOf(
    L.t("Version", "الإصدار") to if (vn.isBlank()) "1.0.5 (6)" else vn,
    L.t("Source", "المصدر") to ""))
  col.addView(W.space(1f, 212f))
  dockBar(act, root, cur, 3)
  return root
}

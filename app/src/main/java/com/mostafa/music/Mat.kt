package com.mostafa.music

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * Every material is painted into a cached bitmap at its own size, then blitted once per frame.
 * Fills are drawn as horizontal bands clipped to the shape: a band is a solid rectangle, so what the
 * harness renders is exactly what ships, and the gradient is exact rather than approximate.
 */
abstract class Mat(var radiusDp: Float, var d: Boolean, var shadow: Float) : Drawable() {
  private val blit = Paint(Paint.ANTI_ALIAS_FLAG)

  /** Materials that paint only solid fills and strokes draw straight onto the canvas: no bitmap,
   *  so a full-screen card cannot allocate megabytes of heap just to be drawn. */
  open fun direct(): Boolean = false

  override fun draw(cv: Canvas) {
    val b = bounds
    val w = b.width(); val h = b.height()
    if (w <= 0 || h <= 0) return
    if (direct()) {
      val save = cv.save()
      cv.translate(b.left.toFloat(), b.top.toFloat())
      try { paint(cv, w.toFloat(), h.toFloat()) } catch (t: Throwable) { }
      cv.restoreToCount(save)
      return
    }
    val pad = T.dp(if (shadow > 0f) 30f * shadow else 0f)
    val key = name() + "|" + w + "|" + h + "|" + radiusDp + "|" + d + "|" + shadow
    var bmp = cache[key]
    if (bmp == null) {
      bmp = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
      val c2 = Canvas(bmp)
      c2.translate(pad.toFloat(), pad.toFloat())
      try { paint(c2, w.toFloat(), h.toFloat()) } catch (t: Throwable) { }
      if (cache.size > 48) cache.clear()
      cache[key] = bmp
    }
    blit.alpha = 255
    cv.drawBitmap(bmp, (b.left - pad).toFloat(), (b.top - pad).toFloat(), blit)
  }

  abstract fun name(): String
  abstract fun paint(cv: Canvas, w: Float, h: Float)

  override fun setAlpha(alpha: Int) { blit.alpha = alpha }
  override fun setColorFilter(cf: android.graphics.ColorFilter?) { blit.colorFilter = cf }
  override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT

  companion object {
    val cache = HashMap<String, Bitmap>()

    /** colour at position t along a multi-stop ramp */
    fun ramp(colors: IntArray, pos: FloatArray, t: Float): Int {
      val x = t.coerceIn(0f, 1f)
      var i = 0
      while (i < pos.size - 2 && x > pos[i + 1]) i++
      val span = (pos[i + 1] - pos[i]).coerceAtLeast(0.0001f)
      val k = ((x - pos[i]) / span).coerceIn(0f, 1f)
      val c1 = colors[i]; val c2 = colors[i + 1]
      return Color.argb(
        (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * k).toInt(),
        (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * k).toInt(),
        (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * k).toInt(),
        (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * k).toInt())
    }

    /** fill a shape with a vertical ramp, one solid band at a time */
    fun bands(cv: Canvas, p: Paint, path: Path, w: Float, h: Float, colors: IntArray, pos: FloatArray) {
      cv.save()
      cv.clipPath(path)
      p.style = Paint.Style.FILL
      p.alpha = 255
      var y = 0f
      while (y < h) {
        p.color = ramp(colors, pos, y / h)
        cv.drawRect(0f, y, w, minOf(y + 1f, h), p)
        y += 1f
      }
      cv.restore()
    }

    /** a band of colour hugging the top or bottom edge of the shape */
    fun edge(cv: Canvas, p: Paint, path: Path, w: Float, h: Float, top: Boolean, thickness: Int, colors: IntArray) {
      cv.save()
      cv.clipPath(path)
      p.style = Paint.Style.FILL
      p.alpha = 255
      val n = thickness.coerceAtLeast(1)
      for (i in 0 until n) {
        val k = (1f - i / n.toFloat()).let { it * it }
        val c = colors[minOf(i, colors.size - 1)]
        p.color = Color.argb((Color.alpha(c) * k).toInt(), Color.red(c), Color.green(c), Color.blue(c))
        if (top) cv.drawRect(0f, i.toFloat(), w, i + 1f, p)
        else cv.drawRect(0f, h - 1f - i, w, h - i, p)
      }
      cv.restore()
    }
  }
}

private fun roundPath(w: Float, h: Float, radiusDp: Float): Path {
  val rad = T.dp(radiusDp).toFloat().coerceAtMost(w / 2f).coerceAtMost(h / 2f)
  val path = Path()
  path.addRoundRect(RectF(0f, 0f, w, h), rad, rad, Path.Direction.CW)
  return path
}

/** A near-white card: subtle vertical gradient, bright top rim, dark bottom edge, wide soft shadow. */
class CardMat(radius: Float = 28f, dark: Boolean = false, shadow: Float = 1f, private val rim: Boolean = true) : Mat(radius, dark, shadow) {
  override fun name(): String = "card"

  override fun paint(cv: Canvas, w: Float, h: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = roundPath(w, h, radiusDp)
    val rad = T.dp(radiusDp).toFloat().coerceAtMost(w / 2f).coerceAtMost(h / 2f)
    // shadow: widening rounded rects under the shape
    p.style = Paint.Style.FILL
    for (i in 11 downTo 1) {
      val sp = T.dp(i * 1.7f * shadow).toFloat()
      val r = RectF(sp * 0.3f, sp * 1.0f, w - sp * 0.3f, h + sp * 1.1f)
      p.color = Liquid.a(Liquid.shade(d), 0.040f * (12 - i) / 11f)
      cv.drawRoundRect(r, rad, rad, p)
    }
    Mat.bands(cv, p, path, w, h,
      if (d) intArrayOf(Color.rgb(44, 44, 48), Color.rgb(36, 36, 40), Color.rgb(30, 30, 33))
      else intArrayOf(Color.rgb(253, 253, 253), Color.rgb(246, 246, 247), Color.rgb(236, 236, 238)),
      floatArrayOf(0f, 0.45f, 1f))
    if (rim) Mat.edge(cv, p, path, w, h, true, T.dp(2f).toInt(),
      intArrayOf(if (d) Color.argb(150, 255, 255, 255) else Color.argb(255, 255, 255, 255)))
    Mat.edge(cv, p, path, w, h, false, T.dp(3f).toInt(),
      intArrayOf(if (d) Color.argb(140, 0, 0, 0) else Color.argb(70, 52, 66, 66)))
  }
}

/** The signature chrome pill: metal gradient, bright top rim, dark bottom edge, wide soft shadow. */
class ChromeMat(radius: Float = 26f, dark: Boolean = false, shadow: Float = 1f) : Mat(radius, dark, shadow) {
  override fun name(): String = "chrome"

  override fun paint(cv: Canvas, w: Float, h: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = roundPath(w, h, radiusDp)
    val rad = T.dp(radiusDp).toFloat().coerceAtMost(w / 2f).coerceAtMost(h / 2f)
    p.style = Paint.Style.FILL
    for (i in 9 downTo 1) {
      val sp = T.dp(i * 2.0f * shadow).toFloat()
      val r = RectF(sp * 0.5f, sp * 1.5f, w - sp * 0.5f, h + sp * 1.0f)
      p.color = Liquid.a(Liquid.shade(d), 0.046f * (10 - i) / 9f)
      cv.drawRoundRect(r, rad, rad, p)
    }
    Mat.bands(cv, p, path, w, h,
      if (d) intArrayOf(Color.rgb(176, 180, 181), Color.rgb(120, 124, 126), Color.rgb(62, 66, 68), Color.rgb(38, 42, 44))
      else intArrayOf(Color.rgb(252, 252, 251), Color.rgb(238, 240, 239), Color.rgb(196, 201, 200), Color.rgb(158, 166, 165)),
      floatArrayOf(0f, 0.34f, 0.76f, 1f))
    // sheen: the top half catches the light
    Mat.bands(cv, p, path, w, h,
      intArrayOf(Color.argb(if (d) 40 else 120, 255, 255, 255), Color.TRANSPARENT),
      floatArrayOf(0f, 0.62f))
    Mat.edge(cv, p, path, w, h, true, T.dp(2f).toInt(), intArrayOf(Color.WHITE, Color.argb(180, 255, 255, 255)))
    Mat.edge(cv, p, path, w, h, false, T.dp(2.5f).toInt(),
      intArrayOf(if (d) Color.argb(200, 0, 0, 0) else Color.argb(215, 44, 56, 56)))
  }
}

/** A dark plate: the card that holds artwork in this language. */
class PlateMat(radius: Float = 22f, dark: Boolean = false) : Mat(radius, dark, 0f) {
  override fun name(): String = "plate"

  override fun paint(cv: Canvas, w: Float, h: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = roundPath(w, h, radiusDp)
    Mat.bands(cv, p, path, w, h,
      if (d) intArrayOf(Color.rgb(70, 70, 74), Color.rgb(30, 30, 33), Color.rgb(12, 12, 13))
      else intArrayOf(Color.rgb(82, 82, 86), Color.rgb(38, 38, 41), Color.rgb(17, 17, 19)),
      floatArrayOf(0f, 0.5f, 1f))
    Mat.edge(cv, p, path, w, h, true, T.dp(1.5f).toInt(), intArrayOf(Color.argb(90, 255, 255, 255)))
  }
}

/** The frosted pane: a light surface with the rim and inner shadow of the reference. */
class PaneMat(radius: Float = 26f, dark: Boolean = false, shadow: Float = 1f) : Mat(radius, dark, shadow) {
  override fun name(): String = "pane"

  override fun paint(cv: Canvas, w: Float, h: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = roundPath(w, h, radiusDp)
    Mat.bands(cv, p, path, w, h,
      if (d) intArrayOf(Color.argb(230, 34, 34, 37), Color.argb(235, 22, 22, 25))
      else intArrayOf(Color.argb(240, 252, 252, 252), Color.argb(242, 242, 242, 244)),
      floatArrayOf(0f, 1f))
    Mat.edge(cv, p, path, w, h, true, T.dp(2f).toInt(), intArrayOf(Color.WHITE))
    Mat.edge(cv, p, path, w, h, false, T.dp(2f).toInt(), intArrayOf(Color.argb(50, 60, 74, 74)))
  }
}

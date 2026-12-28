package com.mostafa.music

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView

/** View toolkit. Every screen is built from these, so spacing and type stay consistent. */
object W {
  fun ctx(): Context = T.ctx

  fun tv(text: CharSequence, size: Float, color: Int, weight: Int = 400): TextView {
    val t = TextView(T.ctx)
    t.text = text
    t.setTextColor(color)
    t.typeface = T.type(weight)
    t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
    t.includeFontPadding = false
    t.setLineSpacing(0f, 1.12f)
    t.isSingleLine = false
    // alignment follows the app language, not the string's first letter: mixed AR/EN libraries
    // must line up on the same edge
    t.textDirection = if (T.rtl) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
    t.gravity = if (T.rtl) Gravity.RIGHT or Gravity.CENTER_VERTICAL else Gravity.LEFT or Gravity.CENTER_VERTICAL
    return t
  }

  fun tv1(text: CharSequence, size: Float, color: Int, weight: Int = 400): TextView =
    tv(text, size, color, weight).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }

  fun icon(name: String, size: Float, color: Int): TextView {
    val t = TextView(T.ctx)
    t.text = name
    t.typeface = T.iconTf
    t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
    t.setTextColor(color)
    t.includeFontPadding = false
    t.gravity = Gravity.CENTER
    return t
  }

  fun iconButton(name: String, size: Float, color: Int, pad: Int = 8, bg: Int = 0, onClick: () -> Unit): FrameLayout {
    val f = FrameLayout(T.ctx)
    val t = icon(name, size, color)
    f.addView(t, FrameLayout.LayoutParams(T.dp(size + pad * 2), T.dp(size + pad * 2), Gravity.CENTER))
    if (bg != 0) f.background = ripple(bg, (size + pad * 2) / 2f)
    f.isClickable = true
    f.setOnClickListener { onClick() }
    return f
  }

  fun row(sp: Float = 0f): LinearLayout = LinearLayout(T.ctx).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    if (sp > 0) { setPadding(0, 0, 0, 0); this.setShowDividers(LinearLayout.SHOW_DIVIDER_NONE) }
  }

  fun col(): LinearLayout = LinearLayout(T.ctx).apply {
    orientation = LinearLayout.VERTICAL
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
  }

  fun space(w: Float, h: Float = w): View = Space(T.ctx).apply {
    layoutParams = LinearLayout.LayoutParams(T.dp(w), T.dp(h))
  }

  fun lp(w: Float, h: Float, l: Float = 0f, t: Float = 0f, r: Float = 0f, b: Float = 0f): LinearLayout.LayoutParams {
    // negative width means "fill the parent"; negative height means "wrap content"
    val p = LinearLayout.LayoutParams(if (w < 0) -1 else T.dp(w), if (h < 0) -2 else T.dp(h))
    p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
    return p
  }

  fun lpW(weight: Float, h: Float = -2f, l: Float = 0f, t: Float = 0f, r: Float = 0f, b: Float = 0f): LinearLayout.LayoutParams {
    val p = LinearLayout.LayoutParams(0, if (h < 0) h.toInt() else T.dp(h), weight)
    p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
    return p
  }

  /** Fills the parent vertically and takes the leftover height (for a vertical LinearLayout). */
  fun lpV(weight: Float = 1f, l: Float = 0f, t: Float = 0f, r: Float = 0f, b: Float = 0f): LinearLayout.LayoutParams {
    val p = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, weight)
    p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
    return p
  }

  fun flp(w: Float, h: Float, g: Int = Gravity.TOP or Gravity.START): FrameLayout.LayoutParams {
    val p = FrameLayout.LayoutParams(if (w < 0) -1 else T.dp(w), if (h < 0) -2 else T.dp(h))
    p.gravity = g
    return p
  }

  fun rr(fill: Int, radius: Float, stroke: Int = 0, strokeW: Float = 0f): GradientDrawable {
    val d = GradientDrawable()
    d.shape = GradientDrawable.RECTANGLE
    d.cornerRadius = T.dp(radius).toFloat()
    d.setColor(fill)
    if (stroke != 0 && strokeW > 0) d.setStroke(T.dp(strokeW), stroke)
    return d
  }

  fun rr(fill: Int, radius: Float, stroke: Int, strokeW: Float, tl: Float, tr: Float, br: Float, bl: Float): GradientDrawable {
    val d = rr(fill, radius, stroke, strokeW)
    d.cornerRadii = floatArrayOf(
      T.dp(tl).toFloat(), T.dp(tl).toFloat(), T.dp(tr).toFloat(), T.dp(tr).toFloat(),
      T.dp(br).toFloat(), T.dp(br).toFloat(), T.dp(bl).toFloat(), T.dp(bl).toFloat()
    )
    return d
  }

  fun ripple(fill: Int, radius: Float, stroke: Int = 0, strokeW: Float = 0f, rippleColor: Int = 0x33888888): RippleDrawable {
    val mask = rr(Color.WHITE, radius)
    val content = rr(fill, radius, stroke, strokeW)
    return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
  }

  fun bg(v: View, d: android.graphics.drawable.Drawable) { v.background = d }

  fun press(v: View, radius: Float, fill: Int, stroke: Int = 0, strokeW: Float = 0f, onClick: () -> Unit) {
    v.background = ripple(fill, radius, stroke, strokeW)
    v.isClickable = true
    v.setOnClickListener { onClick() }
  }

  fun divider(color: Int = T.pal.line, insetStart: Float = 0f): View {
    val v = View(T.ctx)
    v.setBackgroundColor(color)
    v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, T.dp(1f).coerceAtLeast(1))
    if (insetStart > 0) { v.setPadding(0, 0, 0, 0) }
    return v
  }

  fun hline(color: Int = T.pal.line): View = View(T.ctx).apply {
    setBackgroundColor(color)
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
  }

  fun vline(h: Float = 14f, color: Int = T.pal.line): View = View(T.ctx).apply {
    setBackgroundColor(color)
    layoutParams = LinearLayout.LayoutParams(1, T.dp(h))
  }

  fun img(): ImageView = ImageView(T.ctx).apply {
    scaleType = ImageView.ScaleType.CENTER_CROP
    clipToOutline = true
  }

  fun round(v: View, radius: Float) {
    v.background = rr(T.pal.surf2, radius)
    v.clipToOutline = true
  }

  /** Durations: 3:07, 1:02:33. */
  fun fmt(ms: Long): String {
    if (ms <= 0) return "0:00"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, sec) else String.format("%d:%02d", m, sec)
  }

  fun sp(n: Int): String = n.toString()

  /** Sets start/end margins on a child inside a horizontal parent, RTL aware through layoutDirection. */
  fun setMargins(v: View, l: Float, t: Float, r: Float, b: Float) {
    val p = v.layoutParams
    when (p) {
      is LinearLayout.LayoutParams -> p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
      is FrameLayout.LayoutParams -> p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
      is ViewGroup.MarginLayoutParams -> p.setMargins(T.dp(l), T.dp(t), T.dp(r), T.dp(b))
    }
    v.layoutParams = p
  }
}

/** Seek bar: thin track, filled progress, a thumb that appears while dragging. RTL aware. */
class Seek(c: Context) : View(c) {
  var progress = 0f
    set(v) { field = v.coerceIn(0f, 1f); invalidate() }
  var buffered = 0f
    set(v) { field = v.coerceIn(0f, 1f); invalidate() }
  var ltr = false
  var enabledBar = true
    set(v) { field = v; alpha = if (v) 1f else 0.4f; invalidate() }
  var onSeek: ((Float) -> Unit)? = null
  var onScrub: ((Float) -> Unit)? = null
  private var dragging = false
  private val p = Paint(Paint.ANTI_ALIAS_FLAG)
  private val rect = RectF()

  init {
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, T.dp(28f))
    isClickable = true
  }

  private fun pos(x: Float): Float {
    val pad = T.dp(10f).toFloat()
    val w = width - pad * 2
    if (w <= 0) return 0f
    val f = ((x - pad) / w).coerceIn(0f, 1f)
    return if (T.rtl && !ltr) 1f - f else f
  }

  override fun onMeasure(widthSpec: Int, heightSpec: Int) {
    val want = T.dp(28f)
    val h = if (MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(heightSpec) else want
    setMeasuredDimension(MeasureSpec.getSize(widthSpec), h)
  }

  override fun onDraw(canvas: Canvas) {
    val pad = T.dp(10f).toFloat()
    val cy = height / 2f
    val w = width - pad * 2
    val th = T.dp(3f).toFloat()
    p.style = Paint.Style.FILL
    p.color = T.pal.surf3
    rect.set(pad, cy - th / 2, pad + w, cy + th / 2)
    canvas.drawRoundRect(rect, th, th, p)
    if (buffered > 0f) {
      p.color = T.a(T.pal.ink3, 0.35f)
      val bw = w * buffered
      rect.set(pad, cy - th / 2, pad + bw, cy + th / 2)
      canvas.drawRoundRect(rect, th, th, p)
    }
    p.color = if (enabledBar) T.accent else T.pal.ink3
    val fw = w * progress
    if (T.rtl && !ltr) rect.set(pad + w - fw, cy - th / 2, pad + w, cy + th / 2)
    else rect.set(pad, cy - th / 2, pad + fw, cy + th / 2)
    canvas.drawRoundRect(rect, th, th, p)
    if (dragging && enabledBar) {
      val cx = if (T.rtl && !ltr) pad + w - fw else pad + fw
      p.color = T.accent
      canvas.drawCircle(cx, cy, T.dp(7f).toFloat(), p)
      p.color = T.pal.surf
      canvas.drawCircle(cx, cy, T.dp(3.5f).toFloat(), p)
    }
  }

  override fun onTouchEvent(e: MotionEvent): Boolean {
    if (!enabledBar) return false
    when (e.actionMasked) {
      MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
        dragging = true
        progress = pos(e.x)
        onScrub?.invoke(progress)
        invalidate()
        return true
      }
      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
        if (dragging) {
          dragging = false
          progress = pos(e.x)
          onSeek?.invoke(progress)
          invalidate()
        }
        return true
      }
    }
    return super.onTouchEvent(e)
  }
}

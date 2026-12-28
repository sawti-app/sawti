package com.mostafa.music

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * One thin line-icon family: 24dp grid, 1.5dp stroke, round caps and joins.
 * Drawn here rather than taken from a font so every icon shares the same weight.
 */
object Line {
  const val HOME = "home"
  const val LIBRARY = "library"
  const val SEARCH = "search"
  const val SETTINGS = "settings"
  const val PLAY = "play"
  const val PAUSE = "pause"
  const val NEXT = "next"
  const val PREV = "prev"
  const val SHUFFLE = "shuffle"
  const val REPEAT = "repeat"
  const val MORE = "more"
  const val DOWN = "down"
  const val HEART = "heart"
  const val LYRICS = "lyrics"
  const val QUEUE = "queue"
  const val EQ = "eq"
  const val SLEEP = "sleep"
  const val STAR = "star"
  const val CHEVRON = "chevron"
  const val SORT = "sort"
  const val PLAYLIST_ADD = "playlist_add"

  fun view(a: Activity, name: String, sizeDp: Float, color: Int, weight: Float = 1.5f, filled: Boolean = false): View {
    val v = object : View(a) {
      private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      }
      override fun onDraw(cv: Canvas) {
        val s = minOf(width, height).toFloat()
        val k = s / 24f
        p.strokeWidth = 1.5f * k * (T.ctx.resources.displayMetrics.density / (s / sizeDp) / T.ctx.resources.displayMetrics.density)
        p.strokeWidth = 1.5f * (s / 24f) * (24f / 24f)
        p.color = color
        cv.save()
        cv.translate((width - s) / 2f, (height - s) / 2f)
        cv.scale(k, k)
        p.strokeWidth = weight
        val path = Path()
        if (filled && name == LIBRARY) p.style = Paint.Style.FILL
        when (name) {
          HOME -> if (filled) {
            val h = Path()
            h.moveTo(12f, 3.2f); h.lineTo(21.2f, 11.4f); h.lineTo(19.0f, 11.4f)
            h.lineTo(19.0f, 20.4f); h.lineTo(14.2f, 20.4f); h.lineTo(14.2f, 15.0f)
            h.lineTo(9.8f, 15.0f); h.lineTo(9.8f, 20.4f); h.lineTo(5.0f, 20.4f)
            h.lineTo(5.0f, 11.4f); h.lineTo(2.8f, 11.4f); h.close()
            cv.drawPath(h, p)
          } else {
            path.moveTo(3.8f, 10.6f); path.lineTo(12f, 3.8f); path.lineTo(20.2f, 10.6f)
            path.moveTo(5.8f, 9.6f); path.lineTo(5.8f, 19.6f); path.lineTo(9.6f, 19.6f)
            path.lineTo(9.6f, 14.4f); path.lineTo(14.4f, 14.4f); path.lineTo(14.4f, 19.6f)
            path.lineTo(18.2f, 19.6f); path.lineTo(18.2f, 9.6f)
            cv.drawPath(path, p)
          }
          SORT -> {
            // three lines, longest first: the order control, not a filter funnel. They are kept
            // inside the box with a margin on both ends, the way the magnifier is: run to the
            // edges of its circle they read as a block, and the round button reads as a square.
            path.moveTo(6.0f, 7.2f); path.lineTo(18.0f, 7.2f)
            path.moveTo(6.0f, 12f); path.lineTo(14.8f, 12f)
            path.moveTo(6.0f, 16.8f); path.lineTo(11.6f, 16.8f)
            cv.drawPath(path, p)
          }
          PLAYLIST_ADD -> {
            // a list with a plus: the two things he asked to be able to see at once
            path.moveTo(4.2f, 6.4f); path.lineTo(14.4f, 6.4f)
            path.moveTo(4.2f, 12f); path.lineTo(14.4f, 12f)
            path.moveTo(4.2f, 17.6f); path.lineTo(10.4f, 17.6f)
            cv.drawPath(path, p)
            path.reset()
            path.moveTo(18.2f, 13.4f); path.lineTo(18.2f, 20.2f)
            path.moveTo(14.8f, 16.8f); path.lineTo(21.6f, 16.8f)
            cv.drawPath(path, p)
          }
          CHEVRON -> {
            path.moveTo(9.6f, 5.2f); path.lineTo(16.4f, 12f); path.lineTo(9.6f, 18.8f)
            cv.drawPath(path, p)
          }
          STAR -> {
            path.moveTo(12f, 3.2f); path.lineTo(13.5f, 10.5f); path.lineTo(20.8f, 12f)
            path.lineTo(13.5f, 13.5f); path.lineTo(12f, 20.8f); path.lineTo(10.5f, 13.5f)
            path.lineTo(3.2f, 12f); path.lineTo(10.5f, 10.5f); path.close()
            cv.drawPath(path, p)
          }
          LIBRARY -> if (filled) {
            cv.drawRoundRect(RectF(4.0f, 4.6f, 8.0f, 17.2f), 1.4f, 1.4f, p)
            cv.drawRoundRect(RectF(9.2f, 3.6f, 13.2f, 17.2f), 1.4f, 1.4f, p)
            val lean = Path()
            lean.moveTo(14.4f, 17.0f); lean.lineTo(18.4f, 16.2f)
            lean.lineTo(17.2f, 4.2f); lean.lineTo(13.2f, 5.0f); lean.close()
            cv.drawPath(lean, p)
            cv.drawRoundRect(RectF(3.0f, 19.2f, 21.0f, 20.6f), 0.7f, 0.7f, p)
          } else {
            // books standing on a shelf: two upright, one leaning, so it reads as a collection
            cv.drawRoundRect(RectF(4.4f, 5.2f, 7.8f, 16.8f), 1.2f, 1.2f, p)
            cv.drawRoundRect(RectF(9.0f, 4.4f, 12.4f, 16.8f), 1.2f, 1.2f, p)
            path.moveTo(13.9f, 16.4f); path.lineTo(17.6f, 15.7f)
            path.lineTo(16.4f, 4.8f); path.lineTo(12.7f, 5.5f); path.close()
            cv.drawPath(path, p)
            val shelf = Path()
            shelf.moveTo(3.4f, 20.1f); shelf.lineTo(20.6f, 20.1f)
            cv.drawPath(shelf, p)
          }
          SEARCH -> {
            cv.drawCircle(10.8f, 10.8f, 6.4f, p)
            path.moveTo(15.4f, 15.4f); path.lineTo(20.2f, 20.2f)
            cv.drawPath(path, p)
          }
          SETTINGS -> {
            // a gear, in the same single-stroke line as home, library and search. It used to be a
            // pair of slider rails with two filled knobs, which carried more ink than the other
            // three icons put together and read as a different family.
            cv.drawCircle(12f, 12f, 4.6f, p)
            cv.drawCircle(12f, 12f, 1.9f, p)
            val old = p.strokeCap
            p.strokeCap = Paint.Cap.ROUND
            for (k in 0 until 8) {
              val ang = Math.toRadians((k * 45).toDouble())
              val c = Math.cos(ang).toFloat(); val s2 = Math.sin(ang).toFloat()
              path.moveTo(12f + c * 6.2f, 12f + s2 * 6.2f)
              path.lineTo(12f + c * 7.9f, 12f + s2 * 7.9f)
            }
            cv.drawPath(path, p)
            p.strokeCap = old
          }
          PLAY -> {
            path.moveTo(8.4f, 5.6f); path.lineTo(18.4f, 12f); path.lineTo(8.4f, 18.4f); path.close()
            cv.drawPath(path, p)
          }
          PAUSE -> {
            path.moveTo(9.4f, 6f); path.lineTo(9.4f, 18f)
            path.moveTo(14.6f, 6f); path.lineTo(14.6f, 18f)
            cv.drawPath(path, p)
          }
          NEXT -> {
            path.moveTo(6.6f, 5.8f); path.lineTo(15.2f, 12f); path.lineTo(6.6f, 18.2f); path.close()
            cv.drawPath(path, p)
            path.reset(); path.moveTo(18f, 5.6f); path.lineTo(18f, 18.4f)
            cv.drawPath(path, p)
          }
          PREV -> {
            path.moveTo(17.4f, 5.8f); path.lineTo(8.8f, 12f); path.lineTo(17.4f, 18.2f); path.close()
            cv.drawPath(path, p)
            path.reset(); path.moveTo(6f, 5.6f); path.lineTo(6f, 18.4f)
            cv.drawPath(path, p)
          }
          SHUFFLE -> {
            path.moveTo(4f, 7.4f); path.lineTo(7.4f, 7.4f); path.cubicTo(11f, 7.4f, 12.6f, 16.6f, 16.4f, 16.6f)
            path.lineTo(19.4f, 16.6f)
            path.moveTo(4f, 16.6f); path.lineTo(7.4f, 16.6f); path.cubicTo(11f, 16.6f, 12.6f, 7.4f, 16.4f, 7.4f)
            path.lineTo(19.4f, 7.4f)
            cv.drawPath(path, p)
            path.reset()
            path.moveTo(17.2f, 5.2f); path.lineTo(19.6f, 7.4f); path.lineTo(17.2f, 9.6f)
            path.moveTo(17.2f, 14.4f); path.lineTo(19.6f, 16.6f); path.lineTo(17.2f, 18.8f)
            cv.drawPath(path, p)
          }
          REPEAT -> {
            path.moveTo(6.4f, 8.4f); path.lineTo(17.6f, 8.4f)
            path.moveTo(15.2f, 6f); path.lineTo(17.8f, 8.4f); path.lineTo(15.2f, 10.8f)
            path.moveTo(17.6f, 15.6f); path.lineTo(6.4f, 15.6f)
            path.moveTo(8.8f, 13.2f); path.lineTo(6.2f, 15.6f); path.lineTo(8.8f, 18f)
            cv.drawPath(path, p)
          }
          MORE -> {
            p.style = Paint.Style.FILL
            cv.drawCircle(6.6f, 12f, 1.5f, p)
            cv.drawCircle(12f, 12f, 1.5f, p)
            cv.drawCircle(17.4f, 12f, 1.5f, p)
            p.style = Paint.Style.STROKE
          }
          DOWN -> {
            path.moveTo(6.4f, 9.4f); path.lineTo(12f, 15f); path.lineTo(17.6f, 9.4f)
            cv.drawPath(path, p)
          }
          LYRICS -> {
            val r = RectF(4.4f, 4.4f, 19.6f, 19.6f)
            cv.drawRoundRect(r, 3f, 3f, p)
            path.moveTo(8f, 9.4f); path.lineTo(16f, 9.4f)
            path.moveTo(8f, 12.4f); path.lineTo(16f, 12.4f)
            path.moveTo(8f, 15.4f); path.lineTo(12.6f, 15.4f)
            cv.drawPath(path, p)
          }
          QUEUE -> {
            path.moveTo(4.4f, 7.4f); path.lineTo(15.6f, 7.4f)
            path.moveTo(4.4f, 12f); path.lineTo(15.6f, 12f)
            path.moveTo(4.4f, 16.6f); path.lineTo(11.6f, 16.6f)
            cv.drawPath(path, p)
            p.style = Paint.Style.FILL
            cv.drawCircle(18.4f, 16.2f, 1.6f, p)
            p.style = Paint.Style.STROKE
          }
          EQ -> {
            path.moveTo(7.4f, 9.4f); path.lineTo(7.4f, 19f)
            path.moveTo(12f, 4.6f); path.lineTo(12f, 19f)
            path.moveTo(16.6f, 7.4f); path.lineTo(16.6f, 19f)
            cv.drawPath(path, p)
          }
          SLEEP -> {
            path.moveTo(15.4f, 4.6f)
            path.cubicTo(9.4f, 6.2f, 8.4f, 15.6f, 15.6f, 19.2f)
            path.cubicTo(10.4f, 19.6f, 5.6f, 15.2f, 6.2f, 10.4f)
            path.cubicTo(6.6f, 7.4f, 9.4f, 5.2f, 12.6f, 4.8f)
            cv.drawPath(path, p)
          }
          HEART -> {
            path.moveTo(12f, 19.4f)
            path.cubicTo(4.6f, 14.4f, 3.6f, 10.6f, 5.4f, 8.2f)
            path.cubicTo(7.2f, 5.8f, 10.6f, 6.4f, 12f, 8.8f)
            path.cubicTo(13.4f, 6.4f, 16.8f, 5.8f, 18.6f, 8.2f)
            path.cubicTo(20.4f, 10.6f, 19.4f, 14.4f, 12f, 19.4f)
            path.close()
            cv.drawPath(path, p)
          }
        }
        cv.restore()
      }
    }
    v.layoutParams = android.widget.LinearLayout.LayoutParams(T.dp(sizeDp), T.dp(sizeDp))
    return v
  }
}

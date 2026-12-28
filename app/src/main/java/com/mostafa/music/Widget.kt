package com.mostafa.music

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.media3.common.Player

/**
 * Home-screen widgets, two sizes, one behaviour.
 *
 * 4x1 is the compact bar: cover, title, artist, play/pause, next.
 * 4x2 is the full card: a larger cover, the same text, a progress line, like, a queue button, a
 * favourite-playlist button and the full transport.
 *
 * Both read the same Engine the app does, so the widget can never show a different track from the
 * player. The cover is rounded into the bitmap itself, because a RemoteViews ImageView has no
 * clipping to give it corners.
 */
open class WidgetBase : AppWidgetProvider() {
  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    for (id in ids) manager.updateAppWidget(id, build(context, id))
  }

  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_TOGGLE -> { Engine.start(context); Engine.toggle() }
      ACTION_NEXT -> { Engine.start(context); Engine.next() }
      ACTION_PREV -> { Engine.start(context); Engine.prev() }
      ACTION_LIKE -> Engine.current()?.let { Store.toggleFav(it.id) }
      ACTION_QUEUE -> open(context)
      ACTION_PLAYLIST -> {
        // the first playlist he made, from its first track: the one-tap way back into his own music
        val pl = Store.playlists().firstOrNull { it.ids.isNotEmpty() }
        val songs = pl?.ids?.mapNotNull { Lib.song(it) } ?: emptyList()
        if (songs.isNotEmpty()) Engine.play(context, songs, 0) else open(context)
      }
    }
    pushAll(context)
    super.onReceive(context, intent)
  }

  private fun open(context: Context) {
    try {
      context.startActivity(Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    } catch (t: Throwable) {
      Faults.record("widget open", t)
    }
  }

  companion object {
    const val ACTION_TOGGLE = "com.mostafa.music.WIDGET_TOGGLE"
    const val ACTION_NEXT = "com.mostafa.music.WIDGET_NEXT"
    const val ACTION_PREV = "com.mostafa.music.WIDGET_PREV"
    const val ACTION_LIKE = "com.mostafa.music.WIDGET_LIKE"
    const val ACTION_QUEUE = "com.mostafa.music.WIDGET_QUEUE"
    const val ACTION_PLAYLIST = "com.mostafa.music.WIDGET_PLAYLIST"

    fun pushAll(context: Context) {
      try {
        val manager = AppWidgetManager.getInstance(context) ?: return
        for (cls in listOf(Widget::class.java, Widget2::class.java)) {
          val ids = manager.getAppWidgetIds(ComponentName(context, cls))
          for (id in ids) manager.updateAppWidget(id, build(context, id))
        }
      } catch (t: Throwable) {
        Faults.record("widget push", t)
      }
    }

    /** Kept for the old call site in the engine. */
    fun push(context: Context, player: Player?) { pushAll(context) }

    private fun pending(context: Context, action: String): PendingIntent =
      PendingIntent.getBroadcast(
        context, action.hashCode(), Intent(context, Widget::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

    private fun build(context: Context, widgetId: Int): RemoteViews {
      val manager = AppWidgetManager.getInstance(context)
      val opts = manager?.getAppWidgetOptions(widgetId)
      val minHeight = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0
      // tall enough for two rows, or this is the 4x2 provider
      val tall = minHeight >= 110 ||
        manager?.getAppWidgetInfo(widgetId)?.initialLayout == R.layout.widget_4x2
      return buildFor(context, tall)
    }

    /** The whole widget, from a size decision. Split out so a test can build both sizes. */
    fun buildFor(context: Context, tall: Boolean): RemoteViews {
      val v = RemoteViews(context.packageName, if (tall) R.layout.widget_4x2 else R.layout.widget_4x1)
      val song = Engine.current()
      val playing = Engine.playing()

      if (T.dark) v.setInt(R.id.w_root, "setBackgroundResource", R.drawable.widget_bg_dark)
      v.setTextViewText(R.id.w_title, song?.let { Lib.displayTitle(it) } ?: context.getString(R.string.app_name))
      v.setTextViewText(R.id.w_artist, song?.let { Lib.subtitle(it) } ?: "")

      if (song != null) {
        try {
          val art = roundBitmap(artPlate(song, 200, 200, T.dark), T.dp(14f).toFloat())
          v.setImageViewBitmap(R.id.w_art, art)
        } catch (t: Throwable) {
          v.setImageViewResource(R.id.w_art, R.drawable.ic_stat)
        }
      } else {
        v.setImageViewResource(R.id.w_art, R.drawable.ic_stat)
      }

      v.setImageViewResource(R.id.w_toggle, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
      v.setOnClickPendingIntent(R.id.w_toggle, pending(context, ACTION_TOGGLE))
      v.setOnClickPendingIntent(R.id.w_next, pending(context, ACTION_NEXT))
      v.setOnClickPendingIntent(R.id.w_title, openPending(context))
      v.setOnClickPendingIntent(R.id.w_art, openPending(context))

      // both sizes carry the line, so it is set for both
      val dAll = Engine.duration()
      val posAll = Engine.position()
      val pctAll = if (dAll > 0) ((posAll * 100) / dAll).toInt().coerceIn(0, 100) else 0
      v.setProgressBar(R.id.w_progress, 100, pctAll, dAll <= 0)

      if (tall) {
        v.setOnClickPendingIntent(R.id.w_prev, pending(context, ACTION_PREV))
        v.setOnClickPendingIntent(R.id.w_like, pending(context, ACTION_LIKE))
        v.setOnClickPendingIntent(R.id.w_queue, pending(context, ACTION_QUEUE))
        v.setOnClickPendingIntent(R.id.w_playlist, pending(context, ACTION_PLAYLIST))
        v.setImageViewResource(R.id.w_like,
          if (song != null && Store.fav(song.id)) R.drawable.ic_w_liked else R.drawable.ic_w_like)
      }
      return v
    }

    private fun openPending(context: Context): PendingIntent =
      PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  }
}

/** 4x1: cover, title, artist, play/pause, next. */
class Widget : WidgetBase()

/** 4x2: the full card. */
class Widget2 : WidgetBase()

package com.mostafa.music

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

object Ui {
  var plainLists = false
  private val artPool = java.util.concurrent.Executors.newFixedThreadPool(2)
  private val main = android.os.Handler(android.os.Looper.getMainLooper())

  /** Decoded off the main thread; the row shows a flat placeholder until the cover lands. */
  fun art(view: ImageView, albumId: Long, size: Int, radius: Float, seed: String = "") {
    val key = albumId.toString() + "|" + seed + "|" + size
    view.tag = key
    view.setImageDrawable(null)
    view.setBackgroundColor(T.pal.surf2)
    val apply = {
      val b = if (seed.isEmpty()) Art.album(albumId, size) else Art.cover(albumId, seed, size)
      if (b != null) {
        val d = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(T.ctx.resources, b)
        d.cornerRadius = T.dp(radius).toFloat()
        d.setAntiAlias(true)
        view.setImageDrawable(d)
      }
    }
    if (plainLists) { apply(); return }   // headless renders are synchronous
    artPool.execute {
      val b = if (seed.isEmpty()) Art.album(albumId, size) else Art.cover(albumId, seed, size)
      if (b == null) return@execute
      main.post {
        if (view.tag == key) {
          val d = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(T.ctx.resources, b)
          d.cornerRadius = T.dp(radius).toFloat()
          d.setAntiAlias(true)
          view.setImageDrawable(d)
          view.setBackgroundColor(0)
        }
      }
    }
  }

  fun topBar(title: String, action: View? = null, sub: String? = null): LinearLayout {
    val r = W.row()
    val c = W.col()
    c.addView(W.tv(title, 30f, T.pal.ink, 700), W.lp(-2f, -2f))
    if (sub != null) c.addView(W.tv(sub, 13f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 4f))
    r.addView(c, W.lpW(1f, -2f))
    if (action != null) r.addView(action)
    return r
  }

  fun section(title: String, action: String? = null, onAction: (() -> Unit)? = null): LinearLayout {
    val r = W.row()
    r.addView(W.tv(title, 17f, T.pal.ink, 600), W.lpW(1f, -2f))
    if (action != null) {
      val a = W.tv(action, 13f, T.accent, 600)
      a.setPadding(T.dp(8f), T.dp(4f), T.dp(8f), T.dp(4f))
      a.setOnClickListener { onAction?.invoke() }
      r.addView(a)
    }
    return r
  }

  fun empty(icon: String, title: String, body: String): LinearLayout {
    val c = W.col()
    c.gravity = Gravity.CENTER
    c.setPadding(T.dp(32f), T.dp(56f), T.dp(32f), T.dp(56f))
    c.addView(W.icon(icon, 40f, T.pal.ink3), W.lp(-2f, -2f))
    val tt = W.tv(title, 17f, T.pal.ink, 600)
    tt.gravity = Gravity.CENTER
    c.addView(tt, W.lp(-2f, -2f, 0f, 14f))
    val b = W.tv(body, 13.5f, T.pal.ink2, 400)
    b.gravity = Gravity.CENTER
    c.addView(b, W.lp(-2f, -2f))
    return c
  }

  fun songRow(s: Song, playing: Boolean, showArt: Boolean = true, onClick: () -> Unit, onLong: (() -> Unit)? = null): LinearLayout {
    val r = W.row()
    r.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    r.setPadding(T.dp(16f), T.dp(6f), T.dp(16f), T.dp(6f))
    r.isClickable = true
    r.setOnClickListener { onClick() }
    if (onLong != null) {
      r.isLongClickable = true
      r.setOnLongClickListener { onLong(); true }
    }
    if (showArt) {
      val iv = W.img()
      art(iv, s.albumId, 160, 10f, Lib.displayTitle(s))
      r.addView(iv, W.lp(46f, 46f))
    }
    val c = W.col()
    val titleColor = if (playing) T.accent else T.pal.ink
    c.addView(W.tv1(Lib.displayTitle(s), 15f, titleColor, 600), W.lp(-2f, -2f))
    val meta = W.row()
    meta.addView(W.tv1(Lib.subtitle(s), 12.5f, T.pal.ink2, 400), W.lpW(0f, -2f))
    c.addView(meta, W.lp(-2f, -2f, 0f, 3f))
    r.addView(c, W.lpW(1f, -2f, if (showArt) 12f else 0f, 0f, 8f, 0f))
    r.addView(W.tv(W.fmt(s.dur), 12f, T.pal.ink3, 500))
    return r
  }

  fun albumCard(a: Album, width: Int, onClick: () -> Unit): LinearLayout {
    val c = W.col()
    c.isClickable = true
    c.setOnClickListener { onClick() }
    val iv = W.img()
    art(iv, a.id, 400, 16f, a.title)
    c.addView(iv, LinearLayout.LayoutParams(width, width))
    c.addView(W.tv1(a.title, 13.5f, T.pal.ink, 600), W.lp(-2f, -2f, 0f, 9f))
    c.addView(W.tv1(a.artist, 11.5f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 2f))
    return c
  }

  fun iconRow(icon: String, title: String, sub: String, trailing: String? = null, onClick: () -> Unit): LinearLayout {
    val r = W.row()
    r.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    r.setPadding(T.dp(16f), T.dp(11f), T.dp(16f), T.dp(11f))
    r.isClickable = true
    r.setOnClickListener { onClick() }
    r.addView(W.icon(icon, 22f, T.pal.ink2), W.lp(28f, 28f))
    val c = W.col()
    c.addView(W.tv1(title, 15f, T.pal.ink, 500), W.lp(-2f, -2f))
    if (sub.isNotEmpty()) c.addView(W.tv1(sub, 12f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 3f))
    r.addView(c, W.lpW(1f, -2f, 14f, 0f, 8f, 0f))
    if (trailing != null) r.addView(W.tv(trailing, 12.5f, T.pal.ink3, 500))
    return r
  }

  fun chip(text: String, active: Boolean, onClick: () -> Unit): TextView {
    val t = W.tv(text, 12.5f, if (active) T.accentInk else T.pal.ink2, 500)
    t.setPadding(T.dp(14f), T.dp(8f), T.dp(14f), T.dp(8f))
    t.background = W.ripple(if (active) T.accent else T.pal.surf2, 999f)
    t.setOnClickListener { onClick() }
    return t
  }

  fun hscroll(): android.widget.HorizontalScrollView {
    val h = android.widget.HorizontalScrollView(T.ctx)
    h.isHorizontalScrollBarEnabled = false
    h.clipToPadding = false
    return h
  }

  fun vscroll(): android.widget.ScrollView {
    val s = android.widget.ScrollView(T.ctx)
    s.isVerticalScrollBarEnabled = false
    s.isFillViewport = false
    return s
  }

  /** Bottom sheet styled dialog that slides over the screen. */
  fun sheet(activity: Activity, title: String?, content: View): Dialog {
    val d = Dialog(activity, android.R.style.Theme_Material_NoActionBar)
    d.requestWindowFeature(Window.FEATURE_NO_TITLE)
    val root = FrameLayout(activity)
    // the card's shadow needs somewhere to fall: without this it is clipped at the edge
    root.setPadding(T.dp(18f), T.dp(18f), T.dp(18f), T.dp(18f))
    root.setOnClickListener { d.dismiss() }
    val card = W.col()
    card.background = W.rr(T.pal.surf, 26f, 0, 0f, 26f, 26f, 0f, 0f)
    // the last row sat in the corner arc; the card now ends below it
    card.setPadding(T.dp(20f), T.dp(10f), T.dp(20f), T.dp(26f))
    card.isClickable = true
    val handle = View(activity)
    handle.setBackgroundColor(T.a(T.pal.ink3, 0.5f))
    val hlp = LinearLayout.LayoutParams(T.dp(40f), T.dp(4f))
    hlp.gravity = Gravity.CENTER_HORIZONTAL
    hlp.bottomMargin = T.dp(12f)
    card.addView(handle, hlp)
    if (title != null) {
      val h = W.row()
      h.addView(W.tv(title, 18f, T.pal.ink, 600), W.lpW(1f, -2f))
      val x = W.iconButton(Ic.close, 20f, T.pal.ink2, 6) { d.dismiss() }
      h.addView(x)
      card.addView(h, W.lp(-2f, -2f, 0f, 0f, 0f, 8f))
    }
    card.addView(content, W.lp(-2f, -2f))
    val lp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
    lp.gravity = Gravity.BOTTOM
    root.addView(card, lp)
    d.setContentView(root)
    d.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0x66000000))
    d.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    return d
  }

  /** Bottom navigation on its own lifted surface; the active item gets a filled pill behind its icon. */
  fun navBar(a: Activity, tab: Int, onPick: (Int) -> Unit): View {
    val wrap = W.col()
    wrap.background = W.rr(T.pal.surf, 22f, T.a(T.pal.line, 0.7f), 0.6f, 22f, 22f, 0f, 0f)
    val nav = W.row()
    nav.setPadding(T.dp(10f), T.dp(8f), T.dp(10f), T.dp(10f))
    val items = listOf(
      Triple(Ic.home, L.t("Home", "الرئيسية"), 0),
      Triple(Ic.library_music, L.t("Library", "المكتبة"), 1),
      Triple(Ic.search, L.t("Search", "بحث"), 2),
      Triple(Ic.settings, L.t("Settings", "الإعدادات"), 3)
    )
    for ((icon, label, idx) in items) {
      val active = tab == idx
      val c = W.col()
      c.gravity = Gravity.CENTER
      val pill = FrameLayout(a)
      if (active) pill.background = W.rr(T.a(T.accent, 0.16f), 999f)
      val ic = W.icon(if (active && icon == Ic.home) Ic.home_filled else icon, 20f, if (active) T.accent else T.pal.ink3)
      pill.addView(ic, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
      c.addView(pill, W.lp(46f, 28f))
      c.addView(W.tv(label, 10f, if (active) T.accent else T.pal.ink3, if (active) 700 else 500), W.lp(-2f, -2f, 0f, 5f))
      c.isClickable = true
      c.setOnClickListener { onPick(idx) }
      nav.addView(c, W.lpW(1f, -2f))
    }
    wrap.addView(nav, W.lp(-2f, -2f))
    return wrap
  }

  fun toast(msg: String) {
    android.widget.Toast.makeText(T.ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
  }
}

/** One adapter for every song list. */
class SongAdapter(
  private val items: List<Song>,
  private val onClick: (Song, Int) -> Unit,
  private val onLong: (Song) -> Unit = {}
) : RecyclerView.Adapter<SongAdapter.H>() {
  var nowPlayingId: Long = -1

  class H(val v: LinearLayout) : RecyclerView.ViewHolder(v)

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): H {
    val holder = H(W.col())
    holder.v.layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    return holder
  }

  override fun getItemCount(): Int = items.size

  override fun onBindViewHolder(holder: H, position: Int) {
    val s = items[position]
    holder.v.removeAllViews()
    holder.v.addView(
      Ui.songRow(s, s.id == nowPlayingId,
        onClick = { onClick(s, holder.bindingAdapterPosition) },
        onLong = { onLong(s) })
    )
  }
}

fun recycler(activity: Activity): RecyclerView {
  val r = RecyclerView(activity)
  r.layoutManager = LinearLayoutManager(activity)
  r.setBackgroundColor(Color.TRANSPARENT)
  r.clipToPadding = false
  r.setPadding(0, T.dp(4f), 0, T.dp(16f))
  return r
}

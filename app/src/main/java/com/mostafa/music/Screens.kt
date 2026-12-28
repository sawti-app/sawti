package com.mostafa.music

import android.app.Activity
import android.content.Intent
import android.app.AlertDialog
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

object Screens {
  fun greeting(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
      h < 5 -> L.t("Good night", "ليلة سعيدة")
      h < 12 -> L.t("Good morning", "صباح الخير")
      h < 17 -> L.t("Good afternoon", "مساء الخير")
      else -> L.t("Good evening", "مساء الخير")
    }
  }

  private fun pad(): LinearLayout = W.col().apply { setPadding(T.dp(20f), T.dp(10f), T.dp(20f), T.dp(8f)) }

  fun home(a: Activity, onLibrary: () -> Unit): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    col.setPadding(0, 0, 0, T.dp(26f))

    val head = W.col()
    head.setPadding(T.dp(20f), T.dp(10f), T.dp(20f), T.dp(14f))
    head.addView(W.tv(greeting(), 12.5f, T.pal.ink2, 500), W.lp(-2f, -2f))
    head.addView(W.tv(if (L.ar) "صوتي" else "Sawti", 30f, T.pal.ink, 700), W.lp(-2f, -2f, 0f, 2f))
    col.addView(head)

    // hero: full bleed, colour from the artwork, fading into the page at the bottom
    val last = Engine.current() ?: Lib.song(Store.lastSong)
    if (last != null) {
      val base = Art.color(last.albumId)
      T.useAccent(base)
      val hero = FrameLayout(a)
      // the cover itself is the hero, not a coloured panel: full-bleed, scrimmed so the type stays readable
      val heroArt = W.img()
      heroArt.scaleType = ImageView.ScaleType.CENTER_CROP
      Ui.art(heroArt, last.albumId, 720, 0f, Lib.displayTitle(last))
      hero.addView(heroArt, FrameLayout.LayoutParams(-1, -1))
      val scrim = View(a)
      scrim.background = android.graphics.drawable.GradientDrawable(
        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(T.a(T.pal.bg, 0.34f), T.a(T.pal.bg, 0.55f), T.a(T.pal.bg, 0.84f), T.pal.bg)
      )
      hero.addView(scrim, FrameLayout.LayoutParams(-1, -1))
      val hc = W.col()
      hc.setPadding(T.dp(20f), T.dp(16f), T.dp(20f), T.dp(18f))
      hc.addView(View(a), LinearLayout.LayoutParams(1, 0, 1f))
      hc.addView(W.tv(L.t("PICK UP WHERE YOU LEFT", "كمّل من حيث ما وقفت"), 9.5f, 0xD9FFFFFF.toInt(), 700), W.lp(-2f, -2f))
      val ht = W.tv1(Lib.displayTitle(last), 27f, 0xFFFFFFFF.toInt(), 700)
      ht.letterSpacing = -0.01f
      hc.addView(ht, W.lp(-2f, -2f, 0f, 7f))
      hc.addView(W.tv1(Lib.subtitle(last), 12.5f, 0xD9FFFFFF.toInt(), 500), W.lp(-2f, -2f, 0f, 2f))
      hc.addView(W.space(1f, 14f))
      // one compact round control, so the title stays the loudest thing in the hero
      val btn = W.tv(if (Engine.playing()) "\u2016" else "\u25B6", 15f, T.accentInk, 700)
      btn.gravity = Gravity.CENTER
      btn.background = W.rr(T.accent, 999f)
      btn.isClickable = true
      btn.setOnClickListener {
        if (Engine.exo != null && Engine.current() != null) Engine.toggle()
        else Engine.play(a, Lib.songs, Lib.songs.indexOfFirst { it.id == last.id }.coerceAtLeast(0))
      }
      val hwrap = W.row()
      hwrap.addView(btn, LinearLayout.LayoutParams(T.dp(44f), T.dp(44f)))
      hc.addView(hwrap, W.lp(-1f, -2f))
      hero.addView(hc, FrameLayout.LayoutParams(-1, -1))
      col.addView(hero, W.lp(-2f, 184f))
    }

    // shelf: recently played albums, shuffle as a small action on the header
    val recent = Store.recent(24).mapNotNull { Lib.song(it)?.albumId }.distinct().take(10)
      .mapNotNull { id -> Lib.albums.firstOrNull { it.id == id } }
    if (recent.isNotEmpty()) {
      val sec = pad()
      sec.addView(shelfHeader(L.t("Recently played", "اتشغّلت قريب"), Ic.shuffle) {
        Engine.play(a, Lib.songs.shuffled(), 0, true)
      }, W.lp(-2f, -2f, 0f, 10f))
      col.addView(sec)
      col.addView(albumShelf(a, recent))
    }

    // shelf: newest audio, same grammar as the albums
    val newest = Lib.songs.sortedByDescending { it.added }.take(10)
    if (newest.isNotEmpty()) {
      val sec = pad()
      sec.addView(shelfHeader(L.t("New in your library", "جديد في مكتبتك"), Ic.play_arrow) {
        Engine.play(a, newest, 0, false)
      }, W.lp(-2f, -2f, 0f, 10f))
      col.addView(sec)
      col.addView(songShelf(a, newest))
    }

    val top = Store.mostPlayed(6).mapNotNull { Lib.song(it) }
    if (top.isNotEmpty()) {
      val sec = pad()
      sec.addView(shelfHeader(L.t("Most played", "الأكثر تشغيلًا"), null, null), W.lp(-2f, -2f, 0f, 10f))
      col.addView(sec)
      col.addView(songShelf(a, top))
    }

    scroll.addView(col, android.widget.FrameLayout.LayoutParams(-1, -2))
    return scroll
  }

  private fun shelfHeader(title: String, icon: String?, onAction: (() -> Unit)?): LinearLayout {
    val r = W.row()
    val t = W.tv(title, 19f, T.pal.ink, 700)
    t.letterSpacing = -0.01f
    r.addView(t, W.lpW(1f, -2f))
    if (icon != null) r.addView(W.iconButton(icon, 17f, T.accent, 8) { onAction?.invoke() })
    return r
  }

  private fun albumShelf(a: Activity, list: List<Album>): View {
    val hs = Ui.hscroll()
    val hr = W.row()
    hr.setPadding(T.dp(20f), 0, T.dp(20f), 0)
    val cardW = T.dp(148f)
    for (al in list) {
      val c = Ui.albumCard(al, cardW) { Engine.play(a, Lib.songsOf(al.id), 0, false) }
      c.setOnLongClickListener { Actions.album(a, al); true }
      hr.addView(c, W.lp(-2f, -2f, 0f, 0f, 12f, 0f))
    }
    hs.addView(hr)
    return hs
  }

  private fun songShelf(a: Activity, list: List<Song>): View {
    val hs = Ui.hscroll()
    val hr = W.row()
    hr.setPadding(T.dp(20f), 0, T.dp(20f), 0)
    val cardW = T.dp(148f)
    for ((i, s) in list.withIndex()) {
      val c = W.col()
      c.isClickable = true
      c.setOnClickListener { Engine.play(a, list, i, false) }
      val iv = W.img()
      Ui.art(iv, s.albumId, 400, 14f, Lib.displayTitle(s))
      c.addView(iv, LinearLayout.LayoutParams(cardW, cardW))
      c.addView(W.tv1(Lib.displayTitle(s), 13f, T.pal.ink, 600), W.lp(-2f, -2f, 0f, 8f))
      c.addView(W.tv1(Lib.subtitle(s), 11.5f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 2f))
      hr.addView(c, W.lp(-2f, -2f, 0f, 0f, 12f, 0f))
    }
    hs.addView(hr)
    return hs
  }

  fun library(a: Activity): View {
    val wrap = W.col()
    val head = pad()
    val r = W.row()
    val c = W.col()
    c.addView(W.tv(L.t("Library", "المكتبة"), 30f, T.pal.ink, 700), W.lp(-2f, -2f))
    c.addView(W.tv(
      L.n(Lib.songs.size, "1 song", "${Lib.songs.size} songs", "أغنية واحدة", "${Lib.songs.size} أغنية") +
        " · " + L.t("${Lib.albums.size} albums", "${Lib.albums.size} ألبومات"),
      12.5f, T.pal.ink2, 400
    ), W.lp(-2f, -2f, 0f, 5f))
    r.addView(c, W.lpW(1f, -2f))
    head.addView(r)
    wrap.addView(head)

    val tabsRow = Ui.hscroll()
    val tr = W.row()
    tr.setPadding(T.dp(20f), T.dp(6f), T.dp(20f), T.dp(10f))
    val names = listOf(
      L.t("Songs", "الأغاني"), L.t("Albums", "الألبومات"), L.t("Artists", "الفنانون"),
      L.t("Folders", "المجلدات"), L.t("Genres", "الأنواع"), L.t("Playlists", "قوائم التشغيل")
    )
    val holder = FrameLayout(a)
    for ((i, n) in names.withIndex()) {
      val chip = Ui.chip(n, LibraryTab.sel == i) { LibraryTab.sel = i; libraryRefresh(a, holder) }
      tr.addView(chip, W.lp(-2f, -2f, 0f, 0f, 8f, 0f))
    }
    tabsRow.addView(tr)
    wrap.addView(tabsRow)
    val selBar = FrameLayout(a)
    wrap.addView(selBar)
    selBar.visibility = View.GONE
    if (Sel.on) {
      selBar.visibility = View.VISIBLE
      selBar.removeAllViews()
      val bar = W.row()
      bar.background = W.rr(T.accentSoft, 14f)
      bar.setPadding(T.dp(14f), T.dp(8f), T.dp(8f), T.dp(8f))
      bar.addView(W.tv(
        L.n(Sel.ids.size, "1 selected", "${Sel.ids.size} selected", "اتاختارت واحدة", "اتاختاروا ${Sel.ids.size}"),
        13f, T.pal.ink, 600), W.lpW(1f, -2f))
      val chosen = { Sel.ids.mapNotNull { id -> Lib.song(id) } }
      bar.addView(W.iconButton(Ic.play_arrow, 20f, T.accent, 8) {
        val list = chosen(); if (list.isNotEmpty()) Engine.play(a, list, 0, false); Sel.clear(); libraryRefresh(a, holder)
      })
      bar.addView(W.iconButton(Ic.queue_music, 20f, T.accent, 8) {
        val list = chosen(); if (list.isNotEmpty()) { Engine.addToQueue(list); Ui.toast(L.t("Added to queue", "اتضافت للطابور")) }
        Sel.clear(); libraryRefresh(a, holder)
      })
      bar.addView(W.iconButton(Ic.playlist_play, 20f, T.accent, 8) {
        Actions.addToPlaylist(a, chosen()); Sel.clear(); libraryRefresh(a, holder)
      })
      bar.addView(W.iconButton(Ic.close, 20f, T.pal.ink2, 8) { Sel.clear(); libraryRefresh(a, holder) })
      selBar.addView(bar, FrameLayout.LayoutParams(-1, -2).apply { setMargins(T.dp(20f), 0, T.dp(20f), T.dp(8f)) })
    }
    wrap.addView(holder, W.lpV(1f))
    libraryRefresh(a, holder)
    return wrap
  }

  private val tabViews = HashMap<Int, View>()
  private var tabGeneration = -1

  private fun libraryRefresh(a: Activity, holder: FrameLayout) {
    if (tabGeneration != Lib.generation) { tabViews.clear(); tabGeneration = Lib.generation }
    val cached = tabViews[LibraryTab.sel]
    holder.removeAllViews()
    if (cached != null) {
      (cached.parent as? android.view.ViewGroup)?.removeView(cached)
      holder.addView(cached, FrameLayout.LayoutParams(-1, -1))
      return
    }
    val built: View = when (LibraryTab.sel) {
      0 -> {
        if (Ui.plainLists || Sel.on) {
          val sc = Ui.vscroll()
          val cl = W.col()
          Lib.sortedSongs().forEachIndexed { i, s ->
            val row = Ui.songRow(s, Engine.current()?.id == s.id, true,
              {
                if (Sel.on) { Sel.toggle(s.id); libraryRefresh(a, holder) }
                else Engine.play(a, Lib.sortedSongs(), i, Store.shuffle)
              },
              { if (!Sel.on) { Sel.on = true; Sel.ids.add(s.id); libraryRefresh(a, holder) } else Actions.song(a, s) })
            if (Sel.on) {
              val check = W.icon(if (Sel.ids.contains(s.id)) Ic.check_circle else Ic.radio_button_unchecked, 20f,
                if (Sel.ids.contains(s.id)) T.accent else T.pal.ink3)
              row.addView(check, 0, W.lp(-2f, -2f, 0f, 0f, 12f, 0f))
            }
            cl.addView(row)
          }
          sc.addView(cl)
          sc
        } else {
          val rv = recycler(a)
          val ad = SongAdapter(Lib.sortedSongs(), { s, i -> Engine.play(a, Lib.sortedSongs(), i, Store.shuffle) }, { s -> Actions.song(a, s) })
          ad.nowPlayingId = Engine.current()?.id ?: -1
          rv.adapter = ad
          rv
        }
      }
      1 -> albumGrid(a)
      2 -> artistList(a)
      3 -> folderList(a)
      4 -> genreList(a)
      else -> playlistList(a)
    }
    if (!Sel.on) tabViews[LibraryTab.sel] = built
    holder.addView(built, FrameLayout.LayoutParams(-1, -1))
  }

  private fun albumGrid(a: Activity): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    col.setPadding(T.dp(20f), T.dp(6f), T.dp(20f), T.dp(24f))
    val cols = 2
    var row = W.row()
    val gap = T.dp(14f)
    val width = (T.ctx.resources.displayMetrics.widthPixels - T.dp(40f) - gap) / cols
    Lib.albums.forEachIndexed { i, al ->
      val card = Ui.albumCard(al, width) { Engine.play(a, Lib.songsOf(al.id), 0, false) }
      card.setOnLongClickListener { Actions.album(a, al); true }
      row.addView(card, LinearLayout.LayoutParams(width, -2).apply { marginEnd = gap })
      if ((i + 1) % cols == 0) { col.addView(row); col.addView(W.space(1f, 18f)); row = W.row() }
    }
    if (row.childCount > 0) col.addView(row)
    scroll.addView(col, android.widget.FrameLayout.LayoutParams(-1, -2))
    return scroll
  }

  private fun artistList(a: Activity): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    for (ar in Lib.artists) {
      val r = W.row()
      r.setPadding(T.dp(20f), T.dp(8f), T.dp(20f), T.dp(8f))
      r.isClickable = true
      r.setOnClickListener { Engine.play(a, Lib.songsBy(ar.id, ar.name), 0, false) }
      val circle = W.tv(ar.name.take(1).uppercase(), 16f, T.accent, 600)
      circle.gravity = Gravity.CENTER
      circle.background = W.rr(T.accentSoft, 999f)
      r.addView(circle, W.lp(44f, 44f))
      val c = W.col()
      c.addView(W.tv1(ar.name, 15f, T.pal.ink, 500), W.lp(-2f, -2f))
      c.addView(W.tv(L.n(ar.songs, "1 song", "${ar.songs} songs", "أغنية", "${ar.songs} أغنية") + " · " + L.n(ar.albums, "1 album", "${ar.albums} albums", "ألبوم", "${ar.albums} ألبومات"), 12f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 3f))
      r.addView(c, W.lpW(1f, -2f, 14f, 0f, 0f, 0f))
      col.addView(r)
    }
    scroll.addView(col)
    return scroll
  }

  private fun folderList(a: Activity): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    for (f in Lib.folders) {
      col.addView(Ui.iconRow(Ic.folder, f.name, L.n(f.count, "1 song", "${f.count} songs", "أغنية", "${f.count} أغنية")) {
        Engine.play(a, Lib.songsIn(f.path), 0, false)
      })
    }
    scroll.addView(col)
    return scroll
  }

  private fun genreList(a: Activity): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    for (g in Lib.genres) {
      col.addView(Ui.iconRow(Ic.label, g.name,
        L.n(g.count, "1 song", "${g.count} songs", "أغنية", "${g.count} أغنية")) {
        val list = Lib.songsOfGenre(g.id)
        if (list.isNotEmpty()) Engine.play(a, list, 0, false)
      })
    }
    scroll.addView(col)
    return scroll
  }

  private fun playlistList(a: Activity): View {
    val scroll = Ui.vscroll()
    val col = W.col()
    val newRow = Ui.iconRow(Ic.add, L.t("New playlist", "قائمة جديدة"), L.t("Collect tracks you want together", "اجمع الأغاني اللي تحبها مع بعض")) {
      newPlaylist(a)
    }
    col.addView(newRow)
    for (p in Store.playlists()) {
      col.addView(Ui.iconRow(Ic.playlist_play, p.name,
        L.n(p.ids.size, "1 song", "${p.ids.size} songs", "أغنية", "${p.ids.size} أغنية")) {
        val songs = p.ids.mapNotNull { Lib.song(it) }
        if (songs.isNotEmpty()) Engine.play(a, songs, 0, false)
      })
    }
    scroll.addView(col)
    return scroll
  }

  fun newPlaylist(a: Activity, onDone: (() -> Unit)? = null) {
    val input = EditText(a)
    input.hint = L.t("Playlist name", "اسم القائمة")
    input.setTextColor(T.pal.ink)
    val d = AlertDialog.Builder(a)
      .setTitle(L.t("New playlist", "قائمة جديدة"))
      .setView(input)
      .setPositiveButton(L.t("Create", "إنشاء")) { _, _ ->
        val name = input.text.toString().trim()
        if (name.isNotEmpty()) { Store.createPlaylist(name); onDone?.invoke() }
      }
      .setNegativeButton(L.t("Cancel", "إلغاء"), null)
      .create()
    d.show()
  }
}

object LibraryTab { var sel = 0 }

/** Multi-select state for the song list: long press starts it, a tap toggles. */
object Sel {
  var on = false
  val ids = linkedSetOf<Long>()
  fun clear() { on = false; ids.clear() }
  fun toggle(id: Long) { if (!ids.remove(id)) ids.add(id); if (ids.isEmpty()) on = false }
}

object Actions {
  fun song(a: Activity, s: Song) {
    val c = W.col()
    c.setPadding(0, T.dp(4f), 0, 0)
    val fav = Store.fav(s.id)
    val rows = listOf(
      Triple(Ic.play_arrow, L.t("Play now", "شغّلها"), {
        Engine.play(a, listOf(s), 0, false)
      }),
      Triple(Ic.playlist_add, L.t("Play next", "شغّلها بعد الحالية"), {
        Engine.playNext(listOf(s)); Ui.toast(L.t("Queued next", "هتشتغل بعد الحالية"))
      }),
      Triple(Ic.queue_music, L.t("Add to queue", "ضيفها للطابور"), {
        Engine.addToQueue(listOf(s)); Ui.toast(L.t("Added to queue", "اتضافت للطابور"))
      }),
      Triple(if (fav) Ic.favorite else Ic.favorite_border,
        if (fav) L.t("Remove from favourites", "شيلها من المفضلة") else L.t("Add to favourites", "ضيفها للمفضلة"), {
          Store.toggleFav(s.id); Ui.toast(L.t("Saved", "اتحفظت")); refreshAll()
        }),
      Triple(Ic.playlist_play, L.t("Add to playlist", "ضيفها لقائمة"), {
        addToPlaylist(a, listOf(s))
      }),
      Triple(Ic.image, L.t("Set cover image", "اختار صورة للغلاف"), {
        pickCover(a, s)
      }),
      Triple(Ic.info, L.t("Song info", "معلومات الأغنية"), {
        info(a, s)
      })
    )
    for ((icon, label, act) in rows) {
      c.addView(Ui.iconRow(icon, label, "") { act() })
    }
    val d = Ui.sheet(a, s.title, c)
    d.show()
    c.children().forEach { it.setOnClickListener { v -> } }
  }

  fun album(a: Activity, al: Album) {
    val c = W.col()
    c.addView(Ui.iconRow(Ic.play_arrow, L.t("Play album", "شغّل الألبوم"), "") {
      Engine.play(a, Lib.songsOf(al.id), 0, false)
    })
    c.addView(Ui.iconRow(Ic.shuffle, L.t("Shuffle album", "شغّل عشوائي"), "") {
      Engine.play(a, Lib.songsOf(al.id).shuffled(), 0, true)
    })
    c.addView(Ui.iconRow(Ic.queue_music, L.t("Add album to queue", "ضيف الألبوم للطابور"), "") {
      Engine.addToQueue(Lib.songsOf(al.id)); Ui.toast(L.t("Added to queue", "اتضاف للطابور"))
    })
    Ui.sheet(a, al.title, c).show()
  }

  fun addToPlaylist(a: Activity, songs: List<Song>) {
    val c = W.col()
    for (p in Store.playlists()) {
      c.addView(Ui.iconRow(Ic.playlist_play, p.name,
        L.n(p.ids.size, "1 song", "${p.ids.size} songs", "أغنية", "${p.ids.size} أغنية")) {
        val list = Store.playlists()
        list.firstOrNull { it.id == p.id }?.let { it.ids.addAll(songs.map { s -> s.id }) }
        Store.savePlaylists(list)
        Ui.toast(L.t("Added to ${p.name}", "اتضافت في ${p.name}"))
        refreshAll()
      })
    }
    c.addView(Ui.iconRow(Ic.add, L.t("New playlist", "قائمة جديدة"), "") {
      Screens.newPlaylist(a) {}
    })
    Ui.sheet(a, L.t("Add to playlist", "ضيف لقائمة"), c).show()
  }

  /** A cover of his own for this album or track: the picker, then MainActivity copies it in. */
  fun pickCover(a: Activity, s: Song) {
    Shell.pickCoverKey = Store.coverKey(s)
    try {
      val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "image/*"
      }
      a.startActivityForResult(i, 91)
    } catch (t: Throwable) {
      Shell.pickCoverKey = null
      Ui.toast(L.t("No file picker on this phone", "مفيش اختيار ملفات على التليفون"))
    }
  }

  fun info(a: Activity, s: Song) {
    val c = W.col()
    val lines = listOf(
      L.t("Title", "الاسم") to s.title,
      L.t("Artist", "الفنان") to s.artist,
      L.t("Album", "الألبوم") to s.album,
      L.t("Duration", "المدة") to W.fmt(s.dur),
      L.t("Format", "الصيغة") to s.mime.substringAfterLast('/').uppercase(),
      L.t("Size", "الحجم") to String.format("%.1f MB", s.size / 1048576f),
      L.t("File", "الملف") to s.path.substringAfterLast('/'),
      L.t("Folder", "المجلد") to s.path.substringBeforeLast('/')
    )
    for ((k, v) in lines) {
      val r = W.row()
      r.setPadding(0, T.dp(9f), 0, T.dp(9f))
      r.addView(W.tv(k, 12.5f, T.pal.ink2, 500), W.lpW(0.4f, -2f))
      val vt = W.tv(v, 12.5f, T.pal.ink, 500)
      vt.gravity = if (T.rtl) Gravity.LEFT else Gravity.RIGHT
      r.addView(vt, W.lpW(0.6f, -2f))
      c.addView(r)
    }
    Ui.sheet(a, L.t("Song info", "معلومات الأغنية"), c).show()
  }
}

fun View.children(): List<View> = (0 until (this as android.view.ViewGroup).childCount).map { getChildAt(it) }

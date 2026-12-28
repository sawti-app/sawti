package com.mostafa.music

import android.app.Activity
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import java.io.File

object Sheets {
  private fun slider(value: Int, min: Int, max: Int, onChange: (Int) -> Unit): SeekBar {
    val sb = SeekBar(T.ctx)
    sb.max = max - min
    sb.progress = (value - min).coerceIn(0, max - min)
    sb.progressTintList = ColorStateList.valueOf(T.accent)
    sb.thumbTintList = ColorStateList.valueOf(T.accent)
    sb.progressBackgroundTintList = ColorStateList.valueOf(T.pal.surf3)
    sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
      override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { if (fromUser) onChange(p + min) }
      override fun onStartTrackingTouch(s: SeekBar?) {}
      override fun onStopTrackingTouch(s: SeekBar?) {}
    })
    return sb
  }

  fun equalizer(a: Activity) {
    val c = W.col()
    val head = W.row()
    head.addView(W.tv(L.t("Equalizer", "إيكولايزر"), 15f, T.pal.ink, 600), W.lpW(1f, -2f))
    val state = W.tv(if (Store.eqOn) L.t("On", "مفعّل") else L.t("Off", "متوقف"), 12f, T.accent, 600)
    state.setPadding(T.dp(14f), T.dp(8f), T.dp(14f), T.dp(8f))
    state.background = W.ripple(T.accentSoft, 999f)
    state.setOnClickListener {
      Store.eqOn = !Store.eqOn
      state.text = if (Store.eqOn) L.t("On", "مفعّل") else L.t("Off", "متوقف")
      Engine.applyEq()
    }
    head.addView(state)
    c.addView(head, W.lp(-2f, -2f, 0f, 10f))

    val presets = listOf(
      L.t("Flat", "مسطح") to floatArrayOf(0f, 0f, 0f, 0f, 0f),
      L.t("Bass", "باس") to floatArrayOf(0.8f, 0.5f, 0f, 0f, -0.1f),
      L.t("Vocal", "غناء") to floatArrayOf(-0.2f, 0f, 0.4f, 0.5f, 0.2f),
      L.t("Rock", "روك") to floatArrayOf(0.5f, 0.3f, -0.1f, 0.3f, 0.5f),
      L.t("Club", "كلوب") to floatArrayOf(0.6f, 0.4f, 0.2f, 0.4f, 0.6f)
    )
    val pr = Ui.hscroll()
    val prRow = W.row()
    prRow.setPadding(0, 0, 0, T.dp(6f))
    val bands = Store.eqBands
    for ((name, values) in presets) {
      prRow.addView(Ui.chip(name, false) {
        for (i in 0 until 5) bands[i] = values[i]
        Store.eqBands = bands
        if (!Store.eqOn) { Store.eqOn = true; state.text = L.t("On", "مفعّل") }
        Engine.applyEq()
      }, W.lp(-2f, -2f, 0f, 0f, 8f, 0f))
    }
    pr.addView(prRow)
    c.addView(pr)

    val labels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    for (i in 0 until 5) {
      val r = W.row()
      r.setPadding(0, T.dp(4f), 0, T.dp(4f))
      val l = W.tv(labels[i], 11.5f, T.pal.ink2, 500)
      r.addView(l, W.lp(52f, -2f))
      r.addView(slider((bands[i] * 100).toInt(), -100, 100) { v ->
        bands[i] = v / 100f
        Store.eqBands = bands
        if (!Store.eqOn) { Store.eqOn = true; state.text = L.t("On", "مفعّل") }
        Engine.applyEq()
      }, W.lpW(1f, -2f))
      c.addView(r)
    }
    c.addView(W.space(1f, 8f))
    c.addView(labelRow(L.t("Bass boost", "تقوية الباس"), Store.bass, { v -> Store.bass = v; Engine.applyEq() }))
    c.addView(labelRow(L.t("Surround", "محيطي"), Store.virt, { v -> Store.virt = v; Engine.applyEq() }))
    Ui.sheet(a, null, c).show()
  }

  private fun labelRow(name: String, value: Int, onChange: (Int) -> Unit): LinearLayout {
    val r = W.row()
    r.setPadding(0, T.dp(2f), 0, T.dp(2f))
    r.addView(W.tv(name, 11.5f, T.pal.ink2, 500), W.lp(76f, -2f))
    r.addView(slider(value, 0, 100, onChange), W.lpW(1f, -2f))
    return r
  }

  fun sleep(a: Activity) {
    val c = W.col()
    val opts = listOf(
      L.t("Off", "إيقاف") to 0,
      L.t("5 minutes", "٥ دقايق") to 5,
      L.t("15 minutes", "١٥ دقيقة") to 15,
      L.t("30 minutes", "٣٠ دقيقة") to 30,
      L.t("45 minutes", "٤٥ دقيقة") to 45,
      L.t("60 minutes", "ساعة") to 60
    )
    for ((label, min) in opts) {
      c.addView(Ui.iconRow(Ic.timer, label, "") {
        if (min == 0) Engine.cancelSleep() else Engine.sleepIn(min)
        Ui.toast(if (min == 0) L.t("Sleep timer off", "المؤقت اتوقف") else L.t("Stopping in $min minutes", "هيوقف بعد $min دقيقة"))
      })
    }
    c.addView(Ui.iconRow(Ic.music_off, L.t("End of track", "آخر الأغنية"), "") {
      Engine.sleepAtTrackEnd()
      Ui.toast(L.t("Stops at the end of this track", "هيوقف في آخر الأغنية"))
    })
    // any length he wants, not only the five presets
    val row = W.row()
    row.gravity = android.view.Gravity.CENTER_VERTICAL
    row.setPadding(T.dp(4f), T.dp(10f), T.dp(4f), T.dp(4f))
    val field = android.widget.EditText(a)
    field.hint = L.t("Minutes", "دقايق")
    field.inputType = android.text.InputType.TYPE_CLASS_NUMBER
    field.setTextSize(14f)
    field.setTextColor(T.pal.ink)
    field.setHintTextColor(T.pal.ink3)
    field.background = W.rr(T.pal.surf3, 14f)
    field.setPadding(T.dp(12f), T.dp(8f), T.dp(12f), T.dp(8f))
    row.addView(field, W.lpW(1f, -2f, 0f, 0f, 10f, 0f))
    val go = Ui.chip(L.t("Set", "اضبط"), false) {
      val min = field.text.toString().toIntOrNull() ?: 0
      if (min in 1..600) {
        Engine.sleepIn(min)
        Ui.toast(L.t("Stopping in " + min + " minutes", "هيوقف بعد " + min + " دقيقة"))
        (field.parent?.parent as? android.app.Dialog)?.dismiss()
      } else Ui.toast(L.t("Type a number of minutes", "اكتب عدد الدقايق"))
    }
    go.tag = "sleep.set"
    row.addView(go, W.lp(-2f, -2f))
    c.addView(row, W.lp(-1f, -2f))
    Ui.sheet(a, L.t("Sleep timer", "مؤقت النوم"), c).show()
  }

  fun queue(a: Activity) {
    val c = W.col()
    val q = Engine.q()
    if (q.isEmpty()) {
      c.addView(Ui.empty(Ic.queue_music, L.t("Queue is empty", "الطابور فاضي"), L.t("Play something first.", "شغّل حاجة الأول.")))
    } else {
      val scroll = Ui.vscroll()
      val list = W.col()
      val cur = Engine.current()
      q.forEachIndexed { i, s ->
        val r = W.row()
        r.setPadding(T.dp(4f), T.dp(8f), T.dp(4f), T.dp(8f))
        val t = W.tv1(s.title, 14f, if (s.id == cur?.id) T.accent else T.pal.ink, 500)
        r.addView(t, W.lpW(1f, -2f))
        r.addView(W.tv(W.fmt(s.dur), 11.5f, T.pal.ink3, 500), W.lp(-2f, -2f, 0f, 0f, 10f, 0f))
        r.addView(W.iconButton(Ic.close, 16f, T.pal.ink3, 4) { Engine.removeAt(i); Ui.toast(L.t("Removed", "اتشالت")) })
        r.isClickable = true
        r.setOnClickListener { Engine.playAt(i) }
        list.addView(r)
      }
      scroll.addView(list)
      c.addView(scroll, W.lp(-2f, 300f))
    }
    Ui.sheet(a, L.t("Up next", "اللي بعده"), c).show()
  }

  /**
   * Quick filters: what the Library shows, and the two manual switches. Counts come from the same
   * rows the scan produced, so they can never disagree with the Settings numbers.
   */
  /** The five orders, in a sheet, wherever a list can be ordered. */
  fun sort(a: Activity) {
    val c = W.col()
    val d = Ui.sheet(a, L.t("Sort", "الترتيب"), c)
    sortNames().forEachIndexed { i, name ->
      c.addView(Ui.iconRow(if (Store.sortSongs == i) Ic.check_circle else Ic.sort, name,
        if (Store.sortSongs == i) L.t("current", "الحالي") else "") {
        Store.sortSongs = i
        Lib.invalidate()
        d.dismiss()
        refreshAll()
      })
    }
    d.show()
  }

  fun filters(a: Activity, folder: String?) {
    val c = W.col()
    val d = Ui.sheet(a, L.t("Show", "اعرض"), c)
    fun pick(i: Int) {
      Lib.filter = i
      d.dismiss()
      Shell.onTab?.invoke(-4)
    }
    data class F(val i: Int, val name: String, val n: Int)
    val list = listOf(
      F(0, L.t("Music", "مزيكا"), Lib.songs.size),
      F(1, L.t("Recordings", "تسجيلات"), Lib.recordings.size),
      F(2, L.t("Recitations", "تلاوات"), Lib.songs.count { Lib.isRecitation(it) }),
      F(3, L.t("Video audio", "صوت من فيديو"), (Lib.songs + Lib.recordings).count { Lib.isVideoDerived(it) })
    )
    for (f in list) {
      c.addView(Ui.iconRow(if (Lib.filter == f.i) Ic.check_circle else Ic.music_note, f.name,
        Lib.countLabel(f.n, L.t("track", "مقطع"), L.t("tracks", "مقاطع"))) { pick(f.i) })
    }
    if (folder != null && folder.isNotBlank()) {
      c.addView(Ui.iconRow(Ic.folder_off, L.t("Hide this folder", "اخفي المجلد ده"), folder.substringAfterLast('/')) {
        Store.hiddenFolders = Store.hiddenFolders + folder
        Lib.refilter()
        d.dismiss()
        Shell.onTab?.invoke(-1)
      })
    }
    val hiddenCount = Store.hiddenIds.size + Store.hiddenFolders.size
    c.addView(Ui.iconRow(Ic.restore, L.t("Show everything again", "رجّع كل حاجة"),
      if (hiddenCount == 0) L.t("nothing hidden", "مفيش مخفي") else hiddenCount.toString()) {
      Store.hiddenIds = emptySet()
      Store.hiddenFolders = emptySet()
      Lib.refilter()
      d.dismiss()
      Shell.onTab?.invoke(-4)
    })
    d.show()
  }

  /**
   * The library rules, in his hands: every folder the scan found, with a switch, so he can leave
   * out what he does not want to see and put it back. Nothing here is guessed for him.
   */
  fun libraryRules(a: Activity) {
    val c = W.col()
    val d = Ui.sheet(a, L.t("Library rules", "قواعد المكتبة"), c)
    fun refresh() { d.dismiss(); rescan(a) { Shell.onTab?.invoke(-4) }; libraryRules(a) }

    c.addView(Ui.iconRow(
      if (Store.hideVideoAudio) Ic.check_circle else Ic.music_note,
      L.t("Leave out video audio", "استبعد الصوت اللي من فيديو"),
      L.t("SnapTube and the like", "سناب تيوب وغيرها")
    ) {
      Store.hideVideoAudio = !Store.hideVideoAudio
      refresh()
    })
    val scroll = Ui.vscroll()
    val box = W.col()
    val folders = Lib.folders.sortedByDescending { it.count }.take(40)
    if (folders.isEmpty()) {
      box.addView(Ui.empty(Ic.folder_off, L.t("No folders yet", "مفيش مجلدات لسه"),
        L.t("Scan the library first.", "اعمل فحص للمكتبة الأول.")))
    }
    for (f in folders) {
      val out = Store.hiddenFolders.contains(f.path)
      box.addView(Ui.iconRow(
        if (out) Ic.folder_off else Ic.folder,
        f.name.ifBlank { f.path },
        Lib.countLabel(f.count, L.t("track", "مقطع"), L.t("tracks", "مقاطع")),
        if (out) L.t("left out", "مستبعد") else L.t("in", "موجود")
      ) {
        val set = Store.hiddenFolders.toMutableSet()
        if (out) set.remove(f.path) else set.add(f.path)
        Store.hiddenFolders = set
        refresh()
      })
    }
    scroll.addView(box)
    c.addView(scroll, W.lp(-2f, 300f))
    c.addView(Ui.iconRow(Ic.restore, L.t("Show everything again", "رجّع كل حاجة"), "") {
      Store.hiddenFolders = emptySet()
      Store.hiddenIds = emptySet()
      Store.hideVideoAudio = false
      refresh()
    })
    d.show()
  }

  /** The last few failures, with when and where, and a way to clear them. */
  fun problems(a: Activity) {
    val c = W.col()
    val list = Faults.list()
    val d = Ui.sheet(a, L.t("Problems", "المشاكل"), c)
    if (list.isEmpty()) {
      c.addView(
        Ui.empty(Ic.check_circle, L.t("Nothing recorded", "مفيش حاجة متسجلة"),
          L.t("When something fails it appears here with the time and the place.", "لو حاجة باظت هتظهر هنا بالوقت والمكان."))
      )
    } else {
      val scroll = Ui.vscroll()
      val box = W.col()
      for (f in list) {
        val r = W.col()
        r.setPadding(0, T.dp(7f), 0, T.dp(7f))
        r.addView(W.tv(f.where, 13f, T.pal.ink, 600), W.lp(-2f, -2f))
        r.addView(W.tv(f.when_(), 11f, T.pal.ink3, 500), W.lp(-2f, -2f))
        r.addView(W.tv(f.message, 11.5f, T.pal.ink2, 400), W.lp(-2f, -2f, 0f, 2f, 0f, 0f))
        box.addView(r, W.lp(-2f, -2f))
      }
      scroll.addView(box)
      c.addView(scroll, W.lp(-2f, 320f))
      c.addView(Ui.iconRow(Ic.delete_sweep, L.t("Clear all", "امسح الكل"), "") {
        Faults.clear()
        d.dismiss()
        Shell.onTab?.invoke(-4)
        Ui.toast(L.t("Cleared", "اتمسحت"))
      })
    }
    d.show()
  }

  fun lyrics(a: Activity, s: Song) {
    val c = W.col()
    val lrc = readLrc(s)
    if (lrc.isEmpty()) {
      c.addView(
        Ui.empty(Ic.lyrics, L.t("No lyrics", "مفيش كلمات"),
          L.t("Put a .lrc file next to the song, with the same name.", "حط ملف .lrc جنب الأغنية بنفس الاسم."))
      )
    } else {
      val scroll = Ui.vscroll()
      val list = W.col()
      val texts = lrc.map { it.second }
      val views = ArrayList<TextView>()
      for (t in texts) {
        val tv = W.tv(t, 14f, T.pal.ink2, 500)
        tv.setPadding(0, T.dp(7f), 0, T.dp(7f))
        views.add(tv)
        list.addView(tv)
      }
      scroll.addView(list)
      c.addView(scroll, W.lp(-2f, 320f))
      val h = Handler(Looper.getMainLooper())
      fun highlight() {
        val pos = Engine.position()
        var idx = 0
        for (i in lrc.indices) if (lrc[i].first <= pos) idx = i
        views.forEachIndexed { i, v ->
          v.setTextColor(if (i == idx) T.pal.ink else T.pal.ink2)
          v.typeface = T.type(if (i == idx) 600 else 500)
        }
        scroll.post { scroll.smoothScrollTo(0, (views[idx].top - scroll.height / 3).coerceAtLeast(0)) }
        h.postDelayed({ if (scroll.isAttachedToWindow) highlight() }, 900)
      }
      highlight()
    }
    Ui.sheet(a, L.t("Lyrics", "الكلمات"), c).show()
  }

  /** Sidecar .lrc next to the audio file; timestamps in ms, empty list when there is none. */
  /**
   * The sidecar lyric file for a track. Under scoped storage a file path is not a way to read
   * anything, and on an SD card it is not even the right path, so the file is found through
   * MediaStore and read through the resolver. A real absolute path is still tried last, because on
   * some phones the sidecar is not indexed at all.
   */
  private fun lrcText(s: Song): String? {
    val ctx = T.ctx
    val base = s.path.substringBeforeLast('.').substringAfterLast('/')
    if (base.isBlank()) return null
    val uri = android.provider.MediaStore.Files.getContentUri("external")
    try {
      ctx.contentResolver.query(
        uri,
        arrayOf(android.provider.MediaStore.Files.FileColumns._ID,
          android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME),
        android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME + " IN (?,?)",
        arrayOf("$base.lrc", "$base.LRC"), null
      )?.use { cur ->
        while (cur.moveToNext()) {
          val id = cur.getLong(0)
          val one = android.content.ContentUris.withAppendedId(uri, id)
          val text = try {
            ctx.contentResolver.openInputStream(one)?.use { it.readBytes().toString(Charsets.UTF_8) }
          } catch (t: Throwable) {
            Faults.record("lyrics stream", t); null
          }
          if (!text.isNullOrBlank()) return text
        }
      }
    } catch (t: Throwable) {
      Faults.record("lyrics query", t)
    }
    val f = listOf(File("${s.path.substringBeforeLast('.')}.lrc"),
      File("${s.path.substringBeforeLast('.')}.LRC")).firstOrNull { it.exists() && it.canRead() }
    return try { f?.readText() } catch (t: Throwable) { null }
  }

  fun readLrc(s: Song): List<Pair<Long, String>> {
    try {
      val text = lrcText(s) ?: return emptyList()
      val out = ArrayList<Pair<Long, String>>()
      val re = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
      for (line in text.lineSequence()) {
        val m = re.find(line) ?: continue
        val min = m.groupValues[1].toLongOrNull() ?: 0
        val sec = m.groupValues[2].toLongOrNull() ?: 0
        val frac = m.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0
        val text = line.substring(m.range.last + 1).trim()
        if (text.isNotEmpty()) out.add((min * 60000 + sec * 1000 + frac) to text)
      }
      return out.sortedBy { it.first }
    } catch (e: Exception) {
      return emptyList()
    }
  }
}

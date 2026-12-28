package com.mostafa.music

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.text.Collator
import java.util.Locale

data class Song(
  val id: Long, val title: String, val artist: String, val album: String,
  val albumId: Long, val artistId: Long, val dur: Long, val track: Int, val year: Int,
  val path: String, val folder: String, val mime: String, val size: Long, val added: Long,
  /** Why the scan decided this row is what it is. Carried on the row, never recomputed. */
  val why: Why = Why.MUSIC
) {
  val uri: Uri get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
}

data class Album(val id: Long, val title: String, val artist: String, val year: Int, val count: Int, val dur: Long)
data class Artist(val id: Long, val name: String, val albums: Int, val songs: Int)
data class Folder(val path: String, val name: String, val count: Int)
data class Genre(val id: Long, val name: String, val count: Int)

class SearchHit(val songs: List<Song>, val albums: List<Album>, val artists: List<Artist>)

/** The on-device music library, read from MediaStore. */
object Lib {
  var songs: List<Song> = emptyList()
  /** Voice notes, call recordings and app recordings: they belong to Your recordings, not to music. */
  var recordings: List<Song> = emptyList()
  var albums: List<Album> = emptyList()
  var artists: List<Artist> = emptyList()
  var folders: List<Folder> = emptyList()
  private var genreList: List<Genre> = emptyList()
  private var genresLoaded = false
  /** Read on first use: the genre query is one round trip per genre, which is not something a scan
   *  should pay for when the screen he is on does not show genres at all. */
  var genres: List<Genre>
    get() {
      if (!genresLoaded && loaded) ensureGenres()
      return genreList
    }
    set(v) { genreList = v; genresLoaded = true }
  private val genreIds = HashMap<Long, List<Long>>()
  var loaded = false
  var generation = 0
  private var byId = HashMap<Long, Song>()
  private var sortedCache: List<Song>? = null
  var lastScan = 0L
  var fakeMode = false

  var hidden = 0
  // the scan's books, so the Settings row can show where tracks stop
  var seenTotal = 0
  var dropShort = 0
  var dropSystem = 0
  var dropFolder = 0
  /** how many of IS_RINGTONE / IS_ALARM / IS_NOTIFICATION / IS_PODCAST the provider actually returned */
  var flagCols = -1

  /** Counted from the rows' own reasons, so these can never drift from the list. */
  /** rows he hid himself: a folder he left out, a track he removed, video-derived audio */
  var dropUser = 0

  /** 0 music, 1 recordings, 2 recitations, 3 video audio. A view, not a classification. */
  var filter = 0
  /** the rows the last scan accepted, kept so his own rules can be re-applied without a rescan */
  private var lastRows: List<Song> = emptyList()

  private val RECITE = Regex("(?i)(qur'?an|quran|surah|surat|recit|tilawa|tajweed|" +
    "قرآن|قران|سورة|سوره|تلاوة|تلاوه|مقرئ|مقرء|تجويد)")

  fun isRecitation(s: Song): Boolean =
    RECITE.containsMatchIn(s.title) || RECITE.containsMatchIn(s.album) || RECITE.containsMatchIn(s.folder)

  /** What the Library shows for the filter he picked. */
  fun shown(): List<Song> = when (filter) {
    1 -> recordings
    2 -> songs.filter { isRecitation(it) }
    3 -> (songs + recordings).filter { isVideoDerived(it) }
    else -> songs
  }

  /** Apply his rules to the rows already read: hiding a track must not need the whole library. */
  fun refilter() {
    if (lastRows.isEmpty()) return
    apply(lastRows)
  }
  var recByFolder = 0
  var recByName = 0
  var recByTitle = 0

  /** A recording is not a song: the scan said so once, on the row. */
  fun isRecording(s: Song): Boolean = s.why != Why.MUSIC

  /** True when a folder holds nothing but recordings: the Folders view says so instead of pretending. */
  fun folderIsRecordings(f: Folder): Boolean {
    val list = songs.filter { it.folder == f.path }
    return list.isNotEmpty() && list.all { isRecording(it) }
  }

  private val MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
  private val NAME_DATE = Regex("(?i)(\\d{1,2})[\\s\\-_.]?(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)")

  /** The date a recording carries in its file name, if it has one. */
  private fun nameDate(raw: String): String {
    val m = NAME_DATE.find(raw) ?: return ""
    val d = m.groupValues[1].toIntOrNull() ?: return ""
    val mon = MONTHS.indexOfFirst { it.equals(m.groupValues[2], true) }
    if (mon < 0) return ""
    return "$d ${MONTHS[mon]}"
  }

  /** What a recording is called on screen: a date if we have one, otherwise the word itself. */
  fun recordingTitle(s: Song): String {
    val d = nameDate(s.title).ifEmpty { dateOf(s) }
    if (d.isNotEmpty()) return d
    // no date anywhere: keep the name the file had rather than replacing it with the word
    val n = s.title.trim().ifEmpty { s.path.substringAfterLast('/').substringBeforeLast('.') }
    return n.ifBlank { L.t("Recording", "تسجيل") }
  }

  /** Where a recording came from, shown where a song would show its artist. */
  fun recordingSource(s: Song): String {
    val p = s.path.lowercase(Locale.ROOT)
    return when {
      p.contains("whatsapp") -> "WhatsApp"
      p.contains("call record") || p.contains("/callrecord") -> L.t("Call recording", "تسجيل مكالمة")
      else -> {
        val d = dateOf(s)
        if (d.isNotEmpty()) L.t("Recording · $d", "تسجيل · $d") else L.t("Recording", "تسجيل")
      }
    }
  }

  /** True for a system sound that leaked in: ringtones, alarms, notification tones, Realme's own jingle. */
  fun isSystemSound(s: Song): Boolean = isSystemSound(s.path, s.artist, s.title)

  fun isSystemSound(path: String, artist: String, title: String): Boolean {
    val ti = title.lowercase(Locale.ROOT)
    if (ti == "it's realme" || ti == "realme" || ti.startsWith("realme ")) return true
    if (artist.lowercase(Locale.ROOT) == "realme") return true
    // The device's own UI sounds live under the system media tree and are not music. They used to
    // reach the hero card, which is how a key-tap tick ended up looking like a song.
    val p = path.lowercase(Locale.ROOT)
    if (p.startsWith("/system/media/") || p.startsWith("/product/media/") || p.startsWith("/vendor/media/")) return true
    // an OEM leaves the effect files in the normal music tree, tagged as Android
    if (artist.equals("Android", ignoreCase = true) && (ti.contains("tick") || ti.contains("effect"))) return true
    return false
  }

  /** Clean a MediaStore title that is really a file name into something a person can read. */
  fun cleanTitle(raw: String, path: String, album: String): String {
    var t = raw.trim()
    if (t.isEmpty()) t = path.substringAfterLast('/').substringBeforeLast('.')
    // a download marker, a site stamp, a bracketed tag
    t = t.replace(Regex("^_?download[.a-z0-9]*_+", RegexOption.IGNORE_CASE), "")
    t = t.replace(Regex("(?i)^www\\.[a-z0-9.-]+\\s*[-_]\\s*"), "")
    t = t.replace(Regex("(?i)\\s*[-_]\\s*\\(?(mp3|m4a|opus|ogg|wav|flac|aac|128k|320k|kbps|official|audio)\\)?$"), "")
    // the album name repeated at the head of the file name, e.g. "Death Note OST I - 03 - Light's Theme"
    if (album.length > 2 && album != "Unknown album") {
      val pre = Regex("^" + Regex.escape(album.trim()) + "\\s*[-–_]\\s*", RegexOption.IGNORE_CASE)
      t = t.replace(pre, "")
    }
    // an OST style prefix: "Some Show OST II - " leaves the track behind
    t = t.replace(Regex("^.*\\b(ost|soundtrack|original soundtrack)\\b[^-]*[-–]\\s*", RegexOption.IGNORE_CASE), "")
    // a leading track number, with any separator that follows it
    t = t.replace(Regex("^#?[0-9]{1,3}\\s*[-–._)]\\s*"), "")
    t = t.replace(Regex("^[0-9]{1,3}\\s+"), "")
    // a bare year left by a downloader ("2024 آخر الشارع", "2024_آخر الشارع"), but never a real
    // title that starts with a year: "2001 Odyssey" and "1979" keep their year
    run {
      val m = Regex("^(19|20)([0-9]{2})([\\s_.\\-)]+)(.*)$").find(t)
      if (m != null) {
        val sep = m.groupValues[3]
        val rest = m.groupValues[4]
        val stamped = sep.any { it == '_' || it == '-' || it == '.' || it == ')' }
        val nonLatin = rest.firstOrNull()?.code?.let { it > 127 } == true
        if (stamped || nonLatin) t = rest
      }
    }
    t = t.replace(Regex("(?i)[.](mp3|m4a|opus|ogg|wav|flac|aac)$"), "")
    t = t.replace('_', ' ').replace(Regex("\\s*-\\s*"), " - ")
    t = t.replace(Regex("\\s{2,}"), " ").trim().trim('-', '.', '_')
    return sane(t.ifBlank { path.substringAfterLast('/').substringBeforeLast('.') })
  }

  /**
   * A title that reads as a title: no dangling opener left by a cut-off tag ("FollowMe ("), no
   * unmatched closer, no trailing separator, no empty brackets. Nothing else is touched.
   */
  fun sane(raw: String): String {
    var t = raw.trim()
    if (t.isEmpty()) return t
    // "FollowMe (" / "FollowMe [" / "FollowMe -" / "FollowMe ..."
    t = t.replace(Regex("\\s*[(\\[{<«\\-–—_,;:]+\\s*$"), "").trim()
    t = t.replace(Regex("\\s*\\.{2,}\\s*$"), "").trim()
    // an opener with nothing meaningful after it: "( )" / "[ ]" / "(  )"
    t = t.replace(Regex("[(\\[{]\\s*[)\\]}]"), "").trim()
    // a bracket that never closes, e.g. "Song (Live" -> "Song"
    for (pair in listOf('(' to ')', '[' to ']', '{' to '}')) {
      val open = t.count { it == pair.first }
      val close = t.count { it == pair.second }
      if (open > close) {
        val cut = t.lastIndexOf(pair.first)
        if (cut > 0) t = t.substring(0, cut).trim()
      }
    }
    t = t.replace(Regex("\\s{2,}"), " ").trim().trim('-', '.', '_', ',')
    return t
  }

  /** Folders he hid, tracks he hid, and video-derived audio when he has asked for that. */
  fun isExcluded(s: Song): Boolean {
    if (s.id in Store.hiddenIds) return true
    if (Store.hiddenFolders.contains(s.folder)) return true
    if (Store.hideVideoAudio && isVideoDerived(s)) return true
    return false
  }

  private val VIDEO_SEGS = listOf("snaptube", "snabtube", "snaptok", "videoshow", "video show",
    "vidmate", "myvideo", "videoder", "tubemate")

  fun isVideoDerived(s: Song): Boolean {
    if (s.mime.startsWith("video/")) return true
    val f = s.folder.lowercase(Locale.ROOT)
    return f.split('/').any { seg -> VIDEO_SEGS.any { seg.contains(it) } }
  }

  private val UNKNOWN_NAMES = setOf("", "-", "0", "<unknown>", "unknown", "unknown artist", "artist",
    "غير معروف", "مجهول", "فنان غير معروف", "بدون فنان")

  private val CONVERTER = Regex("(?i)(^|\\b)(i\\s+by|by)\\s+.+converter\\b|\\bconverter\\b|\\bconverted\\b|" +
    "\\bripped\\s+by\\b|\\bdownloaded\\s+(by|from)\\b|\\bmp3\\s*(to|->)\\s*\\w+")

  /** A real artist name, or one Unknown bucket for every way a file can fail to name one. */
  fun cleanArtist(raw: String?): String {
    var a = (raw ?: "").trim().replace(Regex("\\s{2,}"), " ")
    if (a.lowercase(Locale.ROOT) in UNKNOWN_NAMES) return "Unknown artist"
    // a converter, ripper or downloader stamp is not a name
    if (CONVERTER.containsMatchIn(a)) return "Unknown artist"
    // a site handle or an app tag: @anashieda, www.x.com, anashid_world1
    if (a.startsWith("@") || a.startsWith("www.", true)) return "Unknown artist"
    if (Regex("^[a-z0-9_.\\-]+$").matches(a) && (a.contains('_') || a.any { it.isDigit() })) return "Unknown artist"
    a = a.replace('_', ' ').replace(Regex("\\s{2,}"), " ").trim().trim('-', '.', '@')
    return if (a.lowercase(Locale.ROOT) in UNKNOWN_NAMES) "Unknown artist" else a
  }

  /** The same treatment for an album name, which carries the same junk. */
  fun cleanAlbum(raw: String?): String {
    var a = (raw ?: "").trim().replace(Regex("\\s{2,}"), " ")
    if (a.lowercase(Locale.ROOT) in UNKNOWN_NAMES || a.equals("unknown album", true)) return "Unknown album"
    if (CONVERTER.containsMatchIn(a)) return "Unknown album"
    if (a.startsWith("@") || a.startsWith("www.", true)) return "Unknown album"
    if (Regex("^[a-z0-9_.\\-]+$").matches(a) && (a.contains('_') || a.any { it.isDigit() })) return "Unknown album"
    a = a.replace('_', ' ').replace(Regex("\\s{2,}"), " ").trim().trim('-', '.', '@')
    return if (a.lowercase(Locale.ROOT) in UNKNOWN_NAMES) "Unknown album" else a
  }

  /** "1 track", not "1 tracks". */
  fun countLabel(n: Int, one: String, many: String): String = n.toString() + " " + if (n == 1) one else many

  /** Read the library once, then publish it. The classification itself lives in Scan. */
  fun scan(c: Context): Boolean {
    if (fakeMode) { loaded = true; return true }
    val r = try {
      Scan.run(c)
    } catch (t: Throwable) {
      Faults.record("scan", t)
      return false
    }
    apply(r)
    return true
  }

  private fun apply(rows: List<Song>) {
    lastRows = rows
    val r = Scan.Result(rows, seenTotal, dropShort, dropSystem, dropFolder, flagCols)
    apply(r)
  }

  private fun apply(r: Scan.Result) {
    lastRows = r.rows
    seenTotal = r.seen
    dropShort = r.short
    dropSystem = r.system
    dropFolder = r.hiddenFolder
    flagCols = r.flagCols
    hidden = r.short + r.system + r.hiddenFolder
    // his own rules run on the rows the app already accepted, and are counted separately
    val kept = r.rows.filter { !isExcluded(it) }
    dropUser = r.rows.size - kept.size
    songs = kept.filter { it.why == Why.MUSIC }
    recordings = kept.filter { it.why != Why.MUSIC }
    // the counters are counted from the reasons, not tracked alongside them
    recByFolder = recordings.count { it.why == Why.FOLDER }
    recByName = recordings.count { it.why == Why.NAME }
    recByTitle = recordings.count { it.why == Why.TITLE }
    // the player, the mini player and Now Playing all resolve ids through this map
    byId = HashMap<Long, Song>(r.rows.size * 2)
    for (x in r.rows) byId[x.id] = x
    sortedCache = null
    buildGroups()
    loaded = true
    lastScan = System.currentTimeMillis()
    generation++
  }

  private fun ensureGenres() {
    if (genresLoaded) return
    genresLoaded = true
  }

  private fun loadGenres(c: Context) {
    val out = ArrayList<Genre>()
    genreIds.clear()
    // one set of ids, not a scan of the library per member: with 3,300 tracks the old shape was
    // quadratic and it is what made the first screen after a scan crawl
    val ids = HashSet<Long>(songs.size * 2)
    for (s in songs) ids.add(s.id)
    try {
      c.contentResolver.query(
        MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
        arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME), null, null, null
      )?.use { cur ->
        while (cur.moveToNext()) {
          val gid = cur.getLong(0)
          val name = cur.getString(1) ?: continue
          val members = ArrayList<Long>()
          try {
            c.contentResolver.query(
              MediaStore.Audio.Genres.Members.getContentUri("external", gid),
              arrayOf(MediaStore.Audio.Media._ID), null, null, null
            )?.use { m -> while (m.moveToNext()) members.add(m.getLong(0)) }
          } catch (_: Exception) {
          }
          val known = members.filter { id -> ids.contains(id) }
          if (known.isNotEmpty()) {
            genreIds[gid] = known
            out.add(Genre(gid, name, known.size))
          }
        }
      }
    } catch (_: Exception) {
    }
    genres = out.sortedBy { it.name }
  }

  fun songsOfGenre(id: Long): List<Song> {
    ensureGenres()
    val ids = genreIds[id] ?: return emptyList()
    return ids.mapNotNull { sid -> songs.firstOrNull { it.id == sid } }
  }

  fun collator(): Collator = Collator.getInstance(if (L.ar) Locale("ar") else Locale.ENGLISH)

  fun sortedSongs(): List<Song> {
    sortedCache?.let { return it }
    val out = try { computeSorted() } catch (t: Throwable) { Faults.record("sort", t); songs }
    sortedCache = out
    return out
  }

  private fun computeSorted(): List<Song> {
    val c = collator()
    val byTitle = Comparator<Song> { a, b -> c.compare(a.title, b.title) }
    val byArtist = Comparator<Song> { a, b -> c.compare(a.artist, b.artist) }
    val byAlbum = Comparator<Song> { a, b -> c.compare(a.album, b.album) }
    return when (Store.sortSongs) {
      1 -> songs.sortedWith(byArtist.thenComparing(byTitle))
      2 -> songs.sortedWith(byAlbum.thenBy { it.track }.thenComparing(byTitle))
      3 -> songs.sortedByDescending { it.added }
      4 -> songs.sortedByDescending { it.dur }
      else -> songs.sortedWith(byTitle)
    }
  }

  fun buildGroups() {
    try { buildGroupsUnsafe() } catch (t: Throwable) { Faults.record("groups", t) }
  }

  private fun buildGroupsUnsafe() {
    val byAlbum = songs.groupBy { it.albumId }
    val albumList = byAlbum.map { (id, list) ->
      val first = list.first()
      Album(id, first.album, first.artist, list.maxOfOrNull { it.year } ?: 0, list.size, list.sumOf { it.dur })
    }
    val c = collator()
    val albTitle = Comparator<Album> { a, b -> c.compare(a.title, b.title) }
    albums = when (Store.sortAlbums) {
      1 -> albumList.sortedByDescending { it.year }
      2 -> albumList.sortedByDescending { it.count }
      else -> albumList.sortedWith(albTitle)
    }
    val byArtist = songs.groupBy { if (it.artistId > 0) it.artistId else -it.artist.hashCode().toLong() }
    val artistList = byArtist.map { (id, list) ->
      Artist(id, list.first().artist, list.map { it.albumId }.distinct().size, list.size)
    }
    val arName = Comparator<Artist> { a, b -> c.compare(a.name, b.name) }
    artists = artistList.sortedWith(arName)
    val folderList = songs.groupBy { it.folder }.map { (p, list) -> Folder(p, p.substringAfterLast('/'), list.size) }
    val fName = Comparator<Folder> { a, b -> c.compare(a.name, b.name) }
    folders = folderList.sortedWith(fName)
  }

  fun songsOf(albumId: Long): List<Song> = songs.filter { it.albumId == albumId }.sortedBy { it.track }
  fun songsBy(artistId: Long, name: String): List<Song> =
    songs.filter { if (artistId > 0) it.artistId == artistId else it.artist == name }
      .sortedBy { it.album }.sortedBy { it.track }

  /** The tracks of one folder, in the order he has chosen. The folder page used to be stuck on
   *  title order while every other list obeyed the setting. */
  fun songsIn(folder: String): List<Song> {
    val list = songs.filter { it.folder == folder }
    return when (Store.sortSongs) {
      1 -> list.sortedWith(compareBy({ it.artist }, { it.title }))
      2 -> list.sortedWith(compareBy({ it.album }, { it.track }, { it.title }))
      3 -> list.sortedByDescending { it.added }
      4 -> list.sortedByDescending { it.dur }
      else -> list.sortedBy { it.title }
    }
  }

  fun song(id: Long): Song? = byId[id]

  /** Called when the user changes a sort order, so the cached list is rebuilt once. */
  fun invalidate() {
    sortedCache = null
    generation++
    buildGroups()
  }

  private val VOICE = Regex("(?i)^(aud|ptt|voice|record)[-_ ]?\\d*.*")
  private val FILENAME = Regex("^[A-Za-z]{2,4}[-_]\\d{6,}.*")

  /** True when the "title" is really just a recorder or WhatsApp file name. */
  fun untagged(s: Song): Boolean =
    s.title.matches(VOICE) || s.title.matches(FILENAME)

  /** What to show as the title: the tag if there is one, otherwise something a person can read. */
  fun displayTitle(s: Song): String {
    // a song keeps the name it has. Only a recording gets a generated label, because its name is
    // a timestamp and a duration rather than a title.
    if (isRecording(s)) return recordingTitle(s)
    return s.title
  }

  fun dateOf(s: Song): String {
    if (s.added <= 0) return ""
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = s.added
    val months = if (L.ar) arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    else arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return "${c.get(java.util.Calendar.DAY_OF_MONTH)} ${months[c.get(java.util.Calendar.MONTH)]}"
  }

  /** Second line under a title: artist, or date and duration when the file carries no tags. */
  fun subtitle(s: Song): String {
    if (isRecording(s)) return recordingSource(s)
    return s.artist
  }

  fun search(q: String): SearchHit {
    val s = q.trim()
    if (s.isBlank()) return SearchHit(emptyList(), emptyList(), emptyList())
    val lq = s.lowercase(Locale.ROOT)
    val songsHit = songs.filter {
      it.title.lowercase(Locale.ROOT).contains(lq) || it.artist.lowercase(Locale.ROOT).contains(lq) ||
        it.album.lowercase(Locale.ROOT).contains(lq) || it.folder.lowercase(Locale.ROOT).contains(lq)
    }.take(60)
    val albumsHit = albums.filter {
      it.title.lowercase(Locale.ROOT).contains(lq) || it.artist.lowercase(Locale.ROOT).contains(lq)
    }.take(12)
    val artistsHit = artists.filter { it.name.lowercase(Locale.ROOT).contains(lq) }.take(12)
    return SearchHit(songsHit, albumsHit, artistsHit)
  }

  fun totalDur(): Long = songs.sumOf { it.dur }

  /** Deterministic library for headless renders. */
  fun seed() {
    fakeMode = true
    // his phone, in miniature: a system ringtone that must never win the hero, and raw file names
    val titles = listOf(
      "ليل طويل" to "كايروكي", "آخر الشارع" to "مسار إجباري",
      "تعالى نعيش" to "محمد منير", "Hometown" to "Ramy Essam", "Blue Hour" to "Nada",
      "Soft Landing" to "Yussef Dayes", "بعد الفجر" to "دينا الوديدي", "Nightswim" to "Tamino",
      "قمر" to "أم كلثوم", "Shine On" to "The Kite String", "Rooftops" to "Adham Selim"
    )
    val albums = listOf("مدار" to "١", "Cairo Nights" to "٢", "بعد الفجر" to "٣", "Blue Hour" to "٤")
    val raw = listOf(
      "01 - Death Note OST I - 03 - Light's Theme" to "Death Note OST I",
      "_download_2024_آخر الشارع.mp3" to "بعد الفجر",
      "07. Nightswim" to "Blue Hour"
    )
    val out = ArrayList<Song>()
    titles.forEachIndexed { i, (t, ar) ->
      val al = albums[i % albums.size]
      val path0 = "/storage/emulated/0/Music/${al.first}/$t.mp3"
      val shown = cleanTitle(t, path0, al.first)
      out.add(Song(
        (100 + i).toLong(), shown, ar, al.first, (10 + i % albums.size).toLong(), (200 + i % 6).toLong(),
        (168_000 + i * 7_000).toLong(), i % 9 + 1, 2024, path0,
        "/storage/emulated/0/Music/${al.first}", "audio/mpeg", 7_800_000L, 1_767_000_000_000L - i * 86_400_000L
      ))
    }
    // his library, junk and all: converter stamps, handles, unknown variants, long titles
    val junk = listOf(
      Triple("Al-Imran (The Family of Imran)", "مؤسسة أصداء", "V3 Converter"),
      Triple("Light's Theme", "I By V3 Converter", "Death Note OST I"),
      Triple("أنشودة الجهاد", "@anashieda", "anashid_world1"),
      Triple("2024 آخر الشارع", "غير معروف", "بعد الفجر"),
      Triple("سورة البقرة 01", "مجهول", "www.anashid.example"),
      Triple("Nightswim (Official Audio)", "anashid_world1", "Unknown album")
    )
    junk.forEachIndexed { i, (ti, ar, al) ->
      val pth = "/storage/emulated/0/Music/$al/$ti.mp3"
      out.add(Song(
        (800 + i).toLong(), cleanTitle(ti, pth, al), cleanArtist(ar), cleanAlbum(al), 40L, 400L,
        (300_000 - i * 9_000).toLong(), i + 1, 2021, pth, "/storage/emulated/0/Music/$al",
        "audio/mpeg", 8_400_000L, 1_765_000_000_000L
      ))
    }
    // raw names that the cleaner has to fix, exactly the shapes his library has
    raw.forEachIndexed { i, (r, al) ->
      val pth = "/storage/emulated/0/Music/$al/$r.mp3"
      out.add(Song(
        (900 + i).toLong(), cleanTitle(r, pth, al), "Uriel Augusto Velasco González", al, 30L, 300L,
        (240_000 - i * 11_000).toLong(), i + 1, 2019, pth, "/storage/emulated/0/Music/$al",
        "audio/mpeg", 9_100_000L, 1_766_000_000_000L
      ))
    }
    // the two folders on his phone whose names broke the card layout: a long one and a short one,
    // side by side in the same row, so the strip under the cover has to hold both
    listOf("snaptube audio" to 3, "1Tvideoshow" to 2).forEachIndexed { i, (folder, n) ->
      for (k in 0 until n) {
        val pth = "/storage/emulated/0/$folder/Audio $k.mp3"
        out.add(Song((7000 + i * 10 + k).toLong(), "zz $folder $k", "Unknown artist", folder,
          90L + i, 900L, 200_000L, k + 1, 2023, pth, "/storage/emulated/0/$folder",
          "audio/mpeg", 6_000_000L, 1_764_000_000_000L))
      }
    }
    val recs = listOf(
      Triple("Voice note 0:16", "WhatsApp", "/storage/emulated/0/WhatsApp/Media/WhatsApp Voice Notes/"),
      Triple("Voice note 29 Nov 0:11", "WhatsApp", "/storage/emulated/0/WhatsApp/Media/WhatsApp Voice Notes/"),
      Triple("PTT-20241129-WA0001.opus", "WhatsApp", "/storage/emulated/0/WhatsApp/Media/WhatsApp Audio/"),
      Triple("Call recording 2024-11-29 18:22", "Call", "/storage/emulated/0/Call Recordings/")
    )
    recs.forEachIndexed { i, (ti, ar, dir) ->
      out.add(Song((700 + i).toLong(), ti, ar, "Recordings", 50L, 500L, (16_000 + i * 41_000).toLong(),
        0, 2024, dir + ti + ".opus", dir.trimEnd('/'), "audio/ogg", 120_000L, 1_764_000_000_000L - i * 86_400_000L))
    }
    // the seed goes through the same classifier and the same publishing path the phone does, so
    // the reasons, the counters and his own rules behave here exactly as they do on the device
    val rows = out.map { s ->
      s.copy(why = Scan.why(s.folder, s.path.substringAfterLast('/'), s.title))
    }
    flagCols = 4
    apply(Scan.Result(rows, 4486, 940, 96, 46, 4))
    hidden = 1082
    sortedCache = null
    generation++
    genres = listOf(
      Genre(1, "موسيقى عربية", 6), Genre(2, "Indie", 4), Genre(3, "Jazz", 2), Genre(4, "Electronica", 3)
    )
    genreIds[1] = out.take(6).map { it.id }
    genreIds[2] = out.drop(6).take(4).map { it.id }
    genreIds[3] = out.takeLast(2).map { it.id }
    genreIds[4] = out.drop(4).take(3).map { it.id }
    buildGroups()
    loaded = true
    val pl = mutableListOf<Playlist>()
    pl.add(Playlist(1, "طريق الشغل", mutableListOf(100L, 101L, 103L, 107L)))
    pl.add(Playlist(2, "هدوء الليل", mutableListOf(102L, 106L, 109L)))
    Store.savePlaylists(pl)
    Store.favs().add(100L)
    Store.favs().add(105L)
    val c = Store.counts()
    c[100L] = 24; c[102L] = 18; c[105L] = 11; c[107L] = 7
    val l = Store.lasts()
    l[100L] = System.currentTimeMillis(); l[102L] = System.currentTimeMillis() - 3_600_000
    l[105L] = System.currentTimeMillis() - 7_200_000
    Engine.fakeMode = true
    Engine.fakeCurrent = out[2]
    Engine.fakePlaying = true
    Art.fakeMode = true
    Store.lastSong = out[2].id
  }
}

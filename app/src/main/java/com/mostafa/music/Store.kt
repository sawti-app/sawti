package com.mostafa.music

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class Playlist(var id: Long, var name: String, var ids: MutableList<Long> = mutableListOf())

/** Everything that survives a restart. Small, flat, and readable. */
object Store {
  private lateinit var sp: SharedPreferences
  private var favCache: MutableSet<Long>? = null
  private var countCache: MutableMap<Long, Int>? = null
  private var lastCache: MutableMap<Long, Long>? = null
  private var plCache: MutableList<Playlist>? = null

  fun init(c: Context) {
    if (::sp.isInitialized) return
    sp = c.getSharedPreferences("watar", Context.MODE_PRIVATE)
  }

  fun flush() {
    favCache?.let { saveIds("favs", it) }
    countCache?.let { saveIntMap("counts", it) }
    lastCache?.let { saveLongMap("last", it) }
    plCache?.let { savePlaylists(it) }
  }

  // ---- settings
  var themeMode: Int
    get() = sp.getInt("theme", 0)
    set(v) = sp.edit().putInt("theme", v).apply()
  var langMode: Int
    get() = sp.getInt("lang", 0)
    set(v) = sp.edit().putInt("lang", v).apply()
  var hideShort: Boolean
    get() = sp.getBoolean("hideShort", true)
    set(v) = sp.edit().putBoolean("hideShort", v).apply()
  /** The playlist he played from last, so the Playlists hero can show it and not a stray track. */
  var lastPlaylist: Long
    get() = sp.getLong("lastPlaylist", 0L)
    set(v) = sp.edit().putLong("lastPlaylist", v).apply()

  /** Covers he chose himself: "a<albumId>" or "s<songId>" to a file under filesDir/covers. */
  var customCovers: Map<String, String>
    get() = sp.getString("customCovers", "").orEmpty()
      .split('\n').filter { it.contains('=') }
      .associate { it.substringBefore('=') to it.substringAfter('=') }
    set(v) = sp.edit()
      .putString("customCovers", v.entries.joinToString("\n") { it.key + "=" + it.value }).apply()

  fun coverKey(s: Song): String = if (s.albumId > 0) "a" + s.albumId else "s" + s.id
  fun customCover(s: Song): String? = customCovers[coverKey(s)]

  var sortSongs: Int
    get() = sp.getInt("sortSongs", 0)
    set(v) = sp.edit().putInt("sortSongs", v).apply()
  var sortAlbums: Int
    get() = sp.getInt("sortAlbums", 0)
    set(v) = sp.edit().putInt("sortAlbums", v).apply()
  var gridAlbums: Boolean
    get() = sp.getBoolean("gridAlbums", true)
    set(v) = sp.edit().putBoolean("gridAlbums", v).apply()

  // ---- playback prefs
  var shuffle: Boolean
    get() = sp.getBoolean("shuffle", false)
    set(v) = sp.edit().putBoolean("shuffle", v).apply()
  var repeat: Int
    get() = sp.getInt("repeat", 0)
    set(v) = sp.edit().putInt("repeat", v).apply()
  /** Fetch missing covers in the background. Off unless he turns it on: it is the only thing in
   *  this app that talks to the network. */
  var artOnline: Boolean
    get() = sp.getBoolean("artOnline", false)
    set(v) = sp.edit().putBoolean("artOnline", v).apply()

  var speed: Float
    get() = sp.getFloat("speed", 1f)
    set(v) = sp.edit().putFloat("speed", v).apply()
  var sleepMin: Int
    get() = sp.getInt("sleepMin", 30)
    set(v) = sp.edit().putInt("sleepMin", v).apply()
  var resumeOnStart: Boolean
    get() = sp.getBoolean("resume", true)
    set(v) = sp.edit().putBoolean("resume", v).apply()
  var lastSong: Long
    get() = sp.getLong("lastSong", -1L)
    set(v) = sp.edit().putLong("lastSong", v).apply()
  var lastPos: Long
    get() = sp.getLong("lastPos", 0L)
    set(v) = sp.edit().putLong("lastPos", v).apply()

  // ---- the library rules he sets himself
  /** Folders he told the app to leave out, by full path. Empty means the app decides alone. */
  var hiddenFolders: Set<String>
    get() = sp.getString("hiddenFolders", "").orEmpty().split("\n").filter { it.isNotBlank() }.toSet()
    set(v) = sp.edit().putString("hiddenFolders", v.joinToString("\n")).apply()
  /** Single tracks he hid by hand. */
  var hiddenIds: Set<Long>
    get() = sp.getString("hiddenIds", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }.toSet()
    set(v) = sp.edit().putString("hiddenIds", v.joinToString(",")).apply()
  /** Whether audio that came out of a video folder is left out. */
  var hideVideoAudio: Boolean
    get() = sp.getBoolean("hideVideoAudio", false)
    set(v) = sp.edit().putBoolean("hideVideoAudio", v).apply()

  /** The screen he was on, so a theme or language change puts him back there instead of on Home. */
  var routeTab: Int
    get() = sp.getInt("routeTab", 0)
    set(v) = sp.edit().putInt("routeTab", v).apply()
  var routeLibTab: Int
    get() = sp.getInt("routeLibTab", 0)
    set(v) = sp.edit().putInt("routeLibTab", v).apply()
  var routeFolder: String
    get() = sp.getString("routeFolder", "").orEmpty()
    set(v) = sp.edit().putString("routeFolder", v).apply()

  // ---- equalizer
  var eqOn: Boolean
    get() = sp.getBoolean("eqOn", false)
    set(v) = sp.edit().putBoolean("eqOn", v).apply()
  var eqPreset: Int
    get() = sp.getInt("eqPreset", 0)
    set(v) = sp.edit().putInt("eqPreset", v).apply()
  var eqBands: FloatArray
    get() {
      val s = sp.getString("eqBands", null) ?: return floatArrayOf(0f, 0f, 0f, 0f, 0f)
      val a = s.split(",")
      return FloatArray(5) { (a.getOrNull(it)?.toFloatOrNull() ?: 0f) }
    }
    set(v) = sp.edit().putString("eqBands", v.joinToString(",")).apply()
  var bass: Int
    get() = sp.getInt("bass", 0)
    set(v) = sp.edit().putInt("bass", v).apply()
  var virt: Int
    get() = sp.getInt("virt", 0)
    set(v) = sp.edit().putInt("virt", v).apply()

  // ---- where he stopped in each track
  private var posCache: MutableMap<Long, Long>? = null

  fun positions(): MutableMap<Long, Long> {
    posCache?.let { return it }
    val m = loadLongMap("positions")
    posCache = m
    return m
  }

  fun posOf(id: Long): Long = positions()[id] ?: 0L

  /** Remember where he was in this track, and keep the map from growing without a limit. */
  fun setPos(id: Long, ms: Long) {
    if (id <= 0) return
    val m = positions()
    if (ms <= 0) m.remove(id) else m[id] = ms
    if (m.size > 300) {
      val keep = m.entries.sortedByDescending { it.value }.take(300).associate { it.key to it.value }
      m.clear(); m.putAll(keep)
    }
    saveLongMap("positions", m)
  }

  // ---- favourites
  fun favs(): MutableSet<Long> {
    favCache?.let { return it }
    val s = sp.getString("favs", "") ?: ""
    val set = s.split(",").filter { it.isNotBlank() }.mapNotNull { it.toLongOrNull() }.toMutableSet()
    favCache = set
    return set
  }

  fun fav(id: Long): Boolean = favs().contains(id)

  fun toggleFav(id: Long): Boolean {
    val f = favs()
    val on = if (f.contains(id)) { f.remove(id); false } else { f.add(id); true }
    saveIds("favs", f)
    return on
  }

  // ---- history
  fun counts(): MutableMap<Long, Int> {
    countCache?.let { return it }
    val m = loadLongMap("counts").mapValues { it.value.toInt() }.toMutableMap()
    countCache = m
    return m
  }

  fun lasts(): MutableMap<Long, Long> {
    lastCache?.let { return it }
    val m = loadLongMap("last")
    lastCache = m
    return m
  }

  fun played(id: Long) {
    val c = counts(); c[id] = (c[id] ?: 0) + 1; saveIntMap("counts", c)
    val l = lasts(); l[id] = System.currentTimeMillis(); saveLongMap("last", l)
  }

  fun count(id: Long): Int = counts()[id] ?: 0
  fun last(id: Long): Long = lasts()[id] ?: 0L

  fun recent(limit: Int): List<Long> = lasts().entries.sortedByDescending { it.value }.take(limit).map { it.key }
  fun mostPlayed(limit: Int): List<Long> =
    counts().entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(limit).map { it.key }

  // ---- playlists
  fun playlists(): MutableList<Playlist> {
    plCache?.let { return it }
    val raw = sp.getString("playlists", "[]") ?: "[]"
    val out = mutableListOf<Playlist>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val ids = mutableListOf<Long>()
        val a = o.optJSONArray("ids") ?: JSONArray()
        for (j in 0 until a.length()) ids.add(a.getLong(j))
        out.add(Playlist(o.optLong("id", 0), o.optString("name", ""), ids))
      }
    } catch (_: Exception) {
    }
    plCache = out
    return out
  }

  fun savePlaylists(l: List<Playlist>) {
    plCache = l.toMutableList()
    val arr = JSONArray()
    for (p in l) {
      val o = JSONObject()
      o.put("id", p.id)
      o.put("name", p.name)
      val a = JSONArray()
      for (id in p.ids) a.put(id)
      o.put("ids", a)
      arr.put(o)
    }
    sp.edit().putString("playlists", arr.toString()).apply()
  }

  fun createPlaylist(name: String): Playlist {
    val l = playlists()
    val id = (l.maxOfOrNull { it.id } ?: 0L) + 1L
    val p = Playlist(id, name)
    l.add(p)
    savePlaylists(l)
    return p
  }

  fun deletePlaylist(id: Long) {
    val l = playlists()
    l.removeAll { it.id == id }
    savePlaylists(l)
  }

  // ---- storage helpers
  private fun saveIds(key: String, set: Set<Long>) {
    sp.edit().putString(key, set.joinToString(",")).apply()
  }

  private fun loadLongMap(key: String): MutableMap<Long, Long> {
    val raw = sp.getString(key, "") ?: ""
    val m = mutableMapOf<Long, Long>()
    if (raw.isBlank()) return m
    try {
      val o = JSONObject(raw)
      for (k in o.keys()) m[k.toLongOrNull() ?: continue] = o.optLong(k)
    } catch (_: Exception) {
    }
    return m
  }

  private fun saveLongMap(key: String, m: Map<Long, Long>) {
    val o = JSONObject()
    for ((k, v) in m) o.put(k.toString(), v)
    sp.edit().putString(key, o.toString()).apply()
  }

  private fun saveIntMap(key: String, m: MutableMap<Long, Int>) {
    val o = JSONObject()
    for ((k, v) in m) o.put(k.toString(), v)
    sp.edit().putString(key, o.toString()).apply()
  }
}

package com.mostafa.music

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** One thing that went wrong, with when and where. */
class Fault(val at: Long, val where: String, val message: String) {
  fun when_(): String =
    SimpleDateFormat("HH:mm · d MMM", if (L.ar) Locale("ar") else Locale.ENGLISH).format(Date(at))
}

/**
 * The error strategy.
 *
 * A caught exception is a record with a time and a place, kept for the Settings screen. It is never
 * a flag that decides whether the app may open: the launch path does not read this object at all.
 * The last twenty are kept, the newest first, and he can see them and clear them from Settings.
 */
object Faults {
  private const val MAX = 20
  private const val PREFS = "faults"
  private const val KEY = "list"

  private val items = ArrayList<Fault>()
  private var sp: android.content.SharedPreferences? = null

  /** Read the log and take over uncaught exceptions. Called once, from the Application. */
  fun install(c: Context) {
    if (sp == null) {
      sp = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      load()
    }
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { th, e ->
      record("uncaught", e)
      dump(c, describe(e))
      previous?.uncaughtException(th, e)
    }
  }

  fun record(where: String, t: Throwable) {
    val first = describe(t).lineSequence().firstOrNull { it.isNotBlank() } ?: t.javaClass.simpleName
    add(Fault(System.currentTimeMillis(), where, first.trim().take(300)))
  }

  fun record(where: String, message: String) {
    add(Fault(System.currentTimeMillis(), where, message.trim().take(300)))
  }

  /** The place a failure happened, taken from the stack rather than typed in by hand. */
  fun here(): String {
    for (f in Throwable().stackTrace) {
      if (f.className.startsWith("com.mostafa.music.Faults")) continue
      return f.className.substringAfterLast('.') + "." + f.methodName + ":" + f.lineNumber
    }
    return "unknown"
  }

  fun list(): List<Fault> = items.toList()

  fun count(): Int = items.size

  fun last(): Fault? = items.firstOrNull()

  fun clear() {
    items.clear()
    save()
  }

  private fun add(f: Fault) {
    items.add(0, f)
    while (items.size > MAX) items.removeAt(items.size - 1)
    save()
  }

  private fun load() {
    val raw = sp?.getString(KEY, "") ?: ""
    if (raw.isBlank()) return
    try {
      val arr = JSONArray(raw)
      items.clear()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        items.add(Fault(o.optLong("at", 0L), o.optString("where", ""), o.optString("message", "")))
      }
    } catch (_: Exception) {
    }
  }

  private fun save() {
    val s = sp ?: return
    val arr = JSONArray()
    for (f in items) {
      val o = JSONObject()
      o.put("at", f.at)
      o.put("where", f.where)
      o.put("message", f.message)
      arr.put(o)
    }
    try { s.edit().putString(KEY, arr.toString()).apply() } catch (_: Exception) {
    }
  }

  /** A full account of a throwable, for a file we may need to read later. */
  fun describe(t: Throwable): String {
    val sw = StringWriter()
    PrintWriter(sw).use { p ->
      var e: Throwable? = t
      var depth = 0
      while (e != null && depth < 12) {
        p.println("Caused by [" + depth + "]: " + e.javaClass.name + ": " + (e.message ?: ""))
        e.stackTrace.forEach { p.println("    at $it") }
        e = e.cause
        depth++
      }
    }
    return buildString {
      append(sw.toString())
      append("\n--- device ---\n")
      append("manufacturer: ").append(Build.MANUFACTURER).append('\n')
      append("model: ").append(Build.MODEL).append('\n')
      append("android: ").append(Build.VERSION.RELEASE).append(" (sdk ").append(Build.VERSION.SDK_INT).append(")\n")
      append("package: com.mostafa.music  version: ").append(com.mostafa.music.Build.NAME)
        .append(" (").append(com.mostafa.music.Build.CODE).append(")\n")
    }
  }

  fun dump(c: Context, text: String) {
    try {
      val dir = c.getExternalFilesDir("faults") ?: File(c.filesDir, "faults")
      dir.mkdirs()
      File(dir, "fault-" + System.currentTimeMillis() + ".txt").writeText(text)
    } catch (_: Throwable) {
    }
  }
}

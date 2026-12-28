package com.mostafa.music

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size

/** Album artwork, memory cached, with a dominant colour for the Now Playing wash. */
object Art {
  private fun byteCache(maxKb: Int) = object : LruCache<String, Bitmap>(maxKb) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
  }
  private val mem = byteCache(8 * 1024)

  // ---------------------------------------------------------------- covers from the network

  private fun coverDir(): java.io.File = java.io.File(appCtx!!.filesDir, "covers").apply { mkdirs() }

  fun coverFile(albumId: Long): java.io.File = java.io.File(coverDir(), "$albumId.jpg")

  /** A cover this app downloaded earlier, decoded at the size asked for. */
  fun cachedCover(albumId: Long, size: Int): Bitmap? {
    if (albumId <= 0) return null
    val f = coverFile(albumId)
    if (!f.exists() || f.length() == 0L) return null
    val key = "c$albumId-$size"
    mem.get(key)?.let { return it }
    return try {
      val o = android.graphics.BitmapFactory.Options()
      o.inJustDecodeBounds = true
      android.graphics.BitmapFactory.decodeFile(f.absolutePath, o)
      var s = 1
      while (o.outWidth / s > size * 2) s *= 2
      val o2 = android.graphics.BitmapFactory.Options()
      o2.inSampleSize = s
      android.graphics.BitmapFactory.decodeFile(f.absolutePath, o2)?.also { mem.put(key, it) }
    } catch (t: Throwable) {
      Faults.record("cover file", t); null
    }
  }

  private val fetching = java.util.Collections.synchronizedSet(HashSet<Long>())

  /**
   * Looks the cover up once, in the background, and keeps it in filesDir/covers so it is never
   * fetched twice. Off unless he turns it on; every failure is recorded once and forgotten, and
   * the drawn plate stays the fallback either way.
   */
  fun fetchCoverAsync(s: Song) {
    if (!Store.artOnline) return
    val albumId = s.albumId
    if (albumId <= 0 || s.album.isBlank() || coverFile(albumId).exists()) return
    if (!fetching.add(albumId)) return
    pool.execute {
      try {
        val term = java.net.URLEncoder.encode((s.artist + " " + s.album).trim(), "UTF-8")
        val url = java.net.URL("https://itunes.apple.com/search?term=" + term + "&media=music&entity=album&limit=1")
        val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
          connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET"
        }
        val body = try {
          conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
          conn.disconnect()
        }
        val art = org.json.JSONObject(body).optJSONArray("results")?.optJSONObject(0)
          ?.optString("artworkUrl100")?.replace("100x100", "600x600")
        if (art.isNullOrBlank()) return@execute
        val pic = (java.net.URL(art).openConnection() as java.net.HttpURLConnection).apply {
          connectTimeout = 8000; readTimeout = 8000
        }
        val bytes = try { pic.inputStream.use { it.readBytes() } } finally { pic.disconnect() }
        if (bytes.isEmpty()) return@execute
        val f = coverFile(albumId)
        f.writeBytes(bytes)
        main.post { Engine.fire() }
      } catch (t: Throwable) {
        Faults.record("cover fetch", t)
      } finally {
        fetching.remove(albumId)
      }
    }
  }

  /**
   * Plates are built off the UI thread. A generated plate is drawing, and a real one is a decode;
   * neither belongs on the thread that is trying to scroll a list. Two threads, and a key already
   * being built is not queued twice.
   */
  private val pool = java.util.concurrent.Executors.newFixedThreadPool(2) { r ->
    Thread(r, "sawti-art").apply { priority = Thread.NORM_PRIORITY - 1 }
  }
  private val main = android.os.Handler(android.os.Looper.getMainLooper())
  private val inFlight = java.util.Collections.synchronizedSet(HashSet<String>())

  /** The rounded plate for a track, on the main thread when it is ready, from cache when it exists. */
  fun plateAsync(
    s: Song, w: Int, h: Int, dark: Boolean, idx: Int, kind: Int, palIdx: Int, radiusPx: Float,
    onReady: (android.graphics.Bitmap) -> Unit
  ) {
    val key = "r" + s.id + "-" + w + "x" + h + "-" + (if (dark) 1 else 0) + "-" + kind + "-" + palIdx + "-" + radiusPx.toInt()
    Art.plate(key)?.let { onReady(it); return }
    if (!inFlight.add(key)) return
    pool.execute {
      val bmp = try {
        val plate = artPlate(s, w, h, dark, idx, kind, palIdx)
        roundBitmap(plate, radiusPx).also { Art.putPlate(key, it) }
      } catch (t: Throwable) {
        Faults.record("art", t)
        null
      }
      inFlight.remove(key)
      if (bmp != null) main.post { onReady(bmp) }
    }
  }
  private val colors = HashMap<String, Int>()
  private var appCtx: Context? = null

  fun init(c: Context) { appCtx = c.applicationContext }

  fun albumUri(albumId: Long): Uri =
    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

  var fakeMode = false

  /** Finished plates, by shape and track: the same picture is never drawn twice for the same place. */
  private val plates = object : LruCache<String, Bitmap>(16 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
  }

  fun plate(key: String): Bitmap? = plates.get(key)
  fun putPlate(key: String, b: Bitmap) { plates.put(key, b) }

  fun album(albumId: Long, size: Int): Bitmap? {
    if (fakeMode) return fakeArt(albumId, size)
    if (albumId <= 0) return null
    val key = "a$albumId-$size"
    mem.get(key)?.let { return it }
    val bmp = load(albumUri(albumId), size)
    if (bmp != null) mem.put(key, bmp)
    return bmp
  }

  /** The track's own embedded cover, for files whose album id points at nothing. */
  fun songArt(id: Long, size: Int): Bitmap? {
    if (fakeMode || id <= 0) return null
    val key = "s$id-$size"
    mem.get(key)?.let { return it }
    val bmp = load(ContentUris.withAppendedId(
      Uri.parse("content://media/external/audio/media"), id).buildUpon().appendPath("albumart").build(), size)
    if (bmp != null) mem.put(key, bmp)
    return bmp
  }

  /**
   * The real cover for a track: its album's art, then the file's own embedded art. Null when the
   * file carries none, and then the drawn cover is the fallback rather than the rule.
   */
  fun coverFor(s: Song, size: Int): Bitmap? {
    if (fakeMode) return null
    // a cover he chose himself wins over anything the file carries
    chosen(s, size)?.let { known[s.albumId] = true; return it }
    album(s.albumId, size)?.let { known[s.albumId] = true; return it }
    val own = songArt(s.id, size) ?: cachedCover(s.albumId, size)
    known[s.albumId] = own != null
    return own
  }

  /** A cover he just picked: everything decoded for these tracks is stale. */
  fun invalidateCovers() {
    try { mem.evictAll() } catch (t: Throwable) { }
    known.clear()
    try { plates.evictAll() } catch (t: Throwable) { }
  }

  /** A cover file he picked, decoded at the size asked for and remembered. */
  fun chosen(s: Song, size: Int): Bitmap? {
    if (fakeMode) return null
    val path = Store.customCover(s) ?: return null
    val key = "c$path-$size"
    mem.get(key)?.let { return it }
    val bmp = try {
      val opts = BitmapFactory.Options()
      opts.inJustDecodeBounds = true
      BitmapFactory.decodeFile(path, opts)
      var sc = 1
      while (opts.outWidth / sc > size * 2 && opts.outHeight / sc > size * 2) sc *= 2
      val o2 = BitmapFactory.Options()
      o2.inSampleSize = sc
      val raw = BitmapFactory.decodeFile(path, o2) ?: return null
      val side = minOf(raw.width, raw.height)
      val cropped = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
      val out = Bitmap.createScaledBitmap(cropped, size, size, true)
      if (cropped !== raw) raw.recycle()
      out
    } catch (t: Throwable) {
      null
    }
    if (bmp != null) mem.put(key, bmp)
    return bmp
  }

  /**
   * Whether this track has real artwork, answered from one decode per album and remembered.
   * A row that has none is drawn instead of decoded, which is what keeps a whole library on one
   * page from holding thousands of bitmaps.
   */
  private val known = HashMap<Long, Boolean>()
  fun hasArt(s: Song): Boolean {
    if (fakeMode) return false
    known[s.albumId]?.let { return it }
    return try { coverFor(s, 64) != null } catch (t: Throwable) { false }
  }

  private fun load(uri: Uri, size: Int): Bitmap? {
    val c = appCtx ?: return null
    var bmp: Bitmap? = null
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        bmp = c.contentResolver.loadThumbnail(uri, Size(size, size), null)
      }
    } catch (_: Exception) {
    }
    if (bmp == null) {
      try {
        c.contentResolver.openInputStream(uri)?.use { ins ->
          val opts = BitmapFactory.Options()
          opts.inJustDecodeBounds = true
          BitmapFactory.decodeStream(ins, null, opts)
          var s = 1
          while (opts.outWidth / s > size * 2) s *= 2
          val o2 = BitmapFactory.Options()
          o2.inSampleSize = s
          c.contentResolver.openInputStream(uri)?.use { i2 -> bmp = BitmapFactory.decodeStream(i2, null, o2) }
        }
      } catch (_: Exception) {
      }
    }
    return bmp
  }

  private val genCache = byteCache(6 * 1024)

  /** Artwork when the file has none: a colour and a mark derived deterministically from the title. */
  fun cover(albumId: Long, seed: String, size: Int): Bitmap {
    val real = if (fakeMode) null else album(albumId, size)
    if (real != null) return real
    val key = "g$seed-$size"
    genCache.get(key)?.let { return it }
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val rnd = java.util.Random(seed.hashCode().toLong() * 31 + size)
    val h = rnd.nextInt(360)
    val c1 = android.graphics.Color.HSVToColor(floatArrayOf(h.toFloat(), 0.34f + rnd.nextInt(3) * 0.06f, 0.64f))
    val c2 = android.graphics.Color.HSVToColor(floatArrayOf(((h + 18 + rnd.nextInt(44)) % 360).toFloat(), 0.46f + rnd.nextInt(3) * 0.05f, 0.34f))
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val diag = rnd.nextBoolean()
    p.shader = android.graphics.LinearGradient(
      0f, 0f, if (diag) size.toFloat() else 0f, size.toFloat(), c1, c2, android.graphics.Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
    p.shader = null
    val ink = if (rnd.nextInt(4) == 0) 0x26FFFFFF else 0x3DFFFFFF
    val ink2 = if (ink == 0x3DFFFFFF) 0x1AFFFFFF else 0x14FFFFFF
    when (rnd.nextInt(4)) {
      0 -> { // bars, count/width/vertical offset vary
        val bars = 5 + rnd.nextInt(7)
        val bw = size / (bars * (2.0f + rnd.nextInt(10) / 10f))
        val gap = (size - bars * bw) / (bars + 1)
        val cy = size * (0.44f + rnd.nextInt(12) / 100f)
        p.color = ink
        for (i in 0 until bars) {
          val hgt = size * (0.10f + rnd.nextInt(24) / 100f)
          val l = gap + i * (bw + gap)
          cv.drawRoundRect(l, cy - hgt / 2f, l + bw, cy + hgt / 2f, bw / 2f, bw / 2f, p)
        }
        p.color = ink2
        val cy2 = size * (0.74f + rnd.nextInt(8) / 100f)
        for (i in 0 until bars) {
          val hgt = size * (0.05f + rnd.nextInt(9) / 100f)
          val l = gap + i * (bw + gap)
          cv.drawRoundRect(l, cy2 - hgt / 2f, l + bw, cy2 + hgt / 2f, bw / 2f, bw / 2f, p)
        }
      }
      1 -> { // a drawn wave
        val path = android.graphics.Path()
        val cy = size * (0.50f + rnd.nextInt(10) / 100f)
        val amp = size * (0.10f + rnd.nextInt(12) / 100f)
        val waves = 1 + rnd.nextInt(3)
        path.moveTo(0f, cy)
        var x = 0f
        val step = size / (3f + rnd.nextInt(4))
        var up = true
        while (x < size) {
          path.quadTo(x + step / 2f, if (up) cy - amp * waves else cy + amp * waves, x + step, cy)
          x += step
          up = !up
        }
        p.color = ink
        p.style = android.graphics.Paint.Style.STROKE
        p.strokeWidth = size / (18f + rnd.nextInt(14))
        p.strokeCap = android.graphics.Paint.Cap.ROUND
        cv.drawPath(path, p)
        p.style = android.graphics.Paint.Style.FILL
      }
      2 -> { // a dot field
        val cols = 4 + rnd.nextInt(4)
        val cell = size / cols.toFloat()
        val r = cell * (0.10f + rnd.nextInt(10) / 100f)
        for (i in 0 until cols) for (j in 0 until cols) {
          if (rnd.nextInt(5) == 0) continue
          p.color = if (rnd.nextBoolean()) ink else ink2
          val rr = r * (0.6f + rnd.nextInt(10) / 10f)
          cv.drawCircle(cell * (i + 0.5f), cell * (j + 0.5f), rr, p)
        }
      }
      else -> { // rings
        val cx = size * (0.40f + rnd.nextInt(20) / 100f)
        val cy = size * (0.44f + rnd.nextInt(20) / 100f)
        p.style = android.graphics.Paint.Style.STROKE
        val n = 2 + rnd.nextInt(3)
        for (k in 0 until n) {
          p.color = if (k % 2 == 0) ink else ink2
          p.strokeWidth = size / (26f + rnd.nextInt(16))
          cv.drawCircle(cx, cy, size * (0.10f + 0.075f * k), p)
        }
        p.style = android.graphics.Paint.Style.FILL
        p.color = ink
        cv.drawCircle(cx, cy, size * 0.045f, p)
      }
    }
    genCache.put(key, bmp)
    return bmp
  }

  /** Deterministic cover art for headless renders: a two-tone gradient with a soft disc. */
  fun fakeArt(albumId: Long, size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val hue = ((albumId * 47) % 360).toFloat()
    val c1 = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.85f))
    val c2 = android.graphics.Color.HSVToColor(floatArrayOf((hue + 40) % 360, 0.7f, 0.45f))
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), c1, c2, android.graphics.Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
    p.shader = null
    p.color = 0x33FFFFFF
    cv.drawCircle(size * 0.5f, size * 0.5f, size * 0.30f, p)
    p.color = 0x22FFFFFF
    cv.drawCircle(size * 0.5f, size * 0.5f, size * 0.18f, p)
    return bmp
  }

  fun color(albumId: Long): Int {
    val key = "c$albumId"
    colors[key]?.let { return it }
    val b = album(albumId, 160)
    val col = if (b == null) T.accent else dominant(b)
    colors[key] = col
    return col
  }

  /** Bucket the pixels, prefer frequent and saturated buckets. */
  fun dominant(src: Bitmap): Int {
    val w = 24
    val h = 24
    val small = Bitmap.createScaledBitmap(src, w, h, false)
    val counts = HashMap<Int, Int>()
    for (y in 0 until h) for (x in 0 until w) {
      val p = small.getPixel(x, y)
      val al = (p ushr 24) and 255
      if (al < 200) continue
      val r = (p shr 16) and 255
      val g = (p shr 8) and 255
      val b = p and 255
      val mx = maxOf(r, g, b)
      val mn = minOf(r, g, b)
      if (mx > 240 && mn > 220) continue
      if (mx < 24) continue
      val key = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
      counts[key] = (counts[key] ?: 0) + 1
    }
    if (counts.isEmpty()) return T.accent
    val best = counts.maxByOrNull { (k, v) ->
      val r = ((k shr 6) and 7) * 32 + 16
      val g = ((k shr 3) and 7) * 32 + 16
      val b = (k and 7) * 32 + 16
      val mx = maxOf(r, g, b)
      val mn = minOf(r, g, b)
      val sat = if (mx == 0) 0f else (mx - mn).toFloat() / mx
      v * (0.55f + sat)
    } ?: return T.accent
    val k = best.key
    var r = ((k shr 6) and 7) * 32 + 16
    var g = ((k shr 3) and 7) * 32 + 16
    var b = (k and 7) * 32 + 16
    // lift very dark colours so text keeps contrast
    val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
    if (lum < 70f) {
      val f = 70f / lum.coerceAtLeast(1f)
      r = (r * f).toInt().coerceAtMost(255)
      g = (g * f).toInt().coerceAtMost(255)
      b = (b * f).toInt().coerceAtMost(255)
    }
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
  }

  private val waveCache = byteCache(4 * 1024)

  /** Artwork built from the file's own waveform: a mirrored bar field over a colour taken from the same data. */
  fun waveArt(seed: String, peaks: FloatArray, w: Int, h: Int): Bitmap {
    val key = "w$seed-$w-$h"
    waveCache.get(key)?.let { return it }
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val rnd = java.util.Random(seed.hashCode().toLong())
    val hue = rnd.nextInt(360)
    val c1 = android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.62f + rnd.nextInt(18) / 100f, 0.58f))
    val c2 = android.graphics.Color.HSVToColor(floatArrayOf(((hue + 26 + rnd.nextInt(30)) % 360).toFloat(), 0.70f, 0.26f))
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, w * 0.35f, h.toFloat(), c1, c2, android.graphics.Shader.TileMode.CLAMP)
    cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    p.shader = null
    // the envelope: one bar per peak, mirrored, so the shape of the recording is the graphic
    val n = peaks.size
    val bw = w / (n * 1.55f)
    val gap = (w - n * bw) / (n + 1).toFloat()
    val base = h * 0.5f
    val maxH = h * 0.40f
    p.color = 0x59FFFFFF
    for (i in 0 until n) {
      val hh = (0.10f + peaks[i] * 0.90f) * maxH
      val l = gap + i * (bw + gap)
      cv.drawRoundRect(l, base - hh, l + bw, base + hh, bw / 2f, bw / 2f, p)
    }
    p.color = 0xCCFFFFFF.toInt()
    for (i in 0 until n) {
      if (peaks[i] < 0.55f) continue
      val hh = (0.10f + peaks[i] * 0.90f) * maxH
      val l = gap + i * (bw + gap)
      cv.drawRoundRect(l, base - hh, l + bw, base - hh + hh * 0.34f, bw / 2f, bw / 2f, p)
    }
    waveCache.put(key, bmp)
    return bmp
  }
}

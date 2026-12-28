package com.mostafa.music

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File

/**
 * The amplitude envelope of the audio file itself.
 * Decoded once off the main thread, kept in memory and on disk, so a cover can show the
 * real shape of the recording instead of a decorative glyph.
 */
object Wave {
  const val N = 96
  private val mem = HashMap<String, FloatArray>()

  fun key(s: Song): String = s.id.toString() + "_" + s.path.hashCode() + "_" + s.size

  fun peaks(s: Song): FloatArray {
    val k = key(s)
    mem[k]?.let { return it }
    val dir = File(T.ctx.filesDir, "wave")
    try { dir.mkdirs() } catch (_: Exception) {}
    val f = File(dir, "$k.wv")
    try {
      if (f.exists() && f.length().toInt() == N) {
        val a = FloatArray(N) { ((f.readBytes()[it].toInt() and 0xFF)) / 255f }
        mem[k] = a
        return a
      }
    } catch (_: Exception) {}
    var a = decode(s)
    if (a == null) a = fake(Lib.displayTitle(s), N)
    try { f.writeBytes(ByteArray(N) { (a[it] * 255f).toInt().coerceIn(0, 255).toByte() }) } catch (_: Exception) {}
    mem[k] = a
    return a
  }

  /** Deterministic speech-like envelope, used when a file cannot be decoded and for headless renders. */
  fun fake(seed: String, n: Int = N): FloatArray {
    val rnd = java.util.Random(seed.hashCode().toLong())
    val out = FloatArray(n)
    var burst = 0
    for (i in 0 until n) {
      if (i % 9 == 0) burst = 1 + rnd.nextInt(4)
      val shape = if (i % 9 in 0 until burst) 1f else 0.28f
      out[i] = (0.18f + rnd.nextFloat() * 0.62f) * shape + 0.08f
    }
    return out
  }

  private fun decode(s: Song): FloatArray? {
    val ex = MediaExtractor()
    var codec: MediaCodec? = null
    try {
      ex.setDataSource(T.ctx, s.uri, null)
      var track = -1
      var fmt: MediaFormat? = null
      for (i in 0 until ex.trackCount) {
        val f = ex.getTrackFormat(i)
        val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
        if (mime.startsWith("audio/")) { track = i; fmt = f; break }
      }
      if (track < 0 || fmt == null) return null
      ex.selectTrack(track)
      val mime = fmt.getString(MediaFormat.KEY_MIME)!!
      codec = MediaCodec.createDecoderByType(mime)
      codec.configure(fmt, null, null, 0)
      codec.start()
      val info = MediaCodec.BufferInfo()
      val acc = ArrayList<Float>(2048)
      var windowMax = 0f
      var windowCount = 0
      val windowFrames = 1024
      var sawInputEnd = false
      var sawOutputEnd = false
      var guard = 0
      while (!sawOutputEnd && guard < 200000) {
        guard++
        if (!sawInputEnd) {
          val inIdx = codec.dequeueInputBuffer(10000)
          if (inIdx >= 0) {
            val buf = codec.getInputBuffer(inIdx)!!
            val size = ex.readSampleData(buf, 0)
            if (size < 0) {
              codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              sawInputEnd = true
            } else {
              codec.queueInputBuffer(inIdx, 0, size, ex.sampleTime, 0)
              ex.advance()
            }
          }
        }
        val outIdx = codec.dequeueOutputBuffer(info, 10000)
        if (outIdx >= 0) {
          val buf = codec.getOutputBuffer(outIdx)
          if (buf != null && info.size > 0) {
            val shorts = info.size / 2
            val sb = buf.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            for (i in 0 until shorts) {
              val v = kotlin.math.abs(sb.get(i).toInt()) / 32768f
              if (v > windowMax) windowMax = v
              windowCount++
              if (windowCount >= windowFrames) { acc.add(windowMax); windowMax = 0f; windowCount = 0 }
            }
          }
          codec.releaseOutputBuffer(outIdx, false)
          if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEnd = true
        } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          // channel count does not change the shape, only the level
        }
      }
      if (acc.isEmpty()) return null
      // resample the whole file into N buckets, keeping the loudest moment in each
      val out = FloatArray(N)
      val per = acc.size.toFloat() / N
      var peak = 0.01f
      for (i in 0 until N) {
        val a = (i * per).toInt().coerceIn(0, acc.size - 1)
        val b = ((i + 1) * per).toInt().coerceIn(a + 1, acc.size)
        var m = 0f
        for (j in a until b) if (acc[j] > m) m = acc[j]
        out[i] = m
        if (m > peak) peak = m
      }
      for (i in 0 until N) out[i] = (out[i] / peak).coerceIn(0f, 1f)
      return out
    } catch (_: Exception) {
      return null
    } finally {
      try { codec?.stop() } catch (_: Exception) {}
      try { codec?.release() } catch (_: Exception) {}
      try { ex.release() } catch (_: Exception) {}
    }
  }
}

package com.mostafa.music

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class PalProbe {
  @Test fun indexAlwaysInRange() {
    val titles = ArrayList<String>()
    val alphabet = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي abcdefghijklmnopqrstuvwxyz0123456789_-."
    val rnd = java.util.Random(7)
    repeat(4000) {
      val n = 1 + rnd.nextInt(24)
      val sb = StringBuilder()
      for (i in 0 until n) sb.append(alphabet[rnd.nextInt(alphabet.length)])
      titles.add(sb.toString())
    }
    titles.add("")
    titles.add("a")
    var bad = 0
    var worst = 0
    for (t in titles) {
      val h = t.hashCode()
      for (idx in 0..200) {
        val i = (kotlin.math.abs(h) + idx * 5) % Cover.palettes.size
        if (i < 0 || i >= Cover.palettes.size) { bad++; if (bad < 4) println("BAD index=$i hash=$h idx=$idx title=${t.take(12)}") }
        worst = maxOf(worst, kotlin.math.abs(i))
      }
    }
    println("PALPROBE bad=$bad worst=$worst size=${Cover.palettes.size}")
  }
}

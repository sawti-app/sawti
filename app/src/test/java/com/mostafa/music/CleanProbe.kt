package com.mostafa.music

import org.junit.Test

class CleanProbe {
  private val lib = Lib

  private fun t(raw: String, album: String = ""): String =
    lib.cleanTitle(raw, "/storage/emulated/0/Music/$album/$raw.mp3", album)

  @Test fun cases() {
    val cases = listOf(
      Triple("_download_2024_آخر الشارع.mp3", "بعد الفجر", "آخر الشارع"),
      Triple("2024_آخر الشارع", "", "آخر الشارع"),
      Triple("2024 آخر الشارع", "", "آخر الشارع"),
      Triple("01 - Death Note OST I - 03 - Light's Theme", "Death Note OST I", "Light's Theme"),
      Triple("07. Nightswim", "Blue Hour", "Nightswim"),
      Triple("03 - سورة البقرة", "", "سورة البقرة"),
      Triple("2001 Odyssey", "", "2001 Odyssey"),
      Triple("1979", "", "1979"),
      Triple("05 - 1979", "", "1979"),
      Triple("Track_07_final", "", "Track 07 final")
    )
    var bad = 0
    for ((raw, al, want) in cases) {
      val got = t(raw, al)
      val ok = got == want
      if (!ok) bad++
      println((if (ok) "PASS " else "FAIL ") + raw + "  ->  [" + got + "]  want [" + want + "]")
    }
    val ring = Song(1, "It's realme", "realme", "Ringtones", 0, 0, 48_000, 1, 2024,
      "/storage/emulated/0/Ringtones/realme.mp3", "/storage/emulated/0/Ringtones", "audio/mpeg", 1, 0)
    val ui = Song(2, "Tick", "Android", "UI", 0, 0, 40_000, 1, 2024,
      "/system/media/audio/ui/Effect_Tick.ogg", "/system/media/audio/ui", "audio/ogg", 1, 0)
    val real = Song(3, "ليل طويل", "كايروكي", "مدار", 0, 0, 200_000, 1, 2024,
      "/storage/emulated/0/Music/مدار/ليل طويل.mp3", "/storage/emulated/0/Music/مدار", "audio/mpeg", 1, 0)
    val hero = listOf(ring, ui, real).firstOrNull { !lib.isSystemSound(it) }
    val heroOk = hero?.id == 3L
    println((if (heroOk) "PASS " else "FAIL ") + "hero skips system sounds -> " + hero?.title)
    println("cleanTitle failures: $bad")
  }
}

package com.mostafa.music

/** Two-language strings at the call site, so a screen can never be half translated. */
object L {
  var ar = false
  fun t(en: String, a: String): String = if (ar) a else en
  fun n(count: Int, enOne: String, enMany: String, arOne: String, arMany: String): String =
    if (ar) (if (count == 1) arOne else arMany) else (if (count == 1) enOne else enMany)
}

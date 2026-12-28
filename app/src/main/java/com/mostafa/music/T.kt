package com.mostafa.music

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue

class Pal(
  val bg: Int, val surf: Int, val surf2: Int, val surf3: Int, val line: Int,
  val ink: Int, val ink2: Int, val ink3: Int,
  val acc: Int, val accInk: Int, val accSoft: Int, val danger: Int
)

/** Design tokens: colour, type, spacing. One place, so every screen agrees. */
object T {
  lateinit var ctx: Context
  var dark = false
  var rtl = false
  var pal = Pal(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
  var iconTf: Typeface? = null
  /** Accent currently in use: starts as the palette accent, follows the playing artwork. */
  var accent = 0

  private val LIGHT = Pal(
    bg = 0xFFF7F4EF.toInt(), surf = 0xFFFFFFFF.toInt(), surf2 = 0xFFEFEAE2.toInt(), surf3 = 0xFFE6DFD3.toInt(),
    line = 0xFFE2DBCF.toInt(),
    ink = 0xFF14110F.toInt(), ink2 = 0xFF5C554D.toInt(), ink3 = 0xFF978E83.toInt(),
    acc = 0xFF0E7C6B.toInt(), accInk = 0xFFFFFFFF.toInt(), accSoft = 0xFFD9EDE7.toInt(), danger = 0xFFB3261E.toInt()
  )
  private val DARK = Pal(
    bg = 0xFF0A0A0C.toInt(), surf = 0xFF1B1B23.toInt(), surf2 = 0xFF24242E.toInt(), surf3 = 0xFF2E2E3A.toInt(),
    line = 0xFF3A3A47.toInt(),
    ink = 0xFFF3EFE8.toInt(), ink2 = 0xFFA8A199.toInt(), ink3 = 0xFF79726B.toInt(),
    acc = 0xFF3DCFAE.toInt(), accInk = 0xFF04130F.toInt(), accSoft = 0xFF10322B.toInt(), danger = 0xFFF2B8B5.toInt()
  )

  /** the title face: one family, both scripts, with a voice of its own */
  var titleTf: Typeface? = null
    private set
  private var titleB: Typeface? = null
  private var fInter: Typeface? = null
  private var fInterM: Typeface? = null
  private var fInterSB: Typeface? = null
  private var fInterB: Typeface? = null
  private var fArR: Typeface? = null
  private var fArM: Typeface? = null
  private var fArSB: Typeface? = null
  private var fArB: Typeface? = null

  fun init(c: Context) {
    ctx = c
    pal = if (dark) DARK else LIGHT
    if (fInter == null) {
      fun fromAsset(name: String): Typeface? = try {
        Typeface.createFromAsset(c.assets, "fonts/$name")
      } catch (e: Throwable) {
        // headless renders have no asset bundle: read the same files from disk
        // the bundled font, or the system's: a path from the machine this was built on is not
        // something a phone can have, and it used to be tried here
        null
      }
      val inter = fromAsset("Inter.ttf") ?: Typeface.DEFAULT
      fInter = inter
      fInterM = Typeface.create(inter, Typeface.NORMAL)
      fInterSB = Typeface.create(inter, Typeface.BOLD)
      fInterB = Typeface.create(inter, Typeface.BOLD)
      fArR = fromAsset("PlexAr-Regular.ttf") ?: Typeface.DEFAULT
      fArM = fromAsset("PlexAr-Medium.ttf") ?: fArR
      fArSB = fromAsset("PlexAr-SemiBold.ttf") ?: fArR
      fArB = fromAsset("PlexAr-Bold.ttf") ?: fArR
      iconTf = fromAsset("MaterialIcons.ttf") ?: Typeface.DEFAULT
      titleTf = fromAsset("Almarai-Regular.ttf") ?: inter
      titleB = fromAsset("Almarai-ExtraBold.ttf") ?: fromAsset("Almarai-Bold.ttf") ?: inter
    }
  }

  fun apply(darkMode: Boolean, arabic: Boolean) {
    dark = darkMode
    rtl = arabic
    pal = if (darkMode) DARK else LIGHT
    accent = pal.acc
  }

  /** Text/icon colour that sits on top of [accent]. */
  val accentInk: Int get() = if (lum(accent) > 0.62f) 0xFF06110D.toInt() else 0xFFFFFFFF.toInt()

  /** A soft tint of the live accent, for chips and fills. */
  val accentSoft: Int get() = mix(pal.surf, accent, if (dark) 0.24f else 0.14f)

  fun lum(c: Int): Float {
    val r = (c shr 16) and 255
    val g = (c shr 8) and 255
    val b = c and 255
    return (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
  }

  /** Colour pulled from artwork; kept readable against the surface it sits on. */
  fun useAccent(c: Int) {
    val r = (c shr 16) and 255
    val g = (c shr 8) and 255
    val b = c and 255
    val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
    accent = when {
      dark && lum < 0.45f -> mix(c, 0xFFFFFFFF.toInt(), 0.45f)
      !dark && lum > 0.72f -> mix(c, 0xFF000000.toInt(), 0.35f)
      else -> c
    }
  }

  fun type(weight: Int): Typeface? = if (rtl) {
    when {
      weight >= 700 -> fArB
      weight >= 600 -> fArSB
      weight >= 500 -> fArM
      else -> fArR
    }
  } else {
    when {
      weight >= 700 -> fInterB
      weight >= 600 -> fInterSB
      weight >= 500 -> fInterM
      else -> fInter
    }
  }

  /** titles and shelf headers use the display face; body text keeps the neutral one */
  fun title(weight: Int): Typeface? = if (weight >= 600) (titleB ?: titleTf) else titleTf

  fun dp(v: Float): Int = (v * ctx.resources.displayMetrics.density + if (v >= 0) 0.5f else -0.5f).toInt()
  fun dp(v: Int): Int = dp(v.toFloat())
  fun sp(v: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, ctx.resources.displayMetrics)

  /** Colour with an alpha multiplier, 0..1. */
  fun a(c: Int, f: Float): Int {
    val al = ((c ushr 24) * f).toInt().coerceIn(0, 255)
    return (al shl 24) or (c and 0x00FFFFFF)
  }

  /** Blend c2 over c1 by t (0..1). */
  fun mix(c1: Int, c2: Int, t: Float): Int {
    val a1 = (c1 ushr 24) and 255; val r1 = (c1 shr 16) and 255; val g1 = (c1 shr 8) and 255; val b1 = c1 and 255
    val a2 = (c2 ushr 24) and 255; val r2 = (c2 shr 16) and 255; val g2 = (c2 shr 8) and 255; val b2 = c2 and 255
    fun f(x: Int, y: Int) = (x + (y - x) * t).toInt().coerceIn(0, 255)
    return (f(a1, a2) shl 24) or (f(r1, r2) shl 16) or (f(g1, g2) shl 8) or f(b1, b2)
  }
}

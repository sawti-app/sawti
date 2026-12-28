package com.mostafa.music

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** In-app language: the whole activity is rebuilt in the chosen locale, so RTL is real, not simulated. */
open class LocaleActivity : android.app.Activity() {
  override fun attachBaseContext(newBase: Context) {
    val loc = if (L.ar) Locale("ar", "EG") else Locale.ENGLISH
    val cfg = Configuration(newBase.resources.configuration)
    cfg.setLocale(loc)
    cfg.setLayoutDirection(loc)
    super.attachBaseContext(newBase.createConfigurationContext(cfg))
  }
}

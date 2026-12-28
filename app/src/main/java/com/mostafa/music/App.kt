package com.mostafa.music

import android.app.Application
import android.content.res.Configuration
import java.util.Locale

class App : Application() {
  override fun onCreate() {
    super.onCreate()
    Faults.install(this)
    try {
      boot()
    } catch (t: Throwable) {
      // the app still starts: a broken preference read is a record, not a closed door
      Faults.record("app start", t)
      Faults.dump(this, Faults.describe(t))
    }
  }

  private fun boot() {
    Store.init(this)
    val sys = resources.configuration
    val sysDark = (sys.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val sysAr = sys.locales.get(0)?.language?.startsWith("ar") == true
    T.dark = when (Store.themeMode) { 1 -> false; 2 -> true; else -> sysDark }
    L.ar = when (Store.langMode) { 1 -> false; 2 -> true; else -> sysAr }
    T.init(this)
    T.apply(T.dark, L.ar)
    Art.init(this)
  }

  companion object {
    fun locale(): Locale = if (L.ar) Locale("ar") else Locale.ENGLISH
  }
}

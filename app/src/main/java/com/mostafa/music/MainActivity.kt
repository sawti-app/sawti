package com.mostafa.music

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : LocaleActivity() {
  lateinit var root: FrameLayout
  lateinit var content: FrameLayout
  var tab = 0
    set(v) { field = v; if (::root.isInitialized) Store.routeTab = v }
  private var refresh: (() -> Unit)? = null
  private val tabScreens = HashMap<Int, View>()
  private var screensGeneration = -1

  override fun onCreate(s: Bundle?) {
    super.onCreate(s)
    // nothing recorded yesterday decides anything today: the launch path never reads the log
    try {
      boot(s)
    } catch (t: Throwable) {
      // boot itself failed, so there is no screen to show: record it and say so, with a way out
      val text = Faults.describe(t)
      Faults.record("launch", t)
      Faults.dump(this, text)
      setContentView(liquidError(this, text))
    }
  }

  private fun boot(s: Bundle?) {
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
    try { androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false) } catch (t: Throwable) { }
    if (android.os.Build.VERSION.SDK_INT >= 30) {
      val bars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
        android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
      try { window.insetsController?.setSystemBarsAppearance(if (!T.dark) bars else 0, bars) } catch (t: Throwable) { }
    } else {
      @Suppress("DEPRECATION")
      window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
        android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
        (if (!T.dark) android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0)
    }
    // back where he was: a theme or language change recreates this activity, and Home is not
    // where he asked to be
    tab = Store.routeTab
    root = FrameLayout(this)
    root.setBackgroundColor(T.pal.bg)
    // the strip behind the status bar is the page's own ground, not the theme's: two near-whites
    // that differed by a few points were the "halo" across the top of every page
    Soft.theme(T.dark)
    root.setBackgroundColor(Soft.ground)
    content = FrameLayout(this)
    root.addView(content, FrameLayout.LayoutParams(-1, -1))
    root.layoutDirection = if (T.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    setContentView(root)
    ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
      val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
      // some builds report a zero top inset under edge to edge; fall back to the system's own
      // status bar height so the top of the app never sits under the clock
      val fallback = resources.getIdentifier("status_bar_height", "dimen", "android")
        .let { if (it > 0) resources.getDimensionPixelSize(it) else T.dp(24f) }
      val top = if (b.top > 0) b.top else fallback
      content.setPadding(0, top, 0, 0)
      Shell.bottomInset = b.bottom
      Shell.topInset = top
      insets
    }
    // the service is started by the first thing that needs a player, not by opening the app:
    // a foreground service with nothing to play is a notification he did not ask for
    askForNotifications()
    if (!hasAudio()) requestAudio() else loadLibrary()
  }

  override fun onResume() {
    super.onResume()
    // a permission dialog only appears from a resumed activity: asking in onCreate is a coin toss
    if (!askedNotif) window.decorView.post { askForNotifications() }
    if (hasAudio() && !Lib.loaded) loadLibrary() else if (Lib.loaded) render()
  }

  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode != 91 || resultCode != Activity.RESULT_OK) return
    val key = Shell.pickCoverKey ?: return
    val uri = data?.data ?: return
    try {
      val dir = java.io.File(filesDir, "covers").apply { mkdirs() }
      val file = java.io.File(dir, key.replace('/', '_') + ".img")
      contentResolver.openInputStream(uri)?.use { ins ->
        file.outputStream().use { out -> ins.copyTo(out) }
      }
      Store.customCovers = Store.customCovers + (key to file.absolutePath)
      Art.invalidateCovers()
      Shell.pickCoverKey = null
      refreshAll()
    } catch (t: Throwable) {
      Faults.record("cover pick", t)
      Shell.pickCoverKey = null
    }
  }

  override fun onDestroy() {
    Soft.theme(T.dark)
    refresh?.let { Engine.remove(it) }
    super.onDestroy()
  }

  /** Android 13 and up needs its own runtime grant before any media notification can appear.
   *  We only asked for it alongside the audio permission, so a phone that granted audio earlier
   *  never saw the prompt - and a player with no notification is not a player. */
  private var askedNotif = false

  private fun askForNotifications() {
    if (askedNotif) return
    if (Build.VERSION.SDK_INT < 33) return
    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
    // if he has already refused twice the system will not show a dialog again; the Settings row
    // opens this app's notification page instead, which is the only route left
    val canAsk = try { shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) } catch (t: Throwable) { true }
    if (!canAsk && notifAskedBefore) return
    askedNotif = true
    notifAskedBefore = true
    try { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 8) } catch (t: Throwable) { }
  }

  companion object { var notifAskedBefore = false }

  private fun hasAudio(): Boolean {
    val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
  }

  private fun requestAudio() {
    val perms = ArrayList<String>()
    perms.add(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE)
    if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
    requestPermissions(perms.toTypedArray(), 7)
    showPermissionScreen()
  }

  override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
    super.onRequestPermissionsResult(code, p, r)
    if (hasAudio()) loadLibrary() else showPermissionScreen()
  }

  private fun showPermissionScreen() {
    val c = W.col()
    c.gravity = Gravity.CENTER
    c.setPadding(T.dp(32f), T.dp(32f), T.dp(32f), T.dp(32f))
    val mark = W.icon(Ic.library_music, 44f, T.accent)
    c.addView(mark, W.lp(-2f, -2f))
    c.addView(W.tv(L.t("Your music, on your terms", "مزيكتك، على مزاجك"), 24f, T.pal.ink, 700), W.lp(-2f, -2f, 0f, 16f))
    val b = W.tv(
      L.t("Sawti plays the audio already on this phone. It needs permission to read your music files. Nothing leaves the device.",
        "صوتي بيشغّل الصوت الموجود على تليفونك. محتاج إذن يقرا ملفات المزيكا. مفيش حاجة بتطلع من الجهاز."),
      14f, T.pal.ink2, 400
    )
    b.gravity = Gravity.CENTER
    c.addView(b, W.lp(-2f, -2f))
    val btn = W.tv(L.t("Allow access", "اسمح بالوصول"), 15f, T.accentInk, 600)
    btn.gravity = Gravity.CENTER
    btn.setPadding(T.dp(26f), T.dp(15f), T.dp(26f), T.dp(15f))
    W.press(btn, 999f, T.accent) { requestAudio() }
    c.addView(btn, W.lp(-2f, -2f, 0f, 26f))
    content.removeAllViews()
    content.addView(c, FrameLayout.LayoutParams(-1, -1))
  }

  fun loadLibrary() {
    content.removeAllViews()
    content.addView(softSplash(this), FrameLayout.LayoutParams(-1, -1))
    Thread {
      val ok = try {
        Lib.scan(this)
      } catch (t: Throwable) {
        val why = Faults.describe(t)
        Faults.record("scan", t)
        Faults.dump(this, why)
        runOnUiThread { content.removeAllViews(); content.addView(liquidError(this, why), FrameLayout.LayoutParams(-1, -1)) }
        false
      }
      if (!ok) return@Thread
      runOnUiThread {
        render()
        if (Lib.songs.isEmpty()) {
          content.removeAllViews()
          content.addView(
            Ui.empty(Ic.music_off, L.t("No music found", "مفيش مزيكا"),
              L.t("Copy audio files to this phone, then pull to refresh from Settings.", "انقل ملفات صوت للتليفون، وبعدين اعمل تحديث من الإعدادات.")),
            FrameLayout.LayoutParams(-1, -1)
          )
        }
      }
    }.start()
  }

  fun render() {
    if (!hasAudio()) {
      Shell.onTab = { i -> if (i == -2) requestAudio() }
      content.removeAllViews()
      content.addView(
        liquidError(this, L.t("Sawti does not have permission to read audio files on this phone, so there is nothing to show yet.",
          "صوتي مش عنده إذن يقرا ملفات الصوت على الموبايل، فمفيش حاجة تتعرض.")),
        FrameLayout.LayoutParams(-1, -1))
      return
    }
    if (!Lib.loaded) {
      Shell.onTab = { i -> if (i == -2) recreate() }
      content.removeAllViews()
      content.addView(liquidLoading(this), FrameLayout.LayoutParams(-1, -1))
      return
    }
    refresh?.let { Engine.remove(it) }
    // An engine event used to rebuild the page under his finger. Now it tells the built screen what
    // changed (the dock, its artwork, its progress) and touches nothing else.
    refresh = {
      if (Lib.loaded) {
        Shell.liveUpdate?.invoke()
        Shell.listLive?.invoke()
      }
    }
    Engine.add(refresh!!)
    if (screensGeneration != Lib.generation) { tabScreens.clear(); screensGeneration = Lib.generation }
    // a rebuilt page registers its own hook; the old one belongs to a dead view tree
    Shell.liveUpdate = null
    Shell.listLive = null
    // content changed under a screen that is already built: drop the kept ones and draw again
    Shell.invalidateAll = { tabScreens.clear() }
    // switching tabs swaps a kept view; nothing is rebuilt or re-queried on the way in
    Shell.onTab = { i ->
      if (i == -4) { tabScreens.remove(tab); render() }
      else if (i == -3) render()
      else if (i == -2) recreate()
      else if (i < 0) startActivity(Intent(this, NowActivity::class.java))
      else if (i != tab) { tab = i; render() }
    }
    var screen = tabScreens[tab]
    if (screen == null) {
      // a tab can never take the process down: whatever it throws becomes the error state
      screen = try {
        Soft.theme(T.dark)
        when (tab) {
          0 -> softHome(this)
          1 -> softLibrary(this)
          2 -> softSearch(this)
          else -> softSettings(this)
        }
      } catch (t: Throwable) {
        val why = Faults.describe(t)
        Faults.record("screen " + tab, t)
        Faults.dump(this, why)
        liquidError(this, why)
      }
      if (tab != 2) tabScreens[tab] = screen
    }
    content.removeAllViews()
    content.addView(screen, FrameLayout.LayoutParams(-1, -1))
  }


}

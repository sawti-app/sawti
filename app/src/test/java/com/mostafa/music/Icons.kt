package com.mostafa.music

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class Icons {
  @Test fun draw() {
    val act = Robolectric.buildActivity(Activity::class.java).create().get()
    T.init(act)
    val d = act.resources.getDrawable(R.mipmap.ic_launcher, act.theme)
    val out = File("/home/sandbox/music/shots/icons")
    out.mkdirs()
    for (bg in listOf("light" to Color.WHITE, "dark" to Color.BLACK)) {
      for (size in listOf(48, 96, 192, 512)) {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(bg.second)
        d.setBounds(0, 0, size, size)
        d.draw(cv)
        FileOutputStream(File(out, "icon_${size}_${bg.first}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("ICON ${size} ${bg.first}")
      }
    }
  }
}

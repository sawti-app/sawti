package com.mostafa.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The sleep timer's alarm. A Handler dies with the process and freezes in Doze, so the deadline is
 * also scheduled with AlarmManager and arrives here. Firing twice is harmless: Engine.onSleepFired
 * clears the state it acts on.
 */
class SleepReceiver : BroadcastReceiver() {
  companion object {
    const val ACTION_SLEEP = "com.mostafa.music.SLEEP_FIRED"
  }

  override fun onReceive(c: Context?, i: Intent?) {
    if (i?.action != ACTION_SLEEP) return
    try {
      Engine.onSleepFired()
    } catch (t: Throwable) {
      Faults.record("sleep alarm fired", t)
    }
  }
}

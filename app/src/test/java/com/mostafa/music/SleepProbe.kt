package com.mostafa.music

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowLooper

/**
 * The sleep timer as a real deadline, not a promise: it must reach the alarm manager (Doze freezes
 * handlers and a killed process forgets them), fire once, and leave nothing behind in the UI state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h738dp-xhdpi")
class SleepProbe {
  private var pass = 0
  private var fail = 0
  private fun check(n: String, ok: Boolean, d: String) {
    if (ok) pass++ else fail++
    println((if (ok) "PASS  " else "FAIL  ") + n + "  |  " + d)
  }

  @Test fun sleep() {
    val app = org.robolectric.RuntimeEnvironment.getApplication()
    T.init(app); Store.init(app); Art.init(app); Lib.seed(); Lib.loaded = true
    Engine.fakeMode = false
    val am = app.getSystemService(android.app.AlarmManager::class.java)
    val sam = shadowOf(am)

    Engine.cancelSleep()
    check("nothing scheduled before a timer is set", sam.nextScheduledAlarm == null,
      "alarm=" + sam.nextScheduledAlarm)

    Engine.sleepIn(1)
    val alarm = sam.nextScheduledAlarm
    check("setting a timer schedules an alarm, so Doze cannot lose it", alarm != null,
      "alarm=" + alarm?.type)
    check("the alarm is the deadline the UI shows", alarm != null && Engine.sleepDeadline > 0 &&
      Math.abs(alarm.triggerAtTime - Engine.sleepDeadline) < 2000,
      "alarmAt=" + (alarm?.triggerAtTime ?: -1) + " deadline=" + Engine.sleepDeadline)
    check("the sheet reads the timer as on", Engine.sleepLeft() > 0 && Engine.sleepSetFor == 1,
      "left=" + Engine.sleepLeft() + " setFor=" + Engine.sleepSetFor)

    // the deadline passes
    ShadowLooper.idleMainLooper(61, java.util.concurrent.TimeUnit.SECONDS)
    check("after it fires the timer state is cleared, not left showing an old countdown",
      Engine.sleepDeadline == 0L && Engine.sleepSetFor == 0 && !Engine.sleepAtEnd,
      "deadline=" + Engine.sleepDeadline + " setFor=" + Engine.sleepSetFor + " atEnd=" + Engine.sleepAtEnd)

    // firing again (the alarm and the handler can both land) must be harmless
    val before = Engine.sleepDeadline
    Engine.onSleepFired()
    check("a second fire changes nothing", Engine.sleepDeadline == before, "deadline=" + Engine.sleepDeadline)

    // cancelling really cancels the alarm
    Engine.sleepIn(30)
    check("a new timer schedules a new alarm", sam.nextScheduledAlarm != null, "alarm set")
    Engine.cancelSleep()
    check("cancelling the timer cancels the alarm too", sam.nextScheduledAlarm == null,
      "alarm=" + sam.nextScheduledAlarm)
    check("cancelling clears the state the UI reads", Engine.sleepDeadline == 0L && Engine.sleepSetFor == 0,
      "deadline=" + Engine.sleepDeadline)

    // sleep at the end of the track is a different mode and must clear the same way
    Engine.sleepAtTrackEnd()
    check("sleep at track end sets its flag and no deadline", Engine.sleepAtEnd && Engine.sleepDeadline == 0L,
      "atEnd=" + Engine.sleepAtEnd)
    Engine.onSleepFired()
    check("and it clears when the track ends", !Engine.sleepAtEnd, "atEnd=" + Engine.sleepAtEnd)
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }
}

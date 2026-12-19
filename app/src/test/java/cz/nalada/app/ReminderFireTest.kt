package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** T30: what the AlarmManager reminder does when it fires. The chain must survive every outcome. */
class ReminderFireTest {
    @Test fun postsWhenOnOnTimeAndNotYetSaved() {
        assertEquals(ReminderOutcome(post = true, scheduleNext = true), reminderOutcome(enabled = true, onTime = true, loggedToday = false))
    }

    @Test fun staysQuietWhenTodayIsSavedButKeepsTheChain() {
        assertEquals(ReminderOutcome(post = false, scheduleNext = true), reminderOutcome(enabled = true, onTime = true, loggedToday = true))
    }

    @Test fun staysQuietWhenHoursLateButKeepsTheChain() {
        assertEquals(ReminderOutcome(post = false, scheduleNext = true), reminderOutcome(enabled = true, onTime = false, loggedToday = false))
    }

    @Test fun switchedOffMeansNoPostAndNoNextAlarm() {
        assertEquals(ReminderOutcome(post = false, scheduleNext = false), reminderOutcome(enabled = false, onTime = true, loggedToday = false))
    }
}

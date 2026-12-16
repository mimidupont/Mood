package cz.nalada.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderWindowTest {
    private val zone = ZoneId.of("Europe/Prague")
    private fun at(d: Int, h: Int, m: Int) = ZonedDateTime.of(2026, 12, d, h, m, 0, 0, zone)

    @Test fun shortlyAfterTheChosenTimeIsOnTime() = assertTrue(isReminderOnTime(at(15, 20, 5), 20, 0))

    @Test fun morningAfterAMissedEveningIsNotOnTime() = assertFalse(isReminderOnTime(at(16, 3, 0), 20, 0))

    @Test fun beforeTheChosenTimeIsNotOnTime() = assertFalse(isReminderOnTime(at(15, 19, 0), 20, 0))

    @Test fun lateReminderAcrossMidnightStillCounts() = assertTrue(isReminderOnTime(at(16, 0, 10), 23, 30))
}

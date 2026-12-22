package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class MonthSkyTest {
    private val prague = ZoneId.of("Europe/Prague")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, d, h, min, 0, 0, prague)

    @Test fun decemberToJanuary() {
        assertEquals(at(2027, 1, 1, 10), nextMonthStart(at(2026, 12, 15, 21), MONTH_NOTIF_HOUR))
        // fired at 10:00 on the 1st: the next one is a month later
        assertEquals(at(2027, 2, 1, 10), nextMonthStart(at(2027, 1, 1, 10, 0), MONTH_NOTIF_HOUR))
        // early on the 1st: still today
        assertEquals(at(2027, 1, 1, 10), nextMonthStart(at(2027, 1, 1, 7), MONTH_NOTIF_HOUR))
    }

    @Test fun keepsTenOClockAcrossADaylightSavingChange() {
        // Prague moves to summer time on 28 March 2027 and back on 31 October 2027
        assertEquals(at(2027, 4, 1, 10), nextMonthStart(at(2027, 3, 27, 12), MONTH_NOTIF_HOUR))
        assertEquals(at(2027, 11, 1, 10), nextMonthStart(at(2027, 10, 30, 12), MONTH_NOTIF_HOUR))
    }

    @Test fun needsFiveSavedDaysLastMonth() {
        assertFalse(monthOutcome(enabled = true, savedDays = 4, now = at(2027, 2, 1, 10)))
        assertTrue(monthOutcome(enabled = true, savedDays = 5, now = at(2027, 2, 1, 10)))
    }

    @Test fun onlyBetweenTenAndEight() {
        assertFalse(monthOutcome(true, 10, at(2027, 2, 1, 9, 59)))
        assertTrue(monthOutcome(true, 10, at(2027, 2, 1, 10, 0)))
        assertTrue(monthOutcome(true, 10, at(2027, 2, 1, 20, 0)))
        assertFalse(monthOutcome(true, 10, at(2027, 2, 1, 20, 1)))
    }

    @Test fun notOnTheSecondNotWhenOff() {
        assertFalse(monthOutcome(true, 10, at(2027, 2, 2, 10)))
        assertFalse(monthOutcome(false, 10, at(2027, 2, 1, 10)))
    }

    @Test fun switchFollowsTheReminderUntilTouched() {
        assertTrue(monthNotifEnabled(stored = null, reminderOn = true))
        assertFalse(monthNotifEnabled(stored = null, reminderOn = false))
        assertTrue(monthNotifEnabled(stored = true, reminderOn = false))
        assertFalse(monthNotifEnabled(stored = false, reminderOn = true))
    }

    @Test fun cardInTheFirstSevenDaysWithFiveDaysUntilSeen() {
        assertTrue(monthCardDue(LocalDate.of(2027, 1, 7), 5, seen = null))
        assertFalse(monthCardDue(LocalDate.of(2027, 1, 8), 5, seen = null))
        assertFalse(monthCardDue(LocalDate.of(2027, 1, 3), 4, seen = null))
        assertFalse(monthCardDue(LocalDate.of(2027, 1, 3), 5, seen = "2026-12"))
        // last year's December seen does not hide this December
        assertTrue(monthCardDue(LocalDate.of(2027, 1, 3), 5, seen = "2025-12"))
    }

    @Test fun countsOnlyThatMonth() {
        val dates = listOf("2026-11-30", "2026-12-01", "2026-12-31", "2027-01-01", "2026-12-15")
        assertEquals(3, daysIn(YearMonth.of(2026, 12), dates))
    }

    @Test fun monthComesBeforeBackup() {
        val s = SuggestionState(
            today = LocalDate.of(2027, 1, 2), zone = prague, savedDays = 40, lastChangeAt = 1L,
            previousMonthDays = 20,
        )
        assertEquals(Suggestion.MONTH, nextSuggestion(s))
        assertEquals(Suggestion.BACKUP, nextSuggestion(s.copy(monthSeen = "2026-12")))
        assertEquals(null, nextSuggestion(s.copy(todayShade = Shade.SAD)))
    }
}

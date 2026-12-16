package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTest {
    private val zone = ZoneId.of("Europe/Prague")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone)

    @Test fun laterTodayWhenTimeHasNotPassed() {
        val n = nextTrigger(at(2026, 12, 15, 19, 0), 20, 0)
        assertEquals(LocalDate.of(2026, 12, 15), n.toLocalDate())
        assertEquals(LocalTime.of(20, 0), n.toLocalTime())
    }

    @Test fun tomorrowWhenTimeHasPassedOrIsNow() {
        assertEquals(LocalDate.of(2026, 12, 16), nextTrigger(at(2026, 12, 15, 21, 0), 20, 0).toLocalDate())
        assertEquals(LocalDate.of(2026, 12, 16), nextTrigger(at(2026, 12, 15, 20, 0), 20, 0).toLocalDate())
    }

    @Test fun keepsWallClockTimeAcrossDaylightSavingChange() {
        // Clocks go forward in Prague on 2027-03-28.
        val n = nextTrigger(at(2027, 3, 27, 21, 0), 20, 0)
        assertEquals(LocalDate.of(2027, 3, 28), n.toLocalDate())
        assertEquals(LocalTime.of(20, 0), n.toLocalTime())
    }
}

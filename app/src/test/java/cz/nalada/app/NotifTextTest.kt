package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

class NotifTextTest {
    @Test fun thereAreSixTexts() {
        assertEquals(6, NOTIF_TEXT_COUNT)
    }

    @Test fun rotationStartsAtTheFirstTextOnNewYear() {
        assertEquals(0, notifTextIndex(LocalDate.of(2027, 1, 1)))
        assertEquals(5, notifTextIndex(LocalDate.of(2027, 1, 6)))
        assertEquals(0, notifTextIndex(LocalDate.of(2027, 1, 7)))
    }

    @Test fun everyIndexIsInRangeAllYear() {
        var d = LocalDate.of(2028, 1, 1) // a leap year
        while (d.year == 2028) {
            val i = notifTextIndex(d)
            assert(i in 0 until NOTIF_TEXT_COUNT) { "$d -> $i" }
            d = d.plusDays(1)
        }
    }

    @Test fun consecutiveDaysNeverRepeatATextAcrossTheYearEnd() {
        for (year in listOf(2026, 2027, 2028)) { // 2028 is a leap year
            var d = LocalDate.of(year, 1, 1)
            repeat(400) {
                assertNotEquals("$d", notifTextIndex(d), notifTextIndex(d.plusDays(1)))
                d = d.plusDays(1)
            }
        }
    }
}

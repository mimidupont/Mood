package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** T35: the widget's "new day" refresh lands just after local midnight. */
class WidgetMidnightTest {
    private val prague = ZoneId.of("Europe/Prague")
    private fun at(d: Int, h: Int, m: Int) = ZonedDateTime.of(2026, 12, d, h, m, 0, 0, prague)

    @Test fun eveningGoesToJustAfterMidnight() = assertEquals(at(21, 0, 1), nextWidgetRefresh(at(20, 22, 30)))

    @Test fun rightAtMidnightStillWaitsForTheMinute() = assertEquals(at(21, 0, 1), nextWidgetRefresh(at(21, 0, 0)))

    @Test fun justAfterTheRefreshGoesToTheNextNight() = assertEquals(at(22, 0, 1), nextWidgetRefresh(at(21, 0, 1)))

    @Test fun daylightSavingNightsStillLandAfterMidnight() {
        // 28 Mar 2027 in Prague: 02:00 jumps to 03:00; midnight itself exists
        val n = nextWidgetRefresh(ZonedDateTime.of(2027, 3, 27, 23, 0, 0, 0, prague))
        assertEquals(ZonedDateTime.of(2027, 3, 28, 0, 1, 0, 0, prague), n)
    }
}

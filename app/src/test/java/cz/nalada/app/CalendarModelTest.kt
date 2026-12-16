package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class CalendarModelTest {
    @Test fun december2026StartsOnTuesdayAndFillsFiveWeeks() {
        val cells = monthCells(YearMonth.of(2026, 12))
        assertEquals(35, cells.size)
        assertNull(cells[0])                       // Monday is empty
        assertEquals(1, cells[1]?.dayOfMonth)      // Tuesday 1 Dec
        assertEquals(31, cells.filterNotNull().size)
    }

    @Test fun gridIsAlwaysWholeWeeks() {
        for (m in 1..12) assertEquals(0, monthCells(YearMonth.of(2027, m)).size % 7)
    }
}

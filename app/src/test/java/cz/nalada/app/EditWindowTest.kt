package cz.nalada.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class EditWindowTest {
    private val today = LocalDate.of(2027, 1, 5)

    @Test fun theLastSevenDaysBeforeTodayAreEditable() {
        for (back in 1L..EDIT_WINDOW_DAYS) assertTrue("$back days ago", isEditableDay(today.minusDays(back), today))
    }

    @Test fun olderDaysTodayAndTheFutureAreNot() {
        assertFalse(isEditableDay(today.minusDays(EDIT_WINDOW_DAYS + 1L), today))
        assertFalse("today is edited on Dnes", isEditableDay(today, today))
        assertFalse(isEditableDay(today.plusDays(1), today))
    }

    @Test fun theWindowCrossesMonthAndYearEnds() {
        assertTrue(isEditableDay(LocalDate.of(2026, 12, 29), today))
        assertFalse(isEditableDay(LocalDate.of(2026, 12, 28), today))
    }

    @Test fun nextMonthStopsAtTheCurrentMonth() {
        assertTrue(canShowNextMonth(YearMonth.of(2026, 12), today))
        assertFalse(canShowNextMonth(YearMonth.of(2027, 1), today))
        assertFalse(canShowNextMonth(YearMonth.of(2027, 2), today))
    }
}

package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SuggestionsTest {
    private val zone = ZoneId.of("Europe/Prague")
    private val today = LocalDate.of(2027, 3, 15)
    private fun at(d: LocalDate, hour: Int = 20) = d.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** 20 saved days, never backed up, last change this morning. */
    private val base = SuggestionState(today = today, zone = zone, savedDays = 20, lastChangeAt = at(today, 9))

    @Test fun thirteenDaysIsTooFewFourteenIsEnough() {
        assertNull(nextSuggestion(base.copy(savedDays = 13)))
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(savedDays = 14)))
    }

    @Test fun neverBackedUp() {
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(lastBackupAt = null)))
    }

    @Test fun twentyNineDaysAfterABackupIsTooSoonThirtyIsDue() {
        val day29 = today.minusDays(29)
        val day30 = today.minusDays(30)
        assertNull(nextSuggestion(base.copy(lastBackupAt = at(day29))))
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(lastBackupAt = at(day30))))
    }

    @Test fun nothingNewSinceTheBackup() {
        val old = at(today.minusDays(40))
        assertNull(nextSuggestion(base.copy(lastBackupAt = old, lastChangeAt = old - 1)))
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(lastBackupAt = old, lastChangeAt = old + 1)))
    }

    @Test fun snoozedUntilTheDayItEnds() {
        assertNull(nextSuggestion(base.copy(backupSnoozedUntil = today.plusDays(1))))
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(backupSnoozedUntil = today)))
    }

    @Test fun turnedOff() {
        assertNull(nextSuggestion(base.copy(backupOff = true)))
    }

    @Test fun nothingOnAHardDay() {
        DIFFICULT_SHADES.forEach { assertNull(it.name, nextSuggestion(base.copy(todayShade = it))) }
        assertEquals(Suggestion.BACKUP, nextSuggestion(base.copy(todayShade = Shade.CALM)))
    }

    @Test fun aSnoozeOrANewBackupMakesTheCardNewForTheDot() {
        val first = suggestionId(Suggestion.BACKUP, base)
        assertNotEquals(first, suggestionId(Suggestion.BACKUP, base.copy(backupSnoozedUntil = today)))
        assertNotEquals(first, suggestionId(Suggestion.BACKUP, base.copy(lastBackupAt = at(today.minusDays(31)))))
    }

    // ---- T42: the widget ----

    /** 3 saved days, no widget, the launcher can pin, never answered: too few days for a backup, so only the widget. */
    private val widgetBase = SuggestionState(
        today = today, zone = zone, savedDays = 3, lastChangeAt = at(today, 9), widgetPinSupported = true,
    )

    @Test fun widgetFromThreeDays() {
        assertNull(nextSuggestion(widgetBase.copy(savedDays = 2)))
        assertEquals(Suggestion.WIDGET, nextSuggestion(widgetBase))
    }

    @Test fun noWidgetCardWhenPlacedUnsupportedOrAnswered() {
        assertNull(nextSuggestion(widgetBase.copy(widgetPlaced = true)))
        assertNull(nextSuggestion(widgetBase.copy(widgetPinSupported = false)))
        assertNull(nextSuggestion(widgetBase.copy(widgetOfferDone = true)))
    }

    @Test fun orderIsMonthThenBackupThenWidget() {
        val all = widgetBase.copy(savedDays = 30, previousMonthDays = 10, today = LocalDate.of(2027, 3, 2))
        assertEquals(Suggestion.MONTH, nextSuggestion(all))
        assertEquals(Suggestion.BACKUP, nextSuggestion(all.copy(monthSeen = "2027-02")))
        assertEquals(Suggestion.WIDGET, nextSuggestion(all.copy(monthSeen = "2027-02", backupOff = true)))
        assertNull(nextSuggestion(all.copy(monthSeen = "2027-02", backupOff = true, widgetOfferDone = true)))
    }
}

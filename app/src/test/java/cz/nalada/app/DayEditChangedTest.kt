package cz.nalada.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T23: when closing the day editor has to ask "Zahodit změny?". */
class DayEditChangedTest {
    private val saved = MoodEntry("2026-12-15", 0.3f, -0.2f, 1L, note = "procházka", triggers = "WORK,SLEEP")

    @Test fun anUntouchedNewDayClosesWithoutAsking() {
        assertFalse(dayEditChanged(null, NEW_DAY_X, NEW_DAY_Y, "", "", "", orbTouched = false))
        assertFalse(dayEditChanged(null, NEW_DAY_X, NEW_DAY_Y, "   ", "", "", orbTouched = false))
    }

    @Test fun aNewDayAsksOnceAnythingWasEntered() {
        assertTrue(dayEditChanged(null, 0.1f, 0.1f, "", "", "", orbTouched = true))
        assertTrue(dayEditChanged(null, NEW_DAY_X, NEW_DAY_Y, "unavená", "", "", orbTouched = false))
        assertTrue(dayEditChanged(null, NEW_DAY_X, NEW_DAY_Y, "", "WORK", "", orbTouched = false))
    }

    @Test fun aSavedDayOpenedAndClosedDoesNotAsk() {
        assertFalse(dayEditChanged(saved, saved.x, saved.y, saved.note, saved.triggers, "", orbTouched = false))
        // triggers ticked off and on again come back in another order: still no change
        assertFalse(dayEditChanged(saved, saved.x, saved.y, saved.note, "SLEEP,WORK", "", orbTouched = true))
    }

    @Test fun aSavedDayAsksWhenSomethingDiffers() {
        assertTrue(dayEditChanged(saved, 0.5f, saved.y, saved.note, saved.triggers, "", orbTouched = true))
        assertTrue(dayEditChanged(saved, saved.x, saved.y, "", saved.triggers, "", orbTouched = false))
        assertTrue(dayEditChanged(saved, saved.x, saved.y, saved.note, "WORK", "", orbTouched = false))
    }
}

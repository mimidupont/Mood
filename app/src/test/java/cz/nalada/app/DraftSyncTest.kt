package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** T31: when Dnes keeps, syncs, reloads or resets its draft. */
class DraftSyncTest {
    private val day = LocalDate.of(2026, 12, 19)
    private fun entry(at: Long) = MoodEntry(day.toString(), 0.2f, 0.3f, at, "pozn", "SLEEP")
    private fun loaded(e: MoodEntry?, d: LocalDate = day) = TodayState.Loaded(d, e)
    private val none: (Long) -> Boolean = { false }

    @Test fun loadingNeverTouchesTheDraft() {
        // after process death or a tab switch: the database has not answered yet
        assertEquals(DraftAction.KEEP, draftAction(synced = 100, next = TodayState.Loading, date = day, isOwnWrite = none))
        assertEquals(DraftAction.KEEP, draftAction(synced = null, next = TodayState.Loading, date = day, isOwnWrite = none))
    }

    @Test fun noEntryOnAnUnsavedDayKeepsTheDraft() {
        assertEquals(DraftAction.KEEP, draftAction(synced = null, next = loaded(null), date = day, isOwnWrite = none))
    }

    @Test fun savedThenGoneResets() {
        assertEquals(DraftAction.RESET, draftAction(synced = 100, next = loaded(null), date = day, isOwnWrite = none))
    }

    @Test fun theSameEntryComingBackKeepsTheDraft() {
        // e.g. the details sheet was open when the process died: synced survived in rememberSaveable
        assertEquals(DraftAction.KEEP, draftAction(synced = 100, next = loaded(entry(100)), date = day, isOwnWrite = none))
    }

    @Test fun ourOwnWriteIsSyncedNotReloaded() {
        assertEquals(DraftAction.SYNC, draftAction(synced = 100, next = loaded(entry(200)), date = day, isOwnWrite = { it == 200L }))
        assertEquals(DraftAction.SYNC, draftAction(synced = null, next = loaded(entry(200)), date = day, isOwnWrite = { it == 200L }))
    }

    @Test fun aNewerEntryFromElsewhereReloads() {
        // an import with a newer today, or the first load of a saved day
        assertEquals(DraftAction.LOAD, draftAction(synced = 100, next = loaded(entry(300)), date = day, isOwnWrite = none))
        assertEquals(DraftAction.LOAD, draftAction(synced = null, next = loaded(entry(300)), date = day, isOwnWrite = none))
    }

    @Test fun aStateForAnotherDayIsIgnored() {
        // just after midnight the flow may still carry yesterday's entry
        assertEquals(DraftAction.KEEP, draftAction(synced = null, next = loaded(entry(300), day.minusDays(1)), date = day, isOwnWrite = none))
        assertEquals(DraftAction.KEEP, draftAction(synced = 100, next = loaded(null, day.minusDays(1)), date = day, isOwnWrite = none))
    }
}

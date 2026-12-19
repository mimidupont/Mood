package cz.nalada.app

import java.time.LocalDate

/**
 * Today's saved entry as Dnes sees it. [Loading] is not the same as "no entry": after a tab switch or process death
 * the database answers a moment later, and treating that moment as "today was deleted" used to wipe the draft (T31).
 */
sealed interface TodayState {
    data object Loading : TodayState
    data class Loaded(val date: LocalDate, val entry: MoodEntry?) : TodayState
}

/** What Dnes does with its draft (orb, note, tags) when today's entry changes. */
enum class DraftAction {
    /** Nothing new: leave the draft alone. */
    KEEP,
    /** Our own write came back: remember it as seen, leave the draft (the user may already be editing on). */
    SYNC,
    /** A change made elsewhere (first load, import, another screen): show what is saved, drop the draft. */
    LOAD,
    /** Today was deleted (Kalendář or "Smazat všechna data"): a fresh draft, so Save can't bring deleted text back. */
    RESET,
}

/**
 * @param synced `updatedAt` of the entry the draft was last loaded from or synced to; null if none was seen today.
 * @param date the day Dnes shows; a state for another day (just after midnight) is ignored.
 * @param isOwnWrite whether an `updatedAt` came from this app's own save on Dnes.
 */
fun draftAction(synced: Long?, next: TodayState, date: LocalDate, isOwnWrite: (Long) -> Boolean): DraftAction {
    if (next !is TodayState.Loaded || next.date != date) return DraftAction.KEEP
    val entry = next.entry ?: return if (synced != null) DraftAction.RESET else DraftAction.KEEP
    return when {
        entry.updatedAt == synced -> DraftAction.KEEP
        isOwnWrite(entry.updatedAt) -> DraftAction.SYNC
        else -> DraftAction.LOAD
    }
}

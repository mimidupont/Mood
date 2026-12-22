package cz.nalada.app

import java.time.LocalDate

/** One line is at most this long: a sentence, not a diary page (T44). */
const val SELF_NOTE_MAX = 200

/** At most this many lines; once reached, the "write a line" card no longer shows. */
const val SELF_NOTES_MAX = 20

/** Shades on which "Napiš si větu pro těžší den" is offered: good days. */
val SELF_NOTE_WRITE_SHADES = setOf(Shade.JOY, Shade.CALM, Shade.JOY_CALM)

/** What a line is stored as: trimmed and cut to [SELF_NOTE_MAX]; null when nothing is left. */
fun cleanSelfNote(text: String): String? = text.trim().take(SELF_NOTE_MAX).trim().takeIf { it.isNotEmpty() }

/**
 * The line offered on [date]: the same one all day, another one the next day where possible. [skip] counts taps on
 * "Jiný vzkaz". Lines are taken in a fixed order (oldest first), so the choice never depends on list order.
 */
fun pickSelfNote(notes: List<SelfNote>, date: LocalDate, skip: Int = 0): SelfNote? {
    if (notes.isEmpty()) return null
    val ordered = notes.sortedWith(compareBy<SelfNote> { it.createdAt }.thenBy { it.id })
    val i = Math.floorMod(date.toEpochDay() + skip, ordered.size.toLong()).toInt()
    return ordered[i]
}

/**
 * Lines from a backup that this phone does not have yet (unknown ids), oldest first, only as many as still fit under
 * [SELF_NOTES_MAX]. Never deletes or overwrites a line that is already here.
 */
fun planSelfNotes(existing: List<SelfNote>, incoming: List<SelfNote>): List<SelfNote> {
    val known = existing.map { it.id }.toHashSet()
    val room = (SELF_NOTES_MAX - existing.size).coerceAtLeast(0)
    return incoming.filter { it.id !in known }.distinctBy { it.id }
        .sortedWith(compareBy<SelfNote> { it.createdAt }.thenBy { it.id })
        .take(room)
}

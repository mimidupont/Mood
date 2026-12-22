package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {
    @Test fun momentBecomesTheWholeNoteWhenEmpty() {
        assertEquals("Káva na balkóně", appendToNote("", "Káva na balkóně"))
        assertEquals("Káva na balkóně", appendToNote("  \n ", "  Káva na balkóně \n"))
    }

    @Test fun momentGoesOnANewLine() {
        assertEquals("Ráno\nKáva", appendToNote("Ráno", "Káva"))
    }

    @Test fun trailingBlankLinesAreDroppedBeforeTheMoment() {
        assertEquals("Ráno\nKáva", appendToNote("Ráno\n\n  ", "Káva"))
        // inner line breaks the user typed stay as they are
        assertEquals("a\n\nb\nKáva", appendToNote("a\n\nb", "Káva"))
    }

    @Test fun blankMomentChangesNothing() {
        assertEquals("Ráno\n", appendToNote("Ráno\n", "   "))
    }

    @Test fun resultIsCappedAtNoteMax() {
        val long = "x".repeat(NOTE_MAX - 3)
        val out = appendToNote(long, "Káva")
        assertEquals(NOTE_MAX, out.length)
        assertEquals(long + "\nKá", out)
        // a full note stays full and unchanged
        val full = "y".repeat(NOTE_MAX)
        assertEquals(full, appendToNote(full, "Káva"))
    }

    @Test fun detailsChangedComparesTrimmedNoteAndTags() {
        val saved = MoodEntry("2026-12-16", 0.5f, 0.5f, 0L, "Ráno", "SLEEP")
        assertEquals(false, detailsChanged(saved, "Ráno  ", "SLEEP", "")) // the stored note is trimmed on save
        assertEquals(true, detailsChanged(saved, "Ráno a káva", "SLEEP", ""))
        assertEquals(true, detailsChanged(saved, "Ráno", "SLEEP,WORK", ""))
    }
}

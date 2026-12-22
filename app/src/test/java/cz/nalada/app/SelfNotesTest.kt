package cz.nalada.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class SelfNotesTest {
    private val today = LocalDate.of(2027, 2, 1)
    private val now = 1_800_000_000_000L
    private val entry = MoodEntry("2027-01-30", 0.5f, 0.3f, 1000L, "", "")
    private val companion = BackupCompanion(null, null)
    private val exported = ZonedDateTime.of(2027, 2, 1, 20, 0, 0, 0, ZoneId.of("Europe/Prague"))

    private fun note(id: String, at: Long = 1L, text: String = "Line $id") = SelfNote(id, text, at)
    private fun parse(text: String) = parseBackup(text, today, now) as BackupParse.Ok

    @Test fun pickWithNoneOneAndThreeLines() {
        assertNull(pickSelfNote(emptyList(), today))
        val one = listOf(note("a"))
        assertEquals("a", pickSelfNote(one, today)!!.id)
        assertEquals("a", pickSelfNote(one, today.plusDays(1))!!.id)
        assertEquals("a", pickSelfNote(one, today, skip = 5)!!.id)

        val three = listOf(note("c", 3), note("a", 1), note("b", 2))
        // the same line all day, whatever the list order
        assertEquals(pickSelfNote(three, today), pickSelfNote(three.reversed(), today))
        // another one the next day, and "Jiný vzkaz" moves on
        assertNotEquals(pickSelfNote(three, today), pickSelfNote(three, today.plusDays(1)))
        assertNotEquals(pickSelfNote(three, today), pickSelfNote(three, today, skip = 1))
        assertEquals(3, (0..2).map { pickSelfNote(three, today, it)!!.id }.toSet().size)
    }

    @Test fun cleaningTrimsAndRefusesBlanks() {
        assertNull(cleanSelfNote("   "))
        assertEquals("Zvládneš to.", cleanSelfNote("  Zvládneš to.  "))
        assertEquals(SELF_NOTE_MAX, cleanSelfNote("x".repeat(500))!!.length)
    }

    @Test fun backupRoundTrip() {
        val notes = listOf(note("b", 20, "Druhý"), note("a", 10, "„Zvládneš to,\n i tohle.\""))
        val back = parse(encodeBackup(listOf(entry), companion, exported, notes)).backup
        assertEquals(notes.sortedBy { it.createdAt }, back.selfNotes)
        assertEquals(listOf(entry), back.entries)
    }

    @Test fun anOldFileWithoutLinesStillRestores() {
        val old = encodeBackup(listOf(entry), companion, exported)
        assertTrue("no selfNotes key when there are none", !JSONObject(old).has("selfNotes"))
        val b = parse(old).backup
        assertEquals(listOf(entry), b.entries)
        assertEquals(emptyList<SelfNote>(), b.selfNotes)
    }

    @Test fun malformedLinesAreLeftOutTheRestRestores() {
        val root = JSONObject(encodeBackup(listOf(entry), companion, exported, listOf(note("good", 5))))
        val arr = root.getJSONArray("selfNotes")
        arr.put(JSONObject().put("text", "no id"))
        arr.put(JSONObject().put("id", "blank").put("text", "   "))
        arr.put(JSONObject().put("id", 42).put("text", "id is a number"))
        arr.put("not an object")
        arr.put(JSONObject().put("id", "future").put("text", "from the future").put("createdAt", now * 2))
        arr.put(JSONObject().put("id", "long").put("text", "y".repeat(400)))
        val b = parse(root.toString()).backup
        assertEquals(listOf("good", "future", "long"), b.selfNotes.map { it.id })
        assertEquals(now, b.selfNotes.single { it.id == "future" }.createdAt)
        assertEquals(SELF_NOTE_MAX, b.selfNotes.single { it.id == "long" }.text.length)
        assertEquals(listOf(entry), b.entries)
    }

    @Test fun importingTheSameFileTwiceAddsNothingTheSecondTime() {
        val file = listOf(note("a", 1), note("b", 2))
        val first = planSelfNotes(emptyList(), file)
        assertEquals(file, first)
        assertEquals(emptyList<SelfNote>(), planSelfNotes(first, file))
    }

    @Test fun importNeverOverwritesALineThatIsHere() {
        val here = listOf(note("a", 1, "phone"))
        assertEquals(emptyList<SelfNote>(), planSelfNotes(here, listOf(note("a", 9, "file"))))
    }

    @Test fun importStopsAtTheLimit() {
        val here = (1..18).map { note("h$it", it.toLong()) }
        val file = (1..5).map { note("f$it", 100L + it) }
        val added = planSelfNotes(here, file)
        assertEquals(SELF_NOTES_MAX - 18, added.size)
        assertEquals(listOf("f1", "f2"), added.map { it.id })
        assertEquals(emptyList<SelfNote>(), planSelfNotes((1..20).map { note("x$it") }, file))
    }
}

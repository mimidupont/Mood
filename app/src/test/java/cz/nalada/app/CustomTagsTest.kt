package cz.nalada.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class CustomTagsTest {
    private fun tag(id: String, label: String, hidden: Boolean = false, at: Long = 1L) = CustomTag(id, label, hidden, at)
    private val builtIn = listOf("Spánek", "Práce", "Lidé")

    @Test fun idsAreParsedInAFixedOrderAndBadOnesDropped() {
        assertEquals("aaaa0001,zzzz0002", serializeCustomTags(listOf("zzzz0002", "aaaa0001", "aaaa0001")))
        assertEquals(setOf("aaaa0001"), parseCustomTags("aaaa0001,BAD,short,ABCD1234,toolong123,"))
        assertEquals("", serializeCustomTags(emptyList()))
        assertTrue(isTagId(newTagId(Random(1))))
        // never mixed with built-in tags: parseTriggers ignores them and they do not reach the triggers column
        assertEquals(emptySet<Trigger>(), parseTriggers("aaaa0001"))
    }

    @Test fun labelsAreCheckedForBlanksDuplicatesAndRoom() {
        val tags = listOf(tag("aaaa0001", "Kolej"), tag("bbbb0002", "zkoušky", hidden = true))
        assertEquals(TagCheck.Blank, checkTagLabel("   ", tags, builtIn))
        assertEquals(TagCheck.Exists, checkTagLabel(" kolej ", tags, builtIn))
        assertEquals(TagCheck.Exists, checkTagLabel("ZKOUŠKY", tags, builtIn)) // hidden ones count too
        assertEquals(TagCheck.Exists, checkTagLabel("práce", tags, builtIn)) // a built-in label
        assertEquals(TagCheck.Ok("brigáda v kavárně"), checkTagLabel("  brigáda   v kavárně ", tags, builtIn))
        assertEquals(TAG_LABEL_MAX, (checkTagLabel("x".repeat(40), tags, builtIn) as TagCheck.Ok).label.length)
        // renaming to its own name (another case) is fine
        assertEquals(TagCheck.Ok("KOLEJ"), checkTagLabel("KOLEJ", tags, builtIn, renaming = "aaaa0001"))
        val full = (1..CUSTOM_TAGS_MAX).map { tag("t%07d".format(it), "tag $it") }
        assertEquals(TagCheck.Full, checkTagLabel("nový", full, builtIn))
        assertTrue(hasRoomForTag(full.dropLast(1) + tag("hid00001", "skrytý", hidden = true)))
    }

    @Test fun hiddenTagsAreOfferedOnlyOnADayThatHasThem() {
        val tags = listOf(tag("bbbb0002", "b", at = 2), tag("aaaa0001", "a", at = 1), tag("hhhh0003", "h", hidden = true))
        assertEquals(listOf("a", "b"), offeredTags(tags, emptySet()).map { it.label })
        assertEquals(listOf("a", "h", "b"), offeredTags(tags, setOf("hhhh0003")).map { it.label })
    }

    @Test fun deletedIdsAreDroppedBeforeSaving() {
        assertEquals("aaaa0001", keepKnownTags("aaaa0001,gone0002", setOf("aaaa0001")))
        assertEquals("gone0002", withoutTag("aaaa0001,gone0002", "aaaa0001"))
        val entries = listOf(MoodEntry("2027-01-01", 0f, 0f, 1L, customTags = "aaaa0001"), MoodEntry("2027-01-02", 0f, 0f, 1L))
        assertEquals(1, daysWithTag(entries, "aaaa0001"))
    }

    @Test fun editorsNoticeOwnTagChanges() {
        val saved = MoodEntry("2027-01-01", 0.5f, 0.5f, 1L, "x", "WORK", customTags = "aaaa0001")
        assertFalse(detailsChanged(saved, "x", "WORK", "aaaa0001"))
        assertTrue(detailsChanged(saved, "x", "WORK", ""))
        assertFalse(dayEditChanged(saved, 0.5f, 0.5f, "x", "WORK", "aaaa0001", orbTouched = false))
        assertTrue(dayEditChanged(saved, 0.5f, 0.5f, "x", "WORK", "aaaa0001,bbbb0002", orbTouched = false))
        assertTrue(dayEditChanged(null, NEW_DAY_X, NEW_DAY_Y, "", "", "aaaa0001", orbTouched = false))
    }

    // ---- backup ----

    private val today = LocalDate.of(2027, 2, 1)
    private val now = 1_800_000_000_000L
    private val exported = ZonedDateTime.of(2027, 2, 1, 20, 0, 0, 0, ZoneId.of("Europe/Prague"))
    private val companion = BackupCompanion(null, null)
    private fun parse(text: String) = (parseBackup(text, today, now) as BackupParse.Ok).backup

    @Test fun backupRoundTrip() {
        val tags = listOf(tag("aaaa0001", "kolej", at = 5), tag("bbbb0002", "zkoušky", hidden = true, at = 6))
        val e = MoodEntry("2027-01-30", 0.5f, 0.3f, 1000L, "", "WORK", customTags = "aaaa0001,bbbb0002")
        val b = parse(encodeBackup(listOf(e), companion, exported, customTags = tags))
        assertEquals(listOf(e), b.entries)
        assertEquals(tags, b.customTags)
    }

    @Test fun anOldFileStillRestoresWithoutOwnTags() {
        val e = MoodEntry("2027-01-30", 0.5f, 0.3f, 1000L, "", "SLEEP")
        val text = encodeBackup(listOf(e), companion, exported)
        assertFalse(JSONObject(text).has("customTags"))
        assertFalse(JSONObject(text).getJSONArray("entries").getJSONObject(0).has("customTags"))
        val b = parse(text)
        assertEquals(listOf(e.copy(customTags = "")), b.entries)
        assertEquals(emptyList<CustomTag>(), b.customTags)
    }

    @Test fun badIdsAndLabelsAreLeftOut() {
        val root = JSONObject(encodeBackup(emptyList(), companion, exported, customTags = listOf(tag("good0001", "ok"))))
        val arr = root.getJSONArray("customTags")
        arr.put(JSONObject().put("id", "BAD").put("label", "x"))
        arr.put(JSONObject().put("id", "blank002").put("label", "  "))
        arr.put(JSONObject().put("id", "late0003").put("label", "y".repeat(50)).put("createdAt", now * 2).put("hidden", "yes"))
        root.getJSONArray("entries").put(JSONObject().put("date", "2027-01-30").put("x", 0.5).put("y", 0.5).put("savedAt", 1L).put("customTags", "good0001,BAD,../x"))
        val b = parse(root.toString())
        assertEquals(listOf("good0001", "late0003"), b.customTags.map { it.id })
        val late = b.customTags.single { it.id == "late0003" }
        assertEquals(TAG_LABEL_MAX, late.label.length)
        assertEquals(now, late.createdAt)
        assertFalse(late.hidden)
        assertEquals("good0001", b.entries.single().customTags)
    }

    @Test fun importKeepsLabelsHereMapsSameLabelsAndHidesAboveTheLimit() {
        val local = listOf(tag("aaaa0001", "Kolej"), tag("bbbb0002", "zkoušky"))
        val file = listOf(
            tag("aaaa0001", "renamed elsewhere"), // known id: the phone's label stays
            tag("cccc0003", "ZKOUŠKY"), // same label: mapped to the tag here
            tag("dddd0004", "brigáda"), // new
        )
        val plan = planTagImport(local, file)
        assertEquals(listOf(tag("dddd0004", "brigáda")), plan.toInsert)
        assertEquals("aaaa0001", plan.idMap["aaaa0001"])
        assertEquals("bbbb0002", plan.idMap["cccc0003"])
        assertEquals("aaaa0001,bbbb0002,dddd0004", remapCustomTags("aaaa0001,cccc0003,dddd0004,eeee0005", plan.idMap))

        val full = (1..CUSTOM_TAGS_MAX).map { tag("t%07d".format(it), "tag $it") }
        val over = planTagImport(full, listOf(tag("newt0001", "nový")))
        assertEquals(listOf(tag("newt0001", "nový", hidden = true)), over.toInsert)
    }

    // ---- CSV, Vzorce ----

    @Test fun csvShowsOwnTagsAndGuardsTheirLabels() {
        val labels = CsvLabels(
            header = listOf("a", "b", "c", "d", "e", "f"),
            shade = { it.name }, intensity = { it.name }, mood = { it.name }, trigger = { it.name.lowercase() },
        )
        val tags = listOf(tag("aaaa0001", "=SUM(1)", at = 1), tag("bbbb0002", "kolej; pokoj", at = 2))
        val only = encodeCsv(listOf(MoodEntry("2027-01-01", 0.5f, 0.5f, 1L, customTags = "aaaa0001")), labels, tags)
        assertTrue(only, only.contains(";'=SUM(1);"))
        val both = encodeCsv(listOf(MoodEntry("2027-01-01", 0.5f, 0.5f, 1L, triggers = "WORK", customTags = "aaaa0001,bbbb0002")), labels, tags)
        assertTrue(both, both.contains(";\"work, =SUM(1), kolej; pokoj\";"))
    }

    private fun day(i: Int, mood: Mood, triggers: String = "", custom: String = "") =
        MoodEntry(LocalDate.of(2027, 1, 1).plusDays(i.toLong()).toString(), mood.ax, mood.ay, 1L, "", triggers, customTags = custom)

    @Test fun patternsCountOwnTagsLikeBuiltInOnes() {
        val entries = (0 until 4).map { day(it, Mood.ANXIOUS, custom = "exam0001") } + (4 until 10).map { day(it, Mood.CALM) }
        assertEquals(TriggerPattern(DayTag.Custom("exam0001"), Mood.ANXIOUS, 4, 4), triggerPattern(entries, overall = Mood.CALM))
        // a deleted (unknown) id does not count
        assertNull(triggerPattern(entries, overall = Mood.CALM, known = emptySet()))
        // a tie goes to the built-in tag first
        val tie = (0 until 4).map { day(it, Mood.ANXIOUS, "WORK", "exam0001") } + (4 until 10).map { day(it, Mood.CALM) }
        assertEquals(DayTag.BuiltIn(Trigger.WORK), triggerPattern(tie, overall = Mood.CALM)!!.trigger)
    }

    @Test fun firstWeekNamesAnOwnTag() {
        val week = (0 until 5).map { day(it, Mood.CALM) } + (5 until 7).map { day(it, Mood.CALM, custom = "dorm0001") }
        assertEquals(DayTag.Custom("dorm0001"), firstWeek(week)!!.tag)
        assertNull(firstWeek(week, known = emptySet())!!.tag)
    }
}

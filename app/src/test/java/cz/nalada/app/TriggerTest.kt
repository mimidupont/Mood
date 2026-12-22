package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TriggerTest {
    private fun e(date: String, m: Mood, t: String = "") = MoodEntry(date, m.ax, m.ay, 0L, "", t)

    @Test fun serializationIsCanonicalAndSurvivesUnknownNames() {
        assertEquals("SLEEP,WORK", serializeTriggers(setOf(Trigger.WORK, Trigger.SLEEP)))
        assertEquals(setOf(Trigger.WORK), parseTriggers("WORK,SOMETHING_REMOVED"))
        assertEquals(emptySet<Trigger>(), parseTriggers(""))
    }

    @Test fun workGoesWithAnxiousWhenCalmIsOverall() {
        val entries = listOf(
            e("2026-12-01", Mood.CALM), e("2026-12-02", Mood.CALM), e("2026-12-03", Mood.CALM),
            e("2026-12-04", Mood.CALM), e("2026-12-05", Mood.CALM), e("2026-12-07", Mood.CALM),
            e("2026-12-08", Mood.CALM),
            e("2026-12-09", Mood.ANXIOUS, "WORK"), e("2026-12-10", Mood.ANXIOUS, "WORK"),
            e("2026-12-11", Mood.ANXIOUS, "WORK"), e("2026-12-12", Mood.ANXIOUS, "WORK"),
        )
        assertEquals(TriggerPattern(DayTag.BuiltIn(Trigger.WORK), Mood.ANXIOUS, 4, 4), triggerPattern(entries, overall = Mood.CALM))
    }

    @Test fun noPatternWithTooFewTaggedDays() {
        val entries = listOf(e("2026-12-01", Mood.SAD, "MONEY"), e("2026-12-02", Mood.SAD, "MONEY"))
        assertNull(triggerPattern(entries, overall = Mood.CALM))
    }
}

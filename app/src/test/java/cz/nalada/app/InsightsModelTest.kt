package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek

class InsightsModelTest {
    private fun e(date: String, m: Mood) = MoodEntry(date, m.ax, m.ay, 0L)

    // December 2026: Sundays are the 6th, 13th, 20th, 27th.
    private val sample = listOf(
        e("2026-12-01", Mood.CALM), e("2026-12-02", Mood.CALM), e("2026-12-03", Mood.CALM),
        e("2026-12-04", Mood.CALM), e("2026-12-05", Mood.CALM), e("2026-12-07", Mood.CALM),
        e("2026-12-08", Mood.CALM),
        e("2026-12-06", Mood.ANXIOUS), e("2026-12-13", Mood.ANXIOUS),
        e("2026-12-20", Mood.ANXIOUS), e("2026-12-27", Mood.ANXIOUS),
    )

    @Test fun countsAreSortedMostFrequentFirst() {
        val c = moodCounts(sample)
        assertEquals(MoodCount(Mood.CALM, 7), c[0])
        assertEquals(MoodCount(Mood.ANXIOUS, 4), c[1])
    }

    @Test fun sundayStandsOutAgainstTheOverallMood() {
        val p = weekdayPattern(sample, overall = Mood.CALM)
        assertEquals(WeekdayPattern(DayOfWeek.SUNDAY, Mood.ANXIOUS, 4, 4), p)
    }

    @Test fun noPatternWhenWeekdayMoodEqualsOverallMood() {
        assertNull(weekdayPattern(sample.filter { it.date != "2026-12-06" && it.date != "2026-12-13" && it.date != "2026-12-20" && it.date != "2026-12-27" }, overall = Mood.CALM))
    }
}

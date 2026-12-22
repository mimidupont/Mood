package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InsightsV2Test {
    private val today = LocalDate.of(2027, 1, 13) // a Wednesday

    private fun day(date: LocalDate, mood: Mood) = MoodEntry(date.toString(), mood.ax, mood.ay, 0L)
    private fun ago(n: Long, mood: Mood = Mood.CALM) = day(today.minusDays(n), mood)

    @Test fun rangeIncludesDayThirtyAndNinetyButNotTheDayBefore() {
        val e = listOf(ago(0), ago(29), ago(30), ago(89), ago(90))
        assertEquals(listOf(ago(0), ago(29)).map { it.date }, inRange(e, today, 30).map { it.date })
        assertEquals(4, inRange(e, today, 90).size)
    }

    @Test fun shadeTiesFollowShadeOrder() {
        val e = listOf(ago(1, Mood.SAD), ago(2, Mood.JOY), ago(3, Mood.SAD), ago(4, Mood.JOY), ago(5, Mood.CALM))
        val c = shadeCounts(e.map { it.point() })
        assertEquals(listOf(Shade.JOY, Shade.SAD, Shade.CALM), c.map { it.shade })
        assertEquals(listOf(2, 2, 1), c.map { it.days })
    }

    @Test fun mixedIsCountedLikeAnyOtherShade() {
        val centre = MoodEntry(today.toString(), 0.5f, 0.5f, 0L)
        val c = shadeCounts(listOf(centre, centre.copy(date = "2027-01-12"), ago(3, Mood.CALM)).map { it.point() })
        assertEquals(ShadeCount(Shade.MIXED, 2), c.first())
    }

    @Test fun intensityAlwaysListsAllThreeLevels() {
        val c = intensityCounts(listOf(ago(1)))
        assertEquals(Intensity.entries, c.map { it.first })
        assertEquals(1, c.sumOf { it.second })
    }

    @Test fun emptyWeeksHaveNoValuesNotZeros() {
        val weeks = weekColumns(listOf(ago(0)), today, 30)
        assertTrue(weeks.size in 5..6)
        assertEquals(1, weeks.count { it.weights != null })
        weeks.filter { it.weights == null }.forEach { assertEquals(0, it.days) }
        assertNull(weeks.first().weights)
    }

    @Test fun ninetyDaysAreThirteenOrFourteenWeeks() {
        assertTrue(weekColumns(emptyList(), today, 90).size in 13..14)
    }

    @Test fun weeksCrossTheYearChange() {
        // Monday 28 Dec 2026 to Sunday 3 Jan 2027 is one calendar week
        val e = listOf(day(LocalDate.of(2026, 12, 30), Mood.JOY), day(LocalDate.of(2027, 1, 2), Mood.JOY))
        val week = weekColumns(e, today, 30).single { it.weights != null }
        assertEquals(LocalDate.of(2026, 12, 28), week.start)
        assertEquals(2, week.days)
    }

    @Test fun allEntriesInOneWeekAverageTheirWeights() {
        val e = listOf(ago(0, Mood.JOY), ago(1, Mood.SAD))
        val w = weekColumns(e, today, 30).last()
        assertEquals(2, w.days)
        assertEquals(1f, w.weights!!.sum(), 0.001f)
        val joy = MoodBlend.weights(Mood.JOY.let { OrbPoint(it.ax, it.ay) })[Mood.JOY.ordinal]
        val sad = MoodBlend.weights(Mood.SAD.let { OrbPoint(it.ax, it.ay) })[Mood.JOY.ordinal]
        assertEquals((joy + sad) / 2, w.weights!![Mood.JOY.ordinal], 0.001f)
    }

    @Test fun monthRecapUsesTheSameCounting() {
        val e = listOf(ago(1, Mood.SAD), ago(2, Mood.JOY), ago(3, Mood.SAD))
        val recap = monthRecap(java.time.YearMonth.from(today), e)
        assertEquals(shadeCounts(e.map { it.point() }).take(3), recap.topShades)
    }
}

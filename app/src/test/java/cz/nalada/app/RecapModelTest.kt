package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class RecapModelTest {
    private fun e(date: String, m: Mood, note: String = "") = MoodEntry(date, m.ax, m.ay, 0L, note, "")

    @Test fun keepsOnlyTheMonthInDayOrder() {
        val r = monthRecap(
            YearMonth.of(2026, 3),
            listOf(e("2026-03-09", Mood.SAD), e("2026-02-28", Mood.JOY), e("2026-03-02", Mood.CALM), e("2026-04-01", Mood.JOY)),
        )
        assertEquals(2, r.days)
        assertEquals(listOf(2, 9), r.stars.map { it.day })
    }

    @Test fun topShadesAreMostFrequentFirstAtMostThree() {
        val r = monthRecap(
            YearMonth.of(2026, 3),
            listOf(
                e("2026-03-01", Mood.CALM), e("2026-03-02", Mood.CALM), e("2026-03-03", Mood.CALM),
                e("2026-03-04", Mood.SAD), e("2026-03-05", Mood.SAD),
                e("2026-03-06", Mood.JOY), e("2026-03-07", Mood.ANGRY),
            ),
        )
        assertEquals(listOf(Shade.CALM, Shade.SAD, Shade.JOY), r.topShades.map { it.shade }) // ties by ring order
        assertEquals(listOf(3, 2, 1), r.topShades.map { it.days })
        assertEquals(OrbPoint(Mood.CALM.ax, Mood.CALM.ay), r.face)
    }

    @Test fun emptyMonthIsCentred() {
        val r = monthRecap(YearMonth.of(2026, 3), emptyList())
        assertEquals(0, r.days)
        assertEquals(OrbPoint(0.5f, 0.5f), r.face)
    }
}

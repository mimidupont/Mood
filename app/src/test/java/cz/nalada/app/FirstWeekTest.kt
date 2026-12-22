package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FirstWeekTest {
    private val start = LocalDate.of(2027, 1, 4)

    /** A day saved at [mood]'s own spot on the orb, so its shade is that mood. */
    private fun day(offset: Long, mood: Mood, vararg tags: Trigger) = MoodEntry(
        start.plusDays(offset).toString(), mood.ax, mood.ay, 0L, "", serializeTriggers(tags.toSet()),
    )

    private fun calmWeek(n: Int) = (0 until n).map { day(it.toLong(), Mood.CALM) }

    @Test fun sixDaysIsNotAWeekSevenIs() {
        assertNull(firstWeek(calmWeek(6)))
        assertEquals(7, firstWeek(calmWeek(7))!!.days.size)
    }

    @Test fun showsFromSevenToThirteenSavedDaysOnly() {
        assertFalse(firstWeekVisible(6, dismissed = false))
        assertTrue(firstWeekVisible(7, dismissed = false))
        assertTrue(firstWeekVisible(13, dismissed = false))
        assertFalse(firstWeekVisible(14, dismissed = false))
        assertFalse(firstWeekVisible(10, dismissed = true))
    }

    @Test fun usesTheFirstSevenByDateEvenWithGapsAndLaterDays() {
        // 13 saved days over a month: gaps between them, and the later ones are all angry
        val first = listOf(0L, 2, 3, 7, 8, 12, 20).map { day(it, Mood.CALM) }
        val later = (21L..26).map { day(it, Mood.ANGRY) }
        val w = firstWeek(first + later)!!
        assertEquals(first.map { it.date }, w.days.map { it.date })
        assertEquals(Shade.CALM, w.shade)
        assertEquals(7, w.shadeCount)
    }

    @Test fun unsortedInputComesOutInDateOrder() {
        val days = calmWeek(7)
        val w = firstWeek(days.reversed().shuffled(java.util.Random(1)))!!
        assertEquals(days.map { it.date }, w.days.map { it.date })
    }

    @Test fun mostFrequentShadeWithItsCount() {
        val days = listOf(Mood.JOY, Mood.JOY, Mood.JOY, Mood.CALM, Mood.CALM, Mood.SAD, Mood.TIRED)
            .mapIndexed { i, m -> day(i.toLong(), m) }
        val w = firstWeek(days)!!
        assertEquals(Shade.JOY, w.shade)
        assertEquals(3, w.shadeCount)
    }

    @Test fun aTieNamesNoShade() {
        val days = listOf(Mood.JOY, Mood.JOY, Mood.CALM, Mood.CALM, Mood.SAD, Mood.TIRED, Mood.ANGRY)
            .mapIndexed { i, m -> day(i.toLong(), m) }
        assertNull(firstWeek(days)!!.shade)
    }

    @Test fun aTagUsedOnceIsNotNamedTwiceIs() {
        val once = calmWeek(6) + day(6, Mood.CALM, Trigger.SLEEP)
        assertNull(firstWeek(once)!!.tag)
        val twice = calmWeek(5) + day(5, Mood.CALM, Trigger.SLEEP) + day(6, Mood.CALM, Trigger.SLEEP, Trigger.WORK)
        val w = firstWeek(twice)!!
        assertEquals(DayTag.BuiltIn(Trigger.SLEEP), w.tag)
        assertEquals(2, w.tagCount)
    }
}

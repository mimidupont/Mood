package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.geometry.Offset
import java.time.YearMonth
import kotlin.math.hypot

class SkyModelTest {
    private fun e(date: String, note: String = "", triggers: String = "") =
        MoodEntry(date, Mood.CALM.ax, Mood.CALM.ay, 0L, note, triggers)

    @Test fun consecutiveDaysAreLinkedAndGapsBreakTheConstellation() {
        val s = buildStars(listOf(e("2026-12-01"), e("2026-12-02"), e("2026-12-04")))
        assertEquals(listOf(0, 1, 3), s.map { it.dayIndex })
        assertEquals(listOf(false, true, false), s.map { it.linkedToPrevious })
        assertEquals(listOf(0f, 52f, 156f), s.map { it.wxDp })
    }

    @Test fun entriesAreSortedEvenIfGivenOutOfOrder() {
        val s = buildStars(listOf(e("2026-12-03"), e("2026-12-01")))
        assertEquals(listOf("2026-12-01", "2026-12-03"), s.map { it.entry.date })
    }

    @Test fun positionsAreStableAndInsideTheSky() {
        for (d in 0..400) {
            val date = java.time.LocalDate.of(2026, 1, 1).plusDays(d.toLong()).toString()
            val y = yFraction(d, date)
            assertTrue(y in 0.12f..0.80f)
            assertEquals(y, yFraction(d, date), 0f)
        }
    }

    @Test fun starsWithNotesAndTagsAreBigger() {
        val s = buildStars(listOf(e("2026-12-01"), e("2026-12-02", note = "hello", triggers = "SLEEP,WORK")))
        assertEquals(4.5f, s[0].radiusDp, 0.001f)
        assertEquals(4.5f + 3 * 0.9f, s[1].radiusDp, 0.001f)
        assertEquals(3, s[1].details)
        assertFalse(s[0].details > 0)
    }

    @Test fun monthMarkersCoverEveryMonthFromFirstToLastStar() {
        val s = buildStars(listOf(e("2026-12-10"), e("2027-02-03")))
        val m = monthMarkers(s)
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2027, 1), YearMonth.of(2027, 2)), m.map { it.month })
        assertEquals(0f, m.first().wxDp, 0f) // the first month starts at the first star
        assertTrue(m[1].wxDp > 0f)
    }

    @Test fun cameraStaysOverTheStarsAndWithinZoomLimits() {
        val far = clampCamera(Camera(10f, 99999f, 99999f), 1000f, 800f, 0f, 500f)
        assertEquals(MAX_ZOOM, far.scale, 0f)
        assertTrue(far.oy <= 0f)
        val a = clampCamera(Camera(1f, 99999f, 0f), 1000f, 800f, 0f, 500f)
        val b = clampCamera(Camera(1f, -99999f, 0f), 1000f, 800f, 0f, 500f)
        assertEquals(850f, a.ox, 0.01f)   // 500 - 0 + 350
        assertEquals(-350f, b.ox, 0.01f)  // 500 - 500 - 350
    }

    @Test fun singleStarCanStillBePanned() {
        val a = clampCamera(Camera(1f, 99999f, 0f), 1000f, 800f, 0f, 0f)
        val b = clampCamera(Camera(1f, -99999f, 0f), 1000f, 800f, 0f, 0f)
        assertTrue(a.ox > b.ox)
    }

    private val dome = DomeProjection(1080f, 1700f)

    @Test fun domeLeavesTheCentreLineUnchanged() {
        for (y in listOf(0f, 300f, 900f, 1600f)) {
            val p = dome.project(540f, y)
            assertEquals(540f, p.x, 0.01f)
            assertEquals(y, p.y, 0.01f)
        }
    }

    @Test fun domeUnprojectIsTheInverseOfProject() {
        for (x in listOf(-400f, 0f, 200f, 540f, 900f, 1500f)) for (y in listOf(0f, 500f, 1400f)) {
            val back = dome.unproject(dome.project(x, y))
            assertEquals(x, back.x, 0.5f)
            assertEquals(y, back.y, 0.5f)
        }
    }

    @Test fun starsAwayFromTheMeridianSinkTowardTheHorizon() {
        val centre = dome.project(540f, 600f)
        val left = dome.project(40f, 600f)
        val right = dome.project(1040f, 600f)
        assertTrue(left.y > centre.y && right.y > centre.y)
        assertEquals(left.y, right.y, 0.01f) // symmetric
        // a row of equal height stays on one circle around the pole
        val pole = Offset(dome.cx, dome.poleY)
        assertEquals(hypot(centre.x - pole.x, centre.y - pole.y), hypot(left.x - pole.x, left.y - pole.y), 0.5f)
    }

    @Test fun arcLengthAtReferenceHeightMatchesFlatDistance() {
        val y = 1700f * DomeProjection.REF_HEIGHT
        val r = dome.radius(y)
        val a = dome.angle(540f + 100f)
        assertEquals(100f, r * a, 0.01f)
    }

    @Test fun pointsBehindThePoleAreNotInFront() {
        assertTrue(dome.isFront(540f, 800f))
        assertFalse(dome.isFront(540f, dome.poleY + 10f))
        assertFalse(dome.isFront(540f + 1080f * 3f, 800f))
    }
}

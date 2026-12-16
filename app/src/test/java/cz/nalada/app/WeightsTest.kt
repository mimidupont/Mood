package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightsTest {
    @Test fun weightsSumToOne() {
        for (i in 0..10) for (j in 0..10) {
            val w = MoodBlend.weights(OrbPoint(i / 10f, j / 10f).clampedToCircle())
            assertEquals(1f, w.sum(), 1e-4f)
        }
    }

    @Test fun anAnchorIsDominatedByItsOwnMood() {
        Mood.entries.forEachIndexed { i, m ->
            val w = MoodBlend.weights(OrbPoint(m.ax, m.ay))
            assertEquals(i, w.indices.maxByOrNull { w[it] })
        }
    }

    @Test fun aSmallMoveChangesTheWeightsASmallAmount() {
        val a = MoodBlend.weights(OrbPoint(0.50f, 0.50f))
        val b = MoodBlend.weights(OrbPoint(0.52f, 0.50f))
        val change = a.indices.maxOf { kotlin.math.abs(a[it] - b[it]) }
        assertTrue("expected a visible but small change, was $change", change in 0.001f..0.1f)
    }

    @Test fun sharperWeightsFavourTheNearestMoreStrongly() {
        val soft = MoodBlend.weights(OrbPoint(Mood.JOY.ax, Mood.JOY.ay), 1f)[Mood.JOY.ordinal]
        val sharp = MoodBlend.weights(OrbPoint(Mood.JOY.ax, Mood.JOY.ay), 2f)[Mood.JOY.ordinal]
        assertTrue(sharp > soft)
    }
}

package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadeTest {
    private fun mid(a: Mood, b: Mood) = OrbPoint((a.ax + b.ax) / 2f, (a.ay + b.ay) / 2f)

    @Test fun centreIsAMildEvenMix() {
        val c = OrbPoint(0.5f, 0.5f)
        assertEquals(Shade.MIXED, Shade.of(c))
        assertEquals(Intensity.MILD, Intensity.of(c))
    }

    @Test fun anchorsAreTheirOwnMoodAtModerateIntensity() {
        Mood.entries.forEachIndexed { i, m ->
            val p = OrbPoint(m.ax, m.ay)
            assertEquals(Shade.entries[i], Shade.of(p))
            assertEquals(Intensity.MODERATE, Intensity.of(p))
        }
    }

    @Test fun halfwayBetweenNeighboursIsTheirBlend() {
        val n = Mood.entries.size
        Mood.entries.forEachIndexed { i, a ->
            val b = Mood.entries[(i + 1) % n]
            assertEquals("$a + $b", Shade.entries[n + i], Shade.of(mid(a, b)))
        }
    }

    @Test fun blendIsSymmetricAndNeedsBothMoods() {
        // slightly toward CALM is still the JOY-CALM blend; right next to JOY it is plain JOY
        val nearCalm = OrbPoint(0.67f, 0.30f)
        assertEquals(Shade.JOY_CALM, Shade.of(nearCalm))
        assertEquals(Shade.JOY, Shade.of(OrbPoint(0.52f, 0.21f)))
    }

    @Test fun rimIsStrong() {
        assertEquals(Intensity.STRONG, Intensity.of(OrbPoint(0.5f, 0.02f)))
        assertEquals(Shade.JOY, Shade.of(OrbPoint(0.5f, 0.02f)))
        assertTrue(Intensity.amount(OrbPoint(0.5f, 0f)) <= 1f)
    }

    @Test fun everyShadeIsReachable() {
        val seen = mutableSetOf<Shade>()
        for (i in 0..100) for (j in 0..100) seen += Shade.of(OrbPoint(i / 100f, j / 100f).clampedToCircle())
        assertEquals(Shade.entries.toSet(), seen)
    }

    @Test fun intensityScalesMotionButKeepsAnchorsAsTuned() {
        val joy = motionOf(Mood.JOY)
        assertEquals(joy.bob, joy.withIntensity(0.6f).bob, joy.bob * 0.02f)
        assertTrue(joy.withIntensity(0f).bob < joy.bob && joy.withIntensity(1f).bob > joy.bob)
    }

    @Test fun moodsSitSixtyDegreesApartInRingOrder() {
        // Shade.of relies on this layout; if the anchors move, the slices must be revisited.
        val angles = Mood.entries.map { Shade.angleOf(it.ax, it.ay) }
        for (i in angles.indices) {
            val next = angles[(i + 1) % angles.size]
            val step = ((angles[i] - next) % 360f + 360f) % 360f // clockwise step
            assertEquals(60f, step, 1.5f)
        }
    }

    @Test fun slicesAreTheSameWidthAtTheRim() {
        // count rim samples per shade: 12 slices of 30 deg each
        val counts = mutableMapOf<Shade, Int>()
        for (k in 0 until 3600) {
            val a = Math.toRadians(k / 10.0)
            val p = OrbPoint(0.5f + 0.49f * kotlin.math.cos(a).toFloat(), 0.5f - 0.49f * kotlin.math.sin(a).toFloat())
            counts.merge(Shade.of(p), 1, Int::plus)
        }
        assertEquals(12, counts.size)
        counts.values.forEach { assertEquals(300f, it.toFloat(), 25f) }
    }
}

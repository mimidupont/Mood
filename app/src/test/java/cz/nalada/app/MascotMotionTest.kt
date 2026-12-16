package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotMotionTest {
    @Test fun anchorMovesMostlyLikeItsMood() {
        val joy = motionOf(MoodBlend.weights(OrbPoint(Mood.JOY.ax, Mood.JOY.ay)))
        val calm = motionOf(MoodBlend.weights(OrbPoint(Mood.CALM.ax, Mood.CALM.ay)))
        assertTrue("joy is livelier than calm", joy.speed > calm.speed && joy.bob > calm.bob)
        val sad = motionOf(MoodBlend.weights(OrbPoint(Mood.SAD.ax, Mood.SAD.ay)))
        assertTrue("sadness rests lower", sad.sink > joy.sink)
        val anxious = motionOf(MoodBlend.weights(OrbPoint(Mood.ANXIOUS.ax, Mood.ANXIOUS.ay)))
        assertTrue("worry trembles most", Mood.entries.filter { it != Mood.ANXIOUS }.all { m ->
            anxious.tremble > motionOf(MoodBlend.weights(OrbPoint(m.ax, m.ay))).tremble
        })
    }

    @Test fun tinyOrbMovesGiveTinyMotionChanges() {
        val a = motionOf(MoodBlend.weights(OrbPoint(0.60f, 0.40f)))
        val b = motionOf(MoodBlend.weights(OrbPoint(0.61f, 0.40f)))
        assertEquals(a.speed, b.speed, 0.02f)
        assertEquals(a.bob, b.bob, 0.001f)
    }

    @Test fun easingIsFrameRateIndependentAndConverges() {
        val start = motionOf(Mood.CALM)
        val target = motionOf(Mood.JOY)
        val oneStep = start.easeToward(target, 0.032f)
        val twoSteps = start.easeToward(target, 0.016f).easeToward(target, 0.016f)
        assertEquals(oneStep.speed, twoSteps.speed, 1e-4f)
        var m = start
        repeat(600) { m = m.easeToward(target, 0.016f) } // ~10 s
        assertEquals(target.speed, m.speed, 1e-3f)
        assertTrue("never overshoots", start.easeToward(target, 5f).speed <= target.speed + 1e-6f)
    }

    @Test fun blinkClosesSmoothlyAndReopens() {
        assertEquals(1f, blinkOpenness(-0.1f, 0.2f), 0f)
        assertEquals(1f, blinkOpenness(0f, 0.2f), 1e-6f)
        assertEquals(0f, blinkOpenness(0.1f, 0.2f), 1e-4f)   // fully closed at the middle
        assertEquals(1f, blinkOpenness(0.2f, 0.2f), 0f)
        for (i in 0..20) assertTrue(blinkOpenness(i * 0.01f, 0.2f) in 0f..1f)
    }
}

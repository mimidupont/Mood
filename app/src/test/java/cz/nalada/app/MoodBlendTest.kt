package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodBlendTest {
    @Test fun percentagesAlwaysSumTo100() {
        for (i in 0..10) for (j in 0..10) {
            val p = OrbPoint(i / 10f, j / 10f).clampedToCircle()
            assertEquals(100, MoodBlend.top3(p).sumOf { it.percent })
        }
    }

    @Test fun anchorPointPicksThatMood() {
        Mood.entries.forEach { m ->
            assertEquals(m, MoodBlend.top3(OrbPoint(m.ax, m.ay)).first().mood)
        }
    }

    @Test fun clampKeepsPointInsideCircle() {
        val p = OrbPoint(1.4f, -0.3f).clampedToCircle()
        val d = kotlin.math.hypot(p.x - 0.5f, p.y - 0.5f)
        assertTrue(d <= 0.5001f)
    }
}

package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolsTest {
    @Test fun everyToolTakesExactlyOneMinute() {
        Tool.entries.forEach { assertEquals(it.name, 60, it.totalSeconds) }
    }

    @Test fun stepAtWalksThroughTheSteps() {
        val t = Tool.BREATHE
        assertEquals(0 to 0f, t.stepAt(0))
        assertEquals(0, t.stepAt(3_999)!!.first)
        assertEquals(1 to 0f, t.stepAt(4_000))
        assertEquals(0.5f, t.stepAt(7_000)!!.second, 1e-4f)
        assertEquals(t.steps.lastIndex, t.stepAt(59_999)!!.first)
        assertNull(t.stepAt(60_000))
    }

    @Test fun everyShadeHasATool() {
        Shade.entries.forEach { Tool.forShade(it) } // exhaustive `when`, but keep the mapping honest
        assertEquals(Tool.BREATHE, Tool.forShade(Shade.ANXIOUS))
        assertEquals(Tool.SHAKE, Tool.forShade(Shade.ANGRY))
        assertEquals(Tool.GROUND, Tool.forShade(Shade.SAD))
        assertEquals(Tool.STRETCH, Tool.forShade(Shade.TIRED))
        assertEquals(Tool.SAVOR, Tool.forShade(Shade.JOY))
        assertEquals(Tool.entries.toSet(), Shade.entries.map { Tool.forShade(it) }.toSet())
    }

    @Test fun orbScaleStaysInRange() {
        StepKind.entries.forEach { k ->
            for (i in 0..20) {
                val s = orbScale(k, i / 20f, i * 0.37f)
                assertTrue("$k $s", s in 0.4f..1f)
            }
        }
        assertEquals(1f, orbScale(StepKind.BREATHE_IN, 1f, 0f), 1e-4f)
        assertEquals(0.55f, orbScale(StepKind.BREATHE_OUT, 1f, 0f), 1e-4f)
    }
}

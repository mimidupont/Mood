package cz.nalada.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class HelpTest {
    @Test fun verifiedDateIsShownAsMonthAndYear() {
        assertEquals("12/2026", verifiedLabel("2026-12"))
        assertEquals("12/2026", verifiedLabel())
        assertEquals("prosinec", verifiedLabel("prosinec"))
    }

    @Test fun noChatLinksUntilTheFounderSuppliesThem() {
        assertTrue((Helplines.czech + Helplines.slovak).all { it.chatUrl == null })
    }

    /** A point at a mood's angle around the centre, [amount] of the way to the rim (see Intensity.amount). */
    private fun at(m: Mood, amount: Float): OrbPoint {
        val a = Math.toRadians(Shade.angleOf(m.ax, m.ay).toDouble())
        return OrbPoint((0.5 + 0.5 * amount * cos(a)).toFloat(), (0.5 - 0.5 * amount * sin(a)).toFloat())
    }

    @Test fun strongSadAnxiousAngryAreDifficult() {
        listOf(Mood.SAD, Mood.ANXIOUS, Mood.ANGRY).forEach { assertTrue("$it", isStrongDifficult(at(it, 0.95f))) }
    }

    @Test fun moderateOrOtherShadesAreNot() {
        assertFalse(isStrongDifficult(at(Mood.SAD, 0.6f)))
        listOf(Mood.JOY, Mood.CALM, Mood.TIRED).forEach { assertFalse("$it", isStrongDifficult(at(it, 0.95f))) }
        assertFalse(isStrongDifficult(OrbPoint(0.5f, 0.5f)))
    }

    @Test fun zapalIsNotInTheDifficultFamily() {
        assertFalse(Shade.ANGRY_JOY in DIFFICULT_SHADES)
        assertTrue(Shade.TIRED_SAD in DIFFICULT_SHADES)
    }
}

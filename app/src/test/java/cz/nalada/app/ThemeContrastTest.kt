package cz.nalada.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T46: every text and background pair the screens use, in both themes. Text needs 4.5:1, icons and controls 3:1
 * (WCAG 2.1 AA). `outline`, `track` and `hairline` are decorative (empty days, unselected page dots, empty bar parts)
 * and carry no information on their own, so they are not checked.
 */
class ThemeContrastTest {
    private fun ratio(fg: Color, bg: Color): Double {
        val b = if (bg.alpha < 1f) bg.compositeOver(Color.White) else bg
        val f = if (fg.alpha < 1f) fg.compositeOver(b) else fg
        val l1 = f.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    /** A translucent background over the darkest or lightest part of the app's gradient, whichever is worse. */
    private fun over(c: NaladaColors, bg: Color): List<Color> = if (bg.alpha >= 1f) listOf(bg) else c.gradient.map { bg.compositeOver(it) }

    private fun textPairs(c: NaladaColors): List<Triple<String, Color, Color>> {
        val backgrounds = c.gradient.mapIndexed { i, g -> "gradient[$i]" to g } + listOf(
            "card" to c.card, "pill" to c.pill, "panel" to c.panel, "inset" to c.inset, "insetAlt" to c.insetAlt,
        )
        val pairs = ArrayList<Triple<String, Color, Color>>()
        for ((name, bg) in backgrounds) {
            pairs += Triple("ink on $name", c.ink, bg)
            pairs += Triple("muted on $name", c.muted, bg)
            pairs += Triple("accent on $name", c.accent, bg)
        }
        pairs += Triple("danger on card", c.danger, c.card)
        pairs += Triple("onAccent on accent", c.onAccent, c.accent)
        pairs += Triple("chipText on chip", c.chipText, c.chip)
        pairs += Triple("accent on chip", c.accent, c.chip) // the "Pro tebe" highlight
        pairs += Triple("ink on chip", c.ink, c.chip)
        pairs += Triple("muted on disabled", c.muted, c.disabled) // Save before the orb is touched
        over(c, c.toggleOff).forEach { pairs += Triple("ink on toggleOff", c.ink, it) }
        over(c, c.navBar).forEach { pairs += Triple("muted on navBar", c.muted, it) }
        over(c, c.navBar).forEach { pairs += Triple("accent on navBar", c.accent, it) }
        pairs += Triple("accent on navIndicator", c.accent, c.navIndicator)
        return pairs
    }

    private fun controlPairs(c: NaladaColors) = listOf(
        Triple("accent control on card", c.accent, c.card),
        Triple("accent control on gradient", c.accent, c.gradient.first()),
        Triple("muted radio on card", c.muted, c.card),
        Triple("accent fill on gradient", c.accent, c.gradient.last()),
    )

    private fun check(c: NaladaColors) {
        val failures = textPairs(c).filter { (_, f, b) -> ratio(f, b) < 4.5 }.map { (n, f, b) -> "$n %.2f".format(ratio(f, b)) } +
            controlPairs(c).filter { (_, f, b) -> ratio(f, b) < 3.0 }.map { (n, f, b) -> "$n %.2f".format(ratio(f, b)) }
        assertTrue("${if (c.dark) "dark" else "light"}: $failures", failures.isEmpty())
    }

    @Test fun lightPairsMeetAA() = check(LightNaladaColors)

    @Test fun darkPairsMeetAA() = check(DarkNaladaColors)

    @Test fun lightIsExactlyTheColoursBeforeT46() {
        // The values the screens had as constants before the roles: the light theme must not change by a single one.
        assertEquals(Color(0xFF1D1B3A), LightNaladaColors.ink)
        assertEquals(Color(0xFF5B5878), LightNaladaColors.muted)
        assertEquals(Color(0xFF4B3FD6), LightNaladaColors.accent)
        assertEquals(Color.White, LightNaladaColors.card)
        assertEquals(Color(0xFFE9E6FB), LightNaladaColors.chip)
        assertEquals(Color(0xFF2E2594), LightNaladaColors.chipText)
        assertEquals(Color(0xFFE3E0F5), LightNaladaColors.disabled)
        assertEquals(Color(0xFFB3261E), LightNaladaColors.danger)
        assertEquals(listOf(Color(0xFFEAE6FF), Color(0xFFFBF3F6), Color(0xFFFFF4EC)), LightNaladaColors.gradient)
        assertFalse(LightNaladaColors.dark)
        assertTrue(DarkNaladaColors.dark)
    }

    @Test fun modeChoosesTheTheme() {
        assertTrue(isDarkTheme(ThemeMode.SYSTEM, systemDark = true))
        assertFalse(isDarkTheme(ThemeMode.SYSTEM, systemDark = false))
        assertFalse(isDarkTheme(ThemeMode.LIGHT, systemDark = true))
        assertTrue(isDarkTheme(ThemeMode.DARK, systemDark = false))
    }
}

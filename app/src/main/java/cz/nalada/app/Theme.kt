package cz.nalada.app

import androidx.compose.material3.LocalContentColor
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Every colour a screen uses, by role (T46). Screens read them through [LocalNaladaColors] (or the [Ink], [Muted],
 * [Indigo] and [AppGradient] getters); they never write `Color.White` or a hex value themselves (ci/check.sh).
 * Not themed, on purpose: the [Mood] colours, the companion's drawing, Obloha, the orb and the shared month picture.
 */
@Immutable
data class NaladaColors(
    val dark: Boolean,
    /** Main text. */
    val ink: Color,
    /** Secondary text. */
    val muted: Color,
    /** Buttons, links, selected things; also text on [card]. */
    val accent: Color,
    /** Text and icons on an [accent] fill. */
    val onAccent: Color,
    /** Cards, sheets and dialogs. */
    val card: Color,
    /** Pills and chips that sit on the gradient. */
    val pill: Color,
    /** Soft lavender fill: selected chips, secondary buttons, number badges. */
    val chip: Color,
    /** Text on [chip]. */
    val chipText: Color,
    /** Empty part of bars. */
    val track: Color,
    /** Thin dividers and the week-chart grid. */
    val hairline: Color,
    /** Fill of a disabled button (its text is [muted]). */
    val disabled: Color,
    /** Decorative outlines: unselected page dots, empty calendar days, a greyed arrow. Not text. */
    val outline: Color,
    /** Delete and other destructive actions. */
    val danger: Color,
    /** A soft box inside a card (the companion's stage, an unselected accessory). */
    val inset: Color,
    val insetAlt: Color,
    /** Language choice card and its border. */
    val panel: Color,
    val panelBorder: Color,
    /** Tinted shadow under cards. */
    val shadowAmbient: Color,
    val shadowSpot: Color,
    /** Bottom tab bar and its selected-tab pill (Obloha keeps its own). */
    val navBar: Color,
    val navIndicator: Color,
    /** Unselected range button on Vzorce. */
    val toggleOff: Color,
    /** App-wide background, top to bottom. */
    val gradient: List<Color>,
) {
    val background: Brush get() = Brush.verticalGradient(gradient)
}

/** Exactly the colours of v1.9 before T46: the light theme must not change by a single value. */
val LightNaladaColors = NaladaColors(
    dark = false,
    ink = Color(0xFF1D1B3A),
    muted = Color(0xFF5B5878),
    accent = Color(0xFF4B3FD6),
    onAccent = Color.White,
    card = Color.White,
    pill = Color.White,
    chip = Color(0xFFE9E6FB),
    chipText = Color(0xFF2E2594),
    track = Color(0xFFEEEAF8),
    hairline = Color(0xFFE3E1F0),
    disabled = Color(0xFFE3E0F5),
    outline = Color(0xFFCFCBE6),
    danger = Color(0xFFB3261E),
    inset = Color(0xFFF4F2FE),
    insetAlt = Color(0xFFF8F7FC),
    panel = Color(0xFFF3F1FD),
    panelBorder = Color(0xFFDCD7F5),
    shadowAmbient = Color(0x224B3FD6),
    shadowSpot = Color(0x334B3FD6),
    navBar = Color.White.copy(alpha = 0.92f),
    navIndicator = Color(0xFFE9E6FB),
    toggleOff = Color.White.copy(alpha = 0.7f),
    gradient = listOf(Color(0xFFEAE6FF), Color(0xFFFBF3F6), Color(0xFFFFF4EC)),
)

/**
 * The evening set: deep indigo rather than black, so it feels like the light theme at dusk and stays apart from
 * Obloha's night sky. Text pairs are checked in ThemeContrastTest.
 */
val DarkNaladaColors = NaladaColors(
    dark = true,
    ink = Color(0xFFECEAFB),
    muted = Color(0xFFB3AFD0),
    accent = Color(0xFFA9A0FF),
    onAccent = Color(0xFF17142E),
    card = Color(0xFF25223F),
    pill = Color(0xFF2B2848),
    chip = Color(0xFF3B3670),
    chipText = Color(0xFFE2DEFF),
    track = Color(0xFF34305A),
    hairline = Color(0xFF3A3660),
    disabled = Color(0xFF353158),
    outline = Color(0xFF5D5888),
    danger = Color(0xFFF2B8B5),
    inset = Color(0xFF2E2A50),
    insetAlt = Color(0xFF2A2747),
    panel = Color(0xFF2B2850),
    panelBorder = Color(0xFF4A4485),
    shadowAmbient = Color(0x33000000),
    shadowSpot = Color(0x44000000),
    navBar = Color(0xFF1E1B36).copy(alpha = 0.96f),
    navIndicator = Color(0xFF3B3670),
    toggleOff = Color(0xFF2B2848),
    gradient = listOf(Color(0xFF1D1A3D), Color(0xFF1A1731), Color(0xFF211A2C)),
)

val LocalNaladaColors = staticCompositionLocalOf { LightNaladaColors }

val Ink: Color @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.ink
val Muted: Color @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.muted
val Indigo: Color @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.accent
val DANGER: Color @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.danger

/** App-wide soft background: lavender at the top fading to peach (dusk colours in the dark theme). */
val AppGradient: Brush @Composable @ReadOnlyComposable get() = LocalNaladaColors.current.background

/** Profil › Vzhled. Stored by name; it stays on "Smazat všechna data" like the language. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

object ThemePrefs {
    private const val FILE = "settings"
    const val KEY = "theme_mode"

    fun mode(ctx: Context): ThemeMode =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?.let { n -> ThemeMode.entries.firstOrNull { it.name == n } } ?: ThemeMode.SYSTEM

    fun setMode(ctx: Context, mode: ThemeMode) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
        applyToSystem(ctx, mode)
    }

    /**
     * On Android 12+ the system also learns the choice, so the splash screen and the window background follow it on
     * the next launch. Below that they follow the phone; a short mismatch at launch is accepted there.
     */
    fun applyToSystem(ctx: Context, mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val ui = ctx.getSystemService(UiModeManager::class.java) ?: return
        val night = when (mode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        ui.setApplicationNightMode(night) // only on a change in Profil: it recreates the screen if the result differs
    }
}

/** Whether the app is dark for [mode]. Pure, for tests and for the system bars. */
fun isDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Provides [NaladaColors] and a matching Material [ColorScheme][androidx.compose.material3.ColorScheme] for dialogs,
 * menus, the time picker and text fields. The light scheme is Material's default, as before T46.
 */
@Composable
fun NaladaTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDarkTheme(mode, isSystemInDarkTheme())
    val c = if (dark) DarkNaladaColors else LightNaladaColors
    val scheme = if (!dark) lightColorScheme() else darkColorScheme(
        primary = c.accent,
        onPrimary = c.onAccent,
        primaryContainer = c.chip,
        onPrimaryContainer = c.chipText,
        secondaryContainer = c.chip,
        onSecondaryContainer = c.chipText,
        background = c.gradient.first(),
        onBackground = c.ink,
        surface = c.card,
        onSurface = c.ink,
        surfaceVariant = c.inset,
        onSurfaceVariant = c.muted,
        surfaceContainerLowest = c.card,
        surfaceContainerLow = c.card,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.inset,
        outline = c.muted,
        outlineVariant = c.hairline,
        error = c.danger,
    )
    CompositionLocalProvider(LocalNaladaColors provides c) {
        MaterialTheme(colorScheme = scheme) {
            // Text and icons without an explicit colour sit on the gradient, not on a Surface. In light they stay as
            // before (Compose's default); in dark they must not be black on the dark background.
            // One call for both themes: an if/else around [content] would throw away the whole screen on a switch, with
            // an unsaved orb and an open sheet (ThemeSwitchTest).
            val text = if (dark) c.ink else LocalContentColor.current
            CompositionLocalProvider(LocalContentColor provides text, content = content)
        }
    }
}

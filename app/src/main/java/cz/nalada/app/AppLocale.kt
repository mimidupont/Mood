package cz.nalada.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * The in-app language inside composables (T33). The Activity's configuration is set from [LanguagePrefs] in
 * attachBaseContext, so this follows the language picked in Profil. Unlike `Locale.getDefault()`, which only works
 * because every language change recreates the Activity, Compose observes it: a missed recreate can no longer show
 * dates in the phone's language.
 */
@Composable
@ReadOnlyComposable
fun appLocale(): Locale = LocalConfiguration.current.locales[0]

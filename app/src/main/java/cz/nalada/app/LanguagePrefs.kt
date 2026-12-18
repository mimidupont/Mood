package cz.nalada.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** The app language is chosen inside the app (Czech, Slovak or English), independent of the phone's language. */
object LanguagePrefs {
    const val CS = "cs"
    const val SK = "sk"
    const val EN = "en"

    /** Every language the app ships, in the order the pickers show them. values/ is Czech, values-sk and values-en the others. */
    val SUPPORTED = listOf(CS, SK, EN)
    private const val FILE = "settings"
    private const val KEY = "lang"

    /** null until the user has made a choice (first launch). */
    fun stored(ctx: Context): String? =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)

    fun save(ctx: Context, lang: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
    }

    /** Used as the suggestion and as the default before a choice. */
    fun suggested(): String = suggestedFor(Resources.getSystem().configuration.locales[0].language)

    /**
     * Czech or Slovak phone: that language. Any other phone language: English, because someone with a German or
     * English phone is more likely to read English than Czech. (Before English existed, everyone else got Czech.)
     */
    fun suggestedFor(phoneLanguage: String): String = when (phoneLanguage) {
        CS, SK -> phoneLanguage
        else -> EN
    }

    /** A stored value from an older or newer build that this build does not know falls back to the suggestion. */
    fun effective(ctx: Context): String = stored(ctx)?.takeIf { it in SUPPORTED } ?: suggested()


    /** A context whose resources use the in-app language (for notifications, workers, anything outside the Activity). */
    fun localized(ctx: Context): Context {
        val locale = Locale.forLanguageTag(effective(ctx))
        val config = Configuration(ctx.resources.configuration).apply { setLocale(locale) }
        return ctx.createConfigurationContext(config)
    }
}

package cz.nalada.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** The app language is chosen inside the app (Czech or Slovak), independent of the phone's language. */
object LanguagePrefs {
    const val CS = "cs"
    const val SK = "sk"
    private const val FILE = "settings"
    private const val KEY = "lang"

    /** null until the user has made a choice (first launch). */
    fun stored(ctx: Context): String? =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)

    fun save(ctx: Context, lang: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
    }

    /** Phone language if it is Slovak, otherwise Czech. Used as the suggestion and as the default before a choice. */
    fun suggested(): String =
        if (Resources.getSystem().configuration.locales[0].language == SK) SK else CS

    fun effective(ctx: Context): String = stored(ctx) ?: suggested()

    /** A context whose resources use the in-app language (for notifications, workers, anything outside the Activity). */
    fun localized(ctx: Context): Context {
        val locale = Locale.forLanguageTag(effective(ctx))
        val config = Configuration(ctx.resources.configuration).apply { setLocale(locale) }
        return ctx.createConfigurationContext(config)
    }
}

package cz.nalada.app

import android.content.Context

/** The one SharedPreferences file every *Prefs object in the app uses. */
private const val SETTINGS_FILE = "settings"

/**
 * Preference keys that "Smazat všechna data" removes: the companion's name and accessory and the reminder settings.
 * The language, the finished onboarding and the privacy switch stay on purpose: they decide how the app works, they
 * are not the user's data. A new *Prefs object that stores personal data must add its keys here.
 */
val DELETE_ALL_PREF_KEYS: List<String> get() = CompanionPrefs.KEYS + ReminderPrefs.KEYS

/** Removes [DELETE_ALL_PREF_KEYS]. The caller also deletes the entries, cancels the reminder and updates the widget. */
fun clearUserPrefs(ctx: Context) {
    val edit = ctx.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE).edit()
    DELETE_ALL_PREF_KEYS.forEach { edit.remove(it) }
    edit.apply()
}

package cz.nalada.app

import android.content.Context
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File

/** The one SharedPreferences file every *Prefs object in the app uses. */
private const val SETTINGS_FILE = "settings"

/**
 * Preference keys that "Smazat všechna data" removes: the companion's name and accessory, the reminder settings,
 * the last backup date and backup reminder (T39) and which tab tips were seen.
 * The language, the finished onboarding and the privacy switch stay on purpose: they decide how the app works, they
 * are not the user's data. A new *Prefs object that stores personal data must add its keys here.
 */
val DELETE_ALL_PREF_KEYS: List<String> get() =
    CompanionPrefs.KEYS + ReminderPrefs.KEYS + BackupPrefs.KEYS + TabTips.KEYS + MonthSkyPrefs.KEY_SEEN +
        WidgetOfferPrefs.KEY

/** Removes [DELETE_ALL_PREF_KEYS]. The caller also deletes the entries, cancels the reminder and updates the widget. */
fun clearUserPrefs(ctx: Context) {
    val edit = ctx.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE).edit()
    DELETE_ALL_PREF_KEYS.forEach { edit.remove(it) }
    edit.apply()
}

/** Where the month card PNG is written for the share sheet (`file_paths.xml` exposes only this folder). */
const val SHARE_CACHE_DIR = "share"

/** A shared card older than this is deleted at the next app start: the share sheet has long finished with it. */
const val SHARE_MAX_AGE_MS = 60 * 60 * 1000L

fun shareCacheDir(ctx: Context) = File(ctx.cacheDir, SHARE_CACHE_DIR)

/**
 * Deletes the files in [dir] last modified before [now] minus [maxAgeMs] (all of them with maxAgeMs = 0).
 * Never throws: a file that can't be removed now goes next time. Returns how many were deleted.
 */
fun deleteShareFiles(dir: File, now: Long, maxAgeMs: Long): Int =
    (dir.listFiles() ?: emptyArray()).count { f ->
        f.isFile && now - f.lastModified() >= maxAgeMs && runCatching { f.delete() }.getOrDefault(false)
    }

/**
 * The steps of "Smazat všechna data" (T19). [runDeleteAll] runs them in this order, and to the end even if the screen
 * goes away halfway: first everything that could still act on the user's behalf (the reminder), then their settings
 * and the shared picture, then the entries, then the screens and the widget that show them.
 */
interface DeleteAllSteps {
    suspend fun cancelReminder()
    suspend fun clearPrefs()
    suspend fun clearShareCache()
    suspend fun deleteEntries()
    suspend fun reloadCompanion()
    suspend fun updateWidget()
}

suspend fun runDeleteAll(steps: DeleteAllSteps) = withContext(NonCancellable) {
    steps.cancelReminder()
    steps.clearPrefs()
    steps.clearShareCache()
    steps.deleteEntries()
    steps.reloadCompanion()
    steps.updateWidget()
}

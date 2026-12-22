package cz.nalada.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Flags for opening the app from the reminder or the widget (T32). Like a tap on the launcher icon: an app that is
 * already running comes to the front as it was, with an open draft or the 7-day editor intact. The old
 * NEW_TASK | CLEAR_TOP (without SINGLE_TOP) finished the running screen and started a new one, which threw drafts away.
 */
const val OPEN_APP_FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED

/** Request codes, one per place that opens the app, so their PendingIntents never replace each other. */
const val OPEN_APP_FROM_REMINDER = 0
const val OPEN_APP_FROM_WIDGET = 1
const val OPEN_APP_FROM_MONTH = 2

/** An immutable PendingIntent that resumes the app (see [OPEN_APP_FLAGS]). */
fun Context.openAppPendingIntent(requestCode: Int): PendingIntent {
    // The launcher's own intent (MAIN + LAUNCHER + our component), so the system treats it as "resume the task".
    val intent = (packageManager.getLaunchIntentForPackage(packageName) ?: Intent(this, MainActivity::class.java))
        .addFlags(OPEN_APP_FLAGS)
    return PendingIntent.getActivity(this, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

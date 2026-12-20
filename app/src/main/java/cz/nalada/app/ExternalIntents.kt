package cz.nalada.app

import android.os.PersistableBundle
import android.os.Build
import android.content.ClipDescription
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/*
 * Every intent that leaves the app goes through here (T15). Nothing in this file may throw: a tablet without a dialer,
 * a work profile without a browser or a phone without a mail app must never crash the app, least of all the crisis
 * dialog. Each helper returns false when nothing could open the intent, so the caller can offer another way.
 * Do not use Compose's LocalUriHandler: it turns a missing app into an IllegalArgumentException.
 */

/** What goes after "tel:": digits only, keeping a leading "+" for international numbers. */
fun dialString(number: String): String {
    val t = number.trim()
    return (if (t.startsWith("+")) "+" else "") + t.filter { it.isDigit() }
}

/**
 * The number shown in large text when the device cannot place a call: as it is written in [Helplines] (with its
 * grouping, "116 123"), or the bare digits if it was written without any.
 */
fun numberToShow(number: String): String = number.trim().ifEmpty { dialString(number) }

private fun Context.tryStart(intent: Intent): Boolean = try {
    // A non-activity context (e.g. the application) needs NEW_TASK; an activity context ignores it harmlessly.
    if (this !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    false
} catch (e: SecurityException) {
    false
}

/** Opens the dialer with [number] filled in. ACTION_DIAL needs no permission: the user still presses Call. */
fun Context.openDial(number: String): Boolean = tryStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dialString(number)}")))

/** Opens a web page in the user's browser. The app itself has no internet. */
fun Context.openWeb(url: String): Boolean = tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** Opens a mail app with the address and subject filled in; nothing is sent until the user sends it. */
fun Context.openMail(to: String, subject: String): Boolean = tryStart(
    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
        .putExtra(Intent.EXTRA_SUBJECT, subject),
)

/** This app's notification settings, falling back to its general app info page on systems without the first. */
fun Context.openNotificationSettings(): Boolean =
    tryStart(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) ||
        tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

/** The system share sheet for an already-built ACTION_SEND intent. */
fun Context.openShareSheet(send: Intent, title: String): Boolean = tryStart(Intent.createChooser(send, title))

/** Copies [text] to the clipboard. Needs no permission. */
/**
 * The clip is labelled just "Nálada" and marked sensitive (T34, R5): a helpline's name as the label, and the number
 * in Android 13's copy preview or a keyboard's clipboard history, would show that someone looked for crisis help.
 */
const val CLIP_LABEL = "Nálada"

/** Android's own key before API 33 added the constant; keyboards and the system already read it. */
private const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

fun Context.copyToClipboard(text: String): Boolean = try {
    val clip = ClipData.newPlainText(CLIP_LABEL, text)
    clip.description.extras = PersistableBundle().apply {
        putBoolean(if (Build.VERSION.SDK_INT >= 33) ClipDescription.EXTRA_IS_SENSITIVE else EXTRA_IS_SENSITIVE_COMPAT, true)
    }
    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
    true
} catch (e: Exception) {
    false // some OEM clipboards throw on locked-down profiles; the number is still on screen
}

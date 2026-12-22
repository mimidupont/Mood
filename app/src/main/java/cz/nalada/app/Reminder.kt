package cz.nalada.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderPrefs {
    private const val FILE = "settings"
    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private const val KEY_ENABLED = "rem_enabled"
    private const val KEY_HOUR = "rem_hour"
    private const val KEY_MINUTE = "rem_min"
    private const val KEY_DENIED = "rem_denied"
    /** Everything this object stores; cleared by "Smazat všechna data". */
    val KEYS = listOf(KEY_ENABLED, KEY_HOUR, KEY_MINUTE, KEY_DENIED, MonthSkyPrefs.KEY_NOTIF) // + the month switch (T41)

    fun enabled(ctx: Context) = p(ctx).getBoolean(KEY_ENABLED, false)
    fun hour(ctx: Context) = p(ctx).getInt(KEY_HOUR, 20)
    fun minute(ctx: Context) = p(ctx).getInt(KEY_MINUTE, 0)
    fun setEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_ENABLED, on).apply()
    fun setTime(ctx: Context, hour: Int, minute: Int) = p(ctx).edit().putInt(KEY_HOUR, hour).putInt(KEY_MINUTE, minute).apply()

    /** The notification permission was refused (e.g. in onboarding): Settings then explains how to allow it. */
    fun notifDenied(ctx: Context) = p(ctx).getBoolean(KEY_DENIED, false)
    fun setNotifDenied(ctx: Context, denied: Boolean) = p(ctx).edit().putBoolean(KEY_DENIED, denied).apply()
}

/** Turns the daily reminder on at [hour]:[minute] and schedules it. */
fun enableReminder(ctx: Context, hour: Int, minute: Int) {
    ReminderPrefs.setTime(ctx, hour, minute)
    ReminderPrefs.setEnabled(ctx, true)
    ReminderPrefs.setNotifDenied(ctx, false)
    ReminderScheduler.sync(ctx)
}

/**
 * The reminder's wording rotates by day of year so it does not read like the same nag every evening. All texts are
 * neutral invitations; none of them may mention missed days. Add or remove texts here and in both strings.xml files.
 */
private val NOTIF_TEXTS = intArrayOf(
    R.string.notif_text_1, R.string.notif_text_2, R.string.notif_text_3,
    R.string.notif_text_4, R.string.notif_text_5, R.string.notif_text_6,
)
val NOTIF_TEXT_COUNT = NOTIF_TEXTS.size

/** Index into the rotating reminder texts for [date]; consecutive days never get the same text. */
fun notifTextIndex(date: LocalDate, count: Int = NOTIF_TEXT_COUNT): Int = (date.dayOfYear - 1) % count

/** The next moment strictly after [now] at [hour]:[minute] local time (keeps the wall-clock time across DST changes). */
fun nextTrigger(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
    val today = now.with(LocalTime.of(hour, minute))
    return if (today.isAfter(now)) today else today.plusDays(1)
}

/**
 * One inexact alarm at the chosen time; when it fires, [ReminderReceiver] posts (or not) and sets the next day's alarm.
 *
 * T30: this used WorkManager, which added ACCESS_NETWORK_STATE, WAKE_LOCK and FOREGROUND_SERVICE to the manifest.
 * AlarmManager needs no permission for an inexact alarm. Exact alarms are deliberately not used: they would need
 * SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM, and a gentle nudge may come a few minutes late. Alarms do not survive a
 * reboot or an app update, so [TimeChangeReceiver] sets them again.
 */
object ReminderScheduler {
    /** Fixed, so schedule and cancel always address the same alarm. */
    private const val REQUEST_CODE = 7001

    private fun intent(ctx: Context) = Intent(ctx, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION)

    fun sync(ctx: Context) = if (ReminderPrefs.enabled(ctx)) schedule(ctx) else cancel(ctx)

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val next = nextTrigger(ZonedDateTime.now(), ReminderPrefs.hour(ctx), ReminderPrefs.minute(ctx))
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST_CODE, intent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // Inexact and allowed in Doze, so a phone lying still on the table still gets its evening reminder.
        // Replaces any earlier alarm with the same PendingIntent.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pi)
    }

    fun cancel(ctx: Context) {
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST_CODE, intent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
        ) ?: return // nothing scheduled
        ctx.getSystemService(AlarmManager::class.java)?.cancel(pi)
        pi.cancel()
    }
}

/** What the reminder does when its alarm fires. Pure, so it is unit-tested (ReminderFireTest). */
data class ReminderOutcome(val post: Boolean, val scheduleNext: Boolean)

/**
 * Post only when the reminder is on, the alarm is not hours late (phone was off), and today is not saved yet.
 * The next day's alarm is set whenever the reminder is still on, whatever happened today.
 */
fun reminderOutcome(enabled: Boolean, onTime: Boolean, loggedToday: Boolean): ReminderOutcome =
    ReminderOutcome(post = enabled && onTime && !loggedToday, scheduleNext = enabled)

/** True when [now] is at most [maxLate] after the chosen time (today's or yesterday's, for times near midnight). */
fun isReminderOnTime(now: ZonedDateTime, hour: Int, minute: Int, maxLate: Duration = Duration.ofHours(3)): Boolean {
    val t = now.with(LocalTime.of(hour, minute))
    return listOf(t, t.minusDays(1)).any {
        val late = Duration.between(it, now)
        !late.isNegative && late <= maxLate
    }
}

/** Receives the daily alarm. Not exported: only our own PendingIntent can reach it. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val ctx = context.applicationContext
        // The database read must not run on the main thread; goAsync keeps the broadcast (and the system's wake
        // lock for it) alive until finish(). The work takes well under the 10-second limit.
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                fire(ctx)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun fire(ctx: Context) {
        try {
            val enabled = ReminderPrefs.enabled(ctx)
            val now = ZonedDateTime.now()
            // If the phone was off at the chosen time, don't wake anyone at 3 a.m.
            val onTime = enabled && isReminderOnTime(now, ReminderPrefs.hour(ctx), ReminderPrefs.minute(ctx))
            // Don't nag if today's orb is already saved.
            val logged = onTime && NaladaDb.get(ctx).moods().getDay(now.toLocalDate().toString()) != null
            if (reminderOutcome(enabled, onTime, logged).post) Notifier.post(ctx)
        } catch (e: Exception) {
            // One failed run must never end the chain of daily reminders.
        } finally {
            // Read again: the user may have switched it off while this ran.
            if (reminderOutcome(ReminderPrefs.enabled(ctx), onTime = false, loggedToday = false).scheduleNext) {
                ReminderScheduler.schedule(ctx)
            }
        }
    }

    companion object {
        const val ACTION = "cz.nalada.app.action.DAILY_REMINDER"
    }
}

/**
 * Sets the reminder alarm again whenever the system forgets it or it points at the wrong moment: after a reboot,
 * after an app update, and after a time zone or clock change (the alarm is an absolute time).
 */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        ReminderScheduler.sync(ctx)
        WidgetMidnight.sync(ctx) // the widget's midnight alarm is an absolute time too (T35)
        MonthSkyScheduler.sync(ctx) // and so is the 1st of the month at 10:00 (T41)
        // a new zone or clock can mean a new day: redraw the widget now, not at the next midnight
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                MoodWidget.update(ctx)
            } finally {
                pending.finish()
            }
        }
    }
}

object Notifier {
    private const val CHANNEL = "daily_reminder"
    /** The one reminder notification; fixed so [clear] can find it. */
    const val NOTIFICATION_ID = 1

    fun post(ctx: Context) {
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed || !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val loc = LanguagePrefs.localized(ctx) // notification text follows the in-app language, not the phone's
        ensureChannel(ctx, loc.getString(R.string.notif_channel))
        val open = ctx.openAppPendingIntent(OPEN_APP_FROM_REMINDER) // resumes the app as it was (T32)
        // Lock screen: show only a neutral line, never the mood wording.
        val publicVersion = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(loc.getString(R.string.notif_title))
            .setContentText(loc.getString(R.string.notif_public_text))
            .build()
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(loc.getString(R.string.notif_title))
            .setContentText(loc.getString(NOTIF_TEXTS[notifTextIndex(LocalDate.now())]))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()
        NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, n)
    }

    /** Takes the reminder out of the shade: once today is saved (or all data deleted) it has nothing left to ask. */
    fun clear(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID)
    }

    /**
     * After an in-app language change: gives the existing channels (daily reminder, and the month sky since T41) their
     * names in the new language. A channel that does not exist yet is not created.
     */
    fun renameChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val loc = LanguagePrefs.localized(ctx)
        if (nm.getNotificationChannel(CHANNEL) != null) ensureChannel(ctx, loc.getString(R.string.notif_channel))
        if (nm.getNotificationChannel(MonthNotifier.CHANNEL) != null) {
            MonthNotifier.ensureChannel(ctx, loc.getString(R.string.month_notif_label))
        }
    }

    fun ensureChannel(ctx: Context, name: String) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
    }
}

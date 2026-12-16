package cz.nalada.app

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

object ReminderPrefs {
    private const val FILE = "settings"
    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private const val KEY_ENABLED = "rem_enabled"
    private const val KEY_HOUR = "rem_hour"
    private const val KEY_MINUTE = "rem_min"
    private const val KEY_DENIED = "rem_denied"
    /** Everything this object stores; cleared by "Smazat všechna data". */
    val KEYS = listOf(KEY_ENABLED, KEY_HOUR, KEY_MINUTE, KEY_DENIED)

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
 * Runs once at the chosen time, then schedules itself for the next day. WorkManager survives reboots and app
 * updates. Delivery can be delayed by a few minutes (battery optimisation), which is fine for a gentle nudge.
 */
object ReminderScheduler {
    private const val NAME = "daily_reminder"

    fun sync(ctx: Context) = if (ReminderPrefs.enabled(ctx)) schedule(ctx) else cancel(ctx)

    fun schedule(ctx: Context) {
        val now = ZonedDateTime.now()
        val next = nextTrigger(now, ReminderPrefs.hour(ctx), ReminderPrefs.minute(ctx))
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
    }
}

/** True when [now] is at most [maxLate] after the chosen time (today's or yesterday's, for times near midnight). */
fun isReminderOnTime(now: ZonedDateTime, hour: Int, minute: Int, maxLate: Duration = Duration.ofHours(3)): Boolean {
    val t = now.with(LocalTime.of(hour, minute))
    return listOf(t, t.minusDays(1)).any {
        val late = Duration.between(it, now)
        !late.isNegative && late <= maxLate
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!ReminderPrefs.enabled(ctx)) return Result.success()
        try {
            val now = ZonedDateTime.now()
            // If the phone was off at the chosen time, WorkManager runs the job late; don't wake anyone at 3 a.m.
            if (isReminderOnTime(now, ReminderPrefs.hour(ctx), ReminderPrefs.minute(ctx))) {
                // Don't nag if today's orb is already saved.
                val logged = NaladaDb.get(ctx).moods().getDay(now.toLocalDate().toString()) != null
                if (!logged) Notifier.post(ctx)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // One failed run must never end the chain of daily reminders.
        } finally {
            if (ReminderPrefs.enabled(ctx)) ReminderScheduler.schedule(ctx)
        }
        return Result.success()
    }
}

/** Re-computes the schedule after a time zone or clock change, which would otherwise leave the old absolute time. */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.sync(context.applicationContext)
    }
}

object Notifier {
    private const val CHANNEL = "daily_reminder"

    fun post(ctx: Context) {
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed || !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val loc = LanguagePrefs.localized(ctx) // notification text follows the in-app language, not the phone's
        ensureChannel(ctx, loc.getString(R.string.notif_channel))
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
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
        NotificationManagerCompat.from(ctx).notify(1, n)
    }

    fun ensureChannel(ctx: Context, name: String) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
    }
}

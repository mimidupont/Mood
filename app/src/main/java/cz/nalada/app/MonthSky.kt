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
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime

/** The month card shows in the first days of a month (T41)... */
const val MONTH_CARD_DAYS = 7

/** ... when the month before has at least this many saved days: fewer make no constellation worth showing. */
const val MONTH_MIN_DAYS = 5

/** The notification comes on the 1st at this hour (inexact: it may come a little later)... */
const val MONTH_NOTIF_HOUR = 10

/** ... and is dropped if it would come after this hour (the phone was off): the card in Kalendář is still there. */
const val MONTH_NOTIF_LAST_HOUR = 20

/**
 * "Měsíc na obloze" (T41). [notifEnabled]: null until the user touches the switch, then their choice. [seen] is the
 * month (yyyy-MM) whose card was opened or dismissed. All of it goes on "Smazat všechna data".
 */
object MonthSkyPrefs {
    private const val FILE = "settings"
    const val KEY_NOTIF = "month_notif"
    const val KEY_SEEN = "month_seen"

    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun storedNotif(ctx: Context): Boolean? = if (p(ctx).contains(KEY_NOTIF)) p(ctx).getBoolean(KEY_NOTIF, false) else null
    fun setNotif(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_NOTIF, on).apply()
    fun notifEnabled(ctx: Context) = monthNotifEnabled(storedNotif(ctx), ReminderPrefs.enabled(ctx))

    fun seen(ctx: Context): String? = p(ctx).getString(KEY_SEEN, null)
    fun setSeen(ctx: Context, month: YearMonth) = p(ctx).edit().putString(KEY_SEEN, month.toString()).apply()
}

/**
 * The switch's value: on by default only while the daily reminder is on (founder default, T41), so nobody who chose
 * no reminders gets a new notification; once touched, the user's own choice counts.
 */
fun monthNotifEnabled(stored: Boolean?, reminderOn: Boolean): Boolean = stored ?: reminderOn

/** The next 1st of a month at [hour]:00, strictly after [now], in [now]'s zone (keeps the wall-clock hour across DST). */
fun nextMonthStart(now: ZonedDateTime, hour: Int): ZonedDateTime {
    val thisMonth = now.toLocalDate().withDayOfMonth(1).atTime(hour, 0).atZone(now.zone)
    return if (thisMonth.isAfter(now)) thisMonth else thisMonth.plusMonths(1)
}

/**
 * Whether the alarm posts: switched on, the 1st of the month between [MONTH_NOTIF_HOUR]:00 and
 * [MONTH_NOTIF_LAST_HOUR]:00, and at least [MONTH_MIN_DAYS] saved days last month ([savedDays]).
 */
fun monthOutcome(enabled: Boolean, savedDays: Int, now: ZonedDateTime): Boolean {
    val t = now.toLocalTime()
    val inWindow = !t.isBefore(LocalTime.of(MONTH_NOTIF_HOUR, 0)) && !t.isAfter(LocalTime.of(MONTH_NOTIF_LAST_HOUR, 0))
    return enabled && now.dayOfMonth == 1 && inWindow && savedDays >= MONTH_MIN_DAYS
}

/** Whether Kalendář offers last month's sky: in its first [MONTH_CARD_DAYS] days, with enough days, not yet seen. */
fun monthCardDue(today: LocalDate, previousMonthDays: Int, seen: String?): Boolean =
    today.dayOfMonth <= MONTH_CARD_DAYS && previousMonthDays >= MONTH_MIN_DAYS &&
        seen != YearMonth.from(today).minusMonths(1).toString()

/** How many saved days [month] has; [dates] are entry dates (yyyy-MM-dd). */
fun daysIn(month: YearMonth, dates: List<String>): Int = dates.count { it.startsWith("$month-") }

/**
 * One inexact alarm on the 1st at 10:00, set again for the next month whenever it fires (like [ReminderScheduler] and
 * [WidgetMidnight]: no permission, gone after a reboot or update, so [TimeChangeReceiver] and the app start set it again).
 */
object MonthSkyScheduler {
    private const val REQUEST_CODE = 7003

    private fun intent(ctx: Context) = Intent(ctx, MonthSkyReceiver::class.java).setAction(MonthSkyReceiver.ACTION)

    fun sync(ctx: Context) = if (MonthSkyPrefs.notifEnabled(ctx)) schedule(ctx) else cancel(ctx)

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val next = nextMonthStart(ZonedDateTime.now(), MONTH_NOTIF_HOUR)
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST_CODE, intent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pi)
    }

    fun cancel(ctx: Context) {
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST_CODE, intent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
        ) ?: return
        ctx.getSystemService(AlarmManager::class.java)?.cancel(pi)
        pi.cancel()
    }
}

/** Receives the monthly alarm. Not exported: only our own PendingIntent can reach it. */
class MonthSkyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val ctx = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val now = ZonedDateTime.now()
                val enabled = MonthSkyPrefs.notifEnabled(ctx)
                val last = YearMonth.from(now).minusMonths(1)
                val days = if (enabled) daysIn(last, NaladaDb.get(ctx).moods().getAll().map { it.date }) else 0
                if (monthOutcome(enabled, days, now)) MonthNotifier.post(ctx)
            } catch (e: Exception) {
                // one failed run must never end the chain of monthly alarms
            } finally {
                if (MonthSkyPrefs.notifEnabled(ctx)) MonthSkyScheduler.schedule(ctx)
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "cz.nalada.app.action.MONTH_SKY"
    }
}

/** Its own channel, so it can be switched off in system settings apart from the daily reminder. */
object MonthNotifier {
    const val CHANNEL = "monthly_sky"
    const val NOTIFICATION_ID = 2

    fun post(ctx: Context) {
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed || !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return
        val loc = LanguagePrefs.localized(ctx)
        ensureChannel(ctx, loc.getString(R.string.month_notif_label))
        // Lock screen: only the same neutral line as the daily reminder.
        val publicVersion = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(loc.getString(R.string.notif_title))
            .setContentText(loc.getString(R.string.notif_public_text))
            .build()
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(loc.getString(R.string.notif_title))
            .setContentText(loc.getString(R.string.month_ready))
            // No extras or deep link: this intent deliberately does not reach a running activity (T32). The dot on
            // Kalendář and the card there show the way.
            .setContentIntent(ctx.openAppPendingIntent(OPEN_APP_FROM_MONTH))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()
        NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, n)
    }

    fun clear(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(NOTIFICATION_ID)
    }

    fun ensureChannel(ctx: Context, name: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
    }
}

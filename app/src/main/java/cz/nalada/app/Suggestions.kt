package cz.nalada.app

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.AlertDialog
import java.time.YearMonth
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A backup is suggested only once there is something worth losing (T39). */
const val BACKUP_MIN_DAYS = 14

/** ... and again when the last backup is this many days old. */
const val BACKUP_EVERY_DAYS = 30

/** The widget is suggested once the user has come back a few times (T42). */
const val WIDGET_MIN_DAYS = 3

/** "Teď ne" waits this long before the backup card comes back. */
const val BACKUP_SNOOZE_DAYS = 30L

/**
 * The quiet suggestions Kalendář can show (T39). At most one shows at a time, in this order: the month is time-bound,
 * a backup protects data, the widget is only a convenience. Never a pop-up: a card on a page the user opened.
 */
enum class Suggestion { MONTH, BACKUP, WIDGET }

/** Everything [nextSuggestion] needs, read by the caller, so the rule itself is a plain function with JVM tests. */
data class SuggestionState(
    val today: LocalDate,
    val zone: ZoneId,
    val savedDays: Int,
    /** Today's shade if today is saved. */
    val todayShade: Shade? = null,
    /** When the last backup file was written successfully (epoch ms), null if never. A CSV does not count. */
    val lastBackupAt: Long? = null,
    /** The newest `updatedAt` of any entry: tells whether anything changed since the last backup. */
    val lastChangeAt: Long? = null,
    val backupSnoozedUntil: LocalDate? = null,
    val backupOff: Boolean = false,
    /** Saved days in the month before [today]'s (T41). */
    val previousMonthDays: Int = 0,
    /** The month (yyyy-MM) whose sky card was opened or dismissed. */
    val monthSeen: String? = null,
    /** T42: a Nálada widget is on the home screen. */
    val widgetPlaced: Boolean = false,
    /** T42: the launcher can pin a widget from inside an app. */
    val widgetPinSupported: Boolean = false,
    /** T42: the widget card was answered (either button): it is offered once, never again. */
    val widgetOfferDone: Boolean = false,
)

fun widgetDue(s: SuggestionState): Boolean =
    s.savedDays >= WIDGET_MIN_DAYS && !s.widgetPlaced && s.widgetPinSupported && !s.widgetOfferDone

fun backupDue(s: SuggestionState): Boolean {
    if (s.backupOff || s.savedDays < BACKUP_MIN_DAYS) return false
    if (s.backupSnoozedUntil != null && s.today.isBefore(s.backupSnoozedUntil)) return false
    val last = s.lastBackupAt ?: return true
    val lastDay = Instant.ofEpochMilli(last).atZone(s.zone).toLocalDate()
    val changed = (s.lastChangeAt ?: 0L) > last
    return changed && ChronoUnit.DAYS.between(lastDay, s.today) >= BACKUP_EVERY_DAYS
}

/** The one suggestion to show now, or null. Nothing on a hard day: that is not the day for housekeeping. */
fun nextSuggestion(s: SuggestionState): Suggestion? {
    if (s.todayShade in DIFFICULT_SHADES) return null
    return when {
        monthCardDue(s.today, s.previousMonthDays, s.monthSeen) -> Suggestion.MONTH
        backupDue(s) -> Suggestion.BACKUP
        widgetDue(s) -> Suggestion.WIDGET
        else -> null
    }
}

/**
 * Identifies one appearance of a suggestion, so the tab dot shows once per appearance: a backup card that comes back
 * after a snooze or a new backup is new again.
 */
fun suggestionId(sug: Suggestion, s: SuggestionState): String = when (sug) {
    Suggestion.BACKUP -> "backup:${s.lastBackupAt ?: 0}:${s.backupSnoozedUntil ?: ""}"
    Suggestion.MONTH -> "month:${YearMonth.from(s.today).minusMonths(1)}"
    Suggestion.WIDGET -> sug.name.lowercase()
}

/** Backup reminder settings and the last successful backup (T39). All of it goes on "Smazat všechna data". */
object BackupPrefs {
    private const val FILE = "settings"
    private const val KEY_LAST = "backup_last_at"
    private const val KEY_SNOOZE = "backup_snooze_until"
    private const val KEY_OFF = "backup_remind_off"
    val KEYS = listOf(KEY_LAST, KEY_SNOOZE, KEY_OFF)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun lastAt(ctx: Context): Long? = prefs(ctx).getLong(KEY_LAST, 0L).takeIf { it > 0L }
    fun setLastAt(ctx: Context, at: Long) = prefs(ctx).edit().putLong(KEY_LAST, at).apply()

    fun snoozedUntil(ctx: Context): LocalDate? =
        prefs(ctx).getString(KEY_SNOOZE, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun snooze(ctx: Context, until: LocalDate) = prefs(ctx).edit().putString(KEY_SNOOZE, until.toString()).apply()

    fun off(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_OFF, false)
    fun setOff(ctx: Context, off: Boolean) = prefs(ctx).edit().putBoolean(KEY_OFF, off).apply()
}

/** T42: the widget card was answered. Goes on "Smazat všechna data", so after it the offer may come once more. */
object WidgetOfferPrefs {
    private const val FILE = "settings"
    const val KEY = "widget_offer_done"

    fun done(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setDone(ctx: Context) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }
}

/**
 * "Přidat widget na plochu" (T42): asks the launcher to pin the widget. Some launchers say no or throw; then a short
 * dialog explains how to add it by hand. Returns the action; the dialog is part of the caller's composition.
 */
@Composable
fun rememberAddWidget(): () -> Unit {
    val ctx = LocalContext.current
    var manual by rememberSaveable { mutableStateOf(false) }
    if (manual) {
        AlertDialog(
            onDismissRequest = { manual = false },
            containerColor = LocalNaladaColors.current.card,
            title = { Text(stringResource(R.string.widget_add), fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text(stringResource(R.string.widget_add_manual), fontSize = 15.sp, lineHeight = 22.sp, color = Ink) },
            confirmButton = {
                TextButton(onClick = { manual = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.close), color = Indigo)
                }
            },
        )
    }
    return { if (!MoodWidget.requestPin(ctx)) manual = true }
}

/**
 * The small dot on a tab icon that says "something new here" (T39; Vzorce reuses it in T40). It stores which
 * appearance was last seen per tab; opening the tab marks the current one seen. Forgotten on "Smazat všechna data".
 */
object TabTips {
    private const val FILE = "settings"
    const val CALENDAR = "tip_seen_calendar"
    const val INSIGHTS = "tip_seen_insights"
    /** The "Your first week" card was closed (T40). */
    const val FIRST_WEEK_CLOSED = "first_week_closed"
    /** What [INSIGHTS] holds once Vzorce has shown the first-week card. */
    const val FIRST_WEEK_ID = "first_week"
    val KEYS = listOf(CALENDAR, INSIGHTS, FIRST_WEEK_CLOSED)

    fun firstWeekClosed(ctx: Context): Boolean =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(FIRST_WEEK_CLOSED, false)

    fun closeFirstWeek(ctx: Context) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(FIRST_WEEK_CLOSED, true).apply()
    }

    fun seen(ctx: Context, tab: String): String? = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(tab, null)

    fun markSeen(ctx: Context, tab: String, id: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(tab, id).apply()
    }
}

/**
 * One sentence, one main action and quiet ways out, at the top of the page (T39). Every button is at least 48 dp tall.
 * [secondary] is an optional second quiet action ("Už nepřipomínat").
 */
@Composable
fun SuggestionCard(
    text: String,
    action: String,
    onAction: () -> Unit,
    later: String,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: Pair<String, () -> Unit>? = null,
) {
    SoftCard(modifier) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = Ink)
            Button(
                onClick = onAction,
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
            ) { Text(action, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onLater, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(later, fontSize = 14.sp, color = Muted)
                }
                secondary?.let { (label, onClick) ->
                    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(label, fontSize = 14.sp, color = Muted)
                    }
                }
            }
        }
    }
}

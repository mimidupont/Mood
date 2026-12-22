package cz.nalada.app

import java.time.ZonedDateTime
import android.content.Intent
import android.app.PendingIntent
import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Home-screen widget: the companion (its growth stage and accessory) with today's face, its name and one line.
 * Privacy: it never shows a mood name, the note or the tags. The face does show today's mood (a sad or angry face is
 * readable from across the room), so Profil > Privacy has "Calm face on the widget" ([widgetFace], T34).
 * Tapping it opens the app.
 */
class MoodWidgetProvider : AppWidgetProvider() {
    // The first widget placed / the last one removed: the midnight refresh only runs while a widget exists (T35).
    override fun onEnabled(context: Context) = WidgetMidnight.schedule(context.applicationContext)

    override fun onDisabled(context: Context) = WidgetMidnight.cancel(context.applicationContext)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetMidnight.ACTION) return super.onReceive(context, intent)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                MoodWidget.update(context.applicationContext)
            } finally {
                WidgetMidnight.sync(context.applicationContext) // tomorrow's, if a widget is still there
                pending.finish()
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                MoodWidget.update(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * The face the widget draws. Not saved yet: a sleepy face that waits for you (the status line says so anyway).
 * Saved: today's face, or a calm one when the user asked for it, so the home screen never shows how the day went.
 */
internal fun widgetFace(today: OrbPoint?, calm: Boolean): OrbPoint = when {
    today == null -> OrbPoint(Mood.TIRED.ax, Mood.TIRED.ay)
    calm -> OrbPoint(Mood.CALM.ax, Mood.CALM.ay)
    else -> today
}

/** Local minute just after midnight when the widget switches from "saved today" to "how do you feel?" (T35). */
const val WIDGET_REFRESH_MINUTE = 1

/** The next refresh: 00:01 tomorrow (or today, just after midnight, if it is not 00:01 yet). */
internal fun nextWidgetRefresh(now: ZonedDateTime): ZonedDateTime = nextTrigger(now, 0, WIDGET_REFRESH_MINUTE)

/**
 * One inexact alarm just after local midnight that redraws the widget (T35, R10). Before this the widget kept saying
 * "saved today" until Android's own refresh, at least 30 minutes and much later if the phone slept. Same machinery as
 * the reminder (T30): inexact, no permission, set again after reboot, update and clock changes.
 */
object WidgetMidnight {
    const val ACTION = "cz.nalada.app.action.WIDGET_MIDNIGHT"
    private const val REQUEST_CODE = 7002

    private fun pendingIntent(ctx: Context, flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        ctx, REQUEST_CODE, Intent(ctx, MoodWidgetProvider::class.java).setAction(ACTION), PendingIntent.FLAG_IMMUTABLE or flags,
    )

    fun sync(ctx: Context) = if (MoodWidget.placed(ctx)) schedule(ctx) else cancel(ctx)

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(ctx, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextWidgetRefresh(ZonedDateTime.now()).toInstant().toEpochMilli(), pi)
    }

    fun cancel(ctx: Context) {
        val pi = pendingIntent(ctx, PendingIntent.FLAG_NO_CREATE) ?: return
        ctx.getSystemService(AlarmManager::class.java)?.cancel(pi)
        pi.cancel()
    }
}

object MoodWidget {
    private const val BITMAP_PX = 320

    fun placed(ctx: Context): Boolean =
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, MoodWidgetProvider::class.java)).isNotEmpty()

    /** Whether the launcher lets an app offer its widget (T42). False on errors: then the offer is simply not made. */
    fun pinSupported(ctx: Context): Boolean =
        runCatching { AppWidgetManager.getInstance(ctx).isRequestPinAppWidgetSupported }.getOrDefault(false)

    /**
     * Opens the launcher's own "add widget" dialog. False if the launcher refused or threw (some do): the caller then
     * explains how to add it by hand. When placed, [MoodWidgetProvider.onEnabled] schedules the midnight refresh.
     */
    fun requestPin(ctx: Context): Boolean = runCatching {
        AppWidgetManager.getInstance(ctx).requestPinAppWidget(ComponentName(ctx, MoodWidgetProvider::class.java), null, null)
    }.getOrDefault(false)

    /**
     * Redraws every placed widget. Cheap no-op when none is placed. Safe to call from any coroutine, and it never
     * throws (T35, R9): a full disk or a launcher hiccup must not crash the app, least of all in the background.
     */
    suspend fun update(ctx: Context) {
        withContext(Dispatchers.Default) { runCatching { draw(ctx) } }
    }

    private suspend fun draw(ctx: Context) {
        val manager = AppWidgetManager.getInstance(ctx)
        val ids = manager.getAppWidgetIds(ComponentName(ctx, MoodWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val dao = NaladaDb.get(ctx).moods()
        val today = dao.getDay(LocalDate.now().toString())
        val settings = CompanionPrefs.load(ctx)
        val look = MascotLook.of(dao.count(), settings.accessory)
        val point = widgetFace(today?.point(), PrivacyPrefs.calmWidget(ctx))
        val loc = LanguagePrefs.localized(ctx)

        val views = RemoteViews(ctx.packageName, R.layout.widget_mood).apply {
            setImageViewBitmap(R.id.widget_mascot, renderMascot(point, look))
            setContentDescription(R.id.widget_mascot, settings.name)
            setTextViewText(R.id.widget_name, settings.name)
            setTextViewText(R.id.widget_status, loc.getString(if (today != null) R.string.widget_saved else R.string.widget_prompt))
            // resumes the app as it was (T32), instead of restarting it
            setOnClickPendingIntent(R.id.widget_root, ctx.openAppPendingIntent(OPEN_APP_FROM_WIDGET))
        }
        manager.updateAppWidget(ids, views)
    }

    /** Draws the still companion into a bitmap with the same code as the in-app [Mascot]. */
    fun renderMascot(point: OrbPoint, look: MascotLook, px: Int = BITMAP_PX): Bitmap {
        val image = ImageBitmap(px, px)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(px.toFloat(), px.toFloat())) {
            drawMascot(point, look)
        }
        return image.asAndroidBitmap()
    }
}

package cz.nalada.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
 * Privacy: it never shows a mood name, the note or the tags - only the face and "saved today" / "how do you feel?".
 * Tapping it opens the app.
 */
class MoodWidgetProvider : AppWidgetProvider() {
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

object MoodWidget {
    private const val BITMAP_PX = 320

    /** Redraws every placed widget. Cheap no-op when none is placed. Safe to call from any coroutine. */
    suspend fun update(ctx: Context) = withContext(Dispatchers.Default) {
        val manager = AppWidgetManager.getInstance(ctx)
        val ids = manager.getAppWidgetIds(ComponentName(ctx, MoodWidgetProvider::class.java))
        if (ids.isEmpty()) return@withContext
        val dao = NaladaDb.get(ctx).moods()
        val today = dao.getDay(LocalDate.now().toString())
        val settings = CompanionPrefs.load(ctx)
        val look = MascotLook.of(dao.count(), settings.accessory)
        // not saved yet: a sleepy face that waits for you
        val point = today?.point() ?: OrbPoint(Mood.TIRED.ax, Mood.TIRED.ay)
        val loc = LanguagePrefs.localized(ctx)

        val views = RemoteViews(ctx.packageName, R.layout.widget_mood).apply {
            setImageViewBitmap(R.id.widget_mascot, renderMascot(point, look))
            setContentDescription(R.id.widget_mascot, settings.name)
            setTextViewText(R.id.widget_name, settings.name)
            setTextViewText(R.id.widget_status, loc.getString(if (today != null) R.string.widget_saved else R.string.widget_prompt))
            val open = PendingIntent.getActivity(
                ctx, 1,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            setOnClickPendingIntent(R.id.widget_root, open)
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

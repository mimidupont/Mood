package cz.nalada.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Horizontal distance between two consecutive days in the sky, in dp at zoom 1. */
const val STAR_STEP_DP = 52f
const val MIN_ZOOM = 0.6f
const val MAX_ZOOM = 3f

/** Screen position of a world point = world * scale + offset. */
data class Camera(val scale: Float, val ox: Float, val oy: Float)

/**
 * One saved orb as a star. World x is time ([wxDp], dp), world y is [yFrac] (0..1 of the sky height).
 * Bigger stars are days with a note or trigger tags ([details]). Stars on consecutive days are linked.
 */
data class Star(
    val entry: MoodEntry,
    val dayIndex: Int,
    val wxDp: Float,
    val yFrac: Float,
    val core: Color,
    val glow: Color,
    val radiusDp: Float,
    val details: Int,
    val linkedToPrevious: Boolean,
)

/** Stable, gentle wave plus a per-date jitter, so every day always lands in the same place in the sky. */
fun yFraction(dayIndex: Int, date: String): Float {
    val h = (date.hashCode() * -1640531535 ushr 8) and 0xFFFF // multiplicative hash of the date string
    val jitter = h / 65535f - 0.5f
    return (0.5f + 0.2f * sin(dayIndex * 0.55f) + 0.28f * jitter).coerceIn(0.12f, 0.80f)
}

fun buildStars(entries: List<MoodEntry>): List<Star> {
    if (entries.isEmpty()) return emptyList()
    val sorted = entries.sortedBy { it.date }
    val first = LocalDate.parse(sorted.first().date)
    val out = ArrayList<Star>(sorted.size)
    for (e in sorted) {
        val d = ChronoUnit.DAYS.between(first, LocalDate.parse(e.date)).toInt()
        val details = e.triggerSet().size + if (e.note.isNotBlank()) 1 else 0
        out += Star(
            entry = e,
            dayIndex = d,
            wxDp = d * STAR_STEP_DP,
            yFrac = yFraction(d, e.date),
            core = lerp(dominantMood(e).color, Color.White, 0.35f),
            glow = MoodBlend.blendedColor(e.point()),
            radiusDp = 4.5f + min(details, 4) * 0.9f,
            details = details,
            linkedToPrevious = out.lastOrNull()?.let { it.dayIndex == d - 1 } == true,
        )
    }
    return out
}

data class MonthMarker(val month: YearMonth, val wxDp: Float)

/** One marker per calendar month between the first and last star, placed where that month starts. */
fun monthMarkers(stars: List<Star>): List<MonthMarker> {
    if (stars.isEmpty()) return emptyList()
    val first = LocalDate.parse(stars.first().entry.date)
    val lastMonth = YearMonth.from(LocalDate.parse(stars.last().entry.date))
    val out = mutableListOf<MonthMarker>()
    var ym = YearMonth.from(first)
    while (ym <= lastMonth) {
        val days = ChronoUnit.DAYS.between(first, ym.atDay(1)).coerceAtLeast(0)
        out += MonthMarker(ym, days * STAR_STEP_DP)
        ym = ym.plusMonths(1)
    }
    return out
}

/**
 * Keeps zoom within limits and the view over the stars: the screen centre may travel from a little before the first
 * star to a little after the last one. [minX] / [maxX] are the first and last star's world x in px (at scale 1).
 */
fun clampCamera(c: Camera, w: Float, h: Float, minX: Float, maxX: Float): Camera {
    val s = c.scale.coerceIn(MIN_ZOOM, MAX_ZOOM)
    val margin = w * 0.35f
    val ox = c.ox.coerceIn(w / 2f - maxX * s - margin, w / 2f - minX * s + margin)
    val oy = if (s >= 1f) c.oy.coerceIn(h * (1f - s), 0f) else h * (1f - s) / 2f
    return Camera(s, ox, oy)
}

/**
 * Planetarium dome. The camera still works on a flat strip (x = time), and this projection wraps that strip around a
 * celestial pole that sits below the screen: lines of equal height become concentric arcs, so stars rise on the left,
 * culminate in the middle and set on the right, and dragging turns the whole sky like a planetarium projector.
 *
 * The vertical centre line is left unchanged ([project] of (w/2, y) is (w/2, y)), so centring a star on the flat strip
 * also centres it on the dome. Arc length at [REF_HEIGHT] equals the flat distance, so stars keep their spacing there.
 */
class DomeProjection(val w: Float, val h: Float) {
    val cx = w / 2f
    /** Screen y of the celestial pole, [POLE_BELOW] screen widths under the bottom edge. Larger = flatter arcs. */
    val poleY = h + w * POLE_BELOW
    private val refR = poleY - h * REF_HEIGHT

    /** Rotation angle (radians, 0 = on the meridian) of a flat x. */
    fun angle(fx: Float): Float = (fx - cx) / refR

    /** Distance from the pole of a flat y. */
    fun radius(fy: Float): Float = poleY - fy

    fun project(fx: Float, fy: Float): Offset {
        val a = angle(fx)
        val r = radius(fy)
        return Offset(cx + r * sin(a), poleY - r * cos(a))
    }

    fun project(p: Offset): Offset = project(p.x, p.y)

    /** Inverse of [project] for points above the pole (everything on screen). */
    fun unproject(p: Offset): Offset {
        val dx = p.x - cx
        val dy = poleY - p.y
        return Offset(cx + atan2(dx, dy) * refR, poleY - hypot(dx, dy))
    }

    /** True when a flat point lands on the visible half of the dome (not behind the pole, not past the sides). */
    fun isFront(fx: Float, fy: Float): Boolean = abs(angle(fx)) < MAX_ANGLE && radius(fy) > 0f

    /** 1 on most of the dome, fading to 0 as a point turns toward the back ([MAX_ANGLE]), so nothing pops in or out. */
    fun edgeFade(fx: Float, limit: Float = MAX_ANGLE): Float = ((limit - abs(angle(fx))) / FADE).coerceIn(0f, 1f)

    companion object {
        const val REF_HEIGHT = 0.45f
        const val POLE_BELOW = 0.55f
        const val MAX_ANGLE = 1.2f
        const val FADE = 0.3f
    }
}

package cz.nalada.app

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import kotlin.math.exp
import kotlin.math.hypot

/** A point on the orb in normalized coordinates: (0,0) top-left, (1,1) bottom-right, circle centered at (0.5,0.5). */
data class OrbPoint(val x: Float, val y: Float) {
    /** Keeps the point inside the orb's circle (radius 0.5). */
    fun clampedToCircle(): OrbPoint {
        val dx = x - 0.5f
        val dy = y - 0.5f
        val d = hypot(dx, dy)
        return if (d <= 0.5f) this else OrbPoint(0.5f + dx * 0.5f / d, 0.5f + dy * 0.5f / d)
    }
}

/** Each mood has an anchor position on the orb; the gradient is painted around these anchors. */
enum class Mood(
    @StringRes val label: Int,
    @StringRes val phrase: Int,
    val color: Color,
    val ax: Float,
    val ay: Float,
) {
    JOY(R.string.mood_joy, R.string.phrase_joy, Color(0xFFF7C85F), 0.50f, 0.20f),
    CALM(R.string.mood_calm, R.string.phrase_calm, Color(0xFF7BD0CE), 0.76f, 0.35f),
    TIRED(R.string.mood_tired, R.string.phrase_tired, Color(0xFFA3ADBB), 0.76f, 0.65f),
    SAD(R.string.mood_sad, R.string.phrase_sad, Color(0xFF7F9AFB), 0.50f, 0.80f),
    ANXIOUS(R.string.mood_anxious, R.string.phrase_anxious, Color(0xFFB08BE9), 0.24f, 0.65f),
    ANGRY(R.string.mood_angry, R.string.phrase_angry, Color(0xFFEE7F6E), 0.24f, 0.35f),
}

data class MoodShare(val mood: Mood, val percent: Int)

object MoodBlend {
    private const val SPREAD = 0.05f

    /**
     * Weight of every mood at [p], in [Mood.entries] order, summing to 1. [sharpness] > 1 makes regions tighter.
     * Unlike [top3] this keeps all six moods and is not rounded, so tiny moves of the orb change it a little.
     */
    fun weights(p: OrbPoint, sharpness: Float = 1f): FloatArray {
        val raw = FloatArray(Mood.entries.size) { i ->
            val m = Mood.entries[i]
            val dx = p.x - m.ax
            val dy = p.y - m.ay
            exp(-(dx * dx + dy * dy) * sharpness / SPREAD)
        }
        val sum = raw.sum()
        return FloatArray(raw.size) { raw[it] / sum }
    }

    /** Colour of the whole mix at [p]: every mood's colour weighted by [weights]. */
    fun blendedColor(p: OrbPoint): Color {
        val w = weights(p)
        var r = 0f; var g = 0f; var b = 0f
        Mood.entries.forEachIndexed { i, m -> r += w[i] * m.color.red; g += w[i] * m.color.green; b += w[i] * m.color.blue }
        return Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
    }

    /** Top 3 moods at [p] with integer percentages that sum to exactly 100, strongest first. */
    fun top3(p: OrbPoint): List<MoodShare> {
        val weighted = Mood.entries.map { m ->
            val dx = p.x - m.ax
            val dy = p.y - m.ay
            m to exp(-(dx * dx + dy * dy) / SPREAD)
        }.sortedByDescending { it.second }.take(3)
        val sum = weighted.sumOf { it.second.toDouble() }
        val pct = weighted.map { (it.second / sum * 100).toInt() }.toMutableList()
        pct[0] += 100 - pct.sum() // fix rounding drift on the dominant mood
        return weighted.mapIndexed { i, (m, _) -> MoodShare(m, pct[i]) }
    }
}

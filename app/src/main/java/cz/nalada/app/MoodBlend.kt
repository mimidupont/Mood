package cz.nalada.app

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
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

// ---- Granularity: intensity (distance from the centre) and named shades (blends of two neighbouring moods) ----

/**
 * How strongly a feeling is felt, read from the distance to the orb's centre: the centre is a mild, mixed day, the rim is
 * intense. The mood anchors sit at 0.6, so a mood's own spot reads as moderate. No data change: x/y are already stored.
 */
enum class Intensity(@StringRes val label: Int, val dots: Int) {
    MILD(R.string.intensity_mild, 1),
    MODERATE(R.string.intensity_moderate, 2),
    STRONG(R.string.intensity_strong, 3);

    companion object {
        const val MODERATE_FROM = 0.4f
        const val STRONG_FROM = 0.75f

        /** 0 at the centre, 1 on the rim. */
        fun amount(p: OrbPoint): Float = (hypot(p.x - 0.5f, p.y - 0.5f) / 0.5f).coerceIn(0f, 1f)

        fun of(p: OrbPoint): Intensity = amount(p).let {
            when {
                it < MODERATE_FROM -> MILD
                it < STRONG_FROM -> MODERATE
                else -> STRONG
            }
        }
    }
}

/**
 * A named spot on the orb, by its angle around the centre: the six moods, the six blends of two NEIGHBOURING moods
 * (they sit 60 deg apart around the orb in [Mood.entries] order, JOY-CALM-TIRED-SAD-ANXIOUS-ANGRY-JOY), and an even mix
 * at the centre. Angles keep every slice the same width all the way to the rim.
 * Order matters: blend i joins mood i and mood i+1.
 */
/**
 * The sad, anxious and angry family, including their blends with each other and with tiredness-into-sadness.
 * "Zápal" (ANGRY_JOY) is not in it. A strong one of these lights up "Pro tebe" on Dnes for that day (T13).
 */
val DIFFICULT_SHADES = setOf(Shade.SAD, Shade.ANXIOUS, Shade.ANGRY, Shade.TIRED_SAD, Shade.SAD_ANXIOUS, Shade.ANXIOUS_ANGRY)

fun isStrongDifficult(p: OrbPoint): Boolean = Intensity.of(p) == Intensity.STRONG && Shade.of(p) in DIFFICULT_SHADES

enum class Shade(@StringRes val label: Int) {
    JOY(R.string.mood_joy), CALM(R.string.mood_calm), TIRED(R.string.mood_tired),
    SAD(R.string.mood_sad), ANXIOUS(R.string.mood_anxious), ANGRY(R.string.mood_angry),
    JOY_CALM(R.string.shade_joy_calm), CALM_TIRED(R.string.shade_calm_tired), TIRED_SAD(R.string.shade_tired_sad),
    SAD_ANXIOUS(R.string.shade_sad_anxious), ANXIOUS_ANGRY(R.string.shade_anxious_angry), ANGRY_JOY(R.string.shade_angry_joy),
    MIXED(R.string.shade_mixed);

    companion object {
        /** Half-width (degrees) of a pure mood's slice around its anchor. The moods sit 60 deg apart, so 15 gives
         *  12 equal 30 deg slices: each mood, then the blend with its neighbour. Raise it for wider pure moods. */
        const val PURE_HALF_DEG = 15f
        /** Closer to the centre than this ([Intensity.amount]) is an even mix of everything. */
        const val MIXED_BELOW = 0.18f

        /** Angle around the orb's centre in degrees, counter-clockwise from the right (screen y points down). */
        fun angleOf(x: Float, y: Float): Float = Math.toDegrees(atan2(-(y - 0.5f), x - 0.5f).toDouble()).toFloat()

        private fun angularDistance(a: Float, b: Float): Float {
            val d = abs(a - b) % 360f
            return if (d > 180f) 360f - d else d
        }

        fun of(p: OrbPoint): Shade {
            if (Intensity.amount(p) < MIXED_BELOW) return MIXED
            val a = angleOf(p.x, p.y)
            val d = Mood.entries.map { angularDistance(a, angleOf(it.ax, it.ay)) }
            val i = d.indices.minBy { d[it] }
            if (d[i] <= PURE_HALF_DEG) return entries[i]
            val n = Mood.entries.size
            val prev = (i + n - 1) % n
            val next = (i + 1) % n
            val j = if (d[prev] < d[next]) prev else next
            val first = if ((i + 1) % n == j) i else j // blend i joins mood i and mood i+1 around the ring
            return entries[n + first]
        }
    }
}

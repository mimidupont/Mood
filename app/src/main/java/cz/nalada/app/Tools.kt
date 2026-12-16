package cz.nalada.app

import androidx.annotation.StringRes

/** What the orb does during a step of a 60-second tool. */
enum class StepKind { BREATHE_IN, BREATHE_OUT, HOLD, SQUEEZE, RELEASE, SHAKE, NOTICE }

data class ToolStep(@StringRes val text: Int, val seconds: Int, val kind: StepKind)

/**
 * Short, offline exercises, each exactly 60 seconds, picked by the current shade (and any of them can be chosen).
 * Plain coping skills (paced breathing, grounding, muscle release, stretching, savouring), not therapy.
 */
enum class Tool(@StringRes val title: Int, @StringRes val intro: Int, val steps: List<ToolStep>) {
    /** Slow breathing: a longer out-breath (4 in, 6 out) calms the body. */
    BREATHE(
        R.string.tool_breathe, R.string.tool_breathe_intro,
        List(6) { listOf(ToolStep(R.string.step_in, 4, StepKind.BREATHE_IN), ToolStep(R.string.step_out, 6, StepKind.BREATHE_OUT)) }.flatten(),
    ),

    /** Tense and release, then shake the energy out. */
    SHAKE(
        R.string.tool_shake, R.string.tool_shake_intro,
        List(3) { listOf(ToolStep(R.string.step_squeeze, 5, StepKind.SQUEEZE), ToolStep(R.string.step_release, 5, StepKind.RELEASE)) }.flatten() +
            ToolStep(R.string.step_shake_hands, 15, StepKind.SHAKE) +
            ToolStep(R.string.step_three_outbreaths, 15, StepKind.BREATHE_OUT),
    ),

    /** 5-4-3-2-1 grounding: back to the here and now through the senses. */
    GROUND(
        R.string.tool_ground, R.string.tool_ground_intro,
        listOf(
            ToolStep(R.string.step_see5, 14, StepKind.NOTICE),
            ToolStep(R.string.step_touch4, 13, StepKind.NOTICE),
            ToolStep(R.string.step_hear3, 12, StepKind.NOTICE),
            ToolStep(R.string.step_smell2, 11, StepKind.NOTICE),
            ToolStep(R.string.step_kind1, 10, StepKind.NOTICE),
        ),
    ),

    /** Gentle stretch to wake a tired body or let a calm one settle. */
    STRETCH(
        R.string.tool_stretch, R.string.tool_stretch_intro,
        listOf(
            ToolStep(R.string.step_shoulders, 10, StepKind.SQUEEZE),
            ToolStep(R.string.step_head_left, 8, StepKind.HOLD),
            ToolStep(R.string.step_head_right, 8, StepKind.HOLD),
            ToolStep(R.string.step_reach_up, 12, StepKind.BREATHE_IN),
            ToolStep(R.string.step_arms_down, 8, StepKind.BREATHE_OUT),
            ToolStep(R.string.step_shake_legs, 8, StepKind.SHAKE),
            ToolStep(R.string.step_one_breath, 6, StepKind.NOTICE),
        ),
    ),

    /** Savouring: stay with a good moment, then (optionally) keep it in today's note. */
    SAVOR(
        R.string.tool_savor, R.string.tool_savor_intro,
        listOf(
            ToolStep(R.string.step_recall, 20, StepKind.NOTICE),
            ToolStep(R.string.step_body, 20, StepKind.BREATHE_IN),
            ToolStep(R.string.step_smile, 20, StepKind.NOTICE),
        ),
    );

    val totalSeconds: Int get() = steps.sumOf { it.seconds }

    /** The step running at [elapsedMs] and how far into it we are (0..1); null once the minute is over. */
    fun stepAt(elapsedMs: Long): Pair<Int, Float>? {
        var start = 0L
        steps.forEachIndexed { i, st ->
            val end = start + st.seconds * 1000L
            if (elapsedMs < end) return i to ((elapsedMs - start).toFloat() / (end - start)).coerceIn(0f, 1f)
            start = end
        }
        return null
    }

    companion object {
        fun forShade(s: Shade): Tool = when (s) {
            Shade.JOY, Shade.JOY_CALM -> SAVOR
            Shade.CALM, Shade.CALM_TIRED, Shade.TIRED -> STRETCH
            Shade.TIRED_SAD, Shade.SAD, Shade.SAD_ANXIOUS -> GROUND
            Shade.ANXIOUS, Shade.MIXED -> BREATHE
            Shade.ANXIOUS_ANGRY, Shade.ANGRY, Shade.ANGRY_JOY -> SHAKE
        }
    }
}

/** Orb size (0..1 of the maximum) for a step kind at [progress] 0..1 of the step; [t] is seconds, for the wiggle. */
fun orbScale(kind: StepKind, progress: Float, t: Float): Float {
    val ease = progress * progress * (3f - 2f * progress) // smoothstep: gentle at both ends
    return when (kind) {
        StepKind.BREATHE_IN -> 0.55f + 0.45f * ease
        StepKind.BREATHE_OUT -> 1f - 0.45f * ease
        StepKind.HOLD -> 0.8f
        StepKind.SQUEEZE -> 0.8f - 0.3f * minOf(1f, progress * 4f) // tightens fast, then holds
        StepKind.RELEASE -> 0.5f + 0.35f * minOf(1f, progress * 2f)
        StepKind.SHAKE -> 0.8f + 0.04f * kotlin.math.sin(t * 18f)
        StepKind.NOTICE -> 0.78f + 0.04f * kotlin.math.sin(t * 1.6f)
    }
}

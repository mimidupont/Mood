package cz.nalada.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** How far the breathing glow reaches, relative to the orb (1.20 x 1.05 breathing, plus a hair). Lay out with this much room. */
const val ORB_GLOW = 1.28f

/**
 * Multicolor orb. Press or drag anywhere on it to pick a mood; [onPointChange] gets a normalized point
 * that is always inside the circle.
 */
@Composable
fun OrbPicker(
    point: OrbPoint,
    onPointChange: (OrbPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latest by rememberUpdatedState(onPointChange)
    val dominant = MoodBlend.top3(point).first().mood
    val description = stringResource(R.string.orb_description)
    // TalkBack users cannot drag: they get the current mood as state and one custom action per mood.
    val moodLabels = Mood.entries.map { stringResource(it.label) }
    val shadeName = stringResource(Shade.of(point).label)
    val intensityName = stringResource(Intensity.of(point).label)
    val state = "$shadeName, $intensityName. ${moodLabels[dominant.ordinal]} ${MoodBlend.top3(point).first().percent} %"
    val actions = Mood.entries.mapIndexed { i, m ->
        CustomAccessibilityAction(moodLabels[i]) { latest(OrbPoint(m.ax, m.ay)); true }
    }
    val halo by animateColorAsState(dominant.color, tween(400), label = "halo")
    // Faint intensity rings (mild | moderate | strong) fade in only while the finger is on the orb,
    // so the gradient stays clean the rest of the time.
    var dragging by remember { mutableStateOf(false) }
    val ringAlpha by animateFloatAsState(if (dragging) 1f else 0f, tween(if (dragging) 250 else 700), label = "rings")
    val breathing = rememberInfiniteTransition(label = "breathing")
    val breathe by breathing.animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = description
                stateDescription = state
                customActions = actions
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    fun emit(o: Offset) =
                        latest(OrbPoint(o.x / size.width, o.y / size.height).clampedToCircle())

                    val down = awaitFirstDown()
                    dragging = true
                    emit(down.position)
                    down.consume()
                    try {
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach {
                                if (it.pressed) {
                                    emit(it.position)
                                    it.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        dragging = false // also when the gesture is cancelled
                    }
                }
            },
    ) {
        val r = size.minDimension / 2f
        drawCircle(halo.copy(alpha = 0.20f), radius = r * 1.10f * breathe, center = center)
        drawCircle(halo.copy(alpha = 0.10f), radius = r * 1.20f * breathe, center = center)
        val reach = size.minDimension * 0.52f
        val circle = Path().apply { addOval(Rect(center, size.minDimension / 2f)) }
        clipPath(circle) {
            drawRect(Color(0xFFEEEAF8))
            Mood.entries.forEach { m ->
                val c = Offset(m.ax * size.width, m.ay * size.height)
                drawCircle(
                    brush = Brush.radialGradient(listOf(m.color, m.color.copy(alpha = 0f)), center = c, radius = reach),
                    radius = reach,
                    center = c,
                )
            }
            // soft gloss, like a bubble
            val g = Offset(size.width * 0.34f, size.height * 0.26f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0f)), center = g, radius = size.minDimension * 0.42f),
                radius = size.minDimension * 0.42f,
                center = g,
            )
        }
        if (ringAlpha > 0.01f) {
            for (f in listOf(Intensity.MODERATE_FROM, Intensity.STRONG_FROM)) {
                drawCircle(Color.White.copy(alpha = 0.45f * ringAlpha), radius = r * f, center = center, style = Stroke(width = 1.5.dp.toPx()))
            }
        }
        drawCircle(Color.White.copy(alpha = 0.85f), radius = r, center = center, style = Stroke(width = 3.dp.toPx()))
        val knob = Offset(point.x * size.width, point.y * size.height)
        drawCircle(Color.White, radius = 17.dp.toPx(), center = knob)
        drawCircle(dominant.color, radius = 13.dp.toPx(), center = knob)
    }
}

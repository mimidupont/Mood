package cz.nalada.app

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private val FaceInk = Color(0xFF2B2550)
private val BlushPink = Color(0xFFFF8FAF)
private val BlushRed = Color(0xFFE5604D)
private val DropBlue = Color(0xFF8FC7FF)

/**
 * How strongly the face reacts to the orb: 1 = the same mix as the pills (a mood's own anchor gives about 70 % of
 * that mood). Raise it (for example 1.5) for clearer, more distinct faces; lower it for more neutral ones.
 */
private const val FACE_SHARPNESS = 1f

/**
 * How quickly the body movement follows a new mood, in seconds (time constant). Larger = softer, lazier changes.
 * The face itself follows the orb's spring; the movement eases in on top of that.
 */
private const val MOTION_EASE_S = 0.6f

private const val TAU = 2f * PI.toFloat()

/**
 * The mascot follows the orb's exact position: its face AND the way it moves are blended over all six moods
 * (joy hops, calm breathes slowly, tiredness sinks and sways, sadness hangs low, worry trembles softly, anger puffs up).
 */
@Composable
fun Mascot(point: OrbPoint, modifier: Modifier = Modifier, look: MascotLook = LocalMascotLook.current) {
    val ctx = LocalContext.current
    // Spring-smoothed position: fast drags still glide instead of jumping. Slightly under-critical for a soft settle.
    val glide = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)
    val ax = animateFloatAsState(point.x, glide, label = "mascotX")
    val ay = animateFloatAsState(point.y, glide, label = "mascotY")
    // Respect "remove animations" in the phone's accessibility settings: the mascot then holds a calm still pose.
    val motionOn = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val anim = remember { MascotAnim() }
    if (motionOn) {
        LaunchedEffect(anim) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                // Clamp the step so a long pause (app in background) does not make the animation jump.
                val dt = ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                val p = OrbPoint(ax.value, ay.value)
                anim.step(dt, motionOf(MoodBlend.weights(p, FACE_SHARPNESS)).withIntensity(Intensity.amount(p)))
            }
        }
    }
    // State is read inside the draw block, so animation frames only redraw; they do not recompose.
    Canvas(modifier.aspectRatio(1f).clearAndSetSemantics { }) {
        drawMascot(OrbPoint(ax.value, ay.value), look, anim.motion, anim.phase, anim.fast, anim.eyeOpen)
    }
}

/** Fixed expression, for places without an orb (welcome screen, empty states). */
@Composable
fun Mascot(mood: Mood, modifier: Modifier = Modifier, look: MascotLook = LocalMascotLook.current) =
    Mascot(OrbPoint(mood.ax, mood.ay), modifier, look)

/**
 * Draws the companion into the top-left square of this scope (side = the smaller dimension). Used by the animated
 * [Mascot] and, with the still defaults, outside of composition (home-screen widget, shared month image).
 */
internal fun DrawScope.drawMascot(
    point: OrbPoint,
    look: MascotLook,
    motion: Motion = Motion.Still,
    phase: Float = 0f,
    fast: Float = 0f,
    eyeOpen: Float = 1f,
) {
    val face = blendFace(MoodBlend.weights(point, FACE_SHARPNESS))
    val s = size.minDimension
    val m = motion
    val wave = sin(phase)
    // soft tremble: two slow-beating sines instead of random noise, so it shivers without jittering
    val tx = m.tremble * s * (sin(fast * 1.0f) * 0.6f + sin(fast * 1.37f + 1f) * 0.4f)
    val ty = m.tremble * s * 0.5f * sin(fast * 1.21f + 2f)
    val feet = Offset(s * 0.5f, s * 0.97f)
    translate(left = tx, top = (m.sink - m.bob * wave) * s + ty) {
        // body leans gently around its feet, at half the bob speed so it reads as a rocking, not a wobble
        rotate(m.sway * sin(phase * 0.5f), pivot = feet) {
            // squash and stretch: taller on the way up, wider on the way down; anger adds a steady puff
            val stretch = m.breathe * wave
            scale(scaleX = 1f + m.puff - stretch * 0.6f, scaleY = 1f + m.puff * 0.5f + stretch, pivot = feet) {
                drawPlant(s, look.growth, face.droop, wiggle = m.leafWiggle * sin(phase + 0.9f), body = face.body)
                val bodyCenter = Offset(s * 0.5f, s * 0.57f)
                drawCircle(face.body, radius = s * 0.40f, center = bodyCenter)
                val hl = Offset(s * 0.38f, s * 0.42f)
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center = hl, radius = s * 0.28f),
                    radius = s * 0.28f, center = hl,
                )
                drawAccessoryUnderFace(look.accessory, s)
                drawFace(face, s, eyeOpen = eyeOpen)
                drawAccessoryOverFace(look.accessory, s)
            }
        }
    }
}

// ---- Motion model: like the face, every movement is a number blended over the six moods ---------------

/** How one pure mood moves. Lengths are fractions of the mascot size, angles in degrees, speeds in cycles/second. */
internal class Motion(
    val speed: Float,       // breathing / bobbing rhythm
    val bob: Float,         // up-down travel
    val breathe: Float,     // squash and stretch
    val sway: Float,        // rocking angle
    val sink: Float,        // resting lower (heavy moods)
    val tremble: Float,     // soft shiver
    val puff: Float,        // steady inflation
    val leafWiggle: Float,  // sprout leaves flutter (degrees)
    val blinkEvery: Float,  // seconds between blinks
    val blinkLen: Float,    // seconds a blink takes
) {
    companion object {
        /** Neutral starting point and the still pose used when animations are off. */
        val Still = Motion(0.3f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 4f, 0.2f)
    }
}

internal fun motionOf(m: Mood) = when (m) {
    Mood.JOY -> Motion(speed = 0.95f, bob = 0.030f, breathe = 0.035f, sway = 3.0f, sink = 0f, tremble = 0f, puff = 0f, leafWiggle = 9f, blinkEvery = 3.2f, blinkLen = 0.16f)
    Mood.CALM -> Motion(speed = 0.28f, bob = 0.012f, breathe = 0.030f, sway = 2.5f, sink = 0f, tremble = 0f, puff = 0f, leafWiggle = 4f, blinkEvery = 4.5f, blinkLen = 0.22f)
    Mood.TIRED -> Motion(speed = 0.20f, bob = 0.008f, breathe = 0.020f, sway = 4.0f, sink = 0.020f, tremble = 0f, puff = 0f, leafWiggle = 1.5f, blinkEvery = 5.5f, blinkLen = 0.45f)
    Mood.SAD -> Motion(speed = 0.24f, bob = 0.008f, breathe = 0.015f, sway = 1.5f, sink = 0.025f, tremble = 0f, puff = 0f, leafWiggle = 1f, blinkEvery = 4.0f, blinkLen = 0.30f)
    Mood.ANXIOUS -> Motion(speed = 0.70f, bob = 0.006f, breathe = 0.012f, sway = 1.0f, sink = 0.005f, tremble = 0.006f, puff = 0f, leafWiggle = 5f, blinkEvery = 2.2f, blinkLen = 0.12f)
    Mood.ANGRY -> Motion(speed = 0.55f, bob = 0.005f, breathe = 0.020f, sway = 0.8f, sink = 0f, tremble = 0.002f, puff = 0.03f, leafWiggle = 2f, blinkEvery = 3.5f, blinkLen = 0.14f)
}

/** Weighted average of every mood's motion, using the same weights as the face. */
internal fun motionOf(w: FloatArray): Motion {
    val ms = Mood.entries.map { motionOf(it) }
    fun avg(f: (Motion) -> Float) = ms.indices.fold(0f) { acc, i -> acc + w[i] * f(ms[i]) }
    return Motion(
        avg { it.speed }, avg { it.bob }, avg { it.breathe }, avg { it.sway }, avg { it.sink },
        avg { it.tremble }, avg { it.puff }, avg { it.leafWiggle }, avg { it.blinkEvery }, avg { it.blinkLen },
    )
}

/**
 * Intensity (0 = orb centre, 1 = rim) scales how much the mascot moves: quiet and small near the centre, livelier at
 * the rim. A mood's own anchor (0.6) is left almost exactly as tuned in [motionOf].
 */
internal fun Motion.withIntensity(amount: Float): Motion {
    val k = 0.46f + 0.9f * amount.coerceIn(0f, 1f)
    val pace = 0.85f + 0.25f * amount.coerceIn(0f, 1f)
    return Motion(speed * pace, bob * k, breathe * k, sway * k, sink * k, tremble * k, puff * k, leafWiggle * k, blinkEvery, blinkLen)
}

/** Eases every motion value toward [target] with time constant [tau] seconds (frame-rate independent). */
internal fun Motion.easeToward(target: Motion, dt: Float, tau: Float = MOTION_EASE_S): Motion {
    val k = 1f - exp(-dt / tau)
    fun e(a: Float, b: Float) = a + (b - a) * k
    return Motion(
        e(speed, target.speed), e(bob, target.bob), e(breathe, target.breathe), e(sway, target.sway), e(sink, target.sink),
        e(tremble, target.tremble), e(puff, target.puff), e(leafWiggle, target.leafWiggle),
        e(blinkEvery, target.blinkEvery), e(blinkLen, target.blinkLen),
    )
}

/** Smooth blink curve: 1 = open, dips to 0 and back over [len] seconds, eased at both ends. */
internal fun blinkOpenness(t: Float, len: Float): Float {
    if (t < 0f || t >= len) return 1f
    val u = t / len
    val closed = sin(u * PI.toFloat())
    return 1f - closed * closed
}

/**
 * Animation clock. Phases ACCUMULATE (phase += speed * dt) instead of being computed as speed * time, so when the
 * mood changes the rhythm speeds up or slows down smoothly, without the body jumping to a new spot in its cycle.
 */
private class MascotAnim {
    var motion by mutableStateOf(Motion.Still)
    var phase by mutableFloatStateOf(0f)
    var fast by mutableFloatStateOf(0f)
    var eyeOpen by mutableFloatStateOf(1f)
    private var sinceBlink = 0f
    private var blinkT = -1f

    fun step(dt: Float, target: Motion) {
        val m = motion.easeToward(target, dt)
        motion = m
        phase = (phase + TAU * m.speed * dt) % (TAU * 2f) // 2 turns: sway runs at half speed and must not jump either
        // wraps after 100 turns: the tremble multipliers (1, 1.37, 1.21) x 100 are whole turns, so no visible jump
        fast = (fast + TAU * 2.2f * dt) % (TAU * 100f)
        sinceBlink += dt
        if (blinkT < 0f && sinceBlink >= m.blinkEvery) { blinkT = 0f; sinceBlink = 0f }
        if (blinkT >= 0f) {
            blinkT += dt
            eyeOpen = blinkOpenness(blinkT, m.blinkLen)
            if (blinkT >= m.blinkLen) { blinkT = -1f; eyeOpen = 1f }
        }
    }
}

// ---- Face model: every feature is a number, so any mix of moods is just a weighted average ----------

/** Expression of one pure mood. Values are in 0..1 unless noted. */
private class MoodFace(
    val eyeDot: Float,      // 1 = round eye, 0 = curved line eye
    val eyeCurve: Float,    // -1 happy arch, 0 flat, +1 content smile-shaped closed eye
    val eyeHalfWidth: Float,
    val brow: Float,        // 1 = has eyebrows
    val browTilt: Float,    // +1 worried (inner ends up), -1 angry (inner ends down)
    val mouthCurve: Float,  // -1 frown, 0 flat, +1 smile
    val mouthHalfWidth: Float,
    val mouthOpen: Float,   // open smile
    val mouthWave: Float,   // wobbly mouth
    val mouthYawn: Float,   // small round mouth
    val tear: Float,
    val sweat: Float,
    val zzz: Float,
    val droop: Float,       // sprout leaves hang down
    val angry: Float,       // cheeks turn red
)

private fun faceOf(m: Mood) = when (m) {
    Mood.JOY -> MoodFace(0f, -1f, 0.05f, 0f, 0f, 1f, 0.06f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    Mood.CALM -> MoodFace(0f, 1f, 0.05f, 0f, 0f, 0.7f, 0.045f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    Mood.TIRED -> MoodFace(0f, 0.2f, 0.045f, 0f, 0f, 0f, 0.03f, 0f, 0f, 1f, 0f, 0f, 1f, 1f, 0f)
    Mood.SAD -> MoodFace(1f, 0f, 0.05f, 1f, 1f, -1f, 0.055f, 0f, 0f, 0f, 1f, 0f, 0f, 0.7f, 0f)
    Mood.ANXIOUS -> MoodFace(1f, 0f, 0.05f, 1f, 0.9f, 0f, 0.08f, 0f, 1f, 0f, 0f, 1f, 0f, 0.2f, 0f)
    Mood.ANGRY -> MoodFace(1f, 0f, 0.05f, 1f, -1f, -0.7f, 0.04f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f)
}

/** The blended face. Alphas fade features in and out; shape values are averaged only over moods that use them. */
private class Face(
    val body: Color,
    val eyeDot: Float, val eyeCurve: Float, val eyeHalfWidth: Float,
    val browAlpha: Float, val browTilt: Float,
    val mouthStroke: Float, val mouthCurve: Float, val mouthHalfWidth: Float,
    val mouthOpen: Float, val mouthWave: Float, val mouthYawn: Float,
    val tear: Float, val sweat: Float, val zzz: Float, val droop: Float, val angry: Float,
)

private fun blendFace(w: FloatArray): Face {
    var r = 0f; var g = 0f; var b = 0f
    var dot = 0f; var curveW = 0f; var curveN = 0f; var hwN = 0f
    var brow = 0f; var tiltN = 0f
    var strokeW = 0f; var mCurveN = 0f; var mHwN = 0f
    var open = 0f; var wave = 0f; var yawn = 0f
    var tear = 0f; var sweat = 0f; var zzz = 0f; var droop = 0f; var angry = 0f
    Mood.entries.forEachIndexed { i, m ->
        val wi = w[i]
        val f = faceOf(m)
        r += wi * m.color.red; g += wi * m.color.green; b += wi * m.color.blue
        dot += wi * f.eyeDot
        val line = wi * (1f - f.eyeDot)               // weight of line-shaped eyes
        curveW += line; curveN += line * f.eyeCurve; hwN += line * f.eyeHalfWidth
        val bw = wi * f.brow
        brow += bw; tiltN += bw * f.browTilt
        val sw = wi * (1f - f.mouthOpen - f.mouthWave - f.mouthYawn).coerceAtLeast(0f) // weight of a plain line mouth
        strokeW += sw; mCurveN += sw * f.mouthCurve; mHwN += sw * f.mouthHalfWidth
        open += wi * f.mouthOpen; wave += wi * f.mouthWave; yawn += wi * f.mouthYawn
        tear += wi * f.tear; sweat += wi * f.sweat; zzz += wi * f.zzz
        droop += wi * f.droop; angry += wi * f.angry
    }
    return Face(
        body = Color(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f)),
        eyeDot = dot, eyeCurve = if (curveW > 1e-4f) curveN / curveW else 0f, eyeHalfWidth = if (curveW > 1e-4f) hwN / curveW else 0.05f,
        browAlpha = brow, browTilt = if (brow > 1e-4f) tiltN / brow else 0f,
        mouthStroke = strokeW, mouthCurve = if (strokeW > 1e-4f) mCurveN / strokeW else 0f, mouthHalfWidth = if (strokeW > 1e-4f) mHwN / strokeW else 0.045f,
        mouthOpen = open, mouthWave = wave, mouthYawn = yawn,
        tear = tear, sweat = sweat, zzz = zzz, droop = droop, angry = angry,
    )
}

// ---- Drawing -----------------------------------------------------------------------------------------

private val LeafGreen = Color(0xFF8DD6A0)
private val StemGreen = Color(0xFF6DBB86)

/** The sprout on the head, by growth stage. [droop] hangs the leaves (and the flower) for heavy moods. */
private fun DrawScope.drawPlant(s: Float, growth: Growth, droop: Float, wiggle: Float, body: Color) {
    val g = growth.ordinal
    val base = Offset(s * 0.5f, s * 0.21f)
    val topY = s * floatArrayOf(0.15f, 0.12f, 0.095f, 0.075f, 0.075f, 0.075f)[g]
    val top = Offset(s * 0.5f, topY)
    val sag = droop.coerceIn(0f, 1f)
    val leafScale = floatArrayOf(1f, 1.15f, 1.3f, 1.3f, 1.3f, 1.3f)[g]
    // petals take the companion's current colour, softened toward pink, so the flower changes with the mood
    val petal = lerp(Color(0xFFFFB3C7), body, 0.45f)
    // the whole plant sways a little around its base
    rotate(wiggle * 0.35f, pivot = base) {
        if (g >= Growth.DOUBLE_BLOOM.ordinal) {
            // a side branch with a second, smaller flower
            val tip = Offset(s * 0.66f, topY + s * 0.03f)
            drawLine(StemGreen, Offset(s * 0.5f, topY + s * 0.08f), tip, strokeWidth = s * 0.016f, cap = StrokeCap.Round)
            drawFlower(tip, s * 0.7f, petal, sag)
        }
        drawLine(StemGreen, base, top, strokeWidth = s * 0.02f, cap = StrokeCap.Round)
        val tilt = 28f - 58f * sag + wiggle // 28 deg up ... -30 deg hanging down, plus a little flutter
        val leafY = if (g == 0) s * 0.16f else topY + (base.y - topY) * 0.45f
        drawLeafPair(s, leafY, tilt, leafScale)
        if (g >= Growth.LEAFY.ordinal) {
            // a third, smaller leaf higher up on the stem
            val pivot = Offset(s * 0.505f, topY + s * 0.02f)
            rotate(-(40f - 40f * sag) - wiggle * 0.5f, pivot = pivot) {
                drawOval(LeafGreen, topLeft = Offset(pivot.x, pivot.y - s * 0.035f), size = Size(s * 0.13f, s * 0.07f))
            }
        }
        when {
            g == Growth.BUD.ordinal -> {
                val c = Offset(s * 0.5f, topY - s * 0.02f)
                drawOval(petal, topLeft = Offset(c.x - s * 0.032f, c.y - s * 0.05f), size = Size(s * 0.064f, s * 0.08f))
                drawOval(LeafGreen, topLeft = Offset(c.x - s * 0.036f, c.y - s * 0.002f), size = Size(s * 0.072f, s * 0.035f))
            }
            g >= Growth.BLOOM.ordinal -> drawFlower(Offset(s * 0.5f, topY - s * 0.03f), s, petal, sag)
        }
    }
}

private fun DrawScope.drawLeafPair(s: Float, y: Float, tilt: Float, k: Float) {
    val w = s * 0.16f * k
    val h = s * 0.08f * k
    rotate(-tilt, pivot = Offset(s * 0.47f, y)) {
        drawOval(LeafGreen, topLeft = Offset(s * 0.47f - w, y - h / 2), size = Size(w, h))
    }
    rotate(tilt, pivot = Offset(s * 0.53f, y)) {
        drawOval(LeafGreen, topLeft = Offset(s * 0.53f, y - h / 2), size = Size(w, h))
    }
}

/** Five round petals and a sunny centre. [s] sets the size; a sad mood tips the flower head down. */
private fun DrawScope.drawFlower(c: Offset, s: Float, petal: Color, sag: Float) {
    rotate(35f * sag, pivot = Offset(c.x, c.y + s * 0.02f)) {
        for (i in 0 until 5) {
            val a = (i / 5f) * 2f * PI.toFloat() - PI.toFloat() / 2f
            drawCircle(petal, s * 0.03f, Offset(c.x + cos(a) * s * 0.035f, c.y + sin(a) * s * 0.035f))
        }
        drawCircle(Color(0xFFFFD45E), s * 0.021f, c)
    }
}

// ---- Accessories (unlocked by saved days, see Companion.kt) -------------------------------------------

private val BodyClip = 0.40f

/** Things that sit on the body under the face: hat and scarf, clipped to the round body. */
private fun DrawScope.drawAccessoryUnderFace(a: Accessory, s: Float) {
    val body = Path().apply { addOval(Rect(Offset(s * 0.5f, s * 0.57f), s * BodyClip)) }
    when (a) {
        Accessory.BEANIE -> clipPath(body) {
            drawRect(Color(0xFF6C7BE8), topLeft = Offset(0f, 0f), size = Size(s, s * 0.33f))
            for (i in 0 until 7) { // knit ribs
                val x = s * (0.2f + i * 0.1f)
                drawLine(Color(0xFF5A68D4), Offset(x, s * 0.17f), Offset(x, s * 0.31f), strokeWidth = s * 0.012f)
            }
            drawRect(Color(0xFF8A96F0), topLeft = Offset(0f, s * 0.30f), size = Size(s, s * 0.055f)) // brim
        }
        Accessory.SCARF -> {
            clipPath(body) {
                drawRect(Color(0xFFE86A5C), topLeft = Offset(0f, s * 0.80f), size = Size(s, s * 0.075f))
                for (i in 0 until 6) {
                    drawRect(Color(0xFFF4D35E), topLeft = Offset(s * (0.12f + i * 0.14f), s * 0.80f), size = Size(s * 0.04f, s * 0.075f))
                }
            }
            // the hanging end
            drawRoundRect(
                Color(0xFFE86A5C), topLeft = Offset(s * 0.60f, s * 0.84f), size = Size(s * 0.075f, s * 0.12f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.015f),
            )
            drawRect(Color(0xFFF4D35E), topLeft = Offset(s * 0.60f, s * 0.90f), size = Size(s * 0.075f, s * 0.025f))
        }
        else -> Unit
    }
}

/** Things that sit over the face or stick out of the body: glasses, headphones, bow, star stickers. */
private fun DrawScope.drawAccessoryOverFace(a: Accessory, s: Float) {
    when (a) {
        Accessory.GLASSES -> {
            val rim = Stroke(width = s * 0.016f)
            val c = FaceInk.copy(alpha = 0.85f)
            drawCircle(Color.White.copy(alpha = 0.18f), s * 0.075f, Offset(s * 0.37f, s * 0.52f))
            drawCircle(Color.White.copy(alpha = 0.18f), s * 0.075f, Offset(s * 0.63f, s * 0.52f))
            drawCircle(c, s * 0.075f, Offset(s * 0.37f, s * 0.52f), style = rim)
            drawCircle(c, s * 0.075f, Offset(s * 0.63f, s * 0.52f), style = rim)
            drawLine(c, Offset(s * 0.445f, s * 0.51f), Offset(s * 0.555f, s * 0.51f), strokeWidth = s * 0.014f, cap = StrokeCap.Round)
        }
        Accessory.HEADPHONES -> {
            val band = Color(0xFF3F3D7A)
            drawArc(
                band, startAngle = 195f, sweepAngle = 150f, useCenter = false,
                topLeft = Offset(s * 0.07f, s * 0.14f), size = Size(s * 0.86f, s * 0.86f),
                style = Stroke(width = s * 0.035f, cap = StrokeCap.Round),
            )
            for (x in listOf(0.05f, 0.85f)) {
                drawRoundRect(
                    Color(0xFF5B5BD6), topLeft = Offset(s * x, s * 0.46f), size = Size(s * 0.10f, s * 0.19f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.04f),
                )
                drawRoundRect(
                    Color(0xFF9EA2F5), topLeft = Offset(s * (x + 0.02f), s * 0.49f), size = Size(s * 0.06f, s * 0.13f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.03f),
                )
            }
        }
        Accessory.BOW -> {
            val c = Offset(s * 0.73f, s * 0.27f)
            val bow = Color(0xFFFF7FA8)
            val left = Path().apply { moveTo(c.x, c.y); lineTo(c.x - s * 0.075f, c.y - s * 0.045f); lineTo(c.x - s * 0.075f, c.y + s * 0.045f); close() }
            val right = Path().apply { moveTo(c.x, c.y); lineTo(c.x + s * 0.075f, c.y - s * 0.045f); lineTo(c.x + s * 0.075f, c.y + s * 0.045f); close() }
            drawPath(left, bow)
            drawPath(right, bow)
            drawCircle(Color(0xFFE85C8A), s * 0.022f, c)
        }
        Accessory.STAR_STICKERS -> {
            drawStar(Offset(s * 0.20f, s * 0.72f), s * 0.035f, Color(0xFFFFD45E))
            drawStar(Offset(s * 0.80f, s * 0.72f), s * 0.035f, Color(0xFFFFD45E))
            drawStar(Offset(s * 0.30f, s * 0.33f), s * 0.022f, Color.White.copy(alpha = 0.9f))
        }
        else -> Unit
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val a = i * PI.toFloat() / 5f - PI.toFloat() / 2f
        val rr = if (i % 2 == 0) r else r * 0.45f
        val x = c.x + cos(a) * rr
        val y = c.y + sin(a) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

private fun DrawScope.drawFace(f: Face, s: Float, eyeOpen: Float = 1f) {
    val ink = FaceInk
    val sw = s * 0.035f
    val line = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val lx = s * 0.37f
    val rx = s * 0.63f
    val ey = s * 0.52f

    // cheeks: pink, turning red with anger
    val cheek = lerp(BlushPink, BlushRed, f.angry.coerceIn(0f, 1f)).copy(alpha = 0.4f)
    drawCircle(cheek, s * 0.055f, Offset(s * 0.26f, s * 0.63f))
    drawCircle(cheek, s * 0.055f, Offset(s * 0.74f, s * 0.63f))

    // eyes: round dots fade into curved lines as the mix changes; the curve itself bends continuously.
    // Round eyes blink by squashing vertically (a closed eye keeps a thin line, so it never vanishes).
    val dotA = f.eyeDot.coerceIn(0f, 1f)
    if (dotA > 0.01f) {
        val er = s * 0.032f
        val eh = er * (0.15f + 0.85f * eyeOpen.coerceIn(0f, 1f))
        listOf(lx, rx).forEach { x ->
            drawOval(ink.copy(alpha = dotA), Offset(x - er, ey - eh), Size(er * 2f, eh * 2f))
            if (eyeOpen > 0.6f) drawCircle(Color.White.copy(alpha = dotA * (eyeOpen - 0.6f) / 0.4f), s * 0.011f, Offset(x + s * 0.01f, ey - s * 0.012f))
        }
    }
    val lineA = (1f - dotA).coerceIn(0f, 1f)
    if (lineA > 0.01f) {
        val hw = f.eyeHalfWidth * s
        listOf(lx, rx).forEach { x ->
            val p = Path().apply {
                moveTo(x - hw, ey)
                quadraticBezierTo(x, ey + f.eyeCurve * 0.07f * s, x + hw, ey)
            }
            drawPath(p, ink.copy(alpha = lineA), style = line)
        }
    }

    // eyebrows: tilt slides from worried (inner ends up) to angry (inner ends down)
    val browA = f.browAlpha.coerceIn(0f, 1f)
    if (browA > 0.02f) {
        val c = ink.copy(alpha = browA)
        val inner = (0.44f - f.browTilt * 0.025f) * s
        val outer = (0.44f + f.browTilt * 0.025f) * s
        drawLine(c, Offset(s * 0.30f, outer), Offset(s * 0.43f, inner), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(c, Offset(s * 0.57f, inner), Offset(s * 0.70f, outer), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    }

    // mouth: a bendable line, plus open / wobbly / round versions that fade in with their mood's weight
    val my = s * 0.64f
    val strokeA = f.mouthStroke.coerceIn(0f, 1f)
    if (strokeA > 0.02f) {
        val hw = f.mouthHalfWidth * s
        val p = Path().apply {
            moveTo(s * 0.5f - hw, my)
            quadraticBezierTo(s * 0.5f, my + f.mouthCurve * 0.08f * s, s * 0.5f + hw, my)
        }
        drawPath(p, ink.copy(alpha = strokeA), style = line)
    }
    val openA = f.mouthOpen.coerceIn(0f, 1f)
    if (openA > 0.02f) {
        val rr = 0.085f * s * openA // grows as the mix gets more joyful
        drawArc(ink.copy(alpha = openA), 0f, 180f, true, Offset(s * 0.5f - rr, s * 0.61f - rr), Size(2 * rr, 2 * rr))
    }
    val waveA = f.mouthWave.coerceIn(0f, 1f)
    if (waveA > 0.02f) {
        val wave = Path().apply {
            moveTo(s * 0.42f, s * 0.66f)
            quadraticBezierTo(s * 0.46f, s * 0.62f, s * 0.50f, s * 0.66f)
            quadraticBezierTo(s * 0.54f, s * 0.70f, s * 0.58f, s * 0.66f)
        }
        drawPath(wave, ink.copy(alpha = waveA), style = line)
    }
    val yawnA = f.mouthYawn.coerceIn(0f, 1f)
    if (yawnA > 0.02f) {
        drawCircle(ink.copy(alpha = yawnA), s * 0.02f, Offset(s * 0.5f, s * 0.65f), style = Stroke(width = sw * 0.8f))
    }

    // extras fade in proportionally
    if (f.tear > 0.02f) drawOval(DropBlue.copy(alpha = f.tear.coerceIn(0f, 1f)), Offset(s * 0.29f, s * 0.58f), Size(s * 0.04f, s * 0.07f))
    if (f.sweat > 0.02f) drawOval(DropBlue.copy(alpha = f.sweat.coerceIn(0f, 1f)), Offset(s * 0.76f, s * 0.31f), Size(s * 0.045f, s * 0.07f))
    if (f.zzz > 0.02f) {
        val z = Path().apply {
            moveTo(s * 0.74f, s * 0.27f); lineTo(s * 0.80f, s * 0.27f)
            lineTo(s * 0.74f, s * 0.34f); lineTo(s * 0.80f, s * 0.34f)
        }
        drawPath(z, ink.copy(alpha = 0.6f * f.zzz.coerceIn(0f, 1f)), style = Stroke(width = sw * 0.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

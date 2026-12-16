package cz.nalada.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics

private val FaceInk = Color(0xFF2B2550)
private val BlushPink = Color(0xFFFF8FAF)
private val BlushRed = Color(0xFFE5604D)
private val DropBlue = Color(0xFF8FC7FF)

/**
 * How strongly the face reacts to the orb: 1 = the same mix as the pills (a mood's own anchor gives about 70 % of
 * that mood). Raise it (for example 1.5) for clearer, more distinct faces; lower it for more neutral ones.
 */
private const val FACE_SHARPNESS = 1f

/** The mascot follows the orb's exact position, so its face shifts even when the mix changes by a few percent. */
@Composable
fun Mascot(point: OrbPoint, modifier: Modifier = Modifier) {
    // Spring-smoothed position: fast drags still glide instead of jumping.
    val ax = animateFloatAsState(point.x, spring(stiffness = Spring.StiffnessMediumLow), label = "mascotX")
    val ay = animateFloatAsState(point.y, spring(stiffness = Spring.StiffnessMediumLow), label = "mascotY")
    val bobAnim = rememberInfiniteTransition(label = "mascotBob")
    val bob by bobAnim.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    // State is read inside the draw block, so animation frames only redraw; they do not recompose.
    Canvas(modifier.aspectRatio(1f).clearAndSetSemantics { }) {
        val face = blendFace(MoodBlend.weights(OrbPoint(ax.value, ay.value), FACE_SHARPNESS))
        val s = size.minDimension
        translate(top = bob * s * 0.025f) {
            drawSprout(s, face.droop)
            drawCircle(face.body, radius = s * 0.40f, center = Offset(s * 0.5f, s * 0.57f))
            val hl = Offset(s * 0.38f, s * 0.42f)
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center = hl, radius = s * 0.28f),
                radius = s * 0.28f, center = hl,
            )
            drawFace(face, s)
        }
    }
}

/** Fixed expression, for places without an orb (welcome screen, empty states). */
@Composable
fun Mascot(mood: Mood, modifier: Modifier = Modifier) = Mascot(OrbPoint(mood.ax, mood.ay), modifier)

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

private fun DrawScope.drawSprout(s: Float, droop: Float) {
    val leaf = Color(0xFF8DD6A0)
    val w = s * 0.16f
    val h = s * 0.08f
    val tilt = 28f - 58f * droop.coerceIn(0f, 1f) // 28 deg up ... -30 deg hanging down
    drawLine(Color(0xFF6DBB86), Offset(s * 0.5f, s * 0.21f), Offset(s * 0.5f, s * 0.15f), strokeWidth = s * 0.02f, cap = StrokeCap.Round)
    rotate(-tilt, pivot = Offset(s * 0.47f, s * 0.16f)) {
        drawOval(leaf, topLeft = Offset(s * 0.47f - w, s * 0.16f - h / 2), size = Size(w, h))
    }
    rotate(tilt, pivot = Offset(s * 0.53f, s * 0.16f)) {
        drawOval(leaf, topLeft = Offset(s * 0.53f, s * 0.16f - h / 2), size = Size(w, h))
    }
}

private fun DrawScope.drawFace(f: Face, s: Float) {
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

    // eyes: round dots fade into curved lines as the mix changes; the curve itself bends continuously
    val dotA = f.eyeDot.coerceIn(0f, 1f)
    if (dotA > 0.01f) {
        listOf(lx, rx).forEach { x ->
            drawCircle(ink.copy(alpha = dotA), s * 0.032f, Offset(x, ey))
            drawCircle(Color.White.copy(alpha = dotA), s * 0.011f, Offset(x + s * 0.01f, ey - s * 0.012f))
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

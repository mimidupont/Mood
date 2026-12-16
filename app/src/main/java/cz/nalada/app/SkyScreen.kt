package cz.nalada.app

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val NightTop = Color(0xFF0E0B2E)
private val NightMid = Color(0xFF1B1646)
private val NightBottom = Color(0xFF2E2160)
private val SkyText = Color(0xFFEDEBFF)
private val SkyMuted = Color(0xFFB9B3E6)

private class BgStar(val nx: Float, val ny: Float, val r: Float, val a: Float, val seed: Float)

/**
 * The night sky: every saved orb is a star. Drag to move, pinch to zoom, tap a star for its details.
 * Days in a row are joined into constellations; bigger stars are days with a note or tags.
 */
@Composable
fun SkyScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val locale = Locale.getDefault()
    val density = LocalDensity.current.density
    val entries by remember { vm.all }.collectAsStateWithLifecycle(initialValue = emptyList())
    val stars = remember(entries) { buildStars(entries) }
    val markers = remember(stars) { monthMarkers(stars) }
    val bg = remember {
        val r = Random(7)
        List(70) { BgStar(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.1f, 0.25f + r.nextFloat() * 0.5f, r.nextFloat() * 6.28f) }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var camera by remember { mutableStateOf(Camera(1f, 0f, 0f)) }
    var placed by remember { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    // Respect "remove animations" in the phone's accessibility settings.
    val motion = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val twinkle = rememberInfiniteTransition(label = "twinkle")
    val phase by twinkle.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "phase")

    fun wx(s: Star) = s.wxDp * density
    fun wy(s: Star) = s.yFrac * canvasSize.height
    fun clamp(c: Camera): Camera =
        if (stars.isEmpty() || canvasSize == IntSize.Zero) c
        else clampCamera(c, canvasSize.width.toFloat(), canvasSize.height.toFloat(), wx(stars.first()), wx(stars.last()))
    fun screen(s: Star, c: Camera) = Offset(wx(s) * c.scale + c.ox, wy(s) * c.scale + c.oy)

    fun goTo(star: Star) {
        if (canvasSize == IntSize.Zero) return
        val start = camera
        val end = clamp(Camera(start.scale, canvasSize.width / 2f - wx(star) * start.scale, canvasSize.height * 0.38f - wy(star) * start.scale))
        animJob?.cancel()
        animJob = scope.launch {
            animate(0f, 1f, animationSpec = tween(if (motion) 450 else 1)) { v, _ ->
                camera = Camera(lerp(start.scale, end.scale, v), lerp(start.ox, end.ox, v), lerp(start.oy, end.oy, v))
            }
        }
    }

    // First layout: show the newest stars on the right side.
    LaunchedEffect(canvasSize, stars.size) {
        if (!placed && canvasSize != IntSize.Zero && stars.isNotEmpty()) {
            camera = clamp(Camera(1f, canvasSize.width * 0.7f - wx(stars.last()), 0f))
            placed = true
        }
    }

    val selIndex = stars.indexOfFirst { it.entry.date == selected }
    val skyDesc = stringResource(R.string.sky_desc, stars.size)
    val monthNames = remember(locale) { Month.values().map { it.getDisplayName(DateTextStyle.SHORT_STANDALONE, locale) } }

    Column(modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tab_sky), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            if (stars.isNotEmpty()) {
                TextButton(onClick = { stars.last().let { selected = it.entry.date; goTo(it) } }) {
                    Text(stringResource(R.string.tab_today), color = Indigo, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .semantics { contentDescription = skyDesc }
                    .pointerInput(stars) {
                        detectTapGestures { tap ->
                            val c = camera
                            val hit = stars.minByOrNull { hypot(screen(it, c).x - tap.x, screen(it, c).y - tap.y) }
                                ?.takeIf { hypot(screen(it, c).x - tap.x, screen(it, c).y - tap.y) <= 32f * density }
                            selected = hit?.entry?.date
                        }
                    }
                    .pointerInput(stars) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            if (stars.isEmpty()) return@detectTransformGestures
                            animJob?.cancel()
                            val c = camera
                            val ns = (c.scale * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val k = ns / c.scale
                            // keep the point under the fingers fixed while zooming, then apply the pan
                            camera = clamp(Camera(ns, centroid.x - (centroid.x - c.ox) * k + pan.x, centroid.y - (centroid.y - c.oy) * k + pan.y))
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val c = camera
                fun tw(seed: Float) = if (motion) 0.88f + 0.12f * sin(phase + seed) else 1f

                drawRect(Brush.verticalGradient(listOf(NightTop, NightMid, NightBottom)))

                // faint background stars drift slowly with the camera (depth)
                bg.forEach { b ->
                    val px = (((b.nx * w + c.ox * 0.15f) % w) + w) % w
                    val py = (((b.ny * h + c.oy * 0.15f) % h) + h) % h
                    drawCircle(Color.White.copy(alpha = (b.a * tw(b.seed)).coerceIn(0f, 1f)), b.r * density, Offset(px, py))
                }

                // month ticks along the bottom
                markers.forEach { m ->
                    val x = m.wxDp * density * c.scale + c.ox
                    if (x < -80f * density || x > w + 80f * density) return@forEach
                    drawLine(SkyMuted.copy(alpha = 0.25f), Offset(x, h - 30.dp.toPx()), Offset(x, h - 8.dp.toPx()), strokeWidth = 1.dp.toPx())
                    val name = monthNames[m.month.monthValue - 1] + if (m.month.monthValue == 1) " ${m.month.year}" else ""
                    drawText(textMeasurer, name, Offset(x + 4.dp.toPx(), h - 26.dp.toPx()), TextStyle(color = SkyMuted.copy(alpha = 0.7f), fontSize = 11.sp))
                }

                // constellations: consecutive days are joined by a line that blends the two stars' colours
                for (i in 1 until stars.size) {
                    val b = stars[i]
                    if (!b.linkedToPrevious) continue
                    val a = stars[i - 1]
                    val pa = screen(a, c)
                    val pb = screen(b, c)
                    if (pb.x < -60f * density || pa.x > w + 60f * density) continue
                    drawLine(
                        Brush.linearGradient(listOf(a.glow.copy(alpha = 0.55f), b.glow.copy(alpha = 0.55f)), start = pa, end = pb),
                        pa, pb, strokeWidth = 1.5.dp.toPx(),
                    )
                }

                // the stars
                stars.forEach { s ->
                    val p = screen(s, c)
                    if (p.x < -50f * density || p.x > w + 50f * density) return@forEach
                    val t = tw(s.dayIndex * 1.7f)
                    val r = s.radiusDp * density * (0.7f + 0.3f * c.scale)
                    drawCircle(
                        Brush.radialGradient(listOf(s.glow.copy(alpha = 0.55f * t), Color.Transparent), center = p, radius = r * 4.2f),
                        radius = r * 4.2f, center = p,
                    )
                    drawCircle(s.core, r * t, p)
                    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.45f, p)
                    if (s.details > 0) {
                        val len = r * 2.8f
                        val ray = Color.White.copy(alpha = 0.6f * t)
                        drawLine(ray, Offset(p.x - len, p.y), Offset(p.x + len, p.y), strokeWidth = 1.dp.toPx())
                        drawLine(ray, Offset(p.x, p.y - len), Offset(p.x, p.y + len), strokeWidth = 1.dp.toPx())
                    }
                    if (s.entry.date == selected) {
                        drawCircle(Color.White.copy(alpha = 0.9f), r * 2.1f, p, style = Stroke(width = 1.5.dp.toPx()))
                    }
                }
            }

            if (stars.isEmpty()) {
                Column(Modifier.align(Alignment.Center).padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Mascot(Mood.TIRED, Modifier.size(96.dp))
                    Text(
                        stringResource(R.string.sky_empty),
                        fontSize = 14.sp, lineHeight = 20.sp, color = SkyText, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            Box(Modifier.align(Alignment.BottomCenter).padding(12.dp)) {
                if (selIndex >= 0) {
                    StarCard(
                        star = stars[selIndex],
                        hasPrev = selIndex > 0, hasNext = selIndex < stars.lastIndex,
                        onPrev = { stars[selIndex - 1].let { selected = it.entry.date; goTo(it) } },
                        onNext = { stars[selIndex + 1].let { selected = it.entry.date; goTo(it) } },
                    )
                } else if (stars.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0x99100C2C)) {
                        Text(
                            stringResource(R.string.sky_hint) + "\n" + stringResource(R.string.sky_legend),
                            fontSize = 12.sp, lineHeight = 17.sp, color = SkyMuted, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarCard(star: Star, hasPrev: Boolean, hasNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    val locale = Locale.getDefault()
    val date = LocalDate.parse(star.entry.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val names = star.entry.triggerSet().map { stringResource(it.label) }
    val prev = stringResource(R.string.prev_star)
    val next = stringResource(R.string.next_star)
    Surface(shape = RoundedCornerShape(20.dp), color = Color(0xEE14102F)) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPrev, enabled = hasPrev, modifier = Modifier.size(48.dp).semantics { contentDescription = prev }) {
                    Text("‹", fontSize = 24.sp, color = if (hasPrev) SkyText else SkyText.copy(alpha = 0.3f))
                }
                Text(date, Modifier.weight(1f), textAlign = TextAlign.Center, color = SkyText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onNext, enabled = hasNext, modifier = Modifier.size(48.dp).semantics { contentDescription = next }) {
                    Text("›", fontSize = 24.sp, color = if (hasNext) SkyText else SkyText.copy(alpha = 0.3f))
                }
            }
            MoodPills(MoodBlend.top3(star.entry.point()))
            if (names.isNotEmpty()) {
                Text(names.joinToString(" · "), fontSize = 13.sp, color = SkyMuted, modifier = Modifier.padding(top = 8.dp))
            }
            if (star.entry.note.isNotBlank()) {
                Text(star.entry.note, fontSize = 14.sp, lineHeight = 20.sp, color = SkyText, modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp))
            }
        }
    }
}

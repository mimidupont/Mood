package cz.nalada.app

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp as lerpColor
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** The darkened hall around the dome (also behind the header and the status bar). */
val PlanetariumHall = Color(0xFF07061A)

// Night sky inside the dome, deepest at the zenith, faintly glowing at the horizon.
private val NightTop = Color(0xFF04041A)
private val NightMid = Color(0xFF0D0B30)
private val NightBottom = Color(0xFF231C57)
// The same dome with the house lights still on (start of the "lights dimming" intro).
private val LitTop = Color(0xFF3B3768)
private val LitMid = Color(0xFF5E5487)
private val LitBottom = Color(0xFFA88A8A)
private val Landscape = Color(0xFF03030D)
private val HorizonGlow = Color(0xFF6E5CC8)
private val GridLine = Color(0xFF8F86D9)
private val Pointer = Color(0xFF9CF2B5) // the classic green planetarium pointer arrow
private val SkyText = Color(0xFFEDEBFF)
private val SkyMuted = Color(0xFFB9B3E6)

/** Height of the landscape silhouette at the bottom of the dome. */
private val GroundHeight = 56.dp

/** Background star in "far sky" coordinates: nx in 0..1 of a strip twice the screen width, ny in 0..1 of the height. */
private class BgStar(val nx: Float, val ny: Float, val r: Float, val a: Float, val seed: Float)

/** Far-sky stars: a sprinkling everywhere plus a denser diagonal band (the Milky Way). */
private fun backgroundStars(): List<BgStar> {
    val r = Random(7)
    fun gauss() = (r.nextFloat() + r.nextFloat() + r.nextFloat() - 1.5f) / 1.5f
    val scattered = List(90) { BgStar(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.1f, 0.2f + r.nextFloat() * 0.5f, r.nextFloat() * 6.28f) }
    val band = List(110) {
        val nx = r.nextFloat()
        BgStar(nx, milkyWayY(nx) + gauss() * 0.07f, 0.4f + r.nextFloat() * 0.7f, 0.15f + r.nextFloat() * 0.35f, r.nextFloat() * 6.28f)
    }
    return scattered + band
}

/** Centre line of the Milky Way band in far-sky coordinates (it climbs, so it crosses the dome at an angle). */
private fun milkyWayY(nx: Float) = 0.72f - 0.55f * nx + 0.08f * sin(nx * 2f * PI.toFloat())

/** Twinkle period and meteor rhythm. */
private const val TWINKLE_MS = 5000f
private const val METEOR_EVERY_MS = 11_000L
private const val METEOR_MS = 900L

/**
 * The night sky as a planetarium: every saved orb is a star on a dome. Drag to turn the sky, pinch to zoom, tap a star
 * for its details. Days in a row are joined into constellations; bigger stars are days with a note or tags.
 */
@Composable
fun SkyScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val locale = appLocale()
    val density = LocalDensity.current.density
    val entries by remember { vm.all }.collectAsStateWithLifecycle(initialValue = emptyList())
    val tags by vm.customTags.collectAsStateWithLifecycle() // only for the star card's tag line (T45)
    val stars = remember(entries) { buildStars(entries) }
    val markers = remember(stars) { monthMarkers(stars) }
    val bg = remember { backgroundStars() }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var camera by remember { mutableStateOf(Camera(1f, 0f, 0f)) }
    var placed by remember { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var touched by remember { mutableStateOf(false) } // the hint hides after the first touch, uncovering the landscape
    var animJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    // Respect "remove animations" in the phone's accessibility settings: no twinkle, no meteors, no dimming intro.
    val motion = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    // One frame clock for twinkle and meteors. It only runs when motion is allowed, and it is read only while drawing,
    // so a frame redraws the canvas without recomposing the screen.
    var time by remember { mutableLongStateOf(0L) }
    if (motion) {
        LaunchedEffect(Unit) {
            val start = withFrameMillis { it }
            while (true) withFrameMillis { time = it - start }
        }
    }
    // House lights dim each time you walk into the planetarium: the dome fades from lit to night and the stars come up.
    val lights = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { lights.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }

    fun dome() = if (canvasSize == IntSize.Zero) null else DomeProjection(canvasSize.width.toFloat(), canvasSize.height.toFloat())
    fun wx(s: Star) = s.wxDp * density
    fun wy(s: Star) = s.yFrac * canvasSize.height
    fun clamp(c: Camera): Camera =
        if (stars.isEmpty() || canvasSize == IntSize.Zero) c
        else clampCamera(c, canvasSize.width.toFloat(), canvasSize.height.toFloat(), wx(stars.first()), wx(stars.last()))
    /** Position on the flat strip (before the dome projection). */
    fun flat(s: Star, c: Camera) = Offset(wx(s) * c.scale + c.ox, wy(s) * c.scale + c.oy)

    fun goTo(star: Star) {
        if (canvasSize == IntSize.Zero) return
        val start = camera
        // The dome leaves the centre line unchanged, so centring on the flat strip centres the star on the dome too.
        val end = clamp(Camera(start.scale, canvasSize.width / 2f - wx(star) * start.scale, canvasSize.height * 0.38f - wy(star) * start.scale))
        animJob?.cancel()
        animJob = scope.launch {
            animate(0f, 1f, animationSpec = tween(if (motion) 550 else 1, easing = FastOutSlowInEasing)) { v, _ ->
                camera = Camera(lerp(start.scale, end.scale, v), lerp(start.ox, end.ox, v), lerp(start.oy, end.oy, v))
            }
        }
    }

    // First layout: show the newest stars a little right of the meridian, rising toward you.
    LaunchedEffect(canvasSize, stars.size) {
        if (!placed && canvasSize != IntSize.Zero && stars.isNotEmpty()) {
            camera = clamp(Camera(1f, canvasSize.width * 0.62f - wx(stars.last()), 0f))
            placed = true
        }
    }

    val selIndex = stars.indexOfFirst { it.entry.date == selected }
    val skyDesc = stringResource(R.string.sky_desc, stars.size)
    val monthNames = remember(locale) { Month.values().map { it.getDisplayName(DateTextStyle.SHORT_STANDALONE, locale) } }
    val labelStyle = TextStyle(color = SkyMuted, fontSize = 11.sp, letterSpacing = 1.sp)
    // Measured once per data change, not on every animation frame.
    val monthLabels = remember(markers, locale) {
        markers.mapIndexed { i, m ->
            val name = monthNames[m.month.monthValue - 1].uppercase(locale)
            // The year goes on the first label and on every January, so you always know which year you are in.
            val text = if (i == 0 || m.month.monthValue == 1) "$name ${m.month.year}" else name
            textMeasurer.measure(text, labelStyle)
        }
    }
    val selectedLabel = remember(selected, locale) {
        selected?.let {
            textMeasurer.measure(
                LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d. M.", locale)),
                TextStyle(color = Pointer, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            )
        }
    }

    Column(
        modifier.fillMaxSize().background(PlanetariumHall).statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tab_sky), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = SkyText, modifier = Modifier.weight(1f))
            if (stars.isNotEmpty()) {
                TextButton(onClick = { stars.last().let { selected = it.entry.date; goTo(it) } }) {
                    Text(stringResource(R.string.sky_newest), color = Pointer, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // The dome: a half-circle top, like the inside of a planetarium seen from the seats.
        val domeShape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 6, bottomStartPercent = 6)
        Box(Modifier.weight(1f).fillMaxWidth().clip(domeShape).border(1.dp, GridLine.copy(alpha = 0.25f), domeShape)) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .semantics { contentDescription = skyDesc }
                    .pointerInput(stars) {
                        detectTapGestures { tap ->
                            touched = true
                            val d = dome() ?: return@detectTapGestures
                            val c = camera
                            fun dist(s: Star) = flat(s, c).let { f -> if (!d.isFront(f.x, f.y)) Float.MAX_VALUE else (d.project(f) - tap).getDistance() }
                            selected = stars.minByOrNull(::dist)?.takeIf { dist(it) <= 32f * density }?.entry?.date
                        }
                    }
                    .pointerInput(stars) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            if (stars.isEmpty()) return@detectTransformGestures
                            touched = true
                            val d = dome() ?: return@detectTransformGestures
                            animJob?.cancel()
                            // Work on the flat strip: the fingers' movement along the arcs becomes a turn of the sky.
                            val now = d.unproject(centroid)
                            val before = d.unproject(centroid - pan)
                            val c = camera
                            val ns = (c.scale * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val k = ns / c.scale
                            // keep the point under the fingers fixed while zooming, then apply the pan
                            camera = clamp(
                                Camera(ns, now.x - (now.x - c.ox) * k + (now.x - before.x), now.y - (now.y - c.oy) * k + (now.y - before.y)),
                            )
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val c = camera
                val d = DomeProjection(w, h)
                val dark = lights.value                          // 0 = house lights on, 1 = full night
                val t = time
                val phase = (t % TWINKLE_MS.toLong()) / TWINKLE_MS * 2f * PI.toFloat()
                fun tw(seed: Float) = if (motion) 0.85f + 0.15f * sin(phase + seed) else 1f
                fun onScreen(p: Offset, m: Float) = p.x > -m && p.x < w + m && p.y > -m && p.y < h + m
                val horizonY = h - GroundHeight.toPx() * 0.6f

                // dome surface: lit at first, then night
                drawRect(
                    Brush.verticalGradient(
                        listOf(lerpColor(LitTop, NightTop, dark), lerpColor(LitMid, NightMid, dark), lerpColor(LitBottom, NightBottom, dark)),
                    ),
                )

                // far sky (Milky Way and faint stars): turns with the dome, but slower, for depth
                val farW = w * 2f
                val farX = c.ox * 0.15f
                val farY = c.oy * 0.15f
                val seam = d.angle(w * 1.5f) // the far strip wraps around here; fade out before it
                fun farX(nx: Float) = (((nx * farW + farX) % farW) + farW) % farW - w * 0.5f
                fun farY(ny: Float) = (((ny * h * 1.1f + farY) % (h * 1.1f)) + h * 1.1f) % (h * 1.1f) - h * 0.05f
                for (i in 0 until 14) {
                    val nx = i / 14f
                    val fx = farX(nx)
                    val p = d.project(fx, farY(milkyWayY(nx)))
                    if (!onScreen(p, 140.dp.toPx())) continue
                    val rr = 120.dp.toPx()
                    val a = 0.07f * dark * d.edgeFade(fx, seam)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFB7B0FF).copy(alpha = a), Color.Transparent), center = p, radius = rr), rr, p)
                }
                bg.forEach { b ->
                    val fx = farX(b.nx)
                    val p = d.project(fx, farY(b.ny))
                    if (!onScreen(p, 4f)) return@forEach
                    drawCircle(Color.White.copy(alpha = (b.a * tw(b.seed) * dark * d.edgeFade(fx, seam)).coerceIn(0f, 1f)), b.r * density, p)
                }

                // star-chart grid: circles of equal height around the pole, and one meridian per month
                val grid = GridLine.copy(alpha = 0.10f * dark)
                for (yf in listOf(0.2f, 0.4f, 0.6f, 0.8f)) {
                    val r = d.radius(yf * h * c.scale + c.oy)
                    if (r > 0f) drawCircle(grid, r, Offset(d.cx, d.poleY), style = Stroke(width = 1.dp.toPx()))
                }
                // Month names sit high on their meridian, clear of the star card and the hills; the line runs down to the horizon.
                val labelFy = h * 0.2f
                markers.forEachIndexed { i, m ->
                    val fx = m.wxDp * density * c.scale + c.ox
                    if (!d.isFront(fx, labelFy)) return@forEachIndexed
                    val base = d.project(fx, labelFy)
                    if (!onScreen(base, 80.dp.toPx())) return@forEachIndexed
                    val fade = d.edgeFade(fx) * dark
                    drawLine(GridLine.copy(alpha = 0.16f * fade), d.project(fx, horizonY), d.project(fx, -h), strokeWidth = 1.dp.toPx())
                    // the label leans with its meridian as the dome turns
                    rotate(d.angle(fx) * 180f / PI.toFloat(), pivot = base) {
                        drawText(monthLabels[i], topLeft = Offset(base.x + 5.dp.toPx(), base.y - monthLabels[i].size.height), alpha = 0.85f * fade)
                    }
                }

                // constellations: consecutive days are joined by a line that blends the two stars' colours
                for (i in 1 until stars.size) {
                    val b = stars[i]
                    if (!b.linkedToPrevious) continue
                    val a = stars[i - 1]
                    val fa = flat(a, c)
                    val fb = flat(b, c)
                    if (!d.isFront(fa.x, fa.y) || !d.isFront(fb.x, fb.y)) continue
                    val pa = d.project(fa)
                    val pb = d.project(fb)
                    if (!onScreen(pa, 60.dp.toPx()) && !onScreen(pb, 60.dp.toPx())) continue
                    val fade = minOf(d.edgeFade(fa.x), d.edgeFade(fb.x)) * dark
                    drawLine(
                        Brush.linearGradient(listOf(a.glow.copy(alpha = 0.5f * fade), b.glow.copy(alpha = 0.5f * fade)), start = pa, end = pb),
                        pa, pb, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round,
                    )
                }

                // the stars
                stars.forEach { s ->
                    val f = flat(s, c)
                    if (!d.isFront(f.x, f.y)) return@forEach
                    val p = d.project(f)
                    if (!onScreen(p, 50.dp.toPx())) return@forEach
                    val vis = dark * d.edgeFade(f.x)
                    val k = tw(s.dayIndex * 1.7f) * vis
                    val r = s.radiusDp * density * (0.7f + 0.3f * c.scale)
                    drawCircle(Brush.radialGradient(listOf(s.glow.copy(alpha = 0.55f * k), Color.Transparent), center = p, radius = r * 4.2f), r * 4.2f, p)
                    drawCircle(s.core.copy(alpha = vis), r * tw(s.dayIndex * 1.7f), p)
                    drawCircle(Color.White.copy(alpha = 0.9f * vis), r * 0.45f, p)
                    if (s.details > 0) {
                        val len = r * 2.8f
                        val ray = Color.White.copy(alpha = 0.6f * k)
                        drawLine(ray, Offset(p.x - len, p.y), Offset(p.x + len, p.y), strokeWidth = 1.dp.toPx())
                        drawLine(ray, Offset(p.x, p.y - len), Offset(p.x, p.y + len), strokeWidth = 1.dp.toPx())
                    }
                    if (s.entry.date == selected) {
                        drawCircle(Pointer.copy(alpha = 0.9f), r * 2.1f, p, style = Stroke(width = 1.5.dp.toPx()))
                        drawPointer(p, r * 2.1f + 3.dp.toPx())
                        selectedLabel?.let { drawText(it, topLeft = Offset(p.x + r * 2.1f + 4.dp.toPx(), p.y - r * 2.1f - it.size.height)) }
                    }
                }

                // a meteor now and then
                if (motion && dark > 0.99f) {
                    val cycle = t / METEOR_EVERY_MS
                    val local = t % METEOR_EVERY_MS
                    if (cycle > 0 && local < METEOR_MS) drawMeteor(Random(cycle.toInt()), local / METEOR_MS.toFloat(), w, h)
                }

                // horizon glow and the landscape silhouette, fixed while the sky turns above it
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, HorizonGlow.copy(alpha = 0.22f)),
                        startY = horizonY - GroundHeight.toPx() * 2f, endY = horizonY,
                    ),
                )
                drawPath(landscape(w, h, GroundHeight.toPx()), Landscape)

                // dome vignette: edges fall off into the dark hall
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.Transparent, Color.Transparent, PlanetariumHall.copy(alpha = 0.7f)),
                        center = Offset(w / 2f, h * 0.55f), radius = max(w, h) * 0.75f,
                    ),
                )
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
                        tags = tags,
                        hasPrev = selIndex > 0, hasNext = selIndex < stars.lastIndex,
                        onPrev = { stars[selIndex - 1].let { selected = it.entry.date; goTo(it) } },
                        onNext = { stars[selIndex + 1].let { selected = it.entry.date; goTo(it) } },
                    )
                } else if (stars.isNotEmpty() && !touched) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xB3100C2C)) {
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

/** Gentle hills along the bottom of the dome. Deterministic, so it never jumps between frames. */
private fun landscape(w: Float, h: Float, g: Float): Path = Path().apply {
    moveTo(0f, h)
    val steps = 48
    for (i in 0..steps) {
        val x = w * i / steps
        val u = x / w * 2f * PI.toFloat()
        val y = h - g * (0.55f + 0.18f * sin(u * 1.3f + 0.6f) + 0.09f * sin(u * 3.1f + 1.7f) + 0.04f * sin(u * 9f))
        lineTo(x, y)
    }
    lineTo(w, h)
    close()
}

/** The presenter's arrow: points at the star from the lower left, tip [gap] px from its centre. */
private fun DrawScope.drawPointer(p: Offset, gap: Float) {
    val dir = Offset(-0.7071f, 0.7071f)
    val tip = p + dir * gap
    val tail = tip + dir * 22.dp.toPx()
    val head = 7.dp.toPx()
    val side = Offset(-dir.y, dir.x)
    drawLine(Pointer, tail, tip + dir * head * 0.6f, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    val arrow = Path().apply {
        moveTo(tip.x, tip.y)
        val b = tip + dir * head
        lineTo(b.x + side.x * head * 0.55f, b.y + side.y * head * 0.55f)
        lineTo(b.x - side.x * head * 0.55f, b.y - side.y * head * 0.55f)
        close()
    }
    drawPath(arrow, Pointer)
}

/** A short streak across the upper sky; [t] runs 0..1 over its life. */
private fun DrawScope.drawMeteor(r: Random, t: Float, w: Float, h: Float) {
    val start = Offset(w * (0.3f + 0.6f * r.nextFloat()), h * (0.08f + 0.3f * r.nextFloat()))
    val ang = (0.7f + 0.5f * r.nextFloat()) * PI.toFloat() * 0.5f + PI.toFloat() * 0.5f // heading down-left
    val dir = Offset(cos(ang), sin(ang))
    val travel = 160.dp.toPx()
    val head = start + dir * (travel * t)
    val tail = head - dir * (60.dp.toPx() * (1f - t * 0.5f))
    val a = (1f - t) * 0.9f
    drawLine(
        Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = a)), start = tail, end = head),
        tail, head, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round,
    )
}

@Composable
private fun StarCard(star: Star, tags: List<CustomTag>, hasPrev: Boolean, hasNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    val locale = appLocale()
    val date = LocalDate.parse(star.entry.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    val names = star.entry.triggerSet().map { stringResource(it.label) } + customTagLabels(star.entry.customTags, tags)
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
            MoodReadout(star.entry.point(), textColor = SkyText, mutedColor = SkyMuted)
            if (names.isNotEmpty()) {
                Text(names.joinToString(" · "), fontSize = 13.sp, color = SkyMuted, modifier = Modifier.padding(top = 8.dp))
            }
            if (star.entry.note.isNotBlank()) {
                // A note can be 500 characters: cap its height and let it scroll, so the card never covers the whole sky.
                Text(
                    star.entry.note, fontSize = 14.sp, lineHeight = 20.sp, color = SkyText,
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp).heightIn(max = 120.dp).verticalScroll(rememberScrollState()),
                )
            }
        }
    }
}

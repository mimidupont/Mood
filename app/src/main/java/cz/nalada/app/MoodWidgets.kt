package cz.nalada.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF1D1B3A)
val Muted = Color(0xFF5B5878)
val Indigo = Color(0xFF4B3FD6)
val Ground = Color(0xFFF5F4FA)

/** App-wide soft background: lavender at the top fading to peach. */
val AppGradient = Brush.verticalGradient(listOf(Color(0xFFEAE6FF), Color(0xFFFBF3F6), Color(0xFFFFF4EC)))

/** White rounded card with a soft, lavender-tinted shadow instead of a hard outline. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = Color.White,
        modifier = modifier.fillMaxWidth().shadow(8.dp, shape, ambientColor = Color(0x224B3FD6), spotColor = Color(0x334B3FD6)),
    ) { content() }
}

/** The "Nálada dnes" pill row: top 3 moods with percentages. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPills(shares: List<MoodShare>, modifier: Modifier = Modifier, compact: Boolean = false) {
    val shown = shares.filter { it.percent > 0 }
    if (compact) {
        // Always exactly one row of equal slots, whatever the names and however many pills: the height never changes,
        // so the orb above (which gets the space that is left) never jumps while you drag.
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val gap = 6.dp
            val slot = (maxWidth - gap * 2) / 3
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                shown.forEach { MoodPill(it, compact = true, modifier = Modifier.width(slot)) }
            }
        }
        return
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shown.forEach { MoodPill(it, compact = false) }
    }
}

@Composable
private fun MoodPill(s: MoodShare, compact: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(2.dp, s.mood.color),
    ) {
        Row(
            Modifier.height(if (compact) 30.dp else 36.dp).padding(horizontal = if (compact) 8.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(if (compact) 10.dp else 14.dp).clip(CircleShape).background(s.mood.color))
            Spacer(Modifier.width(if (compact) 5.dp else 8.dp))
            val label = "${stringResource(s.mood.label)} ${stringResource(R.string.percent_value, s.percent)}"
            if (compact) {
                FitText(label, maxSize = 12.sp, minSize = 9.sp, fontWeight = FontWeight.Medium, color = Ink)
            } else {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
            }
        }
    }
}

/**
 * What a spot on the orb means: its name (one of the six moods, a blend of two neighbouring moods, or an even mix at
 * the centre), how intense it is (distance from the centre), and the top-3 pills.
 */
@Composable
fun MoodReadout(point: OrbPoint, modifier: Modifier = Modifier, textColor: Color = Ink, mutedColor: Color = Muted, compact: Boolean = false) {
    val shade = Shade.of(point)
    val intensity = Intensity.of(point)
    val dot = MoodBlend.top3(point).first().mood.color
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(shade.label), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        // the dots are decoration; TalkBack reads the merged row as the intensity text
        Row(
            Modifier.padding(top = 2.dp, bottom = if (compact) 6.dp else 10.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { i ->
                Box(
                    Modifier.padding(horizontal = 2.dp).size(7.dp).clip(CircleShape)
                        .background(if (i < intensity.dots) dot else mutedColor.copy(alpha = 0.25f)),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(intensity.label), fontSize = 13.sp, color = mutedColor)
        }
        MoodPills(MoodBlend.top3(point), compact = compact)
    }
}

/** Small orb for a saved day: dominant color with the 2nd and 3rd moods bleeding in. */
@Composable
fun MoodThumb(point: OrbPoint, modifier: Modifier = Modifier) {
    val shares = MoodBlend.top3(point)
    Canvas(modifier) {
        val r = size.minDimension
        val circle = Path().apply { addOval(Rect(center, r / 2f)) }
        clipPath(circle) {
            drawRect(shares[0].mood.color)
            listOf(shares[1] to Offset(0.28f, 0.28f), shares[2] to Offset(0.75f, 0.75f)).forEach { (s, o) ->
                val c = Offset(o.x * size.width, o.y * size.height)
                val col = s.mood.color
                drawCircle(
                    brush = Brush.radialGradient(listOf(col, col.copy(alpha = 0f)), center = c, radius = r * 0.7f),
                    radius = r * 0.7f,
                    center = c,
                )
            }
        }
    }
}

/**
 * One line of text that shrinks (down to [minSize]) instead of wrapping, e.g. "Nastavení" in a five-tab bar on a narrow
 * phone. The size is found in one measuring pass, so text that changes while dragging never flickers. Its height does
 * not depend on the chosen size (it is always the height at [maxSize]), so nothing around it moves.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    maxSize: TextUnit = 12.sp,
    minSize: TextUnit = 9.sp,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    val measurer = rememberTextMeasurer()
    val base = LocalTextStyle.current.merge(TextStyle(fontWeight = fontWeight))
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val maxPx = constraints.maxWidth
        fun styleAt(sp: Float) = base.merge(TextStyle(fontSize = sp.sp, lineHeight = (sp * 1.3f).sp))
        var sp = maxSize.value
        if (constraints.hasBoundedWidth) {
            while (sp > minSize.value &&
                measurer.measure(text, styleAt(sp), maxLines = 1, softWrap = false).size.width > maxPx
            ) sp -= 0.5f
        }
        val fullHeight = with(LocalDensity.current) { (maxSize.value * 1.3f).sp.toDp() }
        Text(
            text,
            style = styleAt(sp),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.heightIn(min = fullHeight).wrapContentHeight(Alignment.CenterVertically),
        )
    }
}

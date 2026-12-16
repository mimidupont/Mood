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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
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
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        shares.filter { it.percent > 0 }.forEach { s ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(2.dp, s.mood.color),
            ) {
                Row(
                    Modifier.height(if (compact) 30.dp else 36.dp).padding(horizontal = if (compact) 8.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(if (compact) 10.dp else 14.dp).clip(CircleShape).background(s.mood.color))
                    Spacer(Modifier.width(if (compact) 5.dp else 8.dp))
                    Text(
                        "${stringResource(s.mood.label)} ${s.percent} %",
                        fontSize = if (compact) 12.sp else 13.sp, fontWeight = FontWeight.Medium, color = Ink,
                    )
                }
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
 * phone. Measures first and only draws once the size fits, so there is no flash of a too-big label.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    maxSize: TextUnit = 12.sp,
    minSize: TextUnit = 9.sp,
    fontWeight: FontWeight? = null,
) {
    var size by remember(text) { mutableStateOf(maxSize) }
    var ready by remember(text) { mutableStateOf(false) }
    Text(
        text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        fontSize = size,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { r ->
            if (r.didOverflowWidth && size.value > minSize.value) size = (size.value - 0.5f).sp else ready = true
        },
    )
}

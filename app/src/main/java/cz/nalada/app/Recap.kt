package cz.nalada.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

const val RECAP_W = 1080
const val RECAP_H = 1920

/** Every word on the image, resolved beforehand so the drawing works outside of composition. */
data class RecapTexts(val title: String, val subtitle: String, val days: String, val shades: List<String>, val footer: String)

private val RecapTop = Color(0xFF04041A)
private val RecapMid = Color(0xFF0D0B30)
private val RecapBottom = Color(0xFF231C57)
private val RecapText = Color(0xFFEDEBFF)
private val RecapMuted = Color(0xFFB9B3E6)
private val RecapLine = Color(0xFF8F86D9)

/** Font size that comes out as [px] pixels in this scope, whatever its density and font scale. */
private fun DrawScope.px(px: Float) = (px / (density * fontScale)).sp

private fun DrawScope.centeredText(m: TextMeasurer, text: String, y: Float, sizePx: Float, color: Color, bold: Boolean = false) {
    val layout = m.measure(
        text,
        TextStyle(color = color, fontSize = px(sizePx), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center),
        constraints = Constraints(maxWidth = (size.width * 0.86f).toInt()),
        density = this,
    )
    drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2f, y))
}

/**
 * The month as a 1080x1920 night-sky card: each saved day is a star (left to right through the month, higher for
 * brighter moods, bigger for stronger ones) joined into the month's constellation, the companion with the face of the
 * most frequent shade, the number of saved days and the three most frequent shades. No notes, no tags, no dates of single days.
 */
fun DrawScope.drawRecap(recap: MonthRecap, look: MascotLook, texts: RecapTexts, measurer: TextMeasurer) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(RecapTop, RecapMid, RecapBottom)))
    // faint background stars, the same every time for the same month
    val rnd = Random(recap.month.hashCode())
    repeat(160) {
        val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
        drawCircle(Color.White.copy(alpha = 0.15f + rnd.nextFloat() * 0.35f), 1.2f + rnd.nextFloat() * 2.2f, c)
    }

    centeredText(measurer, texts.title, h * 0.07f, 84f, RecapText, bold = true)
    centeredText(measurer, texts.subtitle, h * 0.07f + 112f, 40f, RecapMuted)

    // the constellation
    val left = w * 0.1f
    val right = w * 0.9f
    val top = h * 0.2f
    val bottom = h * 0.47f
    val len = recap.month.lengthOfMonth()
    val pos = recap.stars.map { s ->
        Offset(left + (s.day - 1f) / (len - 1f) * (right - left), top + s.point.y * (bottom - top))
    }
    for (i in 1 until pos.size) drawLine(RecapLine.copy(alpha = 0.45f), pos[i - 1], pos[i], strokeWidth = 3f)
    recap.stars.forEachIndexed { i, s ->
        val c = MoodBlend.blendedColor(s.point)
        val r = 9f + Intensity.amount(s.point) * 13f
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), center = pos[i], radius = r * 3.2f), r * 3.2f, pos[i])
        drawCircle(c, r, pos[i])
        drawCircle(Color.White.copy(alpha = 0.85f), r * 0.38f, pos[i])
    }

    // the companion, wearing the face of the month's most frequent shade, in a soft halo of the month's colour
    val side = w * 0.4f
    val mTop = h * 0.5f
    val mid = Offset(w / 2f, mTop + side * 0.55f)
    val glow = MoodBlend.blendedColor(recap.face)
    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.5f), Color.Transparent), center = mid, radius = side * 0.85f), side * 0.85f, mid)
    inset((w - side) / 2f, mTop, (w - side) / 2f, h - mTop - side) { drawMascot(recap.face, look) }

    centeredText(measurer, texts.days, h * 0.74f, 60f, RecapText, bold = true)
    recap.topShades.forEachIndexed { i, sc ->
        val y = h * 0.74f + 120f + i * 76f
        val c = recap.stars.filter { Shade.of(it.point) == sc.shade }.let { st ->
            MoodBlend.blendedColor(OrbPoint(st.map { it.point.x }.average().toFloat(), st.map { it.point.y }.average().toFloat()))
        }
        val label = texts.shades.getOrElse(i) { "" }
        val layout = measurer.measure(label, TextStyle(color = RecapText, fontSize = px(42f)), density = this)
        val total = 30f + 22f + layout.size.width
        val x0 = (w - total) / 2f
        drawCircle(c, 15f, Offset(x0 + 15f, y + layout.size.height / 2f))
        drawText(layout, topLeft = Offset(x0 + 52f, y))
    }
    centeredText(measurer, texts.footer, h - 110f, 38f, RecapMuted, bold = true)
}

/** Renders the card at full size, with the same drawing code as the preview. */
fun renderRecap(recap: MonthRecap, look: MascotLook, texts: RecapTexts, measurer: TextMeasurer): ImageBitmap {
    val image = ImageBitmap(RECAP_W, RECAP_H)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(RECAP_W.toFloat(), RECAP_H.toFloat())) {
        drawRecap(recap, look, texts, measurer)
    }
    return image
}

/** Writes the card to the app's cache and opens the system share sheet. Nothing is uploaded by the app itself. */
suspend fun shareRecap(ctx: Context, image: ImageBitmap, chooserTitle: String) {
    val uri = withContext(Dispatchers.IO) {
        val dir = shareCacheDir(ctx).apply { mkdirs() }
        val file = File(dir, "nalada-month.png")
        file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri) // lets the share sheet show a preview
    ctx.openShareSheet(send, chooserTitle) // never throws; without any share target nothing happens
}

/** Preview of the month card with a Share button. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RecapDialog(recap: MonthRecap, monthTitle: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val look = LocalMascotLook.current
    val fonts = LocalFontFamilyResolver.current
    val texts = RecapTexts(
        title = monthTitle,
        subtitle = stringResource(R.string.recap_subtitle),
        days = pluralStringResource(R.plurals.saved_days, recap.days, recap.days),
        shades = recap.topShades.map { "${stringResource(it.shade.label)}  ×${it.days}" },
        footer = stringResource(R.string.app_name),
    )
    val image by produceState<ImageBitmap?>(null, recap, look, texts) {
        value = withContext(Dispatchers.Default) {
            renderRecap(recap, look, texts, TextMeasurer(fonts, Density(1f), LayoutDirection.Ltr, cacheSize = 0))
        }
    }
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    val chooser = stringResource(R.string.recap_share)
    val description = stringResource(R.string.recap_image_description, monthTitle, texts.days)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(Color(0xFF07061A)).safeDrawingPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val img = image
                if (img == null) {
                    CircularProgressIndicator(color = RecapMuted)
                } else {
                    Image(
                        img, contentDescription = description,
                        modifier = Modifier.fillMaxHeight().aspectRatio(RECAP_W / RECAP_H.toFloat()).clip(RoundedCornerShape(18.dp)),
                    )
                }
            }
            Text(
                stringResource(R.string.recap_privacy), fontSize = 13.sp, lineHeight = 18.sp, color = RecapMuted,
                textAlign = TextAlign.Center, fontFamily = FontFamily.Default, modifier = Modifier.widthIn(max = 420.dp),
            )
            Button(
                onClick = {
                    val img = image ?: return@Button
                    sharing = true
                    scope.launch {
                        // a failed share (no share target, disk full) just re-enables the button
                        val _ = runCatching { shareRecap(ctx, img, chooser) }
                        sharing = false
                    }
                },
                enabled = image != null && !sharing,
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
            ) { Text(stringResource(R.string.recap_share), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close), color = RecapMuted) }
        }
    }
}

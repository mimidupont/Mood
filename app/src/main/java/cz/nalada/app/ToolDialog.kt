package cz.nalada.app

import android.provider.Settings
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class ToolPhase { INTRO, RUNNING, DONE }

/**
 * A guided minute. Starts on [initial] (by default the tool that fits [point]'s shade); the others are one tap away.
 * [onAddToNote] receives the text from the savouring tool's last screen (appended to today's draft note).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolDialog(point: OrbPoint, onDismiss: () -> Unit, onAddToNote: (String) -> Unit, initial: Tool = Tool.forShade(Shade.of(point))) {
    var toolName by rememberSaveable { mutableStateOf(initial.name) }
    val tool = Tool.valueOf(toolName)
    var phase by rememberSaveable { mutableStateOf(ToolPhase.INTRO) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(AppGradient).safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (phase == ToolPhase.RUNNING) R.string.tool_stop else R.string.close), color = Muted)
                }
            }
            Text(
                stringResource(tool.title), fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Ink,
                textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() },
            )
            when (phase) {
                ToolPhase.INTRO -> Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.height(16.dp))
                    BreathingOrb(point, scale = 0.8f, progress = 0f, modifier = Modifier.size(180.dp))
                    Text(
                        stringResource(tool.intro), fontSize = 16.sp, lineHeight = 24.sp, color = Muted, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp).widthIn(max = 420.dp),
                    )
                    Spacer(Modifier.height(24.dp))
                    PrimaryButton(stringResource(R.string.tool_start)) { phase = ToolPhase.RUNNING }
                    Text(stringResource(R.string.tool_or_try), fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        Tool.entries.filter { it != tool }.forEach { t ->
                            AssistChip(
                                onClick = { toolName = t.name },
                                label = { Text(stringResource(t.title)) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = LocalNaladaColors.current.pill, labelColor = Ink),
                            )
                        }
                    }
                }
                ToolPhase.RUNNING -> RunningTool(tool, point, Modifier.weight(1f)) { phase = ToolPhase.DONE }
                ToolPhase.DONE -> DoneScreen(
                    tool, Modifier.weight(1f),
                    onAgain = { phase = ToolPhase.RUNNING },
                    onClose = onDismiss,
                    onAddToNote = { onAddToNote(it); onDismiss() },
                )
            }
        }
    }
}

@Composable
private fun RunningTool(tool: Tool, point: OrbPoint, modifier: Modifier, onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val motion = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val haptic = LocalHapticFeedback.current
    // Saveable (T36, R17): rotation or process death mid-minute continues where it was instead of starting at 0:60.
    var elapsed by rememberSaveable(tool) { mutableLongStateOf(0L) }
    var shownStep by rememberSaveable(tool) { mutableIntStateOf(0) }

    // The screen stays on for the minute.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Time only runs while the app is visible (frames stop in the background), so leaving pauses the minute.
    LaunchedEffect(tool) {
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            elapsed += (now - last).coerceIn(0L, 100L)
            last = now
            val at = tool.stepAt(elapsed)
            if (at == null) { onFinished(); break }
            if (at.first != shownStep) {
                shownStep = at.first
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) // a soft tick at each new step
            }
        }
    }

    val at = tool.stepAt(elapsed)
    val step = tool.steps[(at?.first ?: tool.steps.lastIndex)]
    val total = tool.totalSeconds * 1000L
    val remaining = ((total - elapsed).coerceAtLeast(0L) + 999L) / 1000L
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val t = if (motion) elapsed / 1000f else 0f
        BreathingOrb(
            point,
            scale = orbScale(step.kind, at?.second ?: 1f, t),
            progress = elapsed.toFloat() / total,
            modifier = Modifier.size(260.dp),
        )
        Text(
            stringResource(step.text), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp).widthIn(max = 420.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text("0:%02d".format(remaining), fontSize = 14.sp, color = Muted, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun DoneScreen(tool: Tool, modifier: Modifier, onAgain: () -> Unit, onClose: () -> Unit, onAddToNote: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.CALM, Modifier.size(120.dp))
        Text(
            stringResource(R.string.tool_done), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp),
        )
        if (tool == Tool.SAVOR) {
            NoKeyboardLearning {
                OutlinedTextField(
                    value = text, onValueChange = { text = it.take(200) },
                    label = { Text(stringResource(R.string.tool_savor_note_label)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (text.isNotBlank()) PrimaryButton(stringResource(R.string.tool_savor_add)) { onAddToNote(text.trim()) }
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onAgain, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.tool_again), color = Indigo) }
        if (tool != Tool.SAVOR || text.isBlank()) PrimaryButton(stringResource(R.string.close), onClose)
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

/** The orb in its own colour, growing and shrinking with the step; a thin ring shows how much of the minute is done. */
@Composable
private fun BreathingOrb(point: OrbPoint, scale: Float, progress: Float, modifier: Modifier) {
    val color = MoodBlend.blendedColor(point)
    val arc = Indigo
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val max = size.minDimension / 2f * 0.86f
            val r = max * scale
            drawCircle(color.copy(alpha = 0.18f), r * 1.18f, center)
            drawCircle(
                // the orb's gloss is drawing, like the mood colours: it stays the same in both themes
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), color), center = center - Offset(r * 0.3f, r * 0.35f), radius = r * 1.4f), // fixed colour
                r, center,
            )
            val stroke = 4.dp.toPx()
            val ring = size.minDimension / 2f - stroke
            drawCircle(Color.White.copy(alpha = 0.7f), ring, center, style = Stroke(stroke)) // fixed colour: orb drawing
            drawArc(
                arc, -90f, 360f * progress.coerceIn(0f, 1f), useCenter = false,
                topLeft = center - Offset(ring, ring), size = Size(ring * 2f, ring * 2f), style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}

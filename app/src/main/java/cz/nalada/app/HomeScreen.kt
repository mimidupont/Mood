package cz.nalada.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun HomeScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val savedEntry by vm.today.collectAsStateWithLifecycle()
    val dateKey by vm.todayDate.collectAsStateWithLifecycle() // a new day starts a fresh draft
    var x by rememberSaveable(dateKey) { mutableFloatStateOf(0.70f) }
    var y by rememberSaveable(dateKey) { mutableFloatStateOf(0.36f) }
    var note by rememberSaveable(dateKey) { mutableStateOf("") }
    var triggerStr by rememberSaveable(dateKey) { mutableStateOf("") } // canonical comma-separated Trigger names
    var touched by rememberSaveable(dateKey) { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var showCompanion by rememberSaveable { mutableStateOf(false) }
    var showTool by rememberSaveable { mutableStateOf(false) }
    val companion by vm.companion.collectAsStateWithLifecycle()
    val days by vm.dayCount.collectAsStateWithLifecycle()

    // Restore today's saved entry once, unless the user has already started editing.
    LaunchedEffect(savedEntry) {
        val e = savedEntry
        if (e != null && !touched) { x = e.x; y = e.y; note = e.note; triggerStr = e.triggers }
    }

    val point = OrbPoint(x, y)
    val shares = MoodBlend.top3(point)
    val isSaved = savedEntry?.let { it.x == x && it.y == y && it.note.trim() == note.trim() && it.triggers == triggerStr } == true
    val detailCount = parseTriggers(triggerStr).size + if (note.isNotBlank()) 1 else 0
    val haptic = LocalHapticFeedback.current
    val today = dateKey.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.getDefault()),
    )

    Column(modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(today, fontSize = 14.sp, color = Muted)
                Text(
                    stringResource(R.string.how_do_you_feel),
                    fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            val companionLabel = stringResource(R.string.companion_open, companion.name)
            Mascot(
                point,
                Modifier.size(80.dp).clickable(onClickLabel = companionLabel, role = Role.Button) { showCompanion = true },
            )
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // The glow reaches ~1.27x the orb's radius, so leave room for it: on short screens the orb gets smaller
            // instead of its glow running over the texts above and below.
            val side = minOf(264.dp, maxWidth / ORB_GLOW, maxHeight / ORB_GLOW)
            OrbPicker(
                point = point,
                onPointChange = { p ->
                    // a light tick whenever the named shade or the intensity changes, so small moves are felt too
                    if (Shade.of(p) != Shade.of(point) || Intensity.of(p) != Intensity.of(point)) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    touched = true
                    x = p.x; y = p.y
                },
                modifier = Modifier.size(side),
            )
        }

        Text(
            if (touched) stringResource(shares.first().mood.phrase) else stringResource(R.string.drag_hint),
            fontSize = 14.sp, lineHeight = 20.sp, color = Muted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        )
        Text(
            stringResource(R.string.mood_today),
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        MoodReadout(point)

        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            TextButton(onClick = { showDetails = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(
                    if (detailCount > 0) stringResource(R.string.details_button_filled, detailCount) else stringResource(R.string.details_button),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Indigo, textAlign = TextAlign.Center,
                )
            }
            TextButton(onClick = { showTool = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.tool_button),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Indigo, textAlign = TextAlign.Center,
                )
            }
        }

        Button(
            onClick = { vm.saveToday(point, note, triggerStr) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        ) {
            Text(
                stringResource(if (isSaved) R.string.saved_today else R.string.save_orb),
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (showDetails) {
        DetailsSheet(
            triggers = parseTriggers(triggerStr),
            note = note,
            onTriggersChange = { triggerStr = serializeTriggers(it); touched = true },
            onNoteChange = { note = it; touched = true },
            onDismiss = { showDetails = false },
        )
    }
    if (showCompanion) {
        CompanionSheet(
            point = point,
            days = days,
            settings = companion,
            onNameChange = vm::setCompanionName,
            onAccessoryChange = vm::setAccessory,
            onDismiss = { showCompanion = false },
        )
    }
    if (showTool) {
        ToolDialog(
            point = point,
            onDismiss = { showTool = false },
            onAddToNote = { moment ->
                note = (if (note.isBlank()) moment else note.trimEnd() + "\n" + moment).take(NOTE_MAX)
                touched = true
            },
        )
    }
}

package cz.nalada.app

import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The orb's starting point for a day without an entry: the same spot as a new day on Dnes. */
internal const val NEW_DAY_X = 0.70f
internal const val NEW_DAY_Y = 0.36f

/**
 * Fill in ([existing] == null) or edit a past day from Kalendář: the same orb, readout, tags and note as Dnes, saved
 * with [onSave]. Closing without saving keeps the day as it was. For a new day, Save waits for the orb to be touched,
 * like on Dnes, so an untouched draft never records a mood nobody chose.
 */
/**
 * Whether closing the editor now would lose something (T23). A new day counts as changed once the orb was moved or
 * a note or trigger was added; a saved day once anything differs from what is stored. Triggers compare as sets, so
 * ticking one on and off again is not a change.
 */
internal fun dayEditChanged(
    existing: MoodEntry?,
    x: Float,
    y: Float,
    note: String,
    triggers: String,
    customTags: String,
    orbTouched: Boolean,
): Boolean =
    if (existing == null) orbTouched || note.isNotBlank() || parseTriggers(triggers).isNotEmpty() || parseCustomTags(customTags).isNotEmpty()
    else x != existing.x || y != existing.y || note != existing.note || parseTriggers(triggers) != existing.triggerSet() ||
        parseCustomTags(customTags) != parseCustomTags(existing.customTags)

@Composable
fun DayEditorDialog(
    date: LocalDate,
    existing: MoodEntry?,
    tags: List<CustomTag>,
    onCreateTag: (label: String, builtIn: List<String>) -> MoodViewModel.NewTag,
    onSave: (OrbPoint, note: String, triggers: String, customTags: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val key = date.toString()
    var x by rememberSaveable(key) { mutableFloatStateOf(existing?.x ?: NEW_DAY_X) }
    var y by rememberSaveable(key) { mutableFloatStateOf(existing?.y ?: NEW_DAY_Y) }
    var note by rememberSaveable(key) { mutableStateOf(existing?.note.orEmpty()) }
    var triggerStr by rememberSaveable(key) { mutableStateOf(existing?.triggers.orEmpty()) }
    var customStr by rememberSaveable(key) { mutableStateOf(existing?.customTags.orEmpty()) } // T45
    var orbTouched by rememberSaveable(key) { mutableStateOf(false) }
    var showDetails by rememberSaveable(key) { mutableStateOf(false) }
    val point = OrbPoint(x, y)
    val haptic = LocalHapticFeedback.current
    val label = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(appLocale()))
    val detailCount = parseTriggers(triggerStr).size + customTagLabels(customStr, tags).size + if (note.isNotBlank()) 1 else 0
    // Back, predictive back and "Zavřít" all come here: with changes, ask before a filled-in day is thrown away (T23).
    var confirmDiscard by rememberSaveable(key) { mutableStateOf(false) }
    val requestClose = {
        if (dayEditChanged(existing, x, y, note, triggerStr, customStr, orbTouched)) confirmDiscard = true else onDismiss()
    }

    // decorFitsSystemWindows = false: the gradient reaches under the system bars and safeDrawingPadding does the
    // spacing, also on Android 15+ where the platform no longer pads a full-screen dialog's window (T36, L11).
    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(Modifier.fillMaxSize().background(AppGradient).safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, fontSize = 13.sp, color = Muted)
                    Text(
                        stringResource(if (existing == null) R.string.day_fill_title else R.string.day_edit_title),
                        fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Ink,
                        modifier = Modifier.padding(top = 2.dp).semantics { heading() },
                    )
                }
                TextButton(onClick = requestClose, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.close), color = Muted)
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(320.dp, maxWidth / ORB_GLOW, maxHeight / ORB_GLOW)
                OrbPicker(
                    point = point,
                    onPointChange = { p ->
                        if (Shade.of(p) != Shade.of(point) || Intensity.of(p) != Intensity.of(point)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        orbTouched = true
                        x = p.x; y = p.y
                    },
                    modifier = Modifier.size(side),
                )
            }

            FitText(
                if (orbTouched || existing != null) stringResource(MoodBlend.top3(point).first().mood.phrase)
                else stringResource(R.string.drag_hint),
                maxSize = 14.sp, minSize = 11.sp, color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
            MoodReadout(point, compact = true)
            TextButton(
                onClick = { showDetails = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 2.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = Indigo),
            ) {
                FitText(
                    if (detailCount > 0) stringResource(R.string.details_button_filled, detailCount) else stringResource(R.string.details_button),
                    maxSize = 14.sp, minSize = 11.sp, fontWeight = FontWeight.Medium,
                )
            }
            Button(
                onClick = { onSave(point, note, triggerStr, customStr) },
                enabled = orbTouched || existing != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent,
                    disabledContainerColor = LocalNaladaColors.current.disabled, disabledContentColor = Muted,
                ),
            ) { Text(stringResource(R.string.day_save), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title), fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text(stringResource(R.string.discard_body, label), fontSize = 15.sp, lineHeight = 22.sp, color = Ink) },
            confirmButton = {
                TextButton(
                    onClick = { confirmDiscard = false; onDismiss() },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.discard_confirm), color = DANGER, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                // the safe choice is the default-looking one: keep editing
                TextButton(onClick = { confirmDiscard = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.discard_keep), color = Indigo, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    if (showDetails) {
        DetailsSheet(
            triggers = parseTriggers(triggerStr),
            custom = parseCustomTags(customStr),
            tags = tags,
            note = note,
            onTriggersChange = { triggerStr = serializeTriggers(it) },
            onCustomChange = { customStr = serializeCustomTags(it) },
            onCreateTag = onCreateTag,
            onNoteChange = { note = it },
            onDismiss = { showDetails = false },
        )
    }
}

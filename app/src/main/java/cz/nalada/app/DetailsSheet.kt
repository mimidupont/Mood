package cz.nalada.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val NOTE_MAX = 500

/**
 * Adds [moment] to [note] as a new line (or as the whole note if it is empty), capped at [NOTE_MAX].
 * Trailing blank lines of the note are dropped first, so the moment never ends up after an empty line.
 */
internal fun appendToNote(note: String, moment: String): String {
    val m = moment.trim()
    if (m.isEmpty()) return note
    return (if (note.isBlank()) m else note.trimEnd() + "\n" + m).take(NOTE_MAX)
}

/** True if the draft [note] / [triggers] differ from what is stored for [saved] (nothing to store if they match). */
internal fun detailsChanged(saved: MoodEntry, note: String, triggers: String): Boolean =
    saved.note != note.trim() || saved.triggers != triggers

/** Bottom sheet for today's trigger tags and a short note. Edits are applied live; saving is on the Home screen. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailsSheet(
    triggers: Set<Trigger>,
    note: String,
    onTriggersChange: (Set<Trigger>) -> Unit,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.details_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Trigger.entries.forEach { t ->
                    val on = t in triggers
                    FilterChip(
                        selected = on,
                        onClick = { onTriggersChange(if (on) triggers - t else triggers + t) },
                        label = { Text(stringResource(t.label), fontSize = 14.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE9E6FB),
                            selectedLabelColor = Color(0xFF2E2594),
                            labelColor = Ink,
                        ),
                    )
                }
            }
            NoKeyboardLearning {
                OutlinedTextField(
                    value = note,
                    onValueChange = { onNoteChange(it.take(NOTE_MAX)) },
                    label = { Text(stringResource(R.string.note_label)) },
                    supportingText = { Text("${note.length} / $NOTE_MAX", color = Muted) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White),
            ) { Text(stringResource(R.string.done), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

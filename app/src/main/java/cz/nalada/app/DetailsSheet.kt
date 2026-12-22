package cz.nalada.app

import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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

/** True if the draft note and tags differ from what is stored for [saved] (nothing to store if they match). */
internal fun detailsChanged(saved: MoodEntry, note: String, triggers: String, customTags: String): Boolean =
    saved.note != note.trim() || saved.triggers != triggers ||
        parseCustomTags(saved.customTags) != parseCustomTags(customTags)

/** Bottom sheet for today's trigger tags and a short note. Edits are applied live; saving is on the Home screen. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailsSheet(
    triggers: Set<Trigger>,
    custom: Set<String>,
    tags: List<CustomTag>,
    note: String,
    onTriggersChange: (Set<Trigger>) -> Unit,
    onCustomChange: (Set<String>) -> Unit,
    onCreateTag: (label: String, builtIn: List<String>) -> MoodViewModel.NewTag,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LocalNaladaColors.current.card) {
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
                        colors = tagChipColors(),
                    )
                }
                // tags of your own (T45): the visible ones, and a hidden one only if this day already has it
                offeredTags(tags, custom).forEach { t ->
                    val on = t.id in custom
                    FilterChip(
                        selected = on,
                        onClick = { onCustomChange(if (on) custom - t.id else custom + t.id) },
                        label = { Text(t.label, fontSize = 14.sp) },
                        colors = tagChipColors(),
                    )
                }
                if (hasRoomForTag(tags)) {
                    FilterChip(
                        selected = false,
                        onClick = { adding = true },
                        label = { Text(stringResource(R.string.tag_add), fontSize = 14.sp, color = Indigo) },
                        colors = tagChipColors(),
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
                colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
            ) { Text(stringResource(R.string.done), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
    if (adding) {
        AddTagDialog(
            onCreate = { label, builtIn ->
                val r = onCreateTag(label, builtIn)
                if (r is MoodViewModel.NewTag.Created) { onCustomChange(custom + r.id); adding = false }
                r
            },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun tagChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LocalNaladaColors.current.chip,
    selectedLabelColor = LocalNaladaColors.current.chipText,
    labelColor = Ink,
)

/** Built-in tag labels in the current language: a tag of your own may not repeat one. */
@Composable
fun builtInTagLabels(): List<String> = Trigger.entries.map { stringResource(it.label) }

/** "+ Vlastní": one field; the tag is created and selected at once. Duplicates are refused with a calm line. */
@Composable
private fun AddTagDialog(onCreate: (String, List<String>) -> MoodViewModel.NewTag, onDismiss: () -> Unit) {
    val builtIn = builtInTagLabels()
    TagNameDialog(
        title = stringResource(R.string.tag_add_title),
        initial = "",
        confirm = stringResource(R.string.tag_create),
        submit = { label ->
            when (val r = onCreate(label, builtIn)) {
                is MoodViewModel.NewTag.Created -> TagCheck.Ok(label)
                is MoodViewModel.NewTag.Refused -> r.why
            }
        },
        onDismiss = onDismiss,
    )
}

/** Field for a tag name, used to add (sheet) and to rename (Profil). [submit] returns why it was refused, or Ok. */
@Composable
fun TagNameDialog(title: String, initial: String, confirm: String, submit: (String) -> TagCheck, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    var refused by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalNaladaColors.current.card,
        title = { Text(title, fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            NoKeyboardLearning {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(TAG_LABEL_MAX); refused = false },
                    placeholder = { Text(stringResource(R.string.tag_hint), color = Muted) },
                    singleLine = true,
                    isError = refused,
                    supportingText = { if (refused) Text(stringResource(R.string.tag_exists)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (submit(text)) {
                        is TagCheck.Ok -> Unit
                        TagCheck.Exists -> refused = true
                        TagCheck.Blank, TagCheck.Full -> onDismiss()
                    }
                },
                enabled = cleanTagLabel(text).isNotEmpty(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(confirm, color = Indigo, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel), color = Muted) }
        },
    )
}

package cz.nalada.app

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
private fun writtenOn(note: SelfNote): String {
    val day = Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
    return stringResource(R.string.selfnote_written, day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(appLocale())))
}

/**
 * Writing or editing one line (T44). The keyboard is asked not to learn from it (T34). [initial] is the text when
 * editing. Save is enabled once there is something to keep.
 */
@Composable
fun SelfNoteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalNaladaColors.current.card,
        title = { Text(stringResource(R.string.selfnote_title), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column {
                Text(stringResource(R.string.selfnote_write), fontSize = 14.sp, lineHeight = 20.sp, color = Muted)
                NoKeyboardLearning {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(SELF_NOTE_MAX) },
                        label = { Text(stringResource(R.string.selfnote_label)) },
                        supportingText = { Text("${text.length} / $SELF_NOTE_MAX") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) }, enabled = cleanSelfNote(text) != null, modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.selfnote_save), color = Indigo, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel), color = Muted) }
        },
    )
}

/** Deleting a line always asks first (hard rule 5). */
@Composable
fun SelfNoteDeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalNaladaColors.current.card,
        title = { Text(stringResource(R.string.selfnote_delete_title), fontWeight = FontWeight.Bold, color = Ink) },
        text = { Text(stringResource(R.string.selfnote_delete_body), fontSize = 15.sp, lineHeight = 22.sp, color = Ink) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.selfnote_delete), color = DANGER, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cancel), color = Indigo) }
        },
    )
}

/** On a good day: "Napiš si větu pro těžší den." Not shown once [SELF_NOTES_MAX] lines exist (the caller checks). */
@Composable
fun SelfNoteWriteCard(onWrite: (String) -> Unit) {
    var writing by rememberSaveable { mutableStateOf(false) }
    SoftCard {
        TextButton(
            onClick = { writing = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp),
        ) {
            Text(stringResource(R.string.selfnote_write), fontSize = 15.sp, color = Indigo, fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth())
        }
    }
    if (writing) {
        SelfNoteDialog("", onSave = { onWrite(it); writing = false }, onDismiss = { writing = false })
    }
}

/**
 * On a hard day: "Máš tu vzkaz od sebe." The line shows only after a tap: an old line can hurt, so reading it is a
 * choice. The same line all day ([pickSelfNote]); "Jiný vzkaz" moves on; "Smazat" asks first.
 */
@Composable
fun SelfNoteReadCard(notes: List<SelfNote>, today: LocalDate, onDelete: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var skip by rememberSaveable(today.toString()) { mutableIntStateOf(0) }
    var confirmDelete by rememberSaveable { mutableStateOf<String?>(null) }
    val note = pickSelfNote(notes, today, skip) ?: return
    SoftCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.selfnote_waiting), fontSize = 15.sp, color = Ink)
            if (!open) {
                TextButton(onClick = { open = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.selfnote_open), color = Indigo, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text("„${note.text}“", fontSize = 17.sp, lineHeight = 25.sp, color = Ink, modifier = Modifier.padding(top = 4.dp))
                Text(writtenOn(note), fontSize = 13.sp, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notes.size > 1) {
                        TextButton(onClick = { skip++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.selfnote_other), color = Indigo)
                        }
                    }
                    TextButton(onClick = { confirmDelete = note.id }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.selfnote_delete), color = Muted)
                    }
                }
            }
        }
    }
    confirmDelete?.let { id ->
        SelfNoteDeleteDialog(onConfirm = { onDelete(id); confirmDelete = null }, onDismiss = { confirmDelete = null })
    }
}

/** Profil › "Vzkazy pro sebe": every line with its date; tap to edit, delete with a confirmation. */
@Composable
fun SelfNotesCard(vm: MoodViewModel) {
    val notes by vm.selfNotes.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf<String?>(null) }
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.selfnote_title))
            if (notes.isEmpty()) {
                Text(stringResource(R.string.selfnote_none), fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(vertical = 8.dp))
            }
            notes.forEach { n ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.selfnote_edit)) { editing = n.id }
                            .padding(vertical = 6.dp),
                    ) {
                        Text(n.text, fontSize = 15.sp, lineHeight = 21.sp, color = Ink)
                        Text(writtenOn(n), fontSize = 12.sp, color = Muted)
                    }
                    TextButton(onClick = { confirmDelete = n.id }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.selfnote_delete), color = Muted)
                    }
                }
            }
        }
    }
    editing?.let { id ->
        val n = notes.firstOrNull { it.id == id }
        if (n == null) editing = null else SelfNoteDialog(n.text, onSave = { vm.editSelfNote(n, it); editing = null }, onDismiss = { editing = null })
    }
    confirmDelete?.let { id ->
        SelfNoteDeleteDialog(onConfirm = { vm.deleteSelfNote(id); confirmDelete = null }, onDismiss = { confirmDelete = null })
    }
}

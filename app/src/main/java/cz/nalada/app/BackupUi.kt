package cz.nalada.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/** MIME types offered when picking a backup: some file pickers list .json files as octet-stream or plain text. */
private val BACKUP_PICK_TYPES = arrayOf("application/json", "application/octet-stream", "text/plain")

/** CSV column names and value labels in the current in-app language. */
private fun Context.csvLabels() = CsvLabels(
    header = listOf(
        getString(R.string.csv_date), getString(R.string.csv_shade), getString(R.string.csv_intensity),
        getString(R.string.csv_top_mood), getString(R.string.csv_tags), getString(R.string.csv_note),
    ),
    shade = { getString(it.label) },
    intensity = { getString(it.label) },
    mood = { getString(it.label) },
    trigger = { getString(it.label) },
)

/**
 * "Záloha" in Nastavení: save a backup, restore from one, or save a readable table. Files go only where the user picks
 * them in the system file picker (Storage Access Framework): no storage permission, no network.
 */
@Composable
fun BackupCard(vm: MoodViewModel) {
    val ctx = LocalContext.current
    val pending by vm.pendingImport.collectAsStateWithLifecycle()
    val notice by vm.backupNotice.collectAsStateWithLifecycle()
    // suggested file names follow the in-app language (T21)
    val backupPrefix = stringResource(R.string.backup_file_prefix)
    val csvPrefix = stringResource(R.string.csv_file_prefix)

    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri, ctx.csvLabels())
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.previewImport(uri)
    }

    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.backup_title))
            Text(
                stringResource(R.string.backup_desc),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(top = 4.dp),
            )
            LinkRow(stringResource(R.string.backup_save)) { saveBackup.launch(backupFileName(backupPrefix, LocalDate.now())) }
            LinkRow(stringResource(R.string.backup_restore)) { openBackup.launch(BACKUP_PICK_TYPES) }
            LinkRow(stringResource(R.string.backup_csv)) { saveCsv.launch(csvFileName(csvPrefix, LocalDate.now())) }
        }
    }

    // Kept apart from the backup actions and in a warning colour, so it is never tapped by mistake.
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.delete_all_title))
            TextButton(onClick = { confirmDeleteAll = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(
                    stringResource(R.string.delete_all), fontSize = 16.sp, color = DANGER, fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (confirmDeleteAll) {
        DeleteAllDialog(
            onBackupFirst = { confirmDeleteAll = false; saveBackup.launch(backupFileName(backupPrefix, LocalDate.now())) },
            onConfirm = { confirmDeleteAll = false; vm.deleteAllData() },
            onCancel = { confirmDeleteAll = false },
        )
    }

    pending?.let { ImportConfirmDialog(it, onConfirm = vm::confirmImport, onCancel = vm::cancelImport) }

    // Successes are a short toast; problems get a dialog, so the reason can be read in full.
    val n = notice ?: return
    val problem = when (n) {
        BackupNotice.SaveFailed -> R.string.backup_save_failed
        is BackupNotice.Error -> when (n.error) {
            BackupError.UNREADABLE -> R.string.backup_error_unreadable
            BackupError.FUTURE_FORMAT -> R.string.backup_error_future
            BackupError.NO_ENTRIES -> R.string.backup_error_empty
        }
        BackupNotice.BackupSaved, BackupNotice.CsvSaved, is BackupNotice.Imported, BackupNotice.DataDeleted -> null
    }
    if (problem != null) {
        AlertDialog(
            onDismissRequest = vm::clearBackupNotice,
            containerColor = Color.White,
            title = { Text(stringResource(R.string.backup_title), fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text(stringResource(problem), fontSize = 15.sp, lineHeight = 22.sp, color = Ink) },
            confirmButton = { TextButton(onClick = vm::clearBackupNotice) { Text(stringResource(R.string.close), color = Indigo) } },
        )
        return
    }
    val text = when (n) {
        BackupNotice.BackupSaved -> stringResource(R.string.backup_saved)
        BackupNotice.CsvSaved -> stringResource(R.string.csv_saved)
        is BackupNotice.Imported ->
            if (n.days == 0) stringResource(R.string.backup_nothing_new)
            else pluralStringResource(R.plurals.backup_imported, n.days, n.days)
        BackupNotice.DataDeleted -> stringResource(R.string.delete_all_done)
        BackupNotice.SaveFailed, is BackupNotice.Error -> ""
    }
    LaunchedEffect(n) {
        Toast.makeText(ctx, text, Toast.LENGTH_LONG).show()
        vm.clearBackupNotice()
    }
}

/** A deep red for destructive actions (about 6.5:1 on white). */
internal val DANGER = Color(0xFFB3261E)

/** Everything that will go, a way to save a backup first, and a clearly worded confirm. */
@Composable
private fun DeleteAllDialog(onBackupFirst: () -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color.White,
        title = { Text(stringResource(R.string.delete_all_confirm_title), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.delete_all_body), fontSize = 15.sp, lineHeight = 22.sp, color = Ink)
                Text(stringResource(R.string.delete_all_backup_hint), fontSize = 14.sp, lineHeight = 20.sp, color = Muted)
                TextButton(onClick = onBackupFirst, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.delete_all_backup_first), color = Indigo, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete_all_confirm), color = DANGER, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = Indigo) } },
    )
}

/** The summary before an import writes anything: how many days, how many overlap (the newer one wins), what is skipped. */
@Composable
private fun ImportConfirmDialog(preview: ImportPreview, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val plan = preview.plan
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color.White,
        title = { Text(stringResource(R.string.backup_restore), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val body = 15.sp
                Text(pluralStringResource(R.plurals.backup_found, plan.total, plan.total), fontSize = body, lineHeight = 22.sp, color = Ink)
                if (plan.overlap > 0) {
                    Text(pluralStringResource(R.plurals.backup_overlap, plan.overlap, plan.overlap), fontSize = body, lineHeight = 22.sp, color = Ink)
                }
                if (preview.skipped > 0) {
                    Text(pluralStringResource(R.plurals.backup_skipped, preview.skipped, preview.skipped), fontSize = body, lineHeight = 22.sp, color = Ink)
                }
                Text(stringResource(R.string.backup_keep), fontSize = 13.sp, lineHeight = 19.sp, color = Muted)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.backup_restore_confirm), color = Indigo, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel), color = Muted) } },
    )
}

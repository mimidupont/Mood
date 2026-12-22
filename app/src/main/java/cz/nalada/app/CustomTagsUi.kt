package cz.nalada.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Profil › "Vlastní štítky" (T45): rename, hide or show, delete. Kept out of the details sheet on purpose: deleting
 * changes saved days, and T31 would then reload Dnes and drop an orb that is not saved yet.
 */
@Composable
fun CustomTagsCard(vm: MoodViewModel) {
    val tags by vm.customTags.collectAsStateWithLifecycle()
    val entries by vm.allEntries.collectAsStateWithLifecycle()
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val builtIn = builtInTagLabels()
    val room = hasRoomForTag(tags)
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.tag_manage))
            if (tags.isEmpty()) {
                Text(stringResource(R.string.tag_none), fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(vertical = 8.dp))
            }
            tags.forEach { t ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.tag_rename)) { renaming = t.id }
                            .padding(vertical = 6.dp),
                    ) {
                        Text(t.label, fontSize = 15.sp, color = if (t.hidden) Muted else Ink)
                        if (t.hidden) Text(stringResource(R.string.tag_hidden), fontSize = 12.sp, color = Muted)
                    }
                    TextButton(
                        onClick = { vm.setTagHidden(t.id, !t.hidden) },
                        enabled = !t.hidden || room,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(if (t.hidden) R.string.tag_show else R.string.tag_hide), color = Indigo) }
                    TextButton(onClick = { deleting = t.id }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.selfnote_delete), color = Muted)
                    }
                }
            }
            if (!room && tags.any { it.hidden }) {
                Text(
                    stringResource(R.string.tag_limit, CUSTOM_TAGS_MAX),
                    fontSize = 12.sp, lineHeight = 17.sp, color = Muted, modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
    }
    renaming?.let { id ->
        val t = tags.firstOrNull { it.id == id }
        if (t == null) {
            renaming = null
        } else {
            TagNameDialog(
                title = stringResource(R.string.tag_rename),
                initial = t.label,
                confirm = stringResource(R.string.selfnote_save),
                submit = { label -> vm.renameTag(id, label, builtIn).also { if (it is TagCheck.Ok) renaming = null } },
                onDismiss = { renaming = null },
            )
        }
    }
    deleting?.let { id ->
        val t = tags.firstOrNull { it.id == id }
        if (t == null) {
            deleting = null
        } else {
            val days = daysWithTag(entries, id)
            AlertDialog(
                onDismissRequest = { deleting = null },
                containerColor = LocalNaladaColors.current.card,
                title = { Text(stringResource(R.string.tag_delete_title, t.label), fontWeight = FontWeight.Bold, color = Ink) },
                text = {
                    Text(
                        if (days > 0) pluralStringResource(R.plurals.tag_delete_days, days, days) else stringResource(R.string.tag_delete_unused),
                        fontSize = 15.sp, lineHeight = 22.sp, color = Ink,
                    )
                },
                confirmButton = {
                    TextButton(onClick = { vm.deleteTag(id); deleting = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.selfnote_delete), color = DANGER, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleting = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cancel), color = Indigo)
                    }
                },
            )
        }
    }
}

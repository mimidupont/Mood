package cz.nalada.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Each language is named in itself, so someone who can't read the current one still finds theirs. */
private val LANGUAGE_NAMES = mapOf(
    LanguagePrefs.CS to "Čeština",
    LanguagePrefs.SK to "Slovenčina",
    LanguagePrefs.EN to "English",
)
private val languages = LanguagePrefs.SUPPORTED.map { it to LANGUAGE_NAMES.getValue(it) }

/** Shown once, right after install. The text is deliberately bilingual because no language is chosen yet. */
@Composable
fun LanguageSetupScreen(suggested: String, onPick: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppGradient).safeDrawingPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.JOY, Modifier.size(120.dp))
        Text("Nálada", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text(
            "Zvol jazyk · Zvoľ jazyk · Choose language",
            fontSize = 16.sp, color = Muted, modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )
        languages.sortedByDescending { it.first == suggested }.forEach { (code, label) ->
            val primary = code == suggested
            Button(
                onClick = { onPick(code) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 12.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (primary) Indigo else LocalNaladaColors.current.chip,
                    contentColor = if (primary) LocalNaladaColors.current.onAccent else LocalNaladaColors.current.chipText,
                ),
            ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: MoodViewModel,
    current: String,
    onLanguage: (String) -> Unit,
    onShowIntro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_profile), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink)
        SoftCard {
            Column(Modifier.padding(vertical = 8.dp, horizontal = 18.dp)) {
                Text(
                    stringResource(R.string.language_label),
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 10.dp),
                )
                LanguageDropdown(current, onLanguage)
            }
        }
        AppearanceCard(vm.themeMode, vm::chooseTheme) // T46
        val resets by vm.dataResets.collectAsStateWithLifecycle()
        ReminderCard(resets)
        PrivacyCard(vm)
        CustomTagsCard(vm) // T45
        SelfNotesCard(vm) // T44
        BackupCard(vm)
        HelpCard()
        AboutCard()
        TextButton(onClick = onShowIntro, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.show_intro), color = Indigo, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * One row showing the current language; tapping it opens a short menu. Scales to more languages than a radio list
 * and keeps the Profil card short.
 */
@Composable
private fun LanguageDropdown(current: String, onLanguage: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = LANGUAGE_NAMES[current] ?: LANGUAGE_NAMES.getValue(LanguagePrefs.CS)
    val heading = stringResource(R.string.language_label)
    Box(Modifier.padding(top = 8.dp, bottom = 10.dp)) {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(14.dp),
            color = LocalNaladaColors.current.panel,
            border = BorderStroke(1.dp, LocalNaladaColors.current.panelBorder),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics {
                role = Role.DropdownList
                contentDescription = "$heading: $label"
            },
        ) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                Text(if (open) "▴" else "▾", fontSize = 18.sp, color = Muted)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            languages.forEach { (code, name) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            name, fontSize = 16.sp, color = if (code == current) Indigo else Ink,
                            fontWeight = if (code == current) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (code == current) ({ Text("✓", color = Indigo, fontWeight = FontWeight.Bold) }) else null,
                    onClick = { open = false; if (code != current) onLanguage(code) },
                    modifier = Modifier.heightIn(min = 48.dp).semantics { selected = code == current },
                )
            }
        }
    }
}

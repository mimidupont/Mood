package cz.nalada.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val languages = listOf(LanguagePrefs.CS to "Čeština", LanguagePrefs.SK to "Slovenčina")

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
            "Zvol jazyk · Zvoľ jazyk",
            fontSize = 16.sp, color = Muted, modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )
        languages.sortedByDescending { it.first == suggested }.forEach { (code, label) ->
            val primary = code == suggested
            Button(
                onClick = { onPick(code) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 12.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (primary) Indigo else Color(0xFFE9E6FB),
                    contentColor = if (primary) Color.White else Color(0xFF2E2594),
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
        Text(stringResource(R.string.tab_settings), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink)
        SoftCard {
            Column(Modifier.padding(vertical = 8.dp, horizontal = 18.dp)) {
                Text(
                    stringResource(R.string.language_label),
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 10.dp),
                )
                languages.forEach { (code, label) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = current == code, role = Role.RadioButton, onClick = { onLanguage(code) }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = current == code, onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = Indigo, unselectedColor = Muted),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(label, fontSize = 16.sp, color = Ink)
                    }
                }
            }
        }
        ReminderCard()
        PrivacyCard()
        BackupCard(vm)
        HelpCard()
        AboutCard()
        TextButton(onClick = onShowIntro, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.show_intro), color = Indigo, fontWeight = FontWeight.Medium)
        }
    }
}

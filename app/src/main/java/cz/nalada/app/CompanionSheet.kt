package cz.nalada.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The companion: its name, how far its plant has grown and the accessories it can wear.
 * Growth counts every saved day ever, so there is nothing to lose: no streaks, no wilting.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun CompanionSheet(
    point: OrbPoint,
    days: Int,
    settings: CompanionSettings,
    onNameChange: (String) -> Unit,
    onAccessoryChange: (Accessory) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(settings.name) }
    val commit = { if (name.isNotBlank() && name.trim() != settings.name) onNameChange(name) }
    val look = MascotLook.of(days, settings.accessory)

    ModalBottomSheet(onDismissRequest = { commit(); onDismiss() }, containerColor = LocalNaladaColors.current.card) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Mascot(point, Modifier.size(150.dp), look)
            Text(
                settings.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(look.growth.label) + " · " + pluralStringResource(R.plurals.saved_days, days, days),
                fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center,
            )
            val next = Growth.next(days)
            if (next != null) {
                val (stage, missing) = next
                val from = look.growth.fromDays
                LinearProgressIndicator(
                    progress = { (days - from).toFloat() / (stage.fromDays - from) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    color = Indigo, trackColor = LocalNaladaColors.current.chip,
                )
                Text(
                    pluralStringResource(R.plurals.growth_next, missing, missing, stringResource(stage.label)),
                    fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center,
                )
            } else {
                Text(stringResource(R.string.growth_full), fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center)
            }
            Text(
                stringResource(R.string.companion_no_streaks),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.background(LocalNaladaColors.current.inset, RoundedCornerShape(14.dp)).padding(12.dp),
            )

            NoKeyboardLearning {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(CompanionPrefs.NAME_MAX) },
                    label = { Text(stringResource(R.string.companion_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commit() }),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }

            Text(
                stringResource(R.string.companion_accessories), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics { heading() },
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Accessory.entries.forEach { a ->
                    AccessoryTile(
                        accessory = a,
                        growth = look.growth,
                        selected = a == look.accessory,
                        lockedFor = (a.unlockDays - days).takeIf { it > 0 },
                        onClick = { onAccessoryChange(a) },
                    )
                }
            }

            Button(
                onClick = { commit(); onDismiss() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 4.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
            ) { Text(stringResource(R.string.done), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun AccessoryTile(accessory: Accessory, growth: Growth, selected: Boolean, lockedFor: Int?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val label = stringResource(accessory.label)
    Column(
        Modifier
            .width(92.dp)
            .background(if (selected) LocalNaladaColors.current.chip else LocalNaladaColors.current.insetAlt, shape)
            .border(if (selected) 2.dp else 0.dp, if (selected) Indigo else Color.Transparent, shape)
            .clickable(enabled = lockedFor == null, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp).alpha(if (lockedFor == null) 1f else 0.35f)) {
            Mascot(Mood.JOY, Modifier.size(56.dp), MascotLook(growth, accessory))
        }
        Text(label, fontSize = 12.sp, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        if (lockedFor != null) {
            Text(
                pluralStringResource(R.plurals.unlock_in, lockedFor, lockedFor),
                fontSize = 11.sp, color = Muted, textAlign = TextAlign.Center,
            )
        }
    }
}

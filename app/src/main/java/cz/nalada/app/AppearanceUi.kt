package cz.nalada.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val THEME_LABELS = listOf(
    ThemeMode.SYSTEM to R.string.theme_system,
    ThemeMode.LIGHT to R.string.theme_light,
    ThemeMode.DARK to R.string.theme_dark,
)

/** Profil › "Vzhled" (T46): follows the phone by default. Each row is one 48 dp radio choice for TalkBack. */
@Composable
fun AppearanceCard(current: ThemeMode, onChange: (ThemeMode) -> Unit) {
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).selectableGroup()) {
            Text(
                stringResource(R.string.theme_title),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
            )
            THEME_LABELS.forEach { (mode, label) ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = mode == current, role = Role.RadioButton, onClick = { onChange(mode) }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = mode == current, onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = Indigo, unselectedColor = Muted),
                    )
                    Text(stringResource(label), fontSize = 15.sp, color = Ink, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

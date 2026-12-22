package cz.nalada.app

import java.time.LocalDate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The second page of Dnes, reached by swiping left once today's mood is saved: a 60-second tool picked for today's
 * shade (others one tap away) and a way to reach someone. Keeps the orb page itself calm.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForYouPage(
    point: OrbPoint,
    onBack: () -> Unit,
    onTool: (Tool) -> Unit,
    onHelp: () -> Unit,
    modifier: Modifier = Modifier,
    selfNotes: List<SelfNote> = emptyList(),
    onWriteSelfNote: (String) -> Unit = {},
    onDeleteSelfNote: (String) -> Unit = {},
    today: LocalDate = LocalDate.now(),
) {
    val shade = Shade.of(point)
    val suggested = Tool.forShade(shade)
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(end = 12.dp),
                ) {
                    Text("‹ " + stringResource(R.string.back_to_orb), color = Muted, fontSize = 14.sp)
                }
                Text(
                    stringResource(R.string.for_you_title),
                    fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Mascot(point, Modifier.size(80.dp))
        }

        SoftCard {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.for_you_today, stringResource(shade.label)) + " · " + stringResource(R.string.tool_minute),
                    fontSize = 13.sp, color = Muted,
                )
                Text(
                    stringResource(suggested.title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(suggested.intro), fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
                Button(
                    onClick = { onTool(suggested) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
                ) { Text(stringResource(R.string.tool_start), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.for_you_more), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tool.entries.filter { it != suggested }.forEach { t ->
                    AssistChip(
                        onClick = { onTool(t) },
                        label = { Text(stringResource(t.title)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = LocalNaladaColors.current.pill, labelColor = Ink),
                    )
                }
            }
        }

        SoftCard {
            Row(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.need_help), fontSize = 14.sp, lineHeight = 20.sp, color = Ink, modifier = Modifier.weight(1f))
                Button(
                    onClick = onHelp,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LocalNaladaColors.current.chip, contentColor = LocalNaladaColors.current.chipText),
                ) { Text(stringResource(R.string.crisis_button), fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        // Lines to yourself (T44), always below the crisis card, so it never moves down because of them.
        when {
            shade in DIFFICULT_SHADES && selfNotes.isNotEmpty() -> SelfNoteReadCard(selfNotes, today, onDeleteSelfNote)
            shade in SELF_NOTE_WRITE_SHADES && selfNotes.size < SELF_NOTES_MAX -> SelfNoteWriteCard(onWriteSelfNote)
        }
    }
}

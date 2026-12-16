package cz.nalada.app

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val locale = Locale.getDefault()
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecap by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf<String?>(null) } // the date waiting for "Smazat"
    val month = YearMonth.parse(monthKey)

    val entries by remember(monthKey) { vm.month(month) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val byDate = entries.associateBy { it.date }
    val today by vm.todayDate.collectAsStateWithLifecycle()

    val title = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            val prev = stringResource(R.string.prev_month)
            TextButton(
                onClick = { monthKey = month.minusMonths(1).toString(); selected = null },
                modifier = Modifier.size(48.dp).semantics { contentDescription = prev },
            ) { Text("‹", fontSize = 24.sp, color = Ink) }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            val next = stringResource(R.string.next_month)
            TextButton(
                onClick = { monthKey = month.plusMonths(1).toString(); selected = null },
                modifier = Modifier.size(48.dp).semantics { contentDescription = next },
            ) { Text("›", fontSize = 24.sp, color = Ink) }
        }

        Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            DayOfWeek.values().forEach {
                Text(
                    it.getDisplayName(TextStyle.NARROW, locale),
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    fontSize = 12.sp, color = Muted,
                )
            }
        }

        monthCells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (date != null) DayCell(date, byDate[date.toString()], date == today) { selected = date.toString() }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Mascot(Mood.TIRED, Modifier.size(96.dp))
                Text(
                    stringResource(R.string.calendar_empty),
                    fontSize = 14.sp, lineHeight = 20.sp, color = Muted, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.entries_count, entries.size),
                    fontSize = 13.sp, color = Muted, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showRecap = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.recap_button), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Indigo)
                }
            }
        }

        val sel = selected?.let { byDate[it] }
        if (sel != null) {
            val label = LocalDate.parse(sel.date).format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale),
            )
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
            MoodReadout(sel.point())
            val names = sel.triggerSet().map { stringResource(it.label) }
            if (names.isNotEmpty()) {
                Text(names.joinToString(" · "), fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            if (sel.note.isNotBlank()) {
                Text(sel.note, fontSize = 14.sp, lineHeight = 21.sp, color = Ink, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            TextButton(
                onClick = { confirmDelete = sel.date },
                modifier = Modifier.heightIn(min = 48.dp).padding(top = 8.dp).align(Alignment.CenterHorizontally),
            ) { Text(stringResource(R.string.delete_day), color = DANGER, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        } else if (entries.isNotEmpty()) {
            Text(stringResource(R.string.pick_day_hint), fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 8.dp))
        }
    }

    confirmDelete?.let { date ->
        val label = LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = Color.White,
            title = { Text(stringResource(R.string.delete_day_confirm_title), fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text(stringResource(R.string.delete_day_body, label), fontSize = 15.sp, lineHeight = 22.sp, color = Ink) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteDay(date)
                    confirmDelete = null
                    selected = null
                }) { Text(stringResource(R.string.delete_day_confirm), color = DANGER, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel), color = Indigo) } },
        )
    }

    if (showRecap && entries.isNotEmpty()) {
        RecapDialog(monthRecap(month, entries), title, onDismiss = { showRecap = false })
    }
}

@Composable
private fun DayCell(date: LocalDate, entry: MoodEntry?, isToday: Boolean, onClick: () -> Unit) {
    val ring = if (isToday) Modifier.border(2.dp, Indigo, CircleShape) else Modifier
    if (entry != null) {
        val top = MoodBlend.top3(entry.point()).first()
        val desc = "${date.dayOfMonth}: ${stringResource(top.mood.label)}"
        MoodThumb(
            entry.point(),
            Modifier.fillMaxSize().then(ring).padding(if (isToday) 3.dp else 0.dp)
                .clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = desc },
        )
    } else {
        Box(
            Modifier.fillMaxSize().then(ring).border(1.5.dp, Color(0xFFCFCBE6), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("${date.dayOfMonth}", fontSize = 12.sp, color = Muted) }
    }
}

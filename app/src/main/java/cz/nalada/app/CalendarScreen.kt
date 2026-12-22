package cz.nalada.app

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import androidx.compose.ui.res.pluralStringResource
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

@Composable
fun CalendarScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val locale = appLocale()
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecap by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf<String?>(null) } // the date waiting for "Smazat"
    var editing by rememberSaveable { mutableStateOf<String?>(null) } // the date open in the day editor
    val month = YearMonth.parse(monthKey)

    val entries by remember(monthKey) { vm.month(month) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val byDate = entries.associateBy { it.date }
    val today by vm.todayDate.collectAsStateWithLifecycle()
    val tags by vm.customTags.collectAsStateWithLifecycle() // T45

    val title = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }

    // One quiet suggestion at most, above the month (T39). Seeing it here clears the tab dot; the card stays.
    val suggestion by vm.suggestion.collectAsStateWithLifecycle()
    LaunchedEffect(suggestion) { vm.calendarOpened() }
    val saveBackup = rememberSaveBackup(vm)
    // here, not inside the card: answering the card removes it, and the "add it by hand" dialog must outlive it (T42)
    val addWidget = rememberAddWidget()

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        when (suggestion) {
            Suggestion.BACKUP -> SuggestionCard(
                text = stringResource(R.string.suggest_backup),
                action = stringResource(R.string.backup_save),
                onAction = saveBackup,
                later = stringResource(R.string.suggest_later),
                onLater = vm::snoozeBackup,
                secondary = stringResource(R.string.suggest_never) to { vm.setBackupReminder(false) },
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Suggestion.MONTH -> {
                val last = YearMonth.from(today).minusMonths(1)
                SuggestionCard(
                    text = stringResource(R.string.month_ready),
                    action = stringResource(R.string.month_show),
                    onAction = {
                        // switch to last month and open its sky; RecapDialog waits until that month's days have loaded
                        vm.monthCardSeen(last)
                        monthKey = last.toString()
                        selected = null
                        showRecap = true
                    },
                    later = stringResource(R.string.suggest_later),
                    onLater = { vm.monthCardSeen(last) },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Suggestion.WIDGET -> {
                val companion by vm.companion.collectAsStateWithLifecycle()
                SuggestionCard(
                    text = stringResource(R.string.suggest_widget, companion.name),
                    action = stringResource(R.string.widget_add),
                    onAction = { vm.widgetOfferDone(); addWidget() },
                    later = stringResource(R.string.suggest_later),
                    onLater = vm::widgetOfferDone, // offered once: "not now" ends it too; Profil keeps a way to add it
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            null -> Unit
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            val prev = stringResource(R.string.prev_month)
            TextButton(
                onClick = { monthKey = month.minusMonths(1).toString(); selected = null },
                modifier = Modifier.size(48.dp).semantics { contentDescription = prev },
            ) { Text("‹", fontSize = 24.sp, color = Ink) }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            val next = stringResource(R.string.next_month)
            val canNext = canShowNextMonth(month, today)
            TextButton(
                onClick = { monthKey = month.plusMonths(1).toString(); selected = null },
                enabled = canNext, // months that have not started yet hold nothing to see or fill in
                modifier = Modifier.size(48.dp).semantics { contentDescription = next },
            ) { Text("›", fontSize = 24.sp, color = if (canNext) Ink else LocalNaladaColors.current.outline) }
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
                        if (date != null) {
                            DayCell(date, byDate[date.toString()], date == today, isEditableDay(date, today)) { selected = date.toString() }
                        }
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

        val selDate = selected?.let { LocalDate.parse(it) }
        val sel = selected?.let { byDate[it] }
        val selEditable = selDate != null && isEditableDay(selDate, today)
        if (sel == null && selDate != null && selEditable) {
            // an empty day inside the edit window: offer to fill it in, nothing else
            Text(
                selDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            TextButton(onClick = { editing = selected }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.day_fill), color = Indigo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (sel != null) {
            val label = LocalDate.parse(sel.date).format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale),
            )
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
            MoodReadout(sel.point())
            val names = sel.triggerSet().map { stringResource(it.label) } + customTagLabels(sel.customTags, tags)
            if (names.isNotEmpty()) {
                Text(names.joinToString(" · "), fontSize = 13.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            if (sel.note.isNotBlank()) {
                Text(sel.note, fontSize = 14.sp, lineHeight = 21.sp, color = Ink, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selEditable) {
                    TextButton(onClick = { editing = sel.date }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.day_edit), color = Indigo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = { confirmDelete = sel.date }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.delete_day), color = DANGER, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (!selEditable && sel.date != today.toString()) {
                // a calm, factual hint: older days are kept as they were
                Text(
                    pluralStringResource(R.plurals.day_edit_window, EDIT_WINDOW_DAYS, EDIT_WINDOW_DAYS),
                    fontSize = 12.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (entries.isNotEmpty()) {
            Text(stringResource(R.string.pick_day_hint), fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 8.dp))
        }
    }

    editing?.let { key ->
        DayEditorDialog(
            date = LocalDate.parse(key),
            existing = byDate[key],
            tags = tags,
            onCreateTag = vm::createTag,
            onSave = { p, note, triggers, customTags ->
                vm.saveDay(LocalDate.parse(key), p, note, triggers, customTags)
                editing = null
                selected = key
            },
            onDismiss = { editing = null },
        )
    }

    confirmDelete?.let { date ->
        val label = LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = LocalNaladaColors.current.card,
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
    // the result of "Uložit zálohu" on the card is shown here and cleared, so Profil never shows it again (T39)
    BackupNotices(vm)
}

@Composable
private fun DayCell(date: LocalDate, entry: MoodEntry?, isToday: Boolean, editable: Boolean, onClick: () -> Unit) {
    val ring = if (isToday) Modifier.border(2.dp, Indigo, CircleShape) else Modifier
    if (entry != null) {
        // T22: the full date and the shade ("17. prosince 2026: Spokojenost"), not just "17: Klid". A tap opens the
        // day's detail (editing is a button there), so the action is "Zobrazit den" inside the edit window too.
        val dateLabel = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(appLocale()))
        val desc = "$dateLabel: ${stringResource(Shade.of(entry.point()).label)}"
        val showLabel = stringResource(R.string.day_show)
        MoodThumb(
            entry.point(),
            Modifier.fillMaxSize().then(ring).padding(if (isToday) 3.dp else 0.dp)
                .clip(CircleShape).clickable(onClickLabel = showLabel, onClick = onClick)
                .semantics { contentDescription = desc },
        )
    } else {
        // An empty day inside the edit window can be tapped to fill it in; other empty days are just numbers.
        val fillLabel = stringResource(R.string.day_fill_cell, date.dayOfMonth)
        val fillAction = stringResource(R.string.day_fill)
        // clearAndSetSemantics: the day number inside is part of the label, so TalkBack reads it once, not twice (T22)
        val tap = if (editable) {
            Modifier.clip(CircleShape).clickable(onClickLabel = fillAction, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = fillLabel
                    role = Role.Button
                    onClick(label = fillAction) { onClick(); true }
                }
        } else Modifier
        Box(
            Modifier.fillMaxSize().then(ring).border(1.5.dp, LocalNaladaColors.current.outline, CircleShape).then(tap),
            contentAlignment = Alignment.Center,
        ) { Text("${date.dayOfMonth}", fontSize = 12.sp, color = if (editable) Ink else Muted) }
    }
}

package cz.nalada.app

import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.LaunchedEffect
import android.widget.Toast
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

private val Track = Color(0xFFEEEAF8)
private val Hairline = Color(0xFFE3E1F0)

@Composable
fun InsightsScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val today by vm.todayDate.collectAsStateWithLifecycle()
    val entries by remember(today) { vm.range(today.minusDays(29), today) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val byDate = entries.associateBy { it.date }
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    var showHelp by rememberSaveable { mutableStateOf(false) }
    val debuggable = (LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // "Your first week" reads every entry from the start, not the 30-day range above (T40).
    val firstWeekShown by vm.firstWeekShown.collectAsStateWithLifecycle()
    LaunchedEffect(firstWeekShown) { vm.insightsOpened() }
    val all by vm.all.collectAsStateWithLifecycle(initialValue = emptyList())
    val week = if (firstWeekShown) remember(all) { firstWeek(all) } else null

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_insights), fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink)

        week?.let { FirstWeekCard(it, onClose = vm::closeFirstWeek) }

        InfoCard {
            Text(stringResource(R.string.this_week), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0..6) {
                    val date = weekStart.plusDays(i.toLong())
                    DayBar(
                        label = date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                        fullName = date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                        entry = byDate[date.toString()],
                    )
                }
            }
        }

        InfoCard {
            Text(stringResource(R.string.noticed), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            if (entries.size < 7) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Mascot(Mood.TIRED, Modifier.size(56.dp))
                    Text(stringResource(R.string.insights_empty), fontSize = 14.sp, lineHeight = 21.sp, color = Muted, modifier = Modifier.weight(1f))
                }
            } else {
                val top = moodCounts(entries).first()
                Text(
                    stringResource(R.string.top_mood_insight, stringResource(top.mood.label), top.count, entries.size),
                    fontSize = 14.sp, lineHeight = 21.sp, color = Muted, modifier = Modifier.padding(top = 6.dp),
                )
                weekdayPattern(entries, overall = top.mood)?.let { p ->
                    Text(
                        stringResource(
                            R.string.weekday_insight,
                            p.day.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                            stringResource(p.mood.label), p.count, p.total,
                        ),
                        fontSize = 14.sp, lineHeight = 21.sp, color = Muted, modifier = Modifier.padding(top = 8.dp),
                    )
                }
                triggerPattern(entries, overall = top.mood)?.let { p ->
                    Text(
                        stringResource(R.string.trigger_insight, stringResource(p.trigger.label), stringResource(p.mood.label), p.count, p.total),
                        fontSize = 14.sp, lineHeight = 21.sp, color = Muted, modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        InfoCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.need_help), fontSize = 14.sp, lineHeight = 20.sp, color = Ink, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showHelp = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9E6FB), contentColor = Color(0xFF2E2594)),
                ) { Text(stringResource(R.string.crisis_button), fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        if (debuggable) {
            // Debug builds only (not user-facing): fills the last 29 days so patterns can be tested.
            TextButton(onClick = { vm.seedSampleData() }) { Text("Debug: generate sample data", color = Muted, fontSize = 12.sp) }
        }
    }

    if (showHelp) HelpDialog { showHelp = false }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    SoftCard {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

/** One weekday: a stacked bar of the day's top-3 mood mix. */
@Composable
private fun DayBar(label: String, fullName: String, entry: MoodEntry?) {
    val shares = entry?.let { MoodBlend.top3(it.point()) }
    val desc = shares?.let { "$fullName: ${stringResource(it.first().mood.label)}" } ?: fullName
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { contentDescription = desc }) {
        Box(Modifier.width(26.dp).height(110.dp).clip(RoundedCornerShape(13.dp)).background(Track)) {
            if (shares != null) {
                Column(Modifier.fillMaxSize()) {
                    shares.forEach { Box(Modifier.weight(maxOf(it.percent, 1).toFloat()).fillMaxWidth().background(it.mood.color)) }
                }
            }
        }
        Text(label, fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
internal fun HelpDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val noAppText = stringResource(R.string.no_app_to_open) // read in composition, so it follows the language
    // The line whose call could not start (no dialer: Wi-Fi tablet, Chromebook, some work profiles): name to number.
    var noDialer by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }
    val call = { name: String, number: String -> if (!ctx.openDial(number)) noDialer = name to number }
    val chat = { url: String ->
        if (!ctx.openWeb(url)) Toast.makeText(ctx, noAppText, Toast.LENGTH_SHORT).show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(stringResource(R.string.crisis_title), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.crisis_intro), fontSize = 14.sp, lineHeight = 20.sp, color = Ink)
                CallRow("112", Helplines.EMERGENCY, null) { call("112", Helplines.EMERGENCY) }
                Text(stringResource(R.string.country_cz), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.padding(top = 6.dp))
                Helplines.czech.forEach { h -> CallRow(h.name, h.number, h.description, h.chatUrl?.let { u -> { chat(u) } }) { call(h.name, h.number) } }
                Text(stringResource(R.string.country_sk), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.padding(top = 6.dp))
                Helplines.slovak.forEach { h -> CallRow(h.name, h.number, h.description, h.chatUrl?.let { u -> { chat(u) } }) { call(h.name, h.number) } }
                Text(
                    stringResource(R.string.help_verified, verifiedLabel()),
                    fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = Indigo) } },
    )
    noDialer?.let { (name, number) -> NoDialerDialog(name, number) { noDialer = null } }
}

/**
 * Shown when this device cannot place a call: the number large enough to read out or type into another phone, and
 * a Copy button (the clipboard needs no permission). Never a dead end in the crisis flow.
 */
@Composable
private fun NoDialerDialog(name: String, number: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val copiedText = stringResource(R.string.number_copied)
    val shown = numberToShow(number)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(name, fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.help_no_dialer), fontSize = 14.sp, lineHeight = 20.sp, color = Ink)
                Text(
                    shown, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, color = Ink,
                    modifier = Modifier.semantics { contentDescription = shown.toCharArray().joinToString(" ") },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (ctx.copyToClipboard(dialString(number))) {
                        Toast.makeText(ctx, copiedText, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.copy_number), color = Indigo, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close), color = Muted) }
        },
    )
}

@Composable
private fun CallRow(name: String, number: String, description: Int?, onChat: (() -> Unit)? = null, onCall: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(if (description == null) number else name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Ink)
            Text(
                if (description == null) "" else "$number · ${stringResource(description)}",
                fontSize = 12.sp, color = Muted,
            )
        }
        // TalkBack used to hear five buttons all called "Zavolat"; each now says whom it reaches (T22).
        val who = if (name == number) number else "$name, $number"
        val callLabel = stringResource(R.string.help_call_cd, who)
        val chatLabel = stringResource(R.string.help_chat_cd, name)
        if (onChat != null) {
            // a verified web chat of the same service, opened in the browser (the app itself has no internet)
            TextButton(
                onClick = onChat,
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = chatLabel },
            ) {
                Text(stringResource(R.string.help_chat), color = Indigo, fontWeight = FontWeight.SemiBold)
            }
        }
        TextButton(
            onClick = onCall,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = callLabel },
        ) {
            Text(stringResource(R.string.call), color = Indigo, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * "Tvůj první týden" (T40): the first seven saved days as small orbs in date order, the most frequent shade, the most
 * used tag, and the companion as it is now. It describes; it never rates the week.
 */
@Composable
private fun FirstWeekCard(week: FirstWeek, onClose: () -> Unit) {
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(appLocale())
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.week_title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                modifier = Modifier.weight(1f),
            )
            val close = stringResource(R.string.close)
            TextButton(onClick = onClose, modifier = Modifier.size(48.dp).semantics { contentDescription = close }) {
                Text("×", fontSize = 22.sp, color = Muted)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            week.days.forEach { e ->
                // read as "15. prosince 2026: Klid", not as seven unnamed pictures
                val desc = "${LocalDate.parse(e.date).format(dateFormat)}: ${stringResource(Shade.of(e.point()).label)}"
                MoodThumb(e.point(), Modifier.size(34.dp).semantics { contentDescription = desc })
            }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    week.shade?.let { stringResource(R.string.week_shade, stringResource(it.label), week.shadeCount) }
                        ?: stringResource(R.string.week_mixed),
                    fontSize = 14.sp, lineHeight = 21.sp, color = Ink,
                )
                week.tag?.let {
                    Text(stringResource(R.string.week_tag, stringResource(it.label)), fontSize = 14.sp, lineHeight = 21.sp, color = Muted)
                }
            }
            // the companion in its current growth stage (LocalMascotLook), with a calm face
            Mascot(Mood.CALM, Modifier.size(64.dp))
        }
    }
}

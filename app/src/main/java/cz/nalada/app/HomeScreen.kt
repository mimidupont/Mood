package cz.nalada.app

import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(vm: MoodViewModel, modifier: Modifier = Modifier) {
    val todayState by vm.today.collectAsStateWithLifecycle()
    val dateKey by vm.todayDate.collectAsStateWithLifecycle() // a new day starts a fresh draft
    // Only a loaded entry for the day on screen counts; while loading, Dnes behaves as before the first save.
    val savedEntry = (todayState as? TodayState.Loaded)?.takeIf { it.date == dateKey }?.entry
    var x by rememberSaveable(dateKey) { mutableFloatStateOf(0.70f) }
    var y by rememberSaveable(dateKey) { mutableFloatStateOf(0.36f) }
    var note by rememberSaveable(dateKey) { mutableStateOf("") }
    var triggerStr by rememberSaveable(dateKey) { mutableStateOf("") } // canonical comma-separated Trigger names
    var customStr by rememberSaveable(dateKey) { mutableStateOf("") } // ids of tags of your own (T45), never in triggerStr
    var touched by rememberSaveable(dateKey) { mutableStateOf(false) } // any edit today: orb, tags or note
    var orbTouched by rememberSaveable(dateKey) { mutableStateOf(false) } // the orb itself was dragged or set by TalkBack
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var showCompanion by rememberSaveable { mutableStateOf(false) }
    var showTool by rememberSaveable { mutableStateOf(false) }
    val companion by vm.companion.collectAsStateWithLifecycle()
    val days by vm.dayCount.collectAsStateWithLifecycle()
    val selfNotes by vm.selfNotes.collectAsStateWithLifecycle() // "Chvilka pro tebe" (T44)
    val tags by vm.customTags.collectAsStateWithLifecycle()
    val todayDate by vm.todayDate.collectAsStateWithLifecycle()

    // The `updatedAt` of the entry this draft was last loaded from or synced to (null: none seen today). Saveable, so
    // after a tab switch or process death the same entry coming back is recognised and the draft is kept (T31).
    var synced by rememberSaveable(dateKey) { mutableStateOf<Long?>(null) }

    LaunchedEffect(todayState, dateKey) {
        when (draftAction(synced, todayState, dateKey, vm::isOwnWrite)) {
            DraftAction.KEEP -> Unit
            DraftAction.SYNC -> synced = savedEntry?.updatedAt
            DraftAction.LOAD -> savedEntry?.let { e ->
                x = e.x; y = e.y; note = e.note; triggerStr = e.triggers; customStr = e.customTags
                touched = false; orbTouched = false; synced = e.updatedAt
            }
            DraftAction.RESET -> {
                x = 0.70f; y = 0.36f; note = ""; triggerStr = ""; customStr = ""
                touched = false; orbTouched = false; synced = null
            }
        }
    }

    val point = OrbPoint(x, y)
    val shares = MoodBlend.top3(point)
    // Once today is saved, tags and note are stored on their own (when the details sheet closes), so only an orb move
    // still waits for Save: the button keeps saying "Uloženo" after a details-only change.
    val isSaved = savedEntry?.let { it.x == x && it.y == y } == true
    val detailCount = parseTriggers(triggerStr).size + customTagLabels(customStr, tags).size + if (note.isNotBlank()) 1 else 0
    val haptic = LocalHapticFeedback.current
    val today = dateKey.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(appLocale()),
    )

    // Dnes has two pages in one tab: the orb, and (once today is saved) "Chvilka pro tebe" one swipe to the left.
    val hasSaved = savedEntry != null
    val pager = rememberPagerState { if (hasSaved) 2 else 1 }
    val scope = rememberCoroutineScope()
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var toolChoice by rememberSaveable { mutableStateOf<String?>(null) } // a Tool name from the "Pro tebe" page
    // Predictive back (default from Android 16): on "Chvilka pro tebe", back returns to the orb instead of leaving the app.
    BackHandler(enabled = pager.currentPage == 1) { scope.launch { pager.animateScrollToPage(0) } }

    // Once per install, right after today is saved (or on the first visit to a saved day after updating), the second
    // page slides in a little and back, so people learn it is there. Tuning: ForYouHint.PEEK_*.
    val ctx = LocalContext.current
    val motionOn = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    LaunchedEffect(hasSaved) {
        if (!hasSaved || ForYouHint.done(ctx)) return@LaunchedEffect
        if (!motionOn) { ForYouHint.setDone(ctx); return@LaunchedEffect }
        delay(ForYouHint.PEEK_DELAY_MS)
        if (!ForYouHint.shouldPeek(hasSaved, pager.currentPage == 0 && !pager.isScrollInProgress, ForYouHint.done(ctx), motionOn)) return@LaunchedEffect
        ForYouHint.setDone(ctx)
        val distance = pager.layoutInfo.pageSize * ForYouHint.PEEK_FRACTION
        pager.animateScrollBy(distance, tween(ForYouHint.PEEK_MS, easing = FastOutSlowInEasing))
        pager.animateScrollToPage(0, animationSpec = tween(ForYouHint.PEEK_MS, easing = FastOutSlowInEasing))
    }

    Box(modifier.fillMaxSize()) {
    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
        if (page == 1) {
            ForYouPage(
                point = point,
                onBack = { scope.launch { pager.animateScrollToPage(0) } },
                onTool = { toolChoice = it.name; showTool = true },
                onHelp = { showHelp = true },
                selfNotes = selfNotes,
                onWriteSelfNote = vm::addSelfNote,
                onDeleteSelfNote = vm::deleteSelfNote,
                today = todayDate,
            )
            return@HorizontalPager
        }
        Column(Modifier.fillMaxSize().padding(horizontal = PAGE_PADDING, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(today, fontSize = 13.sp, color = Muted)
                    Text(
                        stringResource(R.string.how_do_you_feel),
                        fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val companionLabel = stringResource(R.string.companion_open, companion.name)
                val companionName = companion.name
                Mascot(
                    point,
                    // the drawing itself is silent, so the button needs its own label, or TalkBack says "unlabelled" (T22)
                    Modifier.size(64.dp).clickable(onClickLabel = companionLabel, role = Role.Button) { showCompanion = true }
                        .semantics { contentDescription = companionName },
                )
            }

            // The orb takes all the room that is left: it is the centre of this page.
            // The orb box spans the whole screen width (it bleeds over the page's side padding), so only the soft glow
            // reaches the edges and the orb itself can be as wide as possible.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().bleed(PAGE_PADDING), contentAlignment = Alignment.Center) {
                // The glow reaches ~1.27x the orb's radius, so leave room for it: on short screens the orb gets smaller
                // instead of its glow running over the texts above and below.
                val side = minOf(360.dp, maxWidth / ORB_GLOW, maxHeight / ORB_GLOW)
                OrbPicker(
                    point = point,
                    onPointChange = { p ->
                        // a light tick whenever the named shade or the intensity changes, so small moves are felt too
                        if (Shade.of(p) != Shade.of(point) || Intensity.of(p) != Intensity.of(point)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        touched = true
                        orbTouched = true
                        x = p.x; y = p.y
                    },
                    modifier = Modifier.size(side),
                )
            }

            // Everything below the orb keeps a fixed height (one line here, one row of pills in the readout), so the
            // orb, which gets the space that is left, never changes size while you drag.
            FitText(
                if (orbTouched || hasSaved) stringResource(shares.first().mood.phrase) else stringResource(R.string.drag_hint),
                maxSize = 14.sp, minSize = 11.sp, color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
            MoodReadout(point, compact = true)

            // Under the readout: the details link, and once today is saved the way to "Chvilka pro tebe" beside it
            // (also the route for TalkBack, which cannot swipe pages). One row, so the orb keeps the room.
            val detailsText = if (detailCount > 0) stringResource(R.string.details_button_filled, detailCount) else stringResource(R.string.details_button)
            val linkColors = ButtonDefaults.textButtonColors(contentColor = Indigo)
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { showDetails = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = linkColors,
                ) { FitText(detailsText, maxSize = 14.sp, minSize = 11.sp, fontWeight = FontWeight.Medium) }
                if (hasSaved) {
                    val forYou = stringResource(R.string.for_you_title)
                    // After a strong difficult shade is saved, the way to "Chvilka pro tebe" gets a soft tint for the
                    // rest of that day: an invitation, never a pop-up. Same size, so the orb does not move.
                    val gentle = isStrongDifficult(savedEntry.point())
                    TextButton(
                        onClick = { scope.launch { pager.animateScrollToPage(1) } },
                        modifier = Modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) { contentDescription = forYou },
                        colors = if (gentle) ButtonDefaults.textButtonColors(containerColor = LocalNaladaColors.current.chip, contentColor = Indigo) else linkColors,
                    ) {
                        Text(stringResource(R.string.for_you_hint) + " ›", fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }

            // On a new day the draft starts next to Klid; saving it untouched would record a calm day nobody chose.
            // So Save waits for the first drag or TalkBack action (both set `orbTouched`; tags and a note alone do not).
            // Re-saving today is always allowed.
            Button(
                onClick = { vm.saveToday(point, note, triggerStr, customStr) },
                enabled = orbTouched || hasSaved,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent,
                    // still readable when disabled: Muted on lavender is about 5.2:1
                    disabledContainerColor = LocalNaladaColors.current.disabled, disabledContentColor = Muted,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            ) {
                Text(
                    stringResource(if (isSaved) R.string.saved_today else R.string.save_orb),
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    // Page dots under the Save button, in the page's bottom padding: visible on both pages whenever "Chvilka pro tebe"
    // exists, like in a photo gallery. TalkBack reads "Strana 1 z 2".
    if (hasSaved) {
        val pageLabel = stringResource(R.string.onboarding_page, pager.currentPage + 1, 2)
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                .semantics { contentDescription = pageLabel },
        ) { PageDots(current = pager.currentPage) }
    }
    }

    if (showDetails) {
        DetailsSheet(
            triggers = parseTriggers(triggerStr),
            custom = parseCustomTags(customStr),
            tags = tags,
            note = note,
            onTriggersChange = { triggerStr = serializeTriggers(it); touched = true },
            onCustomChange = { customStr = serializeCustomTags(it); touched = true },
            onCreateTag = vm::createTag,
            onNoteChange = { note = it; touched = true },
            onDismiss = {
                showDetails = false
                // On a saved day the edits are stored right away; before the first save they wait in the draft for Save.
                val saved = savedEntry
                if (saved != null && detailsChanged(saved, note, triggerStr, customStr)) {
                    vm.updateTodayDetails(LocalDate.parse(saved.date), note, triggerStr, customStr)
                }
            },
        )
    }
    if (showCompanion) {
        CompanionSheet(
            point = point,
            days = days,
            settings = companion,
            onNameChange = vm::setCompanionName,
            onAccessoryChange = vm::setAccessory,
            onDismiss = { showCompanion = false },
        )
    }
    if (showHelp) HelpDialog { showHelp = false }
    if (showTool) {
        ToolDialog(
            point = point,
            initial = toolChoice?.let { Tool.valueOf(it) } ?: Tool.forShade(Shade.of(point)),
            onDismiss = { showTool = false; toolChoice = null },
            onAddToNote = { moment ->
                note = appendToNote(note, moment)
                // Once today is saved, the moment is stored at once: the user believes it was added, and a draft is lost
                // on a new day or when the app is closed. Before that it waits in the draft (shown in the details count).
                val saved = savedEntry
                if (saved != null) vm.updateTodayDetails(LocalDate.parse(saved.date), note, triggerStr, customStr) else touched = true
            },
        )
    }
}

private val PAGE_PADDING = 24.dp
// Save's disabled fill and the "Pro tebe" highlight are theme roles now (disabled, chip; T46).

/** Lets this element extend [by] past the parent's horizontal padding on both sides (e.g. a glow up to the screen edges). */
private fun Modifier.bleed(by: Dp) = layout { measurable, constraints ->
    val extra = (by * 2).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
private fun PageDots(current: Int, count: Int = 2) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            Box(
                Modifier.height(6.dp).width(if (i == current) 16.dp else 6.dp).clip(CircleShape)
                    .background(if (i == current) Indigo else LocalNaladaColors.current.outline),
            )
        }
    }
}

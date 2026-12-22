package cz.nalada.app

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch

object OnboardingPrefs {
    private const val FILE = "settings"
    private const val KEY = "onboarding_done_v1"

    fun done(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)
    fun setDone(ctx: Context, done: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, done).apply()
    }
}

internal const val PAGES = 5
internal const val PRIVACY_PAGE = 3
internal const val REMINDER_PAGE = 4 // always the last page

/**
 * Where "Přeskočit" leads from [page]: first to the privacy page (the one page everybody should see), from there to the
 * reminder offer, which is never skipped either. Null on the last page (no Skip button there).
 */
internal fun onboardingSkipTarget(page: Int): Int? = when {
    page < PRIVACY_PAGE -> PRIVACY_PAGE
    page < REMINDER_PAGE -> REMINDER_PAGE
    else -> null
}

/**
 * Five short pages: what the app is, how the orb works (live demo), meet and name the companion (live demo), what
 * happens to the data, and an offer of the evening reminder. [onFinish] gets the companion's name as typed
 * (blank = keep the default).
 */
@Composable
fun OnboardingScreen(companionName: String, onFinish: (name: String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(companionName) }
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val last = page == PAGES - 1
    val ctx = LocalContext.current
    // The reminder page's time; starts at the stored time (20:00 by default, or the current one on a replay).
    var remHour by rememberSaveable { mutableIntStateOf(ReminderPrefs.hour(ctx)) }
    var remMinute by rememberSaveable { mutableIntStateOf(ReminderPrefs.minute(ctx)) }

    // "Ano" asks for the notification permission only now, in context. A refusal keeps the reminder off without
    // asking again; Settings shows how to allow it later.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            enableReminder(ctx, remHour, remMinute)
        } else {
            ReminderPrefs.setTime(ctx, remHour, remMinute)
            ReminderPrefs.setNotifDenied(ctx, true)
        }
        onFinish(name)
    }
    fun acceptReminder() {
        val allowed = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        if (!allowed && Build.VERSION.SDK_INT >= 33) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Below Android 13 there is nothing to ask; if notifications are off in system settings, Settings explains.
            enableReminder(ctx, remHour, remMinute)
            onFinish(name)
        }
    }

    BackHandler(enabled = page > 0) { scope.launch { pager.animateScrollToPage(page - 1) } }

    Column(Modifier.fillMaxSize().background(AppGradient).safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            val target = onboardingSkipTarget(page)
            if (target != null) {
                TextButton(onClick = { scope.launch { pager.animateScrollToPage(target) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.skip), color = Muted, fontSize = 14.sp)
                }
            }
        }

        // Swiping is off: the orb demo uses drags, and the buttons keep navigation unambiguous.
        HorizontalPager(state = pager, userScrollEnabled = false, modifier = Modifier.weight(1f).fillMaxWidth()) { p ->
            when (p) {
                0 -> WelcomePage()
                1 -> OrbDemoPage()
                2 -> CompanionPage(name) { name = it.take(CompanionPrefs.NAME_MAX) }
                PRIVACY_PAGE -> PrivacyPage()
                else -> ReminderPage(remHour, remMinute) { h, m -> remHour = h; remMinute = m }
            }
        }

        val pageDesc = stringResource(R.string.onboarding_page, page + 1, PAGES)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp).semantics { contentDescription = pageDesc },
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(PAGES) { i ->
                Box(
                    Modifier.height(8.dp).width(if (i == page) 24.dp else 8.dp).clip(CircleShape)
                        .background(if (i == page) Indigo else LocalNaladaColors.current.outline),
                )
            }
        }

        Button(
            onClick = { if (last) acceptReminder() else scope.launch { pager.animateScrollToPage(page + 1) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(bottom = if (last) 0.dp else 8.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        ) {
            Text(stringResource(if (last) R.string.ob_rem_yes else R.string.next), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        if (last) {
            // "Teď ne" leaves the reminder as it is (off on a fresh install, untouched on a replay of the intro).
            TextButton(onClick = { onFinish(name) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.ob_rem_no), color = Muted, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun PageTitle(text: String) {
    Text(
        text, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink,
        textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun PageBody(text: String) {
    Text(text, fontSize = 16.sp, lineHeight = 24.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun WelcomePage() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.JOY, Modifier.size(150.dp))
        Spacer(Modifier.height(24.dp))
        PageTitle(stringResource(R.string.ob1_title))
        PageBody(stringResource(R.string.ob1_body))
    }
}

@Composable
private fun OrbDemoPage() {
    var x by rememberSaveable { mutableFloatStateOf(0.70f) }
    var y by rememberSaveable { mutableFloatStateOf(0.36f) }
    val point = OrbPoint(x, y)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Mascot(point, Modifier.size(84.dp))
        Spacer(Modifier.height(8.dp))
        PageTitle(stringResource(R.string.ob2_title))
        PageBody(stringResource(R.string.ob2_body))
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.height(12.dp)) // room for the orb's glow
        OrbPicker(point, { p -> x = p.x; y = p.y }, Modifier.fillMaxWidth(0.6f).widthIn(max = 220.dp))
        Spacer(Modifier.height(32.dp))
        MoodReadout(point)
    }
}

/** The companion's own little tutorial: where it lives, how it grows, how to name and dress it. */
@Composable
private fun CompanionPage(name: String, onNameChange: (String) -> Unit) {
    // Tapping previews how it will grow: each tap shows the next stage with one more accessory.
    var preview by rememberSaveable { mutableIntStateOf(0) }
    val look = MascotLook(Growth.entries[preview], Accessory.entries[preview.coerceAtMost(Accessory.entries.lastIndex)])
    val shown = name.ifBlank { stringResource(R.string.companion_default_name) }
    val tapLabel = stringResource(R.string.ob_companion_tap)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Mascot(
            Mood.JOY,
            Modifier.size(120.dp).clickable(onClickLabel = tapLabel, role = Role.Button) { preview = (preview + 1) % Growth.entries.size }
                .semantics { contentDescription = shown }, // named, not "unlabelled" (T22)
            look,
        )
        Text(
            if (preview == 0) tapLabel else stringResource(Growth.entries[preview].label) + " · " + stringResource(look.accessory.label),
            fontSize = 13.sp, color = Indigo, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(12.dp))
        PageTitle(stringResource(R.string.ob_companion_title, shown))
        NoKeyboardLearning {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.ob_companion_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        SoftCard {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StepRow("1", stringResource(R.string.ob_companion_s1))
                StepRow("2", stringResource(R.string.ob_companion_s2))
                StepRow("3", stringResource(R.string.ob_companion_s3))
            }
        }
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(LocalNaladaColors.current.chip), contentAlignment = Alignment.Center) {
            Text(number, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LocalNaladaColors.current.chipText)
        }
        Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = Ink, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PrivacyPage() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.CALM, Modifier.size(110.dp))
        Spacer(Modifier.height(16.dp))
        PageTitle(stringResource(R.string.ob3_title))
        Spacer(Modifier.height(20.dp))
        SoftCard {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PromiseRow(stringResource(R.string.ob3_p1))
                PromiseRow(stringResource(R.string.ob3_p2))
                PromiseRow(stringResource(R.string.ob3_p3))
            }
        }
        Text(
            stringResource(R.string.ob3_note),
            fontSize = 13.sp, lineHeight = 19.sp, color = Muted, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp, start = 8.dp, end = 8.dp),
        )
    }
}

@Composable
private fun ReminderPage(hour: Int, minute: Int, onTimeChange: (Int, Int) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        ReminderTimeDialog(hour, minute, onDismiss = { picking = false }) { h, m -> picking = false; onTimeChange(h, m) }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.CALM, Modifier.size(110.dp))
        Spacer(Modifier.height(16.dp))
        PageTitle(stringResource(R.string.ob_rem_title))
        PageBody(stringResource(R.string.ob_rem_body))
        Spacer(Modifier.height(20.dp))
        SoftCard {
            TextButton(
                onClick = { picking = true },
                // TalkBack reads "Čas: 20:00, button"; the Material time picker it opens is accessible on its own
                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    stringResource(R.string.reminder_time, formatReminderTime(hour, minute)),
                    fontSize = 18.sp, color = Indigo, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun PromiseRow(text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(LocalNaladaColors.current.chip), contentAlignment = Alignment.Center) {
            Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LocalNaladaColors.current.chipText)
        }
        Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = Ink, modifier = Modifier.weight(1f))
    }
}

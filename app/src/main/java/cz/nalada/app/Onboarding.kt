package cz.nalada.app

import android.content.Context
import androidx.activity.compose.BackHandler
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

private const val PAGES = 4

/**
 * Four short pages: what the app is, how the orb works (live demo), meet and name the companion (live demo), and what
 * happens to the data. [onFinish] gets the companion's name as typed (blank = keep the default).
 */
@Composable
fun OnboardingScreen(companionName: String, onFinish: (name: String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(companionName) }
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val last = page == PAGES - 1

    BackHandler(enabled = page > 0) { scope.launch { pager.animateScrollToPage(page - 1) } }

    Column(Modifier.fillMaxSize().background(AppGradient).safeDrawingPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (!last) {
                // Skipping jumps to the privacy page; it is the one page everybody should see.
                TextButton(onClick = { scope.launch { pager.animateScrollToPage(PAGES - 1) } }, modifier = Modifier.heightIn(min = 48.dp)) {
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
                else -> PrivacyPage()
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
                        .background(if (i == page) Indigo else Color(0xFFCFCBE6)),
                )
            }
        }

        Button(
            onClick = { if (last) onFinish(name) else scope.launch { pager.animateScrollToPage(page + 1) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(bottom = 8.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        ) {
            Text(stringResource(if (last) R.string.start else R.string.next), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
            Modifier.size(120.dp).clickable(onClickLabel = tapLabel, role = Role.Button) { preview = (preview + 1) % Growth.entries.size },
            look,
        )
        Text(
            if (preview == 0) tapLabel else stringResource(Growth.entries[preview].label) + " · " + stringResource(look.accessory.label),
            fontSize = 13.sp, color = Indigo, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(12.dp))
        PageTitle(stringResource(R.string.ob_companion_title, shown))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.ob_companion_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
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
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFE9E6FB)), contentAlignment = Alignment.Center) {
            Text(number, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2594))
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
private fun PromiseRow(text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFE9E6FB)), contentAlignment = Alignment.Center) {
            Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E2594))
        }
        Text(text, fontSize = 15.sp, lineHeight = 22.sp, color = Ink, modifier = Modifier.weight(1f))
    }
}

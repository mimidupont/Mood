package cz.nalada.app

import androidx.compose.runtime.Composable
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.os.SystemClock
import androidx.core.content.ContextCompat
import android.content.IntentFilter
import android.content.Intent
import android.content.BroadcastReceiver
import androidx.activity.compose.BackHandler
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

private const val SKY_TAB = 3

class MainActivity : ComponentActivity() {
    private val vm: MoodViewModel by viewModels()

    /** Applies the in-app language to resources AND to Locale.getDefault() (used for month and weekday names). */
    override fun attachBaseContext(newBase: Context) {
        Locale.setDefault(Locale.forLanguageTag(LanguagePrefs.effective(newBase)))
        super.attachBaseContext(LanguagePrefs.localized(newBase))
    }

    /**
     * While the app is on screen, a clock or time-zone change (travel) or the date rolling over reaches Dnes and the
     * widget at once, instead of at the next onResume (T35, R16). Registered only while started; not exported, so
     * only the system can send it.
     */
    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            vm.refreshToday()
            lifecycleScope.launch { MoodWidget.update(applicationContext) }
        }
    }

    override fun onStart() {
        super.onStart()
        // Before the first frame, so the diary is never drawn and then covered (T38).
        vm.checkLock(AppLockPrefs.enabled(this), deviceSecure(this), SystemClock.elapsedRealtime())
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(this, timeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        // A rotation or language change is not leaving the app (T38).
        if (!isChangingConfigurations) vm.leftApp(SystemClock.elapsedRealtime())
        unregisterReceiver(timeReceiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
        vm.reloadCompanion()
        vm.refreshSuggestions() // e.g. the widget was just added to the home screen (T42)
        // keep the home-screen widget in step (date change, language change)
        lifecycleScope.launch { MoodWidget.update(applicationContext) }
    }

    private fun changeLanguage(lang: String) {
        val changed = lang != Locale.getDefault().language
        LanguagePrefs.save(this, lang)
        // The system draws the reminder channel's name in its settings; rename it now, not at the next reminder (T33).
        if (changed) Notifier.renameChannel(applicationContext)
        if (changed) recreate()
    }

    /** [dark]: light system-bar icons, for the dark theme and for the planetarium; otherwise dark icons. */
    private fun setSystemBars(dark: Boolean) {
        val t = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate: shows the lavender splash, then switches to Theme.Nalada (no white flash).
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setSystemBars(dark = false)
        PrivacyPrefs.apply(window, PrivacyPrefs.secure(this))
        ReminderScheduler.sync(applicationContext)
        WidgetMidnight.sync(applicationContext) // widgets placed before T35 never got onEnabled
        MonthSkyScheduler.sync(applicationContext) // T41: alarms are gone after an update or a reboot
        // A shared month card is only needed while the share sheet reads it; remove leftovers older than an hour (T19).
        lifecycleScope.launch(Dispatchers.IO) {
            deleteShareFiles(shareCacheDir(applicationContext), System.currentTimeMillis(), SHARE_MAX_AGE_MS)
        }
        setContent {
            NaladaTheme(vm.themeMode) {
                // Light system-bar icons on a dark theme; Obloha below sets its own while it is open (T46).
                val themeDark = LocalNaladaColors.current.dark
                LaunchedEffect(themeDark) { setSystemBars(themeDark) }
                var setupDone by remember { mutableStateOf(LanguagePrefs.stored(this@MainActivity) != null) }
                var onboarded by remember { mutableStateOf(OnboardingPrefs.done(this@MainActivity)) }
                if (!setupDone) {
                    LanguageSetupScreen(suggested = LanguagePrefs.suggested()) { lang ->
                        changeLanguage(lang)
                        setupDone = true
                    }
                    return@NaladaTheme
                }
                // Locked: compose nothing of the app, not even under an overlay, because sheets and dialogs are
                // windows of their own and would stay on top (T38). The holder stays composed, so an unsaved orb,
                // an open note sheet and a pending file-picker result come back after unlocking.
                val appState = rememberSaveableStateHolder()
                if (vm.locked) {
                    LockScreen(vm)
                    return@NaladaTheme
                }
                appState.SaveableStateProvider("app") {
                if (!onboarded) {
                    val companion by vm.companion.collectAsStateWithLifecycle()
                    OnboardingScreen(companion.name) { name ->
                        if (name.isNotBlank() && name.trim() != companion.name) vm.setCompanionName(name)
                        OnboardingPrefs.setDone(this@MainActivity, true)
                        onboarded = true
                    }
                    return@SaveableStateProvider
                }

                var tab by rememberSaveable { mutableIntStateOf(0) }
                // Back from Kalendář, Vzorce, Obloha or Profil goes to Dnes first; back on Dnes leaves the app (T23).
                // BackHandler registers an OnBackPressedCallback, so the system's predictive back still works.
                BackHandler(enabled = tab != 0) { tab = 0 }
                val tabStates = rememberSaveableStateHolder()
                // Five tabs, each with its own icon (drawn in res/drawable, no icon library). The last one, Profil,
                // holds language, reminder, privacy, backup, deleting data, help and "about": it is about you and your
                // data on this phone, not an account (there is none).
                val tabs = listOf(
                    R.string.tab_today to R.drawable.ic_tab_today,
                    R.string.tab_calendar to R.drawable.ic_tab_calendar,
                    R.string.tab_insights to R.drawable.ic_tab_insights,
                    R.string.tab_sky to R.drawable.ic_tab_sky,
                    R.string.tab_profile to R.drawable.ic_tab_profile,
                )
                // The sky tab is a darkened planetarium: dark bars, light system icons.
                val dark = tab == SKY_TAB
                LaunchedEffect(dark, themeDark) { setSystemBars(dark || themeDark) }
                val accent = if (dark) Color(0xFF9CF2B5) else Indigo // fixed colour: Obloha
                val idle = if (dark) Color(0xFF8B86B8) else Muted // fixed colour: Obloha
                // every mascot in the app wears the companion's current growth stage and accessory
                val look by vm.look.collectAsStateWithLifecycle()
                // a suggestion waits in Kalendář that it has not shown yet (T39)
                val calendarDot by vm.calendarDot.collectAsStateWithLifecycle()
                val insightsDot by vm.insightsDot.collectAsStateWithLifecycle() // "Your first week" waits (T40)
                val dots = mapOf(1 to calendarDot, 2 to insightsDot)
                CompositionLocalProvider(LocalMascotLook provides look) {
                Scaffold(
                    modifier = Modifier.background(AppGradient),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        NavigationBar(containerColor = if (dark) PlanetariumHall else LocalNaladaColors.current.navBar) {
                            tabs.forEachIndexed { i, (label, icon) ->
                                val dot = dots[i] == true
                                val name = stringResource(label)
                                val spoken = if (dot) stringResource(R.string.tab_has_tip, name) else name
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    // the label below names the tab for TalkBack, so the icon itself stays silent
                                    icon = { TabIcon(icon, dot) },
                                    // "Kalendář, nový tip" while the dot shows
                                    label = { FitText(name, Modifier.clearAndSetSemantics { contentDescription = spoken }) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = accent,
                                        unselectedIconColor = idle,
                                        selectedTextColor = accent,
                                        unselectedTextColor = idle,
                                        indicatorColor = if (dark) Color(0xFF1C1940) else LocalNaladaColors.current.navIndicator, // fixed colour: Obloha
                                    ),
                                )
                            }
                        }
                    },
                ) { pad ->
                    val m = Modifier.padding(pad)
                    // Each tab keeps its saved state while another tab is open (T31): without this, an unsaved orb,
                    // tags or note on Dnes were lost after a quick look at Kalendář.
                    tabStates.SaveableStateProvider(tab) {
                    when (tab) {
                        0 -> HomeScreen(vm, m)
                        1 -> CalendarScreen(vm, m)
                        2 -> InsightsScreen(vm, m)
                        // full-bleed under the status bar; the screen pads itself below it
                        SKY_TAB -> SkyScreen(vm, Modifier.padding(bottom = pad.calculateBottomPadding()))
                        else -> SettingsScreen(
                            vm = vm,
                            current = LanguagePrefs.effective(this@MainActivity),
                            onLanguage = ::changeLanguage,
                            onShowIntro = {
                                OnboardingPrefs.setDone(this@MainActivity, false)
                                onboarded = false
                            },
                            modifier = m,
                        )
                    }
                    }
                }
                }
                }
            }
        }
    }
}

/**
 * A tab icon, with a small Indigo dot when something new waits on that tab (T39; Vzorce uses it in T40).
 * The dot is drawn only; TalkBack hears it through the tab's label.
 */
@Composable
private fun TabIcon(icon: Int, dot: Boolean) {
    BadgedBox(badge = { if (dot) Badge(containerColor = Indigo) }) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}

package cz.nalada.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: MoodViewModel by viewModels()

    /** Applies the in-app language to resources AND to Locale.getDefault() (used for month and weekday names). */
    override fun attachBaseContext(newBase: Context) {
        Locale.setDefault(Locale.forLanguageTag(LanguagePrefs.effective(newBase)))
        super.attachBaseContext(LanguagePrefs.localized(newBase))
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
    }

    private fun changeLanguage(lang: String) {
        val changed = lang != Locale.getDefault().language
        LanguagePrefs.save(this, lang)
        if (changed) recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always light, so keep the system bar icons dark even when the phone is in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        PrivacyPrefs.apply(window, PrivacyPrefs.secure(this))
        ReminderScheduler.sync(applicationContext)
        setContent {
            MaterialTheme {
                var setupDone by remember { mutableStateOf(LanguagePrefs.stored(this@MainActivity) != null) }
                var onboarded by remember { mutableStateOf(OnboardingPrefs.done(this@MainActivity)) }
                if (!setupDone) {
                    LanguageSetupScreen(suggested = LanguagePrefs.suggested()) { lang ->
                        changeLanguage(lang)
                        setupDone = true
                    }
                    return@MaterialTheme
                }
                if (!onboarded) {
                    OnboardingScreen {
                        OnboardingPrefs.setDone(this@MainActivity, true)
                        onboarded = true
                    }
                    return@MaterialTheme
                }

                var tab by rememberSaveable { mutableIntStateOf(0) }
                val tabs = listOf(R.string.tab_today, R.string.tab_calendar, R.string.tab_insights, R.string.tab_sky, R.string.tab_settings)
                Scaffold(
                    modifier = Modifier.background(AppGradient),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        NavigationBar(containerColor = Color.White.copy(alpha = 0.92f)) {
                            tabs.forEachIndexed { i, label ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (tab == i) Indigo else Muted))
                                    },
                                    label = { Text(stringResource(label)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedTextColor = Indigo,
                                        unselectedTextColor = Muted,
                                        indicatorColor = Color(0xFFE9E6FB),
                                    ),
                                )
                            }
                        }
                    },
                ) { pad ->
                    val m = Modifier.padding(pad)
                    when (tab) {
                        0 -> HomeScreen(vm, m)
                        1 -> CalendarScreen(vm, m)
                        2 -> InsightsScreen(vm, m)
                        3 -> SkyScreen(vm, m)
                        else -> SettingsScreen(
                            current = Locale.getDefault().language,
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

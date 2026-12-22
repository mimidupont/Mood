package cz.nalada.app

import android.app.Application
import android.content.ComponentName
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** T46: switching the theme recolours the screen but never rebuilds it, so an unsaved orb and an open sheet stay. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemeSwitchTest {
    @Test fun switchingTheThemeKeepsTheScreensState() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var created = 0
        val seen = ArrayList<Boolean>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            NaladaTheme(mode) {
                remember { created++ }
                val dark = LocalNaladaColors.current.dark
                SideEffect { seen += dark }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        for (next in listOf(ThemeMode.DARK, ThemeMode.LIGHT)) {
            mode = next
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(listOf(false, true, false), seen)
        assertEquals("the content was thrown away on a switch", 1, created)
    }
}

package cz.nalada.app

import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun isDebuggable(ctx: Context): Boolean = (ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * "Hide content in screenshots and the recent-apps screen" (FLAG_SECURE).
 * On by default in release builds, off in debug builds so you can take screenshots while developing.
 */
object PrivacyPrefs {
    private const val FILE = "settings"
    private const val KEY = "secure_screens"
    private const val KEY_CALM_WIDGET = "calm_widget"

    fun secure(ctx: Context): Boolean =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, !isDebuggable(ctx))

    fun set(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }

    /** "Calm face on the widget" (T34, founder 20 Dec: off by default, so the widget shows today's face). */
    fun calmWidget(ctx: Context): Boolean =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_CALM_WIDGET, false)

    fun setCalmWidget(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_CALM_WIDGET, on).apply()
    }

    fun apply(window: Window, on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

@Composable
fun PrivacyCard(vm: MoodViewModel) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(PrivacyPrefs.secure(ctx)) }
    var lockOn by remember { mutableStateOf(AppLockPrefs.enabled(ctx)) }
    // Read again on every resume: the phone's screen lock can be set or removed in Settings while Profil is open.
    var secureDevice by remember { mutableStateOf(deviceSecure(ctx)) }
    LifecycleResumeEffect(Unit) {
        secureDevice = deviceSecure(ctx)
        onPauseOrDispose { }
    }
    // Turning the lock on or off first needs the phone's lock, so someone holding the phone can't just switch it off.
    var wanted by remember { mutableStateOf(false) }
    val confirm = rememberConfirmCredential(vm) { ok ->
        when (ok) {
            true -> {
                lockOn = wanted
                AppLockPrefs.set(ctx, wanted)
                // A locked app still showed in the recent-apps view without this, so turn it on visibly (T38).
                if (wanted && !on) {
                    on = true
                    PrivacyPrefs.set(ctx, true)
                    ctx.findActivity()?.window?.let { PrivacyPrefs.apply(it, true) }
                }
            }
            null -> secureDevice = false // no lock screen to ask with: show the hint
            false -> Unit // cancelled: leave it as it was
        }
    }
    var calmWidget by remember { mutableStateOf(PrivacyPrefs.calmWidget(ctx)) }
    val scope = rememberCoroutineScope()
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(
                stringResource(R.string.privacy_title),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                stringResource(R.string.privacy_promise),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
            // Disabled without a screen lock on the phone, with a hint, instead of a switch that would do nothing.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = lockOn && secureDevice, role = Role.Switch, enabled = secureDevice,
                    onValueChange = { v ->
                        wanted = v
                        confirm()
                    },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.lock_label), fontSize = 16.sp,
                    color = if (secureDevice) Ink else Muted, modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = lockOn && secureDevice, onCheckedChange = null, enabled = secureDevice,
                    colors = SwitchDefaults.colors(checkedTrackColor = Indigo),
                )
            }
            Text(
                stringResource(if (secureDevice) R.string.lock_desc else R.string.lock_needs_device),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(bottom = 10.dp),
            )
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = on, role = Role.Switch,
                    onValueChange = { v ->
                        on = v
                        PrivacyPrefs.set(ctx, v)
                        ctx.findActivity()?.window?.let { PrivacyPrefs.apply(it, v) }
                    },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.secure_label), fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                Switch(checked = on, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Indigo))
            }
            Text(
                stringResource(R.string.secure_desc),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(bottom = 10.dp),
            )
            // The widget sits on the home screen, where anyone can see a sad or angry face (T34, R6).
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = calmWidget, role = Role.Switch,
                    onValueChange = { v ->
                        calmWidget = v
                        PrivacyPrefs.setCalmWidget(ctx, v)
                        scope.launch { MoodWidget.update(ctx.applicationContext) }
                    },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.calm_widget_label), fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                Switch(checked = calmWidget, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Indigo))
            }
            Text(
                stringResource(R.string.calm_widget_desc),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(bottom = 10.dp),
            )
            // For people who said no to the card in Kalendář (T42). Hidden where the launcher can't pin widgets.
            val canPin = remember { MoodWidget.pinSupported(ctx) }
            if (canPin) {
                val addWidget = rememberAddWidget()
                LinkRow(stringResource(R.string.widget_add), addWidget)
            }
        }
    }
}

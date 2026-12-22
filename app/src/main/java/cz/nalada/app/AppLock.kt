package cz.nalada.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * How long Nálada may be away before it asks for the phone's lock again (T38, founder default: 1 minute). A trip to
 * the file picker, the dialer or the share sheet is usually shorter, so it does not lock.
 */
const val LOCK_GRACE_MS = 60_000L

/** "Zamykat Náladu" (T38). Like the privacy switches it describes how the app works, so "delete all" keeps it. */
object AppLockPrefs {
    private const val FILE = "settings"
    const val KEY = "app_lock"

    fun enabled(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}

/**
 * Whether Nálada must ask for the phone's lock now. [leftAt] is when the app last went to the background, on the
 * elapsedRealtime clock (changing the date or time can't skip the lock); null means a fresh process, which always locks.
 * Never locks without a screen lock on the phone: nobody can be locked out of their own diary.
 */
fun shouldLock(enabled: Boolean, deviceSecure: Boolean, leftAt: Long?, now: Long): Boolean = when {
    !enabled || !deviceSecure -> false
    leftAt == null -> true
    else -> now - leftAt >= LOCK_GRACE_MS
}

/**
 * The phone's own lock screen (PIN, pattern, password, fingerprint, face). Needs no permission and no library;
 * androidx.biometric would add USE_BIOMETRIC and USE_FINGERPRINT. Null when the phone has no screen lock, or the
 * system offers no such screen: then Nálada treats the phone as not secure and never locks.
 */
@Suppress("DEPRECATION") // deprecated since API 29 in favour of BiometricPrompt, but works on API 26–36 (T38)
fun confirmCredentialIntent(ctx: Context): Intent? {
    val km = ctx.getSystemService(KeyguardManager::class.java) ?: return null
    if (!km.isDeviceSecure) return null
    return runCatching { km.createConfirmDeviceCredentialIntent(null, null) }.getOrNull()
}

fun deviceSecure(ctx: Context): Boolean = confirmCredentialIntent(ctx) != null

/**
 * Asks for the phone's lock and reports the answer: true only after a successful unlock. If the screen can't start,
 * [onResult] gets null: treat the phone as not secure. The view model's `lockPrompting` is set while the system screen
 * is up, so leaving for it never counts as time away.
 */
@Composable
fun rememberConfirmCredential(vm: MoodViewModel, onResult: (Boolean?) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        vm.lockPrompting = false
        onResult(r.resultCode == Activity.RESULT_OK)
    }
    return {
        val intent = confirmCredentialIntent(ctx)
        if (intent == null) {
            onResult(null)
        } else {
            vm.lockPrompting = true
            runCatching { launcher.launch(intent) }.onFailure {
                vm.lockPrompting = false
                onResult(null)
            }
        }
    }
}

/**
 * Shown instead of the whole app while locked (T38). Nothing personal: the default calm companion (not today's face,
 * not the user's accessory), the app name, Unlock, and crisis help, which must never sit behind a lock.
 * Asks once by itself while the screen is resumed; after a cancel it waits for the button, so it never loops.
 * Back is not handled here, so it leaves the app.
 */
@Composable
fun LockScreen(vm: MoodViewModel) {
    var asked by rememberSaveable { mutableStateOf(false) }
    var help by rememberSaveable { mutableStateOf(false) }
    val confirm = rememberConfirmCredential(vm) { ok ->
        // null: the screen could not start, or the phone's lock was removed. Open rather than lock someone out.
        if (ok != false) vm.unlock()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!asked && !vm.lockPrompting) {
                asked = true
                confirm()
            }
        }
    }
    Column(
        Modifier.fillMaxSize().background(AppGradient).systemBarsPadding().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Mascot(Mood.CALM, Modifier.size(120.dp), MascotLook.Default)
        Text(
            stringResource(R.string.app_name),
            fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 20.dp, bottom = 32.dp),
        )
        Button(
            onClick = confirm,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = LocalNaladaColors.current.onAccent),
        ) {
            Text(stringResource(R.string.lock_unlock), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { help = true }, modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.lock_help), fontSize = 15.sp, color = Indigo)
        }
    }
    if (help) HelpDialog { help = false }
}

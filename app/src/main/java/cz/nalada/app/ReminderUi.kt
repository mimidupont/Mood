package cz.nalada.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** "20:00" style, the same in both languages. */
fun formatReminderTime(hour: Int, minute: Int) = "%d:%02d".format(hour, minute)

/** The system time picker in 24-hour mode, shared by Settings and onboarding. */
fun showReminderTimePicker(ctx: Context, hour: Int, minute: Int, onPick: (hour: Int, minute: Int) -> Unit) {
    TimePickerDialog(ctx, { _, h, m -> onPick(h, m) }, hour, minute, true).show()
}

/** [resets] changes after "Smazat všechna data", so the switch and time are read again and show "off" at once (T19). */
@Composable
fun ReminderCard(resets: Int = 0) {
    val ctx = LocalContext.current
    val noAppText = stringResource(R.string.no_app_to_open)
    var enabled by remember(resets) { mutableStateOf(ReminderPrefs.enabled(ctx)) }
    var hour by remember(resets) { mutableIntStateOf(ReminderPrefs.hour(ctx)) }
    var minute by remember(resets) { mutableIntStateOf(ReminderPrefs.minute(ctx)) }
    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(ctx).areNotificationsEnabled()) }
    // also remembers a refusal from onboarding, so the hint below shows up here later instead of nagging there
    var deniedOnce by remember(resets) { mutableStateOf(ReminderPrefs.notifDenied(ctx)) }

    // The user may have changed the permission in system settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    fun apply(on: Boolean) {
        enabled = on
        ReminderPrefs.setEnabled(ctx, on)
        ReminderScheduler.sync(ctx)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted || NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        ReminderPrefs.setNotifDenied(ctx, !granted)
        if (granted) apply(true) else deniedOnce = true
    }

    fun onToggle(on: Boolean) {
        when {
            !on -> apply(false)
            allowed -> apply(true)
            Build.VERSION.SDK_INT >= 33 -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> apply(true) // notifications are switched off in system settings; the hint below explains
        }
    }

    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(
                stringResource(R.string.reminder_title),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 10.dp),
            )
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(value = enabled, role = Role.Switch, onValueChange = ::onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.reminder_enable), fontSize = 16.sp, color = Ink)
                Switch(
                    checked = enabled, onCheckedChange = null,
                    colors = SwitchDefaults.colors(checkedTrackColor = Indigo),
                )
            }
            if (enabled) {
                TextButton(
                    onClick = {
                        showReminderTimePicker(ctx, hour, minute) { h, m ->
                            hour = h; minute = m
                            ReminderPrefs.setTime(ctx, h, m)
                            ReminderScheduler.sync(ctx)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.reminder_time, formatReminderTime(hour, minute)),
                        fontSize = 16.sp, color = Indigo, fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (!allowed && (enabled || deniedOnce)) {
                Text(stringResource(R.string.notif_blocked), fontSize = 13.sp, lineHeight = 19.sp, color = Muted)
                TextButton(
                    onClick = {
                        if (!ctx.openNotificationSettings()) {
                            Toast.makeText(ctx, noAppText, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.open_settings), color = Indigo, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

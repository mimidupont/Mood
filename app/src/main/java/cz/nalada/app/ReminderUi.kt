package cz.nalada.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import android.Manifest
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

/**
 * The reminder time picker in 24-hour mode, shared by Profil and onboarding (T36, L6). A Compose dialog instead of
 * the platform TimePickerDialog, which closed on rotation and leaked its window; this one keeps the half-picked time
 * (rememberTimePickerState is saveable) and follows the app's language and colours.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onPick: (hour: Int, minute: Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(selectorColor = Indigo, timeSelectorSelectedContainerColor = LocalNaladaColors.current.disabled),
            )
        },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour, state.minute) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.done), color = Indigo, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cancel), color = Muted)
            }
        },
    )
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
    var picking by rememberSaveable { mutableStateOf(false) }
    // also remembers a refusal from onboarding, so the hint below shows up here later instead of nagging there
    var deniedOnce by remember(resets) { mutableStateOf(ReminderPrefs.notifDenied(ctx)) }

    // The user may have changed the permission in system settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        allowed = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    // "Měsíc na obloze" (T41): follows the daily reminder until the user touches it.
    var monthStored by remember(resets) { mutableStateOf(MonthSkyPrefs.storedNotif(ctx)) }
    val monthOn = monthNotifEnabled(monthStored, enabled)

    fun apply(on: Boolean) {
        enabled = on
        ReminderPrefs.setEnabled(ctx, on)
        ReminderScheduler.sync(ctx)
        MonthSkyScheduler.sync(ctx) // while untouched, the month switch follows this one
    }

    fun applyMonth(on: Boolean) {
        monthStored = on
        MonthSkyPrefs.setNotif(ctx, on)
        MonthSkyScheduler.sync(ctx)
    }

    // Which switch asked for the permission, so the answer turns on that one. Never asked for automatically.
    var askingForMonth by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted || NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        ReminderPrefs.setNotifDenied(ctx, !granted)
        when {
            !granted -> deniedOnce = true
            askingForMonth -> applyMonth(true)
            else -> apply(true)
        }
    }

    fun toggle(on: Boolean, forMonth: Boolean) {
        val set = { v: Boolean -> if (forMonth) applyMonth(v) else apply(v) }
        when {
            !on -> set(false)
            allowed -> set(true)
            Build.VERSION.SDK_INT >= 33 -> {
                askingForMonth = forMonth
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> set(true) // notifications are switched off in system settings; the hint below explains
        }
    }

    fun onToggle(on: Boolean) = toggle(on, forMonth = false)

    if (picking) {
        ReminderTimeDialog(hour, minute, onDismiss = { picking = false }) { h, m ->
            picking = false
            hour = h; minute = m
            ReminderPrefs.setTime(ctx, h, m)
            ReminderScheduler.sync(ctx)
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
                    onClick = { picking = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.reminder_time, formatReminderTime(hour, minute)),
                        fontSize = 16.sp, color = Indigo, fontWeight = FontWeight.Medium,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(value = monthOn, role = Role.Switch, onValueChange = { toggle(it, forMonth = true) }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.month_notif_label), fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
                Switch(checked = monthOn, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Indigo))
            }
            Text(
                stringResource(R.string.month_notif_desc),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(bottom = 6.dp),
            )
            if (!allowed && (enabled || monthOn || deniedOnce)) {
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

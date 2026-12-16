package cz.nalada.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri

// TODO(founder): the public privacy-policy page (a web page, not a PDF). Placeholder until it is published.
const val PRIVACY_POLICY_URL = "https://example.com/nalada/privacy-TODO"

// TODO(founder): the support address for "Napsat vývojáři". Placeholder until it exists.
const val FEEDBACK_EMAIL = "TODO@example.com"

private const val APACHE_2_URL = "https://www.apache.org/licenses/LICENSE-2.0"

/**
 * Open-source libraries in the app, all under the Apache License 2.0. Names are not translated.
 * Keep in step with app/build.gradle.kts when a library is added.
 */
private val OPEN_SOURCE_LIBRARIES = listOf(
    "AndroidX Activity" to "The Android Open Source Project",
    "AndroidX Core, Core SplashScreen" to "The Android Open Source Project",
    "AndroidX Lifecycle" to "The Android Open Source Project",
    "AndroidX Room" to "The Android Open Source Project",
    "AndroidX WorkManager" to "The Android Open Source Project",
    "Jetpack Compose (UI, Foundation, Material 3)" to "The Android Open Source Project",
    "Kotlin Standard Library" to "JetBrains s.r.o.",
    "Kotlin Coroutines" to "JetBrains s.r.o.",
)

/** Opens a browser page or a mail app through the system. The app itself sends nothing and needs no INTERNET. */
private fun Context.openExternal(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, getString(R.string.no_app_to_open), Toast.LENGTH_SHORT).show()
    }
}

private fun Context.versionName(): String =
    runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()

/** "Pomoc": the crisis lines, reachable from Nastavení at any time (not only from Vzorce). */
@Composable
fun HelpCard() {
    var showHelp by rememberSaveable { mutableStateOf(false) }
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.help_title))
            LinkRow(stringResource(R.string.need_help)) { showHelp = true }
        }
    }
    if (showHelp) HelpDialog { showHelp = false }
}

/** "O aplikaci": version, privacy policy, licences, feedback and the not-a-medical-device disclaimer. */
@Composable
fun AboutCard() {
    val ctx = LocalContext.current
    val version = ctx.versionName()
    val subject = stringResource(R.string.feedback_subject, version)
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    SoftCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            CardTitle(stringResource(R.string.about_title))
            Text(stringResource(R.string.about_version, version), fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
            LinkRow(stringResource(R.string.privacy_policy)) {
                ctx.openExternal(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()))
            }
            LinkRow(stringResource(R.string.licenses_title)) { showLicenses = true }
            LinkRow(stringResource(R.string.feedback)) {
                ctx.openExternal(
                    Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
                        .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                        .putExtra(Intent.EXTRA_SUBJECT, subject),
                )
            }
            Text(
                stringResource(R.string.disclaimer),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
        }
    }
    if (showLicenses) LicensesDialog(onOpenLicense = {
        ctx.openExternal(Intent(Intent.ACTION_VIEW, APACHE_2_URL.toUri()))
    }) { showLicenses = false }
}

@Composable
internal fun CardTitle(text: String) {
    Text(
        text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink,
        modifier = Modifier.padding(top = 10.dp).semantics { heading() },
    )
}

/** A full-width text link with a 48 dp touch target; its text is what TalkBack reads. */
@Composable
internal fun LinkRow(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(
            text, fontSize = 16.sp, color = Indigo, fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LicensesDialog(onOpenLicense: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(stringResource(R.string.licenses_title), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.licenses_intro), fontSize = 14.sp, lineHeight = 20.sp, color = Ink)
                OPEN_SOURCE_LIBRARIES.forEach { (name, author) ->
                    Column {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Ink)
                        Text("© $author · Apache License 2.0", fontSize = 12.sp, color = Muted)
                    }
                }
                TextButton(onClick = onOpenLicense, modifier = Modifier.heightIn(min = 48.dp).align(Alignment.Start)) {
                    Text(stringResource(R.string.licenses_read), color = Indigo, fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close), color = Indigo) } },
    )
}

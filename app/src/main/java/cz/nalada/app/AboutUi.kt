package cz.nalada.app

import android.content.pm.PackageManager
import android.os.Build
import android.content.Context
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

// TODO(founder): the public privacy-policy page (a web page, not a PDF). Placeholder until it is published.
// Both values are checked by ReleaseConfigTest (T16): un-ignore its first test when the real ones go in.
const val PRIVACY_POLICY_URL = "https://example.com/nalada/privacy-TODO"

// TODO(founder): the support address for "Napsat vývojáři". Placeholder until it exists.
const val FEEDBACK_EMAIL = "TODO@example.com"

private const val APACHE_2_URL = "https://www.apache.org/licenses/LICENSE-2.0"

/** One line in "Open-source libraries": [groups] are the Maven groups it stands for (checked by LicencesTest). */
internal data class LicensedLibrary(val name: String, val author: String, val groups: Set<String>)

private const val AOSP = "The Android Open Source Project"

/**
 * Every library shipped in the release build, all under the Apache License 2.0 (T37, R18). Names are not translated.
 * LicencesTest fails when app/release-dependencies.txt lists a Maven group that no line here covers; regenerate that
 * file after a dependency change (the command is at its top).
 */
internal val OPEN_SOURCE_LIBRARIES = listOf(
    LicensedLibrary("AndroidX Activity", AOSP, setOf("androidx.activity")),
    LicensedLibrary("AndroidX Core, Core SplashScreen", AOSP, setOf("androidx.core")),
    LicensedLibrary(
        "AndroidX Lifecycle, SavedState, NavigationEvent", AOSP,
        setOf("androidx.lifecycle", "androidx.savedstate", "androidx.navigationevent"),
    ),
    LicensedLibrary("AndroidX Room, SQLite", AOSP, setOf("androidx.room", "androidx.sqlite")),
    LicensedLibrary(
        "Jetpack Compose (Runtime, UI, Foundation, Animation, Material, Material 3)", AOSP,
        setOf(
            "androidx.compose", "androidx.compose.runtime", "androidx.compose.ui", "androidx.compose.foundation",
            "androidx.compose.animation", "androidx.compose.material", "androidx.compose.material3",
        ),
    ),
    LicensedLibrary(
        "AndroidX Annotation, AppCompat Resources, Arch Core, Autofill, Collection, Concurrent, CustomView, " +
            "DocumentFile, DynamicAnimation, Emoji2, Graphics, Interpolator, Legacy, Loader, LocalBroadcastManager, " +
            "Print, ProfileInstaller, Startup, Tracing, Transition, VectorDrawable, VersionedParcelable, Window",
        AOSP,
        setOf(
            "androidx.annotation", "androidx.appcompat", "androidx.arch.core", "androidx.autofill", "androidx.collection",
            "androidx.concurrent", "androidx.customview", "androidx.documentfile", "androidx.dynamicanimation",
            "androidx.emoji2", "androidx.graphics", "androidx.interpolator", "androidx.legacy", "androidx.loader",
            "androidx.localbroadcastmanager", "androidx.print", "androidx.profileinstaller", "androidx.startup",
            "androidx.tracing", "androidx.transition", "androidx.vectordrawable", "androidx.versionedparcelable",
            "androidx.window",
        ),
    ),
    LicensedLibrary("Guava ListenableFuture", "The Guava Authors", setOf("com.google.guava")),
    LicensedLibrary("JSpecify", "The JSpecify Authors", setOf("org.jspecify")),
    LicensedLibrary("Kotlin Standard Library", "JetBrains s.r.o.", setOf("org.jetbrains.kotlin")),
    LicensedLibrary("Kotlin Coroutines, Kotlin Serialization", "JetBrains s.r.o.", setOf("org.jetbrains.kotlinx")),
    LicensedLibrary("JetBrains Annotations", "JetBrains s.r.o.", setOf("org.jetbrains")),
)

/** A short note when no browser or mail app is installed; the links themselves go through ExternalIntents.kt. */
private fun Context.noAppToast(opened: Boolean) {
    if (!opened) Toast.makeText(this, getString(R.string.no_app_to_open), Toast.LENGTH_SHORT).show()
}

// The (String, Int) overload is deprecated from API 33 (T36, L8).
private fun Context.versionName(): String = runCatching {
    if (Build.VERSION.SDK_INT >= 33) packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
    else @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName, 0).versionName
}.getOrNull().orEmpty()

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
                ctx.noAppToast(ctx.openWeb(PRIVACY_POLICY_URL))
            }
            LinkRow(stringResource(R.string.licenses_title)) { showLicenses = true }
            LinkRow(stringResource(R.string.feedback)) {
                ctx.noAppToast(ctx.openMail(FEEDBACK_EMAIL, subject))
            }
            Text(
                stringResource(R.string.disclaimer),
                fontSize = 13.sp, lineHeight = 19.sp, color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
            )
        }
    }
    if (showLicenses) LicensesDialog(onOpenLicense = {
        ctx.noAppToast(ctx.openWeb(APACHE_2_URL))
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
        containerColor = LocalNaladaColors.current.card,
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

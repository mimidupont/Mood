import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

/*
 * Release signing (T18). The upload key never lives in the repo. Values come from keystore.properties in the repo root
 * (gitignored; keys storeFile, storePassword, keyAlias, keyPassword) or, for CI, from the environment variables
 * NALADA_KEYSTORE (path), NALADA_STORE_PW, NALADA_KEY_ALIAS, NALADA_KEY_PW. With none of them the release build simply
 * stays unsigned, as before. See docs/RELEASE.md.
 */
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }
val releaseStoreFile = signingValue("storeFile", "NALADA_KEYSTORE")
val releaseStorePassword = signingValue("storePassword", "NALADA_STORE_PW")
val releaseKeyAlias = signingValue("keyAlias", "NALADA_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "NALADA_KEY_PW")
val hasReleaseSigning = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { it != null }

android {
    namespace = "cz.nalada.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "cz.nalada.app"
        minSdk = 26
        targetSdk = 36
        // +1 for every upload to any Play track. 6 = first closed-test upload (RELEASE.md, "Versioning").
        versionCode = 6
        versionName = "1.7.0"
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!) // absolute paths are kept as they are
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    // The language is picked inside the app (LanguagePrefs), not by the phone. Play would otherwise install only the
    // strings for the phone's language from the bundle, and a Czech phone switched to English or Slovak would stay
    // Czech. All three languages together are a few kB.
    bundle {
        language { enableSplit = false }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

ksp {
    // Exported Room schemas make future migrations testable.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Versions are the newest stable ones that still compile against API 36; newer Compose (1.12+) and
    // core (1.19+), lifecycle-runtime-compose (2.11+) require compileSdk 37.
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
    // Test-only: android.jar's org.json is a stub in JVM unit tests; Backup.kt uses the platform one at runtime.
    testImplementation("org.json:json:20250517")
    // Test-only: a real Android SQLite on the JVM for the Room migration safety net (MigrationTest).
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
}

import java.util.Properties

// The application shell: Application class, MainActivity, the navigation host that connects
// the feature modules, and app-wide wiring (build info, signing). Almost no logic of its own.
plugins {
    alias(libs.plugins.dosecue.android.application)
    alias(libs.plugins.dosecue.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

// The app version, in one place. versionCode is derived so it always grows with the version and
// can never be forgotten: 1.2.3 -> 10203. (Release notes: CHANGELOG.md; release tags: v1.2.3.)
val appVersion = "1.0.0"
val (versionMajor, versionMinor, versionPatch) = appVersion.split(".").map(String::toInt)

/**
 * Release signing. Locally from keystore.properties (git-ignored); in CI from environment variables
 * filled from repository secrets. Neither the keystore nor its passwords ever enter the repository.
 * Without either, release builds are unsigned, which is fine for everything except publishing.
 */
data class ReleaseSigning(val storeFile: File, val storePassword: String, val keyAlias: String, val keyPassword: String)

val releaseSigning: ReleaseSigning? = run {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.exists()) {
        val properties = Properties().apply { propertiesFile.inputStream().use(::load) }
        ReleaseSigning(
            storeFile = file(properties.getProperty("storeFile")),
            storePassword = properties.getProperty("storePassword"),
            keyAlias = properties.getProperty("keyAlias"),
            keyPassword = properties.getProperty("keyPassword"),
        )
    } else {
        System.getenv("DOSECUE_KEYSTORE_FILE")?.let { path ->
            ReleaseSigning(
                storeFile = file(path),
                storePassword = System.getenv("DOSECUE_KEYSTORE_PASSWORD").orEmpty(),
                keyAlias = System.getenv("DOSECUE_KEY_ALIAS").orEmpty(),
                keyPassword = System.getenv("DOSECUE_KEY_PASSWORD").orEmpty(),
            )
        }
    }
}

android {
    namespace = "com.ip.dosecue"

    defaultConfig {
        applicationId = "com.ip.dosecue"
        versionCode = versionMajor * 10_000 + versionMinor * 100 + versionPatch
        versionName = appVersion
        // Swaps in HiltTestApplication so end-to-end tests can replace modules (see androidTest).
        testInstrumentationRunner = "com.ip.dosecue.HiltTestRunner"
    }

    releaseSigning?.let { signing ->
        signingConfigs {
            create("release") {
                storeFile = signing.storeFile
                storePassword = signing.storePassword
                keyAlias = signing.keyAlias
                keyPassword = signing.keyPassword
            }
        }
    }

    buildTypes {
        debug {
            // Lets a debug build sit next to an installed release build on the same device.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            if (releaseSigning != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

// The profile is generated on demand and committed (app/src/release/generated/baselineProfiles),
// so ordinary builds stay fast and reproducible: `./gradlew :app:generateBaselineProfile`.
baselineProfile {
    automaticGenerationDuringBuild = false
    // Also reorders the DEX so startup code sits together on disk.
    dexLayoutOptimization = true
}

dependencies {
    baselineProfile(projects.baselineprofile)
    // Installs the profile on devices that don't receive it through Google Play (e.g. sideloads).
    implementation(libs.profileinstaller)

    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.notifications)
    // Hilt must see every module that contributes bindings, even ones the app never calls directly.
    implementation(projects.core.database)
    implementation(projects.core.datastore)

    implementation(projects.feature.dashboard)
    implementation(projects.feature.dose)
    implementation(projects.feature.history)
    implementation(projects.feature.medications)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.settings)

    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.compose.activity)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    // Finds memory leaks while developing; never shipped (debug builds only).
    debugImplementation(libs.leakcanary)

    testImplementation(projects.core.testing)
    // Navigation tests (TestNavHostController) need an Android Context, so they run under Robolectric.
    testImplementation(libs.navigation.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)

    androidTestImplementation(projects.core.testing)
    androidTestImplementation(projects.core.database)
    androidTestImplementation(projects.core.datastore)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.room.runtime)
    kspAndroidTest(libs.hilt.compiler)
    debugImplementation(libs.compose.ui.test.manifest)
}

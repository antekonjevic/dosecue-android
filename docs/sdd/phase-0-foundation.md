# Phase 0: Foundation

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Establish the project's build configuration, dependency graph, Compose theme, Hilt DI skeleton, single-Activity host, and navigation graph so the app compiles, launches, and displays an empty Compose screen.

**Prerequisites:** None (first phase).

**Deliverables:**
- Complete Gradle version catalog with all project dependencies declared
- Root and app `build.gradle.kts` configured for Compose, Hilt, and KSP
- `DoseCueApp` Hilt Application class
- `MainActivity` single-activity Compose host
- Material3 theme (light + dark) with DoseCue color palette
- Navigation graph skeleton with all route constants and placeholder screens
- App builds, launches, and shows a placeholder Dashboard screen

---

## 2. Dependencies and Build Changes

### 2.1 Version Catalog

**File:** `app/gradle/libs.versions.toml`

Replace the entire file with:

```toml
[versions]
agp = "8.9.1"
kotlin = "2.0.21"
ksp = "2.0.21-1.0.27"
composeBom = "2024.12.01"
activityCompose = "1.9.3"
navigationCompose = "2.8.4"
lifecycle = "2.8.7"
room = "2.6.1"
hilt = "2.52"
hiltNavigationCompose = "1.2.0"
datastorePreferences = "1.1.1"
workManager = "2.9.1"
coroutines = "1.9.0"
coreKtx = "1.16.0"
appcompat = "1.7.0"
material = "1.12.0"
desugarJdkLibs = "2.0.4"
junit = "4.13.2"
junitVersion = "1.2.1"
espressoCore = "3.6.1"

[libraries]
# Core Android
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-appcompat = { group = "androidx.appcompat", name = "appcompat", version.ref = "appcompat" }
material = { group = "com.google.android.material", name = "material", version.ref = "material" }

# Compose (versions managed by BOM)
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-activity = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }

# Navigation
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }

# Lifecycle
lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }

# Room
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }

# Hilt
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

# DataStore
datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastorePreferences" }

# WorkManager
work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }

# Coroutines
coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version.ref = "coroutines" }
coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }

# Desugaring
desugar-jdk-libs = { group = "com.android.tools", name = "desugar_jdk_libs", version.ref = "desugarJdkLibs" }

# Testing
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "junitVersion" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

### 2.2 Root build.gradle.kts

**File:** `app/build.gradle.kts`

Replace the entire file with:

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
```

### 2.3 App Module build.gradle.kts

**File:** `app/app/build.gradle.kts`

Replace the entire file with:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.ip.dosecue"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ip.dosecue"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Core
    implementation(libs.androidx.core.ktx)

    // Compose (BOM manages versions of androidx.compose.* artifacts)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.activity)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Navigation
    implementation(libs.navigation.compose)

    // Lifecycle
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Coroutines
    implementation(libs.coroutines.android)

    // Core library desugaring (java.time on API < 26)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
```

> **Note:** Room, DataStore, and WorkManager are declared in the version catalog but not added to `dependencies` yet. They are added in Phase 1 and Phase 3 respectively.

### 2.4 settings.gradle.kts

**File:** `app/settings.gradle.kts`

Change `rootProject.name`:

```kotlin
rootProject.name = "DoseCue"
```

The rest of the file stays the same.

### 2.5 AndroidManifest.xml

**File:** `app/app/src/main/AndroidManifest.xml`

Replace the entire file with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:name=".DoseCueApp"
        android:allowBackup="true"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.DoseCue"
        tools:targetApi="31">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.DoseCue">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

    </application>

</manifest>
```

### 2.6 Resource Changes

**File:** `app/app/src/main/res/values/strings.xml`

```xml
<resources>
    <string name="app_name">DoseCue</string>
</resources>
```

**File:** `app/app/src/main/res/values/themes.xml`

```xml
<resources>
    <style name="Theme.DoseCue" parent="Theme.Material3.DayNight.NoActionBar" />
</resources>
```

**File:** `app/app/src/main/res/values-night/themes.xml`

```xml
<resources>
    <style name="Theme.DoseCue" parent="Theme.Material3.DayNight.NoActionBar" />
</resources>
```

**File:** `app/app/src/main/res/values/colors.xml`

No changes needed. The XML colors file is unused by Compose theming. Keep it for potential splash screen or launcher icon use.

---

## 3. File Manifest

All source files live under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `DoseCueApp.kt` | CREATE | Hilt Application class |
| `MainActivity.kt` | CREATE | Single-activity Compose host |
| `ui/theme/Color.kt` | CREATE | Color constants for light/dark themes and status colors |
| `ui/theme/Type.kt` | CREATE | Typography definitions |
| `ui/theme/Theme.kt` | CREATE | Material3 theme composable |
| `ui/navigation/Routes.kt` | CREATE | Route constants for all navigation destinations |
| `ui/navigation/DoseCueNavGraph.kt` | CREATE | NavHost with all destinations (placeholder screens) |

**Existing files modified:**

| File Path (from project root) | Action |
|---|---|
| `app/gradle/libs.versions.toml` | REPLACE |
| `app/build.gradle.kts` | REPLACE |
| `app/app/build.gradle.kts` | REPLACE |
| `app/settings.gradle.kts` | EDIT (rootProject.name only) |
| `app/app/src/main/AndroidManifest.xml` | REPLACE |
| `app/app/src/main/res/values/strings.xml` | REPLACE |
| `app/app/src/main/res/values/themes.xml` | REPLACE |
| `app/app/src/main/res/values-night/themes.xml` | REPLACE |

---

## 4. Package Structure

After Phase 0, the following package tree exists. Empty packages are not created as files; they are listed here for reference. Later phases create files in these packages.

```
com.ip.dosecue/
  DoseCueApp.kt
  MainActivity.kt
  data/
    db/           (Phase 1: Room database, DAOs, entities, type converters)
    model/        (Phase 1: Frequency, DoseStatus enums)
    repository/   (Phase 1: MedicationRepository, DoseLogRepository)
    preferences/  (Phase 1: UserPreferencesRepository, PreferenceKeys)
  di/             (Phase 1: DatabaseModule; Phase 3: AlarmModule)
  service/
    alarm/        (Phase 3: AlarmScheduler, DoseAlarmReceiver, BootCompletedReceiver)
    notification/ (Phase 3: NotificationHelper, NotificationActionReceiver)
  ui/
    navigation/
      Routes.kt
      DoseCueNavGraph.kt
    theme/
      Color.kt
      Type.kt
      Theme.kt
    components/   (Phase 4+: shared composables)
    onboarding/   (Phase 2)
    dashboard/    (Phase 4)
    medication/   (Phase 2)
    action/       (Phase 4)
    history/      (Phase 5)
    settings/     (Phase 6)
  util/           (Phase 3+: extensions, helpers)
```

---

## 5. Architecture Diagram

```mermaid
flowchart TD
    subgraph appLayer [Application Layer]
        DoseCueApp["DoseCueApp\n@HiltAndroidApp"]
        MainActivity["MainActivity\n@AndroidEntryPoint"]
    end

    subgraph composeLayer [Compose UI Layer]
        Theme[DoseCueTheme]
        NavGraph[DoseCueNavGraph]
        Placeholder[PlaceholderScreens]
    end

    DoseCueApp --> MainActivity
    MainActivity --> Theme
    Theme --> NavGraph
    NavGraph --> Placeholder
```

---

## 6. Detailed Component Specifications

### 6.1 DoseCueApp.kt

**Package:** `com.ip.dosecue`

```kotlin
package com.ip.dosecue

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DoseCueApp : Application()
```

- Annotated with `@HiltAndroidApp` to trigger Hilt code generation.
- No custom logic. Serves as the Hilt component root.
- Referenced in `AndroidManifest.xml` via `android:name=".DoseCueApp"`.

### 6.2 MainActivity.kt

**Package:** `com.ip.dosecue`

```kotlin
package com.ip.dosecue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.ip.dosecue.ui.navigation.DoseCueNavGraph
import com.ip.dosecue.ui.theme.DoseCueTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DoseCueTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DoseCueNavGraph()
                }
            }
        }
    }
}
```

- Annotated with `@AndroidEntryPoint` for Hilt injection.
- `enableEdgeToEdge()` enables edge-to-edge rendering (status bar, nav bar transparency).
- Sets Compose content with the app theme wrapping the navigation graph.
- `Surface` fills the screen and applies the theme's background color.

### 6.3 Color.kt

**Package:** `com.ip.dosecue.ui.theme`

```kotlin
package com.ip.dosecue.ui.theme

import androidx.compose.ui.graphics.Color

// Primary palette -- Soft Teal
val Teal200 = Color(0xFF80CBC4)
val Teal400 = Color(0xFF26A69A)
val Teal500 = Color(0xFF4DB6AC)
val Teal700 = Color(0xFF00897B)
val Teal900 = Color(0xFF00695C)
val TealLight = Color(0xFFB2DFDB)

// Secondary palette -- Blue Grey
val BlueGrey400 = Color(0xFF78909C)
val BlueGrey500 = Color(0xFF607D8B)
val BlueGrey700 = Color(0xFF455A64)
val BlueGrey900 = Color(0xFF37474F)
val BlueGreyLight = Color(0xFFCFD8DC)

// Neutrals
val Grey50 = Color(0xFFFAFAFA)
val Grey100 = Color(0xFFF5F5F5)
val Grey200 = Color(0xFFEEEEEE)
val Grey300 = Color(0xFFE0E0E0)
val Grey400 = Color(0xFFBDBDBD)
val Grey500 = Color(0xFF9E9E9E)
val Grey600 = Color(0xFF757575)
val Grey700 = Color(0xFF616161)
val Grey800 = Color(0xFF424242)
val Grey900 = Color(0xFF212121)

// Status colors (used across screens for dose status indicators)
val StatusTaken = Color(0xFF4CAF50)     // Green
val StatusSkipped = Color(0xFF9E9E9E)   // Medium Gray (no judgement)
val StatusMissed = Color(0xFF9E9E9E)    // Medium Gray (same as skipped)
val StatusSnoozed = Color(0xFFFFB74D)   // Amber
val StatusPending = Color(0xFFBDBDBD)   // Light Gray
val StatusOverdue = Color(0xFFEF5350)   // Red (used sparingly, time indicators only)

// Dark theme surfaces
val DarkBackground = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkSurfaceVariant = Color(0xFF2C2C2C)
```

### 6.4 Type.kt

**Package:** `com.ip.dosecue.ui.theme`

```kotlin
package com.ip.dosecue.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DoseCueTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)
```

### 6.5 Theme.kt

**Package:** `com.ip.dosecue.ui.theme`

```kotlin
package com.ip.dosecue.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Teal500,
    onPrimary = Color.White,
    primaryContainer = TealLight,
    onPrimaryContainer = Teal900,
    secondary = BlueGrey500,
    onSecondary = Color.White,
    secondaryContainer = BlueGreyLight,
    onSecondaryContainer = BlueGrey900,
    background = Grey50,
    onBackground = Grey900,
    surface = Color.White,
    onSurface = Grey900,
    surfaceVariant = Grey100,
    onSurfaceVariant = Grey700,
    error = StatusOverdue,
    onError = Color.White,
    outline = Grey400,
)

private val DarkColorScheme = darkColorScheme(
    primary = Teal200,
    onPrimary = Teal900,
    primaryContainer = Teal700,
    onPrimaryContainer = TealLight,
    secondary = BlueGrey400,
    onSecondary = BlueGrey900,
    secondaryContainer = BlueGrey700,
    onSecondaryContainer = BlueGreyLight,
    background = DarkBackground,
    onBackground = Grey200,
    surface = DarkSurface,
    onSurface = Grey200,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Grey400,
    error = StatusOverdue,
    onError = Grey900,
    outline = Grey600,
)

@Composable
fun DoseCueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DoseCueTypography,
        content = content,
    )
}
```

### 6.6 Routes.kt

**Package:** `com.ip.dosecue.ui.navigation`

```kotlin
package com.ip.dosecue.ui.navigation

object Routes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val ADD_MEDICATION = "add_medication"
    const val EDIT_MEDICATION = "edit_medication/{medicationId}"
    const val MEDICATION_ACTION = "medication_action/{medicationId}/{scheduledTimeEpoch}"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val MEDICATION_LIST = "medication_list"

    fun editMedication(medicationId: Long): String =
        "edit_medication/$medicationId"

    fun medicationAction(medicationId: Long, scheduledTimeEpoch: Long): String =
        "medication_action/$medicationId/$scheduledTimeEpoch"
}
```

**Route parameters:**

| Route | Parameters | Type | Used By |
|---|---|---|---|
| `EDIT_MEDICATION` | `medicationId` | `Long` | Medication list (Phase 2) |
| `MEDICATION_ACTION` | `medicationId`, `scheduledTimeEpoch` | `Long`, `Long` | Notification deep link (Phase 3) |

### 6.7 DoseCueNavGraph.kt

**Package:** `com.ip.dosecue.ui.navigation`

```kotlin
package com.ip.dosecue.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink

@Composable
fun DoseCueNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
    ) {
        composable(Routes.ONBOARDING) {
            PlaceholderScreen("Onboarding")
        }

        composable(Routes.DASHBOARD) {
            PlaceholderScreen("Dashboard")
        }

        composable(Routes.ADD_MEDICATION) {
            PlaceholderScreen("Add Medication")
        }

        composable(
            route = Routes.EDIT_MEDICATION,
            arguments = listOf(
                navArgument("medicationId") { type = NavType.LongType },
            ),
        ) {
            PlaceholderScreen("Edit Medication")
        }

        composable(
            route = Routes.MEDICATION_ACTION,
            arguments = listOf(
                navArgument("medicationId") { type = NavType.LongType },
                navArgument("scheduledTimeEpoch") { type = NavType.LongType },
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = "dosecue://dose/{medicationId}/{scheduledTimeEpoch}"
                },
            ),
        ) {
            PlaceholderScreen("Medication Action")
        }

        composable(Routes.HISTORY) {
            PlaceholderScreen("History")
        }

        composable(Routes.SETTINGS) {
            PlaceholderScreen("Settings")
        }

        composable(Routes.MEDICATION_LIST) {
            PlaceholderScreen("Medication List")
        }
    }
}

@Composable
private fun PlaceholderScreen(name: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = name)
    }
}
```

**Notes:**
- `startDestination` is set to `Routes.DASHBOARD` for now. Phase 2 changes this to conditional logic: if onboarding is incomplete, start at `Routes.ONBOARDING`; otherwise `Routes.DASHBOARD`.
- `PlaceholderScreen` is a temporary composable replaced in later phases. It must remain until all screens are implemented.
- The deep link `dosecue://dose/{medicationId}/{scheduledTimeEpoch}` is used by notification taps in Phase 3.

---

## 7. Navigation Map

```mermaid
flowchart LR
    Onboarding --> Dashboard
    Dashboard --> MedicationAction
    Dashboard --> History
    Dashboard --> Settings
    Settings --> MedicationList
    MedicationList --> AddMedication
    MedicationList --> EditMedication
    Notification["Notification Deep Link"] --> MedicationAction
```

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| Device runs API < 26 (no java.time natively) | Core library desugaring enabled; java.time classes work on API 24+ |
| Hilt not initialized | `@HiltAndroidApp` on Application class guarantees initialization before any `@AndroidEntryPoint` component |
| Theme not applied | `android:theme="@style/Theme.DoseCue"` in manifest sets the window theme before Compose renders |

---

## 9. Verification Criteria

After implementing Phase 0:

1. **Build:** `./gradlew assembleDebug` succeeds with zero errors
2. **Launch:** App installs and shows "Dashboard" text centered on screen
3. **Theme:** Background is near-white (`#FAFAFA`) in light mode, near-black (`#121212`) in dark mode
4. **Edge-to-edge:** Content renders behind system bars (status bar, navigation bar)
5. **No crashes:** Hilt injection graph is valid (no missing bindings)
6. **Lint:** No new lint errors introduced

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases depend on:**

| Contract | Consumed By |
|---|---|
| `Routes` object with all route constants | All phases that add navigation |
| `DoseCueNavGraph` composable with placeholder destinations | Phases 2, 3, 4, 5, 6 replace placeholders |
| `DoseCueTheme` composable | All UI phases |
| Status color constants (`StatusTaken`, `StatusSkipped`, etc.) | Phases 4, 5 |
| `DoseCueTypography` | All UI phases |
| Hilt setup (`@HiltAndroidApp`, `@AndroidEntryPoint`) | All phases using DI |
| Version catalog entries for Room, DataStore, WorkManager | Phases 1, 3 add them to build.gradle.kts |
| Core library desugaring | Phase 1 (java.time in Room entities) |

**Do not change after this phase without updating dependents:**
- Route string constants in `Routes.kt`
- Theme composable signature (`DoseCueTheme`)
- Color constant names in `Color.kt`
- Package structure conventions

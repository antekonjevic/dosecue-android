// The app's look: Material 3 theme (colours, typography) and reusable, app-agnostic components.
plugins {
    alias(libs.plugins.dosecue.android.library.compose)
}

android {
    namespace = "com.ip.dosecue.core.designsystem"
}

dependencies {
    api(libs.compose.ui)
    api(libs.compose.ui.graphics)
    api(libs.compose.material3)
    api(libs.compose.material.icons.core)
}

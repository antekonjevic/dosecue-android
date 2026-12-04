// Shared helpers for Roborazzi screenshot tests. Used only as testImplementation by features.
plugins {
    alias(libs.plugins.dosecue.android.library.compose)
}

android {
    namespace = "com.ip.dosecue.core.screenshottesting"
}

dependencies {
    api(projects.core.designsystem)
    api(libs.compose.ui.test.junit4)
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
    api(libs.roborazzi.junit.rule)
}

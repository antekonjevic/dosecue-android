// UI pieces that know about the app's model (e.g. how a DoseStatus is labelled and coloured).
// Kept apart from :core:designsystem, which stays purely visual and app-agnostic.
plugins {
    alias(libs.plugins.dosecue.android.library.compose)
}

android {
    namespace = "com.ip.dosecue.core.ui"
}

dependencies {
    api(projects.core.designsystem)
    api(projects.core.model)
    implementation(libs.lifecycle.runtime.compose)
}

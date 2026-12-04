// Business rules: the reminder ladder, dose actions, schedule calculation.
// Depends on repository *interfaces* and on the AlarmScheduler / ReminderNotifier ports it
// defines; the Android implementations live in :core:notifications.
plugins {
    alias(libs.plugins.dosecue.android.library)
    alias(libs.plugins.dosecue.hilt)
}

android {
    namespace = "com.ip.dosecue.core.domain"
}

dependencies {
    api(projects.core.data)
    api(projects.core.model)
    api(projects.core.common)
    implementation(libs.coroutines.core)

    testImplementation(projects.core.testing)
}

// Android side of reminders: AlarmManager scheduling, notifications, and the broadcast
// receivers that connect them to :core:domain.
plugins {
    alias(libs.plugins.dosecue.android.library)
    alias(libs.plugins.dosecue.hilt)
    alias(libs.plugins.dosecue.android.robolectric)
}

android {
    namespace = "com.ip.dosecue.core.notifications"
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
    implementation(libs.coroutines.android)

    testImplementation(projects.core.testing)
}

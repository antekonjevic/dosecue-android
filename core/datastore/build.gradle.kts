// User preferences stored in Jetpack DataStore.
plugins {
    alias(libs.plugins.dosecue.android.library)
    alias(libs.plugins.dosecue.hilt)
}

android {
    namespace = "com.ip.dosecue.core.datastore"
}

dependencies {
    api(projects.core.model)
    api(libs.datastore.preferences)
}

// Repositories: the only way the rest of the app reads or writes data.
plugins {
    alias(libs.plugins.dosecue.android.library)
    alias(libs.plugins.dosecue.hilt)
}

android {
    namespace = "com.ip.dosecue.core.data"
}

dependencies {
    api(projects.core.model)
    api(projects.core.common)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coroutines.core)

    testImplementation(projects.core.testing)
}

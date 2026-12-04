// Room database: entities, DAOs, type converters and migrations.
plugins {
    alias(libs.plugins.dosecue.android.library)
    alias(libs.plugins.dosecue.android.room)
    alias(libs.plugins.dosecue.hilt)
}

android {
    namespace = "com.ip.dosecue.core.database"
}

dependencies {
    api(projects.core.model)
}

// Cross-cutting, framework-free utilities: time, coroutine scopes/dispatchers, build info.
plugins {
    alias(libs.plugins.dosecue.jvm.library)
    alias(libs.plugins.dosecue.hilt)
}

dependencies {
    implementation(libs.coroutines.core)
}

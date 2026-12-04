// Test doubles shared by every module's unit tests: fakes for repositories, the clock,
// the alarm scheduler and notifier, plus coroutine test helpers.
// Used only as `testImplementation(projects.core.testing)`, never shipped in the app.
plugins {
    alias(libs.plugins.dosecue.android.library)
}

android {
    namespace = "com.ip.dosecue.core.testing"
}

dependencies {
    api(projects.core.data)
    api(projects.core.domain)
    api(projects.core.model)
    api(projects.core.common)
    api(libs.junit)
    api(libs.coroutines.test)
    api(libs.turbine)
}

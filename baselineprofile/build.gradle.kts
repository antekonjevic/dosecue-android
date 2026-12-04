import com.android.build.api.dsl.ManagedVirtualDevice

// Generates the app's baseline profile and measures startup. How to run both: README.md, "Baseline profile".
plugins {
    alias(libs.plugins.dosecue.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.ip.dosecue.baselineprofile"
    targetProjectPath = ":app"
    // Baseline profiles are collected on Android 9+.
    defaultConfig.minSdk = 28
    // Emulators are fine for *collecting* a profile; startup *numbers* from them are indicative only.
    defaultConfig.testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"

    // A full AOSP image (not the trimmed ATD one): profile collection needs a debuggable system image.
    testOptions.managedDevices.allDevices.create("pixel6Api36Aosp", ManagedVirtualDevice::class.java) {
        device = "Pixel 6"
        apiLevel = 36
        systemImageSource = "aosp"
    }
}

baselineProfile {
    // Default: a managed emulator (reproducible, nothing to set up; needs ~8 GB of free disk).
    // `-PbaselineProfileOnConnectedDevice` uses a connected device or running emulator instead
    // (Android 13+ or rooted, so the profile can be collected).
    if (providers.gradleProperty("baselineProfileOnConnectedDevice").isPresent) {
        useConnectedDevices = true
    } else {
        managedDevices += "pixel6Api36Aosp"
        useConnectedDevices = false
    }
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.uiautomator)
    implementation(libs.benchmark.macro.junit4)
}

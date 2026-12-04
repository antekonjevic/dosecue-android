package com.ip.dosecue.buildlogic

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.ManagedVirtualDevice

/**
 * An emulator that Gradle downloads, boots, runs instrumented tests on, and shuts down:
 * `./gradlew pixel6Api36DebugAndroidTest`. Same command locally and in CI, no device setup.
 *
 * "aosp-atd" is an Automated Test Device image: headless and trimmed for tests, so it boots faster
 * and uses less memory. Its API level follows the app's targetSdk, so device tests run on the
 * platform version the app is built for (rename the device when TARGET changes).
 */
internal fun configureManagedDevices(commonExtension: CommonExtension) {
    commonExtension.testOptions.managedDevices.allDevices.create("pixel6Api36", ManagedVirtualDevice::class.java) {
        device = "Pixel 6"
        apiLevel = AndroidSdk.TARGET
        systemImageSource = "aosp-atd"
    }
}

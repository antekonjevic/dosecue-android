package com.ip.dosecue.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** The release build's application id (benchmark builds keep it; only debug adds ".debug"). */
const val PACKAGE_NAME = "com.ip.dosecue"

private const val UI_TIMEOUT_MS = 5_000L

/**
 * What users do most: open the app and look at today's doses, then glance at history and settings.
 * Shared by the profile generator and the benchmarks so they exercise the same code.
 * Texts are the English UI strings (the test device runs in English).
 */
fun MacrobenchmarkScope.dailyUse() {
    // A fresh install starts at onboarding; skip it to reach the dashboard.
    device.wait(Until.findObject(By.text("Skip for now")), UI_TIMEOUT_MS)?.click()
    device.wait(Until.hasObject(By.text("Today")), UI_TIMEOUT_MS)
    device.findObject(By.text("History"))?.click()
    device.wait(Until.hasObject(By.text("Adherence")), UI_TIMEOUT_MS)
    device.findObject(By.text("Settings"))?.click()
    device.wait(Until.hasObject(By.text("Manage medications")), UI_TIMEOUT_MS)
}

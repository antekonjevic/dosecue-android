package com.ip.dosecue.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records which code the app runs at startup and in daily use. The result is compiled ahead of
 * time on install, so the first launches are as fast as later ones.
 *
 * Regenerate after significant UI changes: `./gradlew :app:generateBaselineProfile`
 * (boots a managed emulator; the output lands in app/src/release/generated/baselineProfiles).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE_NAME, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        dailyUse()
    }
}

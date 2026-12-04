package com.ip.dosecue.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * The default unit-test toolkit, so no module has to repeat it, plus a uniform `unitTests` task:
 * Android modules run their debug unit tests, plain Kotlin modules their `test` task.
 */
internal fun Project.addUnitTestDependencies() {
    // Coverage for every module; the root project aggregates it (`./gradlew koverHtmlReport`).
    pluginManager.apply(libs.pluginId("kover"))

    tasks.register("unitTests") {
        group = "verification"
        description = "Runs this module's JVM unit tests."
        dependsOn(if (pluginManager.hasPlugin("com.android.base")) "testDebugUnitTest" else "test")
    }

    dependencies {
        add("testImplementation", libs.library("junit"))
        add("testImplementation", libs.library("coroutines-test"))
        add("testImplementation", libs.library("turbine"))
        add("testImplementation", libs.library("mockk"))
    }
}

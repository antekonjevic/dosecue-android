package com.ip.dosecue.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Enables Jetpack Compose. The Compose compiler itself comes from the Kotlin compose plugin. */
internal fun Project.configureAndroidCompose(commonExtension: CommonExtension) {
    pluginManager.apply(libs.pluginId("kotlin-compose"))

    commonExtension.buildFeatures.compose = true

    dependencies {
        val bom = libs.library("compose-bom")
        add("implementation", platform(bom))
        add("androidTestImplementation", platform(bom))
        add("implementation", libs.library("compose-ui-tooling-preview"))
        add("debugImplementation", libs.library("compose-ui-tooling"))
        // Compose-specific Android Lint rules (state hoisting, modifier order, naming...).
        add("lintChecks", libs.library("compose-lint-checks"))
    }
}

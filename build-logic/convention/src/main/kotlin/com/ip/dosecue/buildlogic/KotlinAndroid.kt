package com.ip.dosecue.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** SDK levels shared by every Android module. */
object AndroidSdk {
    /**
     * Which platform APIs the code can *see*: API 37, minor release 2 (current AndroidX releases
     * require at least 37.1). Raising it changes nothing at runtime; that is what [TARGET] controls.
     */
    const val COMPILE = 37
    const val COMPILE_MINOR = 2

    /**
     * Opts the app into a platform version's runtime behaviour. API 36 (Android 16) is Google
     * Play's requirement since August 2026; moving to 37 is a deliberate, tested step.
     */
    const val TARGET = 36

    /** API 24 (Android 7.0) still covers older devices that people keep using for years. */
    const val MIN = 24
}

/**
 * Bytecode level. Every supported Android version runs Java 17 bytecode (desugared by D8),
 * and Gradle/AGP themselves require a JDK 17+ to run.
 */
private val JAVA_VERSION = JavaVersion.VERSION_17
private val JVM_TARGET = JvmTarget.JVM_17

/** Base configuration for any Android module (application or library). */
internal fun Project.configureKotlinAndroid(commonExtension: CommonExtension) {
    commonExtension.apply {
        compileSdk {
            version = release(AndroidSdk.COMPILE) { minorApiLevel = AndroidSdk.COMPILE_MINOR }
        }

        defaultConfig.minSdk = AndroidSdk.MIN

        compileOptions.apply {
            sourceCompatibility = JAVA_VERSION
            targetCompatibility = JAVA_VERSION
            // java.time (used throughout) needs desugaring below API 26.
            isCoreLibraryDesugaringEnabled = true
        }
    }

    configureKotlinCompile()

    dependencies {
        add("coreLibraryDesugaring", libs.library("desugar-jdk-libs"))
    }
}

/** Base configuration for pure Kotlin/JVM modules (no Android framework). */
internal fun Project.configureKotlinJvm() {
    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = JAVA_VERSION
        targetCompatibility = JAVA_VERSION
    }
    configureKotlinCompile()
}

/**
 * Kotlin compiler options for every module. Configured on the compile tasks, so it works both for
 * AGP 9's built-in Kotlin and for the standalone Kotlin JVM plugin.
 */
private fun Project.configureKotlinCompile() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JVM_TARGET)
            // Warnings fail CI (-PwarningsAsErrors=true) but stay warnings while editing locally.
            allWarningsAsErrors.set(providers.gradleProperty("warningsAsErrors").map(String::toBoolean).orElse(false))
        }
    }
}

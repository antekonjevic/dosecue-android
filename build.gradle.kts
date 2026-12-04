import io.gitlab.arturbosch.detekt.Detekt

// Puts every plugin on the build classpath once (`apply false`), so all modules and the
// convention plugins in /build-logic share a single copy of each.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

// Formatting: `./gradlew spotlessApply` fixes, `spotlessCheck` (CI) verifies.
// ktlint reads its style from .editorconfig, so the IDE and the build agree.
spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint(libs.versions.ktlint.get())
    }
}

// Static analysis beyond formatting: complexity, likely bugs, Compose conventions.
// One run over every module's sources; configuration lives in config/detekt/detekt.yml.
// No baseline: the codebase has zero findings, and new ones fail the build.
detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom(
        fileTree(rootDir) {
            include("**/src/*/kotlin/**/*.kt", "build-logic/**/src/main/kotlin/**/*.kt")
            exclude("**/build/**")
        },
    )
    parallel = true
}

dependencies {
    detektPlugins(libs.compose.rules.detekt)
    // Aggregate coverage from every module into one report: ./gradlew koverHtmlReport
    // Test-support modules are excluded: their "coverage" says nothing about the app.
    subprojects
        .filter { it.buildFile.exists() && it.path !in setOf(":core:testing", ":core:screenshot-testing", ":baselineprofile") }
        .forEach { kover(project(it.path)) }
}

kover {
    reports {
        filters {
            excludes {
                // Generated code (Hilt, Room, Compose compiler, BuildConfig/R) and @Previews are
                // not ours to test; counting them would only dilute the numbers.
                classes(
                    "*_Factory", "*_Factory$*", "*_MembersInjector", "*_HiltModules*", "Hilt_*", "*_GeneratedInjector",
                    "dagger.hilt.internal.*", "hilt_aggregated_deps.*", "*_Impl", "*_Impl$*",
                    "*ComposableSingletons*", "*.BuildConfig", "*.R", "*.R$*",
                )
                annotatedBy("androidx.compose.ui.tooling.preview.Preview", "dagger.Module")
            }
        }
        // `./gradlew koverVerify` (part of `verify`) fails if coverage of the JVM tests drops below this.
        // Device tests (database, end-to-end) are not counted. Raise it as coverage grows; never lower it.
        verify {
            rule {
                minBound(70)
            }
        }
    }
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
    reports {
        html.required.set(true)
        sarif.required.set(true) // GitHub code scanning can display these
        xml.required.set(false)
        txt.required.set(false)
        md.required.set(false)
    }
}

// The single command CI runs, and the one to run before pushing: `./gradlew verify`.
tasks.register("verify") {
    group = "verification"
    description = "Formatting, static analysis, Android Lint and every module's unit tests."
    dependsOn("spotlessCheck", "detekt", ":app:lintDebug", ":koverVerify")
    // `:core` and `:feature` are just folders (Gradle creates empty parent projects for them).
    dependsOn(subprojects.filter { it.buildFile.exists() && it.path != ":baselineprofile" }.map { "${it.path}:unitTests" })
}

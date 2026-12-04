import com.ip.dosecue.buildlogic.library
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * A `:feature:*` module: one user-facing feature with its screens, ViewModels and navigation.
 *
 * Features depend on `:core:*` modules only, never on each other; the `:app` module wires
 * features together through navigation callbacks.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("dosecue-android-library-compose"))
        pluginManager.apply(libs.pluginId("dosecue-hilt"))
        // Type-safe navigation routes are @Serializable classes.
        pluginManager.apply(libs.pluginId("kotlin-serialization"))
        // Screens get JVM UI tests and screenshot tests (Robolectric + Roborazzi).
        pluginManager.apply(libs.pluginId("dosecue-android-robolectric"))
        pluginManager.apply(libs.pluginId("roborazzi"))
        extensions.configure<RoborazziExtension> {
            // Golden images live with the code they describe, so UI changes show up in pull requests.
            outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
        }
        // A plain test run only *captures* screenshots; comparing them against the golden images is
        // what catches visual regressions, so a feature's unit tests run in verify mode.
        tasks.named("unitTests") { setDependsOn(listOf("verifyRoborazziDebug")) }

        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))
            add("implementation", project(":core:data"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:model"))
            add("implementation", project(":core:common"))

            add("implementation", libs.library("hilt-lifecycle-viewmodel-compose"))
            add("implementation", libs.library("lifecycle-runtime-compose"))
            add("implementation", libs.library("lifecycle-viewmodel-compose"))
            add("implementation", libs.library("navigation-compose"))
            add("implementation", libs.library("kotlinx-serialization-json"))

            add("testImplementation", project(":core:testing"))
            add("testImplementation", project(":core:screenshot-testing"))
            // ViewModel tests build their SavedStateHandle from a route object, never from string keys.
            add("testImplementation", libs.library("navigation-testing"))
            add("androidTestImplementation", libs.library("compose-ui-test-junit4"))
            add("debugImplementation", libs.library("compose-ui-test-manifest"))
        }
    }
}

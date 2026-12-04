import com.android.build.api.dsl.LibraryExtension
import com.ip.dosecue.buildlogic.library
import com.ip.dosecue.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * JVM unit tests that need real Android framework behaviour (AlarmManager, notifications, Compose
 * rendering) run under Robolectric: fast enough for every build, no emulator required.
 * Robolectric simulates the module's targetSdk.
 */
class AndroidRobolectricConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        extensions.configure<LibraryExtension> {
            // Robolectric needs merged resources and manifests to load strings, themes, etc.
            testOptions.unitTests.isIncludeAndroidResources = true
        }
        dependencies {
            add("testImplementation", libs.library("robolectric"))
            add("testImplementation", libs.library("androidx-test-core"))
            add("testImplementation", libs.library("androidx-test-ext-junit"))
        }
    }
}

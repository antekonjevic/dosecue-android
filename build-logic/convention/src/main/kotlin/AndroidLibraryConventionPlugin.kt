import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.ip.dosecue.buildlogic.AndroidSdk
import com.ip.dosecue.buildlogic.addUnitTestDependencies
import com.ip.dosecue.buildlogic.configureKotlinAndroid
import com.ip.dosecue.buildlogic.configureManagedDevices
import com.ip.dosecue.buildlogic.library
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Any Android library module (`:core:*` with Android code, and the base of `:feature:*`). */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        // AGP 9 compiles Kotlin itself ("built-in Kotlin"); no separate Kotlin Android plugin.
        pluginManager.apply(libs.pluginId("android-library"))

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            configureManagedDevices(this)
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            testOptions.targetSdk = AndroidSdk.TARGET
            lint.targetSdk = AndroidSdk.TARGET
        }
        extensions.configure<LibraryAndroidComponentsExtension> {
            // Release unit tests would re-run the debug ones; skip them (also keeps coverage single-pass).
            beforeVariants(selector().withBuildType("release")) { it.hostTests.forEach { (_, test) -> test.enable = false } }
        }
        addUnitTestDependencies()
        dependencies {
            add("androidTestImplementation", libs.library("androidx-test-ext-junit"))
            add("androidTestImplementation", libs.library("androidx-test-runner"))
            add("androidTestImplementation", libs.library("coroutines-test"))
        }
    }
}

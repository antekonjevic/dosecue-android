import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.ip.dosecue.buildlogic.AndroidSdk
import com.ip.dosecue.buildlogic.addUnitTestDependencies
import com.ip.dosecue.buildlogic.configureAndroidCompose
import com.ip.dosecue.buildlogic.configureKotlinAndroid
import com.ip.dosecue.buildlogic.configureManagedDevices
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** The `:app` module: an Android application using Compose. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        // AGP 9 compiles Kotlin itself ("built-in Kotlin"); no separate Kotlin Android plugin.
        pluginManager.apply(libs.pluginId("android-application"))

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureManagedDevices(this)
            configureAndroidCompose(this)
            defaultConfig.targetSdk = AndroidSdk.TARGET
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

            // One lint run from :app covers every module it depends on.
            lint {
                checkDependencies = true
                lintConfig = rootProject.file("lint.xml")
                warningsAsErrors = true
                abortOnError = true
                sarifReport = true // GitHub code scanning
                htmlReport = true
                xmlReport = false
                // Library versions are proposed by Dependabot, not by lint warnings on every build.
                disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
            }
        }
        extensions.configure<ApplicationAndroidComponentsExtension> {
            // Release unit tests would re-run the debug ones; skip them (also keeps coverage single-pass).
            beforeVariants(selector().withBuildType("release")) { it.hostTests.forEach { (_, test) -> test.enable = false } }
        }
        addUnitTestDependencies()
    }
}

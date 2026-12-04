import com.android.build.api.dsl.TestExtension
import com.ip.dosecue.buildlogic.AndroidSdk
import com.ip.dosecue.buildlogic.configureKotlinAndroid
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** A standalone test module that drives another module's APK (e.g. `:baselineprofile` for `:app`). */
class AndroidTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-test"))
        extensions.configure<TestExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = AndroidSdk.TARGET
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
}

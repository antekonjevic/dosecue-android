import com.android.build.api.dsl.LibraryExtension
import com.ip.dosecue.buildlogic.configureAndroidCompose
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

/** An Android library that contains Compose UI (e.g. `:core:designsystem`). */
class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("dosecue-android-library"))
        configureAndroidCompose(extensions.getByType<LibraryExtension>())
    }
}

import com.ip.dosecue.buildlogic.addUnitTestDependencies
import com.ip.dosecue.buildlogic.configureKotlinJvm
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * A pure Kotlin module with no Android dependency (`:core:model`, `:core:common`).
 * Faster to build and test, and keeps business types free of framework concerns.
 */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        configureKotlinJvm()
        addUnitTestDependencies()
    }
}

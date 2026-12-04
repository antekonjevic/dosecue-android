import com.ip.dosecue.buildlogic.library
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Hilt dependency injection, for both Android and pure-JVM modules. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        dependencies {
            add("ksp", libs.library("hilt-compiler"))
        }

        // Pure JVM modules only get the annotations and the core runtime.
        pluginManager.withPlugin(libs.pluginId("kotlin-jvm")) {
            dependencies { add("implementation", libs.library("hilt-core")) }
        }

        // Android modules get the full Hilt Gradle plugin and Android runtime.
        pluginManager.withPlugin("com.android.base") {
            pluginManager.apply(libs.pluginId("hilt"))
            dependencies { add("implementation", libs.library("hilt-android")) }
        }
    }
}

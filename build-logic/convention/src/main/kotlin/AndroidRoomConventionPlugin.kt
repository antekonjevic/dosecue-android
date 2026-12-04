import com.android.build.api.dsl.LibraryExtension
import com.google.devtools.ksp.gradle.KspExtension
import com.ip.dosecue.buildlogic.library
import com.ip.dosecue.buildlogic.libs
import com.ip.dosecue.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Room with exported schemas, which are what migration tests are verified against. */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))

        val schemaDir = "$projectDir/schemas"
        extensions.configure<KspExtension> {
            arg("room.schemaLocation", schemaDir)
        }
        extensions.configure<LibraryExtension> {
            // MigrationTestHelper reads the exported schemas as test assets.
            sourceSets.getByName("androidTest").assets.directories.add(schemaDir)
        }

        dependencies {
            add("implementation", libs.library("room-runtime"))
            add("ksp", libs.library("room-compiler"))
            add("androidTestImplementation", libs.library("room-testing"))
        }
    }
}

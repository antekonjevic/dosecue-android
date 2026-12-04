// An included build that provides the project's convention plugins (see README in this folder).
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        // Share the app's version catalog so plugin versions are declared in exactly one place.
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")

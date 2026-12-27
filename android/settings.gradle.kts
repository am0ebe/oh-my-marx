pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MarxVersion"
include(":app")
// 🧩 appkit (shared app platform, ../appkit/README.md · D-079): APK self-update module
include(":selfupdate")
project(":selfupdate").projectDir = file("../appkit/core/selfupdate")
// 💾 a damaged marx.db nvr costs th reader their notes (D-126, config = data/NotesRescue.kt)
include(":rescue")
project(":rescue").projectDir = file("../appkit/core/rescue")

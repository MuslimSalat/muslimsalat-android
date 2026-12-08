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
rootProject.name = "MuslimSalat"
include(":app")

// Meta glasses, testers only: ./gradlew -Pglasses=developer :app:assembleDebug (see apps/meta-glasses/README.md).
if (providers.gradleProperty("glasses").isPresent) {
    include(":glasses-core", ":glasses-dat")
    project(":glasses-core").projectDir = file("../meta-glasses/android/glasses-core")
    project(":glasses-dat").projectDir = file("../meta-glasses/android/glasses-dat")
}

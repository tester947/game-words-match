pluginManagement {
    repositories {
        google()
        // Google's copy of Maven Central comes first, because Central limits requests from shared build servers.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google's copy of Maven Central comes first, because Central limits requests from shared build servers.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
    }
}

rootProject.name = "WordHunt"
include(":engine", ":tools", ":app")

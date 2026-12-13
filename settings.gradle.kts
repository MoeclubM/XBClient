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
        // CI shares Maven Central's IP quota. Use Google's Central mirror for host tests only.
        exclusiveContent {
            forRepository { maven("https://maven-central.storage-download.googleapis.com/maven2/") }
            filter {
                includeGroup("junit")
                includeGroup("org.hamcrest")
            }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "XBClient"
includeBuild("deps/neto") {
    dependencySubstitution {
        substitute(module("moe.telecom.neto:sdk-android")).using(project(":sdk:android"))
    }
}
include(":apps:android")

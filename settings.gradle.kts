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

rootProject.name = "WiFiLens"

// --- Host Android ---
include(":app")

// --- Core ---
include(":core:model")
include(":core:data")
include(":core:network-sdk")
include(":core:engineering-bridge")
include(":core:iperf-ndk")

// --- Features ---
include(":feature:dashboard")
include(":feature:active-tests")
include(":feature:proximity")

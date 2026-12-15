pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "StreamForge"

include(
    ":app",
    ":core:network",
    ":core:db",
    ":core:player",
    ":core:designsystem",
    ":provider:api",
    ":provider:impl",
    ":feature:catalog",
    ":feature:player",
    ":feature:live",
)


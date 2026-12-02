pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "viewlint"

include(
    ":viewlint-api",
    ":viewlint-core",
    ":viewlint-runtime",
    ":viewlint-analyzer",
    ":viewlint-gradle-plugin",
    ":samples:custom-rules"
)

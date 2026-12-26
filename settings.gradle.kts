pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download a matching JDK when the requested toolchain is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "joint"

dependencyResolutionManagement {
    // All modules resolve dependencies from Maven Central (and Google for Android) only; modules may not add their own repositories.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

include(
    "protocol",
    "client-core",
    "client-texts",
    "client-jvm",
    "client-okhttp",
    "server",
    "client-tui",
    "client-desktop",
    "packaging-linux",
)

// Packaging lives under packaging/<platform>; the project name keeps task paths short.
project(":packaging-linux").projectDir = file("packaging/linux")

// Android client: only when a configured Android SDK directory actually exists (local.properties sdk.dir or ANDROID_HOME).
val localPropertiesFile = file("local.properties")
val localSdkDir = if (localPropertiesFile.isFile) {
    java.util.Properties().apply {
        localPropertiesFile.inputStream().use { load(it) }
    }.getProperty("sdk.dir")?.trim()?.takeIf { it.isNotEmpty() }
} else {
    null
}
val envSdkDir = providers.environmentVariable("ANDROID_HOME").orNull?.trim()?.takeIf { it.isNotEmpty() }
val configuredSdkDir = localSdkDir ?: envSdkDir
val androidSdkAvailable = configuredSdkDir != null && file(configuredSdkDir).isDirectory
if (androidSdkAvailable && file("client-android").isDirectory) {
    include("client-android")
}

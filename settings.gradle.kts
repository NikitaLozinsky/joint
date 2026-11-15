plugins {
    // Lets Gradle download a matching JDK when the requested toolchain is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "joint"

dependencyResolutionManagement {
    // All modules resolve dependencies from Maven Central only; modules may not add their own repositories.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

include(
    "protocol",
    "client-core",
    "client-jvm",
    "server",
    "client-tui",
    "client-desktop",
)

plugins {
    `java-library`
    // Test helpers shared with other modules' tests (ServerProcess).
    `java-test-fixtures`
}

// Network transport for desktop JVMs (TUI, JavaFX, server tests), based on java.net.http.
// Not usable on Android, which has no java.net.http; that is why it is not in client-core.
tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

dependencies {
    api(project(":client-core"))
    implementation(project(":client-texts"))

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

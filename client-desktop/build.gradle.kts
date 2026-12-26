plugins {
    application
    alias(libs.plugins.javafx)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

// The JavaFX plugin adds the JavaFX jars for the current operating system (Linux, Windows, macOS).
javafx {
    version = libs.versions.javafx.get()
    modules = listOf("javafx.controls")
}

dependencies {
    implementation(project(":client-jvm"))
    implementation(project(":client-texts"))
    // JmDNS logs through SLF4J; slf4j-simple prints only warnings (see simplelogger.properties).
    runtimeOnly(libs.slf4j.simple)
}

// Shared artwork is kept at the project root for all platform clients. The desktop client
// packs the two prepared sizes, not the large originals.
sourceSets.main {
    resources.srcDir(rootProject.layout.projectDirectory.dir("branding"))
}
tasks.processResources {
    exclude("joint-icon.png", "joint-logo.jpg")
}

application {
    mainClass = "org.milk13.joint.client.desktop.DesktopLauncher"
    applicationName = "joint-desktop"
}

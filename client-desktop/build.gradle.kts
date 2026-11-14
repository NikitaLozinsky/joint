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
    implementation(project(":client-core"))
}

application {
    mainClass = "org.milk13.joint.client.desktop.DesktopLauncher"
    applicationName = "joint-desktop"
}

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
    // JmDNS logs through SLF4J; slf4j-simple prints only warnings (see simplelogger.properties).
    runtimeOnly(libs.slf4j.simple)
}

// Shared original artwork is kept at the project root for future platform clients.
sourceSets.main {
    resources.srcDir(rootProject.layout.projectDirectory.dir("branding"))
}

application {
    mainClass = "org.milk13.joint.client.desktop.DesktopLauncher"
    applicationName = "joint-desktop"
}

// The server JAR, for the end-to-end UI test (Spring Boot publishes it as "bootArchives").
val serverJar = configurations.create("serverJar") {
    isCanBeConsumed = false
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testImplementation(testFixtures(project(":client-jvm")))
    testRuntimeOnly(libs.junit.platform.launcher)
    serverJar(project(path = ":server", configuration = "bootArchives"))
}

// End-to-end UI test (DesktopUiTest): real JavaFX views against the server JAR in a separate
// process. Not part of `build`, because it needs a display. Without one (headless Linux, CI):
//     xvfb-run ./gradlew :client-desktop:guiTest
// Screenshots of every step: client-desktop/build/reports/gui-screenshots/
tasks.register<Test>("guiTest") {
    group = "verification"
    description = "Runs the desktop client against the real server JAR (needs a display)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    environment("JOINT_GUI_TEST", "1")
    inputs.files(serverJar)
    val jar = serverJar
    val screenshotDir = layout.buildDirectory.dir("reports/gui-screenshots")
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Djoint.serverJar=${jar.singleFile}", "-Djoint.screenshotDir=${screenshotDir.get().asFile}")
    })
    outputs.upToDateWhen { false } // a UI check should run every time it is asked for
}

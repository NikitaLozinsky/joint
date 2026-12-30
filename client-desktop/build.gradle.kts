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

// The server JAR, for the end-to-end UI test (Spring Boot publishes it as "bootArchives").
val serverJar = configurations.create("serverJar") {
    isCanBeConsumed = false
}

dependencies {
    testImplementation(libs.jackson.databind)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testImplementation(testFixtures(project(":client-jvm")))
    testRuntimeOnly(libs.junit.platform.launcher)
    // Lets guiTest run without a display.
    testRuntimeOnly(libs.openjfx.monocle)
    serverJar(project(path = ":server", configuration = "bootArchives"))
}

val headlessFx = listOf("-Dglass.platform=Monocle", "-Dmonocle.platform=Headless", "-Dprism.order=sw",
    "-Djava.awt.headless=true")

// End-to-end UI test (DesktopUiTest): real JavaFX views against the server JAR in a separate
// process. Not part of `build`: it takes half a minute and starts a server.
//     ./gradlew :client-desktop:guiTest                         without a display (JavaFX "Monocle")
//     ./gradlew :client-desktop:guiTest -Pjoint.gui.display     in real windows on your display
//     ./gradlew :client-desktop:guiTest -Pjoint.gui.motion      with the transitions on (U9: off by default)
// Screenshots of every step: client-desktop/build/reports/gui-screenshots/
tasks.register<Test>("guiTest") {
    group = "verification"
    description = "Runs the desktop client against the real server JAR (headless; -Pjoint.gui.display for real windows)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    environment("JOINT_GUI_TEST", "1")
    inputs.files(serverJar)
    val jar = serverJar
    val screenshotDir = layout.buildDirectory.dir("reports/gui-screenshots")
    val onDisplay = providers.gradleProperty("joint.gui.display").isPresent
    val withMotion = providers.gradleProperty("joint.gui.motion").isPresent
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        val arguments = mutableListOf("-Djoint.serverJar=${jar.singleFile}", "-Djoint.screenshotDir=${screenshotDir.get().asFile}",
            "-Djoint.gui.motion=$withMotion")
        if (!onDisplay) {
            // No windows on any screen: JavaFX draws into memory, the test still takes screenshots.
            arguments += headlessFx
        }
        arguments
    })
    outputs.upToDateWhen { false } // a UI check should run every time it is asked for
}

// Start Java directly afterwards: Gradle must never share the MCP protocol stream.
tasks.register("prepareMcp") {
    group = "verification"
    description = "Prepares client-desktop/build/joint-mcp.args for the isolated JavaFX/API test MCP server (joint-test)."
    val runtime = sourceSets.test.get().runtimeClasspath
    val jar = serverJar
    val argsFile = layout.buildDirectory.file("joint-mcp.args")
    inputs.files(runtime, jar)
    outputs.file(argsFile)
    outputs.upToDateWhen { false } // absolute classpath, including the local dependency cache
    doLast {
        val args = headlessFx + listOf("-Xmx256m", "-Djoint.serverJar=${jar.singleFile}", "-cp", runtime.asPath,
            "org.milk13.joint.client.desktop.JointMcp")
        argsFile.get().asFile.writeText(args.joinToString("\n") { "\"${it.replace("\\", "\\\\").replace("\"", "\\\"")}\"" })
    }
}

// Lightweight direct-usage MCP server (joint-client): connects to a real Joint server without JavaFX.
tasks.register("prepareClientMcp") {
    group = "verification"
    description = "Prepares client-desktop/build/joint-client-mcp.args for the direct-usage Joint MCP server (joint-client)."
    val runtime = sourceSets.test.get().runtimeClasspath
    val argsFile = layout.buildDirectory.file("joint-client-mcp.args")
    inputs.files(runtime)
    outputs.file(argsFile)
    outputs.upToDateWhen { false }
    doLast {
        val args = listOf("-Xmx128m", "-Djava.awt.headless=true", "-cp", runtime.asPath,
            "org.milk13.joint.client.desktop.mcp.JointClientMcp")
        argsFile.get().asFile.writeText(args.joinToString("\n") { "\"${it.replace("\\", "\\\\").replace("\"", "\\\"")}\"" })
    }
}

tasks.register("prepareAllMcp") {
    group = "verification"
    description = "Prepares both joint-test and joint-client MCP launcher argument files."
    dependsOn("prepareMcp", "prepareClientMcp")
}

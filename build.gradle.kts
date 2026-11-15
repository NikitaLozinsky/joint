plugins {
    // Declared once here (not applied) so that all modules load these plugins from one classpath.
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.javafx) apply false
    alias(libs.plugins.animalsniffer) apply false
}

subprojects {
    group = "org.milk13"
    version = "0.1.0-SNAPSHOT"

    // Settings shared by every Java module. Each module sets its own Java release level
    // (options.release) in its build file, so the target version is visible there.
    plugins.withType<JavaPlugin> {
        extensions.configure<JavaPluginExtension> {
            // One JDK for the whole build: every module is compiled and tested with JDK 21.
            toolchain.languageVersion = JavaLanguageVersion.of(21)
        }
        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
            options.compilerArgs.add("-Xlint:all,-processing,-serial")
        }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        // Test levels (see docs/testing.md):
        //   test             fast unit tests, no server (tests NOT tagged "integration")
        //   integrationTest  tests tagged "integration": temporary server and database,
        //                    several clients (in this JVM or as separate processes)
        // `check` and `build` run both.
        tasks.named<Test>("test") {
            useJUnitPlatform { excludeTags("integration") }
        }
        val testSources = extensions.getByType<SourceSetContainer>().named("test")
        val integrationTest = tasks.register<Test>("integrationTest") {
            group = "verification"
            description = "Runs the tests tagged 'integration' (temporary server, several clients)."
            testClassesDirs = testSources.get().output.classesDirs
            classpath = testSources.get().runtimeClasspath
            useJUnitPlatform { includeTags("integration") }
            shouldRunAfter(tasks.named("test"))
        }
        tasks.named("check") {
            dependsOn(integrationTest)
        }
    }
}

// Simulated LAN test on Linux: server and two terminal clients on three network namespaces
// connected by a virtual switch (mDNS discovery, chat, server restart, pulled cable).
// Needs no root; see scripts/lan-sim.sh. Not part of `build`, because it needs Linux and takes
// about a minute.
tasks.register<Exec>("lanSimulation") {
    group = "verification"
    description = "Runs scripts/lan-sim.sh: server and two TUI clients on simulated machines (Linux only)."
    dependsOn(":server:bootJar", ":client-tui:installDist")
    commandLine("bash", "scripts/lan-sim.sh")
    val isLinux = System.getProperty("os.name").lowercase().contains("linux")
    onlyIf("runs on Linux only") { isLinux }
}

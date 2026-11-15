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
    }
}

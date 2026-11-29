// Installation of Joint for the current Linux user (see install.sh for the directory layout).
//
//   ./gradlew buildAndInstall   build and test everything, then install or update Joint
//   ./gradlew uninstallJoint    remove it again (the server data is kept)
//
// Separate from `build` on purpose: `build` must stay free of side effects (CI, reproducible
// builds); only buildAndInstall writes to your home directory.

plugins {
    // Gives access to the JDK toolchains (javaToolchains) without compiling any code here.
    id("jvm-toolchains")
}

val isLinux = System.getProperty("os.name").lowercase().contains("linux")

// The executable server JAR (Spring Boot publishes it as "bootArchives").
val serverJar = configurations.create("serverJar") {
    isCanBeConsumed = false
}
dependencies {
    serverJar(project(path = ":server", configuration = "bootArchives"))
}

// The JDK 21 that compiles Joint; the installed commands use it to run.
val javaHome = javaToolchains.launcherFor {
    languageVersion = JavaLanguageVersion.of(21)
}.map { it.metadata.installationPath.asFile.absolutePath }

val desktopDist = rootProject.layout.projectDirectory.dir("client-desktop/build/install/joint-desktop")
val tuiDist = rootProject.layout.projectDirectory.dir("client-tui/build/install/joint-tui")

tasks.register<Exec>("buildAndInstall") {
    group = "distribution"
    description = "Builds and tests Joint, then installs it for the current user (~/.local, no sudo)."
    onlyIf("runs on Linux only") { isLinux }
    // The full build of every module, including all tests: nothing broken gets installed.
    dependsOn(":protocol:build", ":client-core:build", ":client-jvm:build", ":server:build",
        ":client-tui:build", ":client-desktop:build",
        ":client-tui:installDist", ":client-desktop:installDist", ":checkSources")
    inputs.files(serverJar)
    val jar = serverJar
    val installScript = layout.projectDirectory.file("install.sh")
    val icon = rootProject.layout.projectDirectory.file("branding/joint-icon-256.png")
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(installScript.asFile.absolutePath,
            "--desktop", desktopDist.asFile.absolutePath,
            "--tui", tuiDist.asFile.absolutePath,
            "--server-jar", jar.singleFile.absolutePath,
            "--java-home", javaHome.get(),
            "--icon", icon.asFile.absolutePath)
    })
    executable = "bash"
}

tasks.register<Exec>("uninstallJoint") {
    group = "distribution"
    description = "Removes Joint installed by buildAndInstall (keeps the server data)."
    onlyIf("runs on Linux only") { isLinux }
    val dataHome = providers.environmentVariable("XDG_DATA_HOME")
        .orElse(providers.systemProperty("user.home").map { "$it/.local/share" })
    executable = "bash"
    argumentProviders.add(CommandLineArgumentProvider {
        val uninstaller = File(dataHome.get(), "joint/uninstall.sh")
        // Without an installation there is nothing to do; the script itself reports that.
        listOf(if (uninstaller.exists()) uninstaller.absolutePath else layout.projectDirectory.file("uninstall.sh").asFile.absolutePath)
    })
}

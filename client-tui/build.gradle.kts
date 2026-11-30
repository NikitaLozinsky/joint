plugins {
    application
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

dependencies {
    implementation(project(":client-jvm"))
    implementation(project(":client-texts"))
    // The full-screen mode draws with Lanterna's screen layer (see screen/ScreenClient).
    implementation(libs.lanterna)
    // JmDNS logs through SLF4J; slf4j-simple prints only warnings (see simplelogger.properties).
    runtimeOnly(libs.slf4j.simple)
}

application {
    mainClass = "org.milk13.joint.client.tui.JointTui"
    applicationName = "joint-tui"
}

// `./gradlew :client-tui:run` needs the terminal's input for the chat loop.
tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

// The server JAR, for the multi-process test (Spring Boot publishes it as "bootArchives").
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

// TuiProcessTest (tag "integration") starts the server JAR and two TUI processes.
tasks.named<Test>("integrationTest") {
    inputs.files(serverJar)
    val jar = serverJar
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Djoint.serverJar=${jar.singleFile}") })
}

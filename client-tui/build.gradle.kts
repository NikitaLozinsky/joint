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

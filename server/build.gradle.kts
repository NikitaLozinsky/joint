plugins {
    java
    alias(libs.plugins.spring.boot)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

dependencies {
    // The Spring Boot BOM manages the versions of all Spring dependencies below.
    implementation(platform(libs.spring.boot.bom))

    implementation(project(":protocol"))
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.websocket)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.sqlite.jdbc)
    implementation(libs.jmdns)
    implementation(libs.bcpkix)

    // The integration tests talk to the server through the real client library.
    testImplementation(project(":client-jvm"))
    testImplementation(testFixtures(project(":client-jvm")))
    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.bootJar {
    archiveBaseName = "joint-server"
    // joint-server.jar: the name stays the same when the version changes (it is inside: BuildInfo).
    archiveVersion = ""
}

// Only the executable JAR (bootJar) is useful; the plain JAR would just be confusing.
tasks.jar {
    enabled = false
}

// ProtocolDocTest compares the REST paths of the server with the table in docs/protocol.md:
// the document is an input, so a change of it alone runs the test again.
tasks.named<Test>("integrationTest") {
    val protocolDoc = rootProject.layout.projectDirectory.file("docs/protocol.md")
    inputs.file(protocolDoc).withPropertyName("protocolDoc").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("joint.protocolDoc", protocolDoc.asFile.absolutePath)
}

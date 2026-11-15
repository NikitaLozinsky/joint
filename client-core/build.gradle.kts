plugins {
    `java-library`
    alias(libs.plugins.animalsniffer)
}

// Shared with the future Android client: Java 17 API only, no Spring, JavaFX or desktop libraries.
// HTTP and WebSocket are behind the Transport interface; the JDK implementation is in client-jvm.
tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

// Fails the build if the main code uses a Java API that Android 8.0 (API 26) does not have.
// --release 17 alone does not ensure that: Android implements only part of the Java library.
animalsniffer {
    sourceSets = listOf(project.sourceSets.main.get())
    // Set explicitly: the plugin's default calls ReportingExtension.file(), which Gradle 9.6
    // deprecates (removal in Gradle 10); with an explicit value that default is never used.
    reportsDir = layout.buildDirectory.dir("reports/animalsniffer").get().asFile
    // Records: Android's D8 compiler rewrites java.lang.Record for older Android versions.
    // (Open risk for Jackson, see docs/platforms.md.)
    ignore("java.lang.Record")
}

dependencies {
    signature(libs.android.api.signature) { artifact { type = "signature" } }
    api(project(":protocol"))
    implementation(libs.jmdns)
    // JmDNS logs through SLF4J; client-core uses the same API for its own debug output.
    implementation(libs.slf4j.api)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
    // Shows JmDNS warnings in the test output (see src/test/resources/simplelogger.properties).
    testRuntimeOnly(libs.slf4j.simple)
}

// Network check: real mDNS on this machine's interfaces (needs multicast; not part of build).
//     ./gradlew :client-core:mdnsTest
tasks.register<Test>("mdnsTest") {
    group = "verification"
    description = "Advertises and discovers a fake server via mDNS on this machine's network interfaces."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("*ServerDiscoveryTest") }
    environment("JOINT_MDNS_TEST", "1")
    outputs.upToDateWhen { false } // the network can change between runs
}

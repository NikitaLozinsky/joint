plugins {
    `java-library`
}

// Shared with the future Android client: Java 17 API only, no Spring, JavaFX or desktop libraries.
// HTTP and WebSocket use java.net.http from the JDK.
tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

dependencies {
    api(project(":protocol"))
    implementation(libs.jmdns)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

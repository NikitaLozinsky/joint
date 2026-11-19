plugins {
    `java-library`
    alias(libs.plugins.animalsniffer)
}

// Shared with the future Android client: Java 17 API only, no Spring, JavaFX or desktop libraries.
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
    // Jackson then no longer sees them as records: open risk, see docs/platforms.md.
    ignore("java.lang.Record")
}

dependencies {
    signature(libs.android.api.signature) { artifact { type = "signature" } }
    // The records carry @JsonProperty (D7); modules that compile against them need the annotations.
    api(libs.jackson.annotations)
    implementation(libs.jackson.databind)
    implementation(libs.jackson.datatype.jsr310)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

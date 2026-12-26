plugins {
    `java-library`
    alias(libs.plugins.animalsniffer)
}

tasks.withType<JavaCompile>().configureEach { options.release = 17 }

animalsniffer {
    sourceSets = listOf(project.sourceSets.main.get())
    reportsDir = layout.buildDirectory.dir("reports/animalsniffer").get().asFile
}

dependencies {
    signature(libs.android.api.signature) { artifact { type = "signature" } }
    api(project(":client-core"))
    implementation(libs.okhttp)
}

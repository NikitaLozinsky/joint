plugins {
    `java-library`
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
}

dependencies {
    api(project(":client-core"))
    implementation(project(":client-texts"))
    api(project(":client-okhttp"))

}

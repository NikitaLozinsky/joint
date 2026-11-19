import java.io.ByteArrayOutputStream
import javax.inject.Inject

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

// Build information for every program (BuildInfo): version, build number, commit and its date.
// Taken from git when the build runs; "unknown" without git (a source archive, or no git
// installed). Only the commit changes it, not the time of the build, so a rebuild of the same
// commit stays up to date.
abstract class GitOutput : ValueSource<String, GitOutput.Params> {
    interface Params : ValueSourceParameters {
        val args: ListProperty<String>
        val dir: DirectoryProperty
    }

    @get:Inject
    abstract val exec: ExecOperations

    // null (then "unknown") when git is missing, fails, or this is not a git repository.
    override fun obtain(): String? = try {
        val out = ByteArrayOutputStream()
        val result = exec.exec {
            commandLine(listOf("git", "--no-optional-locks") + parameters.args.get())
            workingDir = parameters.dir.get().asFile
            standardOutput = out
            errorOutput = ByteArrayOutputStream()
            isIgnoreExitValue = true
        }
        if (result.exitValue == 0) out.toString(Charsets.UTF_8).trim() else null
    } catch (e: Exception) {
        null
    }
}
fun git(vararg args: String): Provider<String> = providers.of(GitOutput::class.java) {
    parameters.args.set(args.toList())
    parameters.dir.set(rootProject.layout.projectDirectory)
}

val buildInfoDir = layout.buildDirectory.dir("generated/build-info")
val generateBuildInfo = tasks.register("generateBuildInfo") {
    description = "Writes org/milk13/joint/build-info.properties (version, build, commit)."
    val values = mapOf(
        "version" to provider { project.version.toString() },
        "build" to git("rev-list", "--count", "HEAD"),
        "commit" to git("rev-parse", "--short=7", "HEAD"),
        "date" to git("log", "-1", "--format=%cs"),
        // Uncommitted changes of what goes into the programs (sources, build scripts, library
        // versions, installed scripts): the build is not exactly that commit. Not documents.
        "modified" to git("status", "--porcelain", "--untracked-files=normal", "--", ":(glob)*/src/**",
            ":(glob)**/*.gradle.kts", "gradle/libs.versions.toml", ":(glob)packaging/**")
            .map { (it.isNotEmpty()).toString() },
    ).mapValues { (_, value) -> value.orElse("unknown") }
    values.forEach { (key, value) -> inputs.property(key, value) }
    val out = buildInfoDir
    outputs.dir(out)
    doLast {
        val file = out.get().file("org/milk13/joint/build-info.properties").asFile
        file.parentFile.mkdirs()
        file.writeText(values.entries.joinToString("\n", postfix = "\n") { (key, value) ->
            "$key=" + value.get().ifEmpty { "unknown" }
        })
    }
}
sourceSets.main {
    resources.srcDir(generateBuildInfo.map { buildInfoDir })
}

plugins {
    // `check` and `build` of the root project: they run checkSources (below).
    base
    // Declared once here (not applied) so that all modules load these plugins from one classpath.
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.javafx) apply false
    alias(libs.plugins.animalsniffer) apply false
}

// Version of Joint: 0.<stage>.<card> of docs/plan (0.7.1 = card 7.1 done). Raise it with every
// card merged into master. The build number (commits on HEAD) and the commit are added at build
// time (protocol: BuildInfo), so every installed build shows which code it is.
val jointVersion = "0.17.6"

subprojects {
    group = "org.milk13"
    version = jointVersion

    // build-info.properties changes with every commit; tests do not depend on its content, so
    // a new commit (e.g. documents only) does not rerun them. The JARs still get the new values.
    // Android packages Java resources from its runtime classpath, including the build identity.
    if (name != "client-android") {
        normalization {
            runtimeClasspath {
                ignore("org/milk13/joint/build-info.properties")
            }
        }
    }

    // Settings shared by every Java module. Each module sets its own Java release level
    // (options.release) in its build file, so the target version is visible there.
    plugins.withType<JavaPlugin> {
        extensions.configure<JavaPluginExtension> {
            // One JDK for the whole build: every module is compiled and tested with JDK 21.
            toolchain.languageVersion = JavaLanguageVersion.of(21)
        }
        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
            options.compilerArgs.add("-Xlint:all,-processing,-serial")
        }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }

        // Test levels (see docs/testing.md):
        //   test             fast unit tests, no server (tests NOT tagged "integration")
        //   integrationTest  tests tagged "integration": temporary server and database,
        //                    several clients (in this JVM or as separate processes)
        // `check` and `build` run both.
        tasks.named<Test>("test") {
            useJUnitPlatform { excludeTags("integration") }
        }
        val testSources = extensions.getByType<SourceSetContainer>().named("test")
        val integrationTest = tasks.register<Test>("integrationTest") {
            group = "verification"
            description = "Runs the tests tagged 'integration' (temporary server, several clients)."
            testClassesDirs = testSources.get().output.classesDirs
            classpath = testSources.get().runtimeClasspath
            useJUnitPlatform { includeTags("integration") }
            shouldRunAfter(tasks.named("test"))
        }
        tasks.named("check") {
            dependsOn(integrationTest)
        }
    }
}

// Simulated LAN test on Linux: server and two terminal clients on three network namespaces
// connected by a virtual switch (mDNS discovery, chat, server restart, pulled cable).
// Needs no root; see scripts/lan-sim.sh. Not part of `build`, because it needs Linux and takes
// about a minute.
tasks.register<Exec>("lanSimulation") {
    group = "verification"
    description = "Runs scripts/lan-sim.sh: server and two TUI clients on simulated machines (Linux only)."
    dependsOn(":server:bootJar", ":client-tui:installDist")
    commandLine("bash", "scripts/lan-sim.sh")
    val isLinux = System.getProperty("os.name").lowercase().contains("linux")
    onlyIf("runs on Linux only") { isLinux }
}

// Source check (card 7.1, pitfall E7): fails the build when
//   - a source file under src/ (main, test, testFixtures, ...) contains an invisible format character (Unicode
//     category Cf, e.g. U+202E), a private-use character (Co) or U+FFFD (a broken encoding):
//     write such characters as \uXXXX escapes;
//   - a string or character literal in src/main/java contains Cyrillic (also as a \u escape):
//     interface texts live in the .properties files of both languages.
// Files allowed to have Cyrillic literals: the exact number of such literals and the reason.
// A new Cyrillic literal in such a file, or an entry that is no longer needed, fails the build too.
val cyrillicLiteralsAllowed = mapOf(
    "client-tui/src/main/java/org/milk13/joint/client/tui/screen/Keys.java" to (1 to
        "letters of the Russian keyboard layout on the same keys as the Latin ones (Ctrl+T = Ctrl+Т)"),
    "client-tui/src/main/java/org/milk13/joint/client/tui/PlainClient.java" to (2 to
        "\"р\" and \"в\" are accepted as answers r and l with the Russian layout active, in either language"),
    "client-desktop/src/main/java/org/milk13/joint/client/desktop/StartScreen.java" to (1 to
        "a language is named in that language (\"Русский\", like \"English\"), the same in both interface languages"),
)
val checkSources = tasks.register("checkSources") {
    group = "verification"
    description = "Checks sources for invisible characters and Cyrillic string literals (see build.gradle.kts)."
    val root = layout.projectDirectory
    // Every file of every source set except binary ones (a new text format is checked without a list).
    val binaryExtensions = setOf("png", "jpg", "jpeg", "gif", "ico", "webp", "mp4", "jar", "zip", "gz",
        "ttf", "otf", "woff", "woff2", "class", "so", "dll", "bin", "db",
        "p12", "pfx", "jks", "keystore", "bks", "der")
    val sources = subprojects.map { sub -> sub.layout.projectDirectory.dir("src").asFileTree }
        .reduce { a, b -> a + b }.matching { exclude { !it.isDirectory && it.file.extension.lowercase() in binaryExtensions } }
    val allowed = cyrillicLiteralsAllowed
    inputs.files(sources).withPropertyName("sources")
    inputs.property("allowed", allowed)
    doLast {
        val rootDir = root.asFile
        val problems = mutableListOf<String>()
        val counted = mutableMapOf<String, Int>()
        fun isCyrillic(cp: Int) = cp in 0x0400..0x04FF || cp in 0x0500..0x052F
        for (file in sources.files.sorted()) {
            val rel = file.relativeTo(rootDir).invariantSeparatorsPath
            val text = file.readText(Charsets.UTF_8)
            var line = 1
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                val type = Character.getType(cp)
                if (type == Character.FORMAT.toInt() || type == Character.PRIVATE_USE.toInt() || cp == 0xFFFD) {
                    problems += "$rel:$line: character U+%04X (%s); write it as an escape"
                        .format(cp, if (cp == 0xFFFD) "replacement character" else Character.getName(cp))
                }
                if (cp == '\n'.code) line++
                i += Character.charCount(cp)
            }
            if (file.extension != "java" || "/src/main/java/" !in "/$rel") continue
            // Literals of Java code: skip comments, text blocks count as literals.
            line = 1
            i = 0
            while (i < text.length) {
                val c = text[i]
                when {
                    c == '\n' -> { line++; i++ }
                    text.startsWith("//", i) -> while (i < text.length && text[i] != '\n') i++
                    text.startsWith("/*", i) -> {
                        val end = text.indexOf("*/", i + 2).let { if (it < 0) text.length else it + 2 }
                        line += text.substring(i, end).count { it == '\n' }
                        i = end
                    }
                    c == '"' || c == '\'' -> {
                        val block = text.startsWith("\"\"\"", i)
                        val close = if (block) "\"\"\"" else c.toString()
                        val startLine = line
                        var j = i + close.length
                        var cyrillic = false
                        while (j < text.length && !text.startsWith(close, j)) {
                            if (text[j] == '\\' && j + 1 < text.length) {
                                // \uXXXX is a character; \\ is one backslash, so "\\u0410" is plain text.
                                var k = j + 1
                                while (k < text.length && text[k] == 'u') k++
                                if (k > j + 1 && k + 4 <= text.length) {
                                    text.substring(k, k + 4).toIntOrNull(16)?.let { if (isCyrillic(it)) cyrillic = true }
                                    j = k + 4
                                } else {
                                    j += 2
                                }
                                continue
                            }
                            if (text[j] == '\n') line++
                            if (isCyrillic(text[j].code)) cyrillic = true
                            j++
                        }
                        if (cyrillic && rel in allowed) {
                            counted[rel] = (counted[rel] ?: 0) + 1
                        } else if (cyrillic) {
                            problems += "$rel:$startLine: Cyrillic in a literal; move the text to the .properties files" +
                                " (or list the file in cyrillicLiteralsAllowed with the reason)"
                        }
                        i = j + close.length
                    }
                    else -> i++
                }
            }
        }
        for ((rel, entry) in allowed) {
            val expected = entry.first
            val found = counted[rel] ?: 0
            if (found != expected) {
                problems += "$rel: $found Cyrillic literal(s), cyrillicLiteralsAllowed expects $expected;" +
                    " move new texts to the .properties files, or correct the number (remove the entry at 0)"
            }
        }
        if (problems.isNotEmpty()) {
            throw GradleException("checkSources found ${problems.size} problem(s):\n" + problems.joinToString("\n"))
        }
    }
}
tasks.named("check") {
    dependsOn(checkSources)
}

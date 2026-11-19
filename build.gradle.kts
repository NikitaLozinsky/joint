plugins {
    // `check` and `build` of the root project: they run checkSources (below).
    base
    // Declared once here (not applied) so that all modules load these plugins from one classpath.
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.javafx) apply false
    alias(libs.plugins.animalsniffer) apply false
}

subprojects {
    group = "org.milk13"
    version = "0.1.0-SNAPSHOT"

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
//   - a source file under src/main or src/test contains an invisible format character (Unicode
//     category Cf, e.g. U+202E), a private-use character (Co) or U+FFFD (a broken encoding):
//     write such characters as \uXXXX escapes;
//   - a string or character literal in src/main/java contains Cyrillic (also as a \u escape):
//     interface texts live in the .properties files of both languages.
// Files allowed to have Cyrillic literals, each with the reason:
val cyrillicLiteralsAllowed = mapOf(
    "client-tui/src/main/java/org/milk13/joint/client/tui/screen/Keys.java" to
        "letters of the Russian keyboard layout on the same keys as the Latin ones (Ctrl+T = Ctrl+Т)",
    "client-tui/src/main/java/org/milk13/joint/client/tui/PlainClient.java" to
        "\"р\" and \"в\" are accepted as answers r and l with the Russian layout active, in either language",
    "client-desktop/src/main/java/org/milk13/joint/client/desktop/StartScreen.java" to
        "a language is named in that language (\"Русский\", like \"English\"), the same in both interface languages",
)
val checkSources = tasks.register("checkSources") {
    group = "verification"
    description = "Checks sources for invisible characters and Cyrillic string literals (see build.gradle.kts)."
    val root = layout.projectDirectory
    val textExtensions = setOf("java", "kt", "kts", "properties", "json", "css", "fxml", "xml", "sql",
        "yml", "yaml", "txt", "md", "html", "sh")
    val sources = subprojects.flatMap { sub ->
        listOf("src/main", "src/test").map { sub.layout.projectDirectory.dir(it).asFileTree }
    }.reduce { a, b -> a + b }.matching { include { it.isDirectory || it.file.extension in textExtensions } }
    val allowed = cyrillicLiteralsAllowed
    inputs.files(sources).withPropertyName("sources")
    inputs.property("allowed", allowed)
    doLast {
        val rootDir = root.asFile
        val problems = mutableListOf<String>()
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
            if (file.extension != "java" || "/src/main/java/" !in "/$rel" || rel in allowed) continue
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
                        val literal = StringBuilder()
                        while (j < text.length && !text.startsWith(close, j)) {
                            if (text[j] == '\\' && j + 1 < text.length) {
                                literal.append(text, j, j + 2)
                                j += 2
                                continue
                            }
                            if (text[j] == '\n') line++
                            literal.append(text[j])
                            j++
                        }
                        val escapes = Regex("""\\u+([0-9a-fA-F]{4})""").findAll(literal).map { it.groupValues[1].toInt(16) }
                        if (literal.codePoints().anyMatch { isCyrillic(it) } || escapes.any { isCyrillic(it) }) {
                            problems += "$rel:$startLine: Cyrillic in a literal; move the text to the .properties files" +
                                " (or list the file in cyrillicLiteralsAllowed with the reason)"
                        }
                        i = j + close.length
                    }
                    else -> i++
                }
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

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.20" apply false
}

allprojects {
    group = "io.github.dev-vikas-soni"
    version = "3.0.0"

    plugins.withId("org.jetbrains.kotlin.jvm") {
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions {
                jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            }
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(17)
        }
    }
}

tasks.register("viewlint") {
    group = "verification"
    description = "Audits project source files and manifests for adaptive risks."
    dependsOn(":viewlint-gradle-plugin:shadowJar")

    val shadowJarTask = project(":viewlint-gradle-plugin").tasks.named("shadowJar", org.gradle.api.tasks.bundling.Jar::class.java)
    val shadowJarProvider = shadowJarTask.flatMap { it.archiveFile }
    val rootLayoutDir = project.layout.projectDirectory.asFile
    val projectVersion = project.version.toString()
    val projectName = project.name
    val buildReportsDir = project.layout.buildDirectory.dir("reports/viewlint").get().asFile

    doLast {
        val pluginJar = shadowJarProvider.get().asFile

        val classLoader = java.net.URLClassLoader(
            arrayOf(pluginJar.toURI().toURL()),
            javaClass.classLoader
        )

        val contextClass = try { classLoader.loadClass("com.viewlint.api.ViewlintRuleContext") } catch (_: Exception) { classLoader.loadClass("com.viewlint.core.ViewlintContext") }
        val engineClass = classLoader.loadClass("com.viewlint.core.ViewlintEngine")
        val registryClass = classLoader.loadClass("com.viewlint.analyzer.ViewlintRuleRegistry")
        val jsonWriterClass = classLoader.loadClass("com.viewlint.core.reporting.json.JsonReportWriter")
        val htmlWriterClass = classLoader.loadClass("com.viewlint.core.reporting.html.HtmlReportWriter")
        val sarifWriterClass = classLoader.loadClass("com.viewlint.core.reporting.sarif.SarifReportWriter")

        val instanceField = registryClass.getField("INSTANCE")
        val registryInstance = instanceField.get(null)
        val rules = registryClass.getMethod("defaultRules").invoke(registryInstance) as List<*>

        val rootPath = rootLayoutDir.toPath()
        val manifests = mutableListOf<java.nio.file.Path>()

        java.nio.file.Files.walk(rootPath).use { paths ->
            paths.filter { p ->
                val fileName = p.fileName?.toString()
                val pathString = p.toString().replace("\\", "/")
                fileName == "AndroidManifest.xml" &&
                !pathString.contains("/build/") &&
                !pathString.contains("/.gradle/") &&
                !pathString.contains("/.git/") &&
                !pathString.contains("/.idea/")
            }.forEach { manifests.add(it) }
        }

        val context = try {
            val platformContextClass = classLoader.loadClass("com.viewlint.api.PlatformContext")
            val platformContextInstance = platformContextClass.getDeclaredConstructor().newInstance()
            contextClass.getConstructor(
                java.nio.file.Path::class.java,
                List::class.java,
                List::class.java,
                List::class.java,
                platformContextClass,
                classLoader.loadClass("com.viewlint.api.AndroidVariantContext"),
                Map::class.java
            // Keep this reflective constructor call aligned with ViewlintRuleContext's public API.
            ).newInstance(rootPath, manifests, emptyList<Any>(), emptyList<Any>(), platformContextInstance, null, emptyMap<String, String>())
        } catch (_: Exception) {
            val contextConstructor = contextClass.getConstructor(
                java.nio.file.Path::class.java,
                List::class.java,
                List::class.java,
                List::class.java
            )
            contextConstructor.newInstance(rootPath, manifests, emptyList<Any>(), emptyList<Any>())
        }

        val engine = engineClass.getConstructor(List::class.java).newInstance(rules)
        val findings = engineClass.getMethod("analyze", contextClass).invoke(engine, context) as List<*>

        val reportClass = classLoader.loadClass("com.viewlint.core.reporting.ViewlintReport")
        val metadataClass = classLoader.loadClass("com.viewlint.core.reporting.ViewlintReportMetadata")
        val summaryClass = classLoader.loadClass("com.viewlint.core.reporting.ViewlintSummary")
        val severityClass = try { classLoader.loadClass("com.viewlint.api.Severity") } catch (_: Exception) { classLoader.loadClass("com.viewlint.core.Severity") }

        @Suppress("UNCHECKED_CAST")
        val errorSeverity = java.lang.Enum.valueOf(severityClass as Class<out Enum<*>>, "ERROR")
        @Suppress("UNCHECKED_CAST")
        val warningSeverity = java.lang.Enum.valueOf(severityClass as Class<out Enum<*>>, "WARNING")
        @Suppress("UNCHECKED_CAST")
        val infoSeverity = java.lang.Enum.valueOf(severityClass as Class<out Enum<*>>, "INFO")

        var errorCount = 0
        var warningCount = 0
        var infoCount = 0
        val byRule = mutableMapOf<String, Int>()

        val findingClass = try { classLoader.loadClass("com.viewlint.api.ViewlintFinding") } catch (_: Exception) { classLoader.loadClass("com.viewlint.core.ViewlintFinding") }
        val getSeverity = findingClass.getMethod("getSeverity")
        val getRuleId = findingClass.getMethod("getRuleId")

        for (finding in findings) {
            val sev = getSeverity.invoke(finding)
            val rId = getRuleId.invoke(finding) as String
            if (sev == errorSeverity) errorCount++
            else if (sev == warningSeverity) warningCount++
            else if (sev == infoSeverity) infoCount++
            byRule[rId] = (byRule[rId] ?: 0) + 1
        }

        val summary = summaryClass.getConstructor(
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Map::class.java
        ).newInstance(findings.size, errorCount, warningCount, infoCount, byRule)

        val metadata = metadataClass.getConstructor(
            String::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            String::class.java,
            classLoader.loadClass("com.viewlint.api.AndroidVariantContext")
        ).newInstance("1.3", "Viewlint", projectVersion, java.time.Instant.now().toString(), projectName, null)

        // ViewlintReport has three additive M9 inputs (configuration evidence,
        // potential configurations, and optional baseline findings).
        val constructor = reportClass.constructors.first { it.parameterCount == 13 }
        val report = constructor.newInstance(
            metadata, summary, findings,
            null, null, null, null, null,
            emptyList<Any>(), emptyList<String>(), null,
            emptyList<Any>(), emptyList<String>()
        )

        buildReportsDir.mkdirs()

        val jsonWriterInstance = jsonWriterClass.getField("INSTANCE").get(null)
        val htmlWriterInstance = htmlWriterClass.getField("INSTANCE").get(null)
        val sarifWriterInstance = sarifWriterClass.getField("INSTANCE").get(null)

        val jsonText = jsonWriterClass.getMethod("write", reportClass).invoke(jsonWriterInstance, report) as String
        val htmlText = htmlWriterClass.getMethod("write", reportClass).invoke(htmlWriterInstance, report) as String
        val sarifText = sarifWriterClass.getMethod("write", reportClass).invoke(sarifWriterInstance, report) as String

        File(buildReportsDir, "viewlint-report.json").writeText(jsonText)
        File(buildReportsDir, "viewlint-report.html").writeText(htmlText)
        val sarifFile = java.io.File(buildReportsDir, "viewlint-report.sarif")
        sarifFile.writeText(sarifText)

        println("Viewlint audit complete. Manifests scanned: ${manifests.size}, Findings: ${findings.size}")
        println("Viewlint SARIF report written to: ${sarifFile.absolutePath}")
    }
}


// M15: publish the reusable Kotlin libraries to a deterministic local Maven
// staging repository. The Gradle plugin itself continues to use the Gradle
// Plugin Portal publication configured in :viewlint-gradle-plugin.
val m15PublishedModules = listOf(
    "viewlint-api",
    "viewlint-core",
    "viewlint-runtime",
    "viewlint-analyzer"
)

subprojects {
    if (name in m15PublishedModules) {
        plugins.withId("org.jetbrains.kotlin.jvm") {
            pluginManager.apply("maven-publish")
            pluginManager.apply("signing")

            extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
                withSourcesJar()
                withJavadocJar()
            }

            afterEvaluate {
                extensions.configure<org.gradle.api.publish.PublishingExtension> {
                    publications {
                        create("mavenJava", org.gradle.api.publish.maven.MavenPublication::class.java) {
                            from(components["java"])
                            groupId = project.group.toString()
                            artifactId = project.name
                            version = project.version.toString()

                            pom {
                                name.set("ViewLint ${project.name}")
                                description.set("Reusable ViewLint library component for Android adaptive UI analysis.")
                                url.set("https://github.com/dev-vikas-soni/viewlint")
                                licenses {
                                    license {
                                        name.set("The Apache License, Version 2.0")
                                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                                        distribution.set("repo")
                                    }
                                }
                                developers {
                                    developer {
                                        id.set("dev-vikas-soni")
                                        name.set("Vikas Soni")
                                        url.set("https://github.com/dev-vikas-soni")
                                    }
                                }
                                scm {
                                    connection.set("scm:git:git://github.com/dev-vikas-soni/viewlint.git")
                                    developerConnection.set("scm:git:ssh://github.com/dev-vikas-soni/viewlint.git")
                                    url.set("https://github.com/dev-vikas-soni/viewlint")
                                }
                            }
                        }
                    }
                    repositories {
                        maven {
                            name = "mavenCentralStaging"
                            url = rootProject.layout.buildDirectory.dir("maven-central-staging/${project.name}").get().asFile.toURI()
                        }
                    }
                }

                val signingKey = project.providers.gradleProperty("signingInMemoryKey")
                    .orElse(project.providers.environmentVariable("SIGNING_KEY"))
                val signingPassword = project.providers.gradleProperty("signingInMemoryKeyPassword")
                    .orElse(project.providers.environmentVariable("SIGNING_PASSWORD"))

                val mavenPublications = extensions
                    .getByType(org.gradle.api.publish.PublishingExtension::class.java)
                    .publications
                extensions.configure<org.gradle.plugins.signing.SigningExtension> {
                    if (signingKey.isPresent) {
                        useInMemoryPgpKeys(signingKey.get(), signingPassword.orNull)
                        sign(mavenPublications)
                    }
                }
            }
        }
    }
}

tasks.register("verifyMavenCentralPublication") {
    group = "publishing"
    description = "Publishes ViewLint library modules to local staging and verifies Maven Central metadata and artifacts."

    dependsOn(m15PublishedModules.map { ":$it:publishAllPublicationsToMavenCentralStagingRepository" })

    doLast {
        val requireSigning = rootProject.providers.gradleProperty("viewlint.requireSigning")
            .orElse("false").get().toBoolean()
        val signingConfigured = rootProject.providers.gradleProperty("signingInMemoryKey").isPresent ||
            rootProject.providers.environmentVariable("SIGNING_KEY").isPresent

        if (requireSigning && !signingConfigured) {
            throw GradleException("Maven Central release verification requires SIGNING_KEY (or -PsigningInMemoryKey).")
        }

        val missing = mutableListOf<String>()
        m15PublishedModules.forEach { moduleName ->
            val moduleDir = rootProject.layout.buildDirectory.dir("maven-central-staging/$moduleName").get().asFile
            val artifactDir = moduleDir.resolve("io/github/dev-vikas-soni/$moduleName/${rootProject.version}")
            val baseName = "$moduleName-${rootProject.version}"
            val requiredFiles = listOf(
                "$baseName.pom",
                "$baseName.jar",
                "$baseName-sources.jar",
                "$baseName-javadoc.jar"
            )
            requiredFiles.forEach { fileName ->
                if (!artifactDir.resolve(fileName).isFile) {
                    missing += "$moduleName/$fileName"
                }
            }

            val pom = artifactDir.resolve("$baseName.pom")
            if (pom.isFile) {
                val xml = pom.readText()
                listOf("<name>", "<description>", "<url>", "<licenses>", "<developers>", "<scm>").forEach { marker ->
                    if (!xml.contains(marker)) missing += "$moduleName POM missing $marker"
                }
            }

            if (requireSigning) {
                requiredFiles.forEach { fileName ->
                    if (!artifactDir.resolve("$fileName.asc").isFile) {
                        missing += "$moduleName/$fileName.asc"
                    }
                }
                if (!pom.resolveSibling("$baseName.pom.asc").isFile) {
                    missing += "$moduleName/$baseName.pom.asc"
                }
            }
        }

        if (missing.isNotEmpty()) {
            throw GradleException("Maven Central staging verification failed:\n - " + missing.joinToString("\n - "))
        }

        logger.lifecycle("Maven Central staging verification passed for ${m15PublishedModules.size} ViewLint library modules.")
        logger.lifecycle("Staged artifacts: ${rootProject.layout.buildDirectory.dir("maven-central-staging").get().asFile}")
        if (!signingConfigured) {
            logger.lifecycle("Signing was not configured; this is a local publication rehearsal, not a release-ready signed bundle.")
        }
    }
}

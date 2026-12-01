plugins {
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    implementation(project(":viewlint-core"))

    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
    exclude("**/AnalyzerPerformanceBenchmarkTest.class")
}

val testSourceSet = sourceSets.named("test")
tasks.register<Test>("analyzerPerformanceBenchmark") {
    group = "verification"
    description = "Measures ViewLint analyzer latency and current-thread allocations on the pinned external corpus."
    dependsOn(tasks.named("testClasses"))
    testClassesDirs = testSourceSet.get().output.classesDirs
    classpath = testSourceSet.get().runtimeClasspath
    filter {
        includeTestsMatching("com.viewlint.analyzer.benchmark.AnalyzerPerformanceBenchmarkTest")
    }
    testLogging {
        showStandardStreams = true
    }
}

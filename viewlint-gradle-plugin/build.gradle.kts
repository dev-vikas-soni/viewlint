plugins {
    id("org.jetbrains.kotlin.jvm")
    `java-gradle-plugin`
    id("com.gradleup.shadow") version "9.6.1"
    id("com.gradle.plugin-publish") version "2.2.1"
}

dependencies {
    implementation(project(":viewlint-api"))
    implementation(project(":viewlint-core"))
    implementation(project(":viewlint-analyzer"))
    compileOnly("com.android.tools.build:gradle-api:8.13.2")
    // AGP API types are referenced by the plugin implementation. Keep the API available
    // in the plugin classloader; this is the API artifact, not the Android Gradle Plugin.
    runtimeOnly("com.android.tools.build:gradle-api:8.13.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.android.tools.build:gradle:8.13.2")
    testImplementation(gradleTestKit())
}

tasks.test {
    useJUnit()
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.named("shadowJar", org.gradle.api.tasks.bundling.Jar::class.java) {
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
}

tasks.jar {
    enabled = false
    dependsOn(tasks.named("shadowJar"))
}

gradlePlugin {
    website.set("https://github.com/dev-vikas-soni/viewlint")
    vcsUrl.set("https://github.com/dev-vikas-soni/viewlint")
    plugins {
        create("viewlint") {
            id = "io.github.dev-vikas-soni.viewlint"
            implementationClass = "com.viewlint.gradle.ViewlintPlugin"
            displayName = "Viewlint — Android Adaptive Quality Auditor"
            description = "Static analysis for Android adaptive UI risks across phones, foldables, tablets, split-screen and resizable windows. Detects manifest, XML layout and Jetpack Compose issues, with configurable quality gates and SARIF reporting."
            tags.set(listOf("android", "kotlin", "static-analysis", "adaptive-ui", "foldables", "jetpack-compose", "sarif"))
        }
    }
}

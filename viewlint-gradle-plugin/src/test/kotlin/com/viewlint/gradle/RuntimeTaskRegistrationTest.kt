package com.viewlint.gradle
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
class RuntimeTaskRegistrationTest {
    @Test fun runtimeTasksAreRegisteredButNeverWiredIntoCheck() {
        val dir = Files.createTempDirectory("viewlint-runtime-opt-in").toFile()
        try {
            File(dir, "settings.gradle.kts").writeText("""rootProject.name = "runtime-opt-in"""")
            File(dir, "build.gradle.kts").writeText("""plugins { id("io.github.dev-vikas-soni.viewlint") }""")
            val tasks = GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments("tasks", "--all").build()
            assertTrue(tasks.output.contains("viewlintRuntime"))
            assertTrue(tasks.output.contains("viewlintVerify"))
            val check = GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments("check", "--dry-run").build()
            assertTrue(check.output.contains(":viewlint"))
            assertFalse(check.output.contains("viewlintRuntime"))
            assertFalse(check.output.contains("viewlintVerify"))
        } finally { dir.deleteRecursively() }
    }
    @Test fun runtimeSerialCanBeSuppliedByCiEnvironment() {
        val dir = Files.createTempDirectory("viewlint-runtime-ci-serial").toFile()
        try {
            File(dir, "settings.gradle.kts").writeText("""rootProject.name = "runtime-ci-serial"""")
            File(dir, "build.gradle.kts").writeText(
                """
                plugins { id("io.github.dev-vikas-soni.viewlint") }
                tasks.register("printRuntimeSerial") {
                    doLast {
                        val runtimeExtension = project.extensions.getByName("viewlintRuntimeConfig")
                        val serialProperty = runtimeExtension.javaClass.getMethod("getEmulatorSerial")
                            .invoke(runtimeExtension)
                        val serial = serialProperty.javaClass.getMethod("getOrNull").invoke(serialProperty)
                        println("VIEWLINT_RUNTIME_SERIAL=" + serial)
                    }
                }
                """.trimIndent()
            )
            val result = GradleRunner.create().withProjectDir(dir).withPluginClasspath()
                .withEnvironment(System.getenv() + ("ANDROID_SERIAL" to "emulator-5554"))
                .withArguments("printRuntimeSerial").build()
            assertTrue(result.output.contains("VIEWLINT_RUNTIME_SERIAL=emulator-5554"))
        } finally { dir.deleteRecursively() }
    }

    @Test fun explicitVerifyIncludesStaticAndRuntimeTasks() {
        val dir = Files.createTempDirectory("viewlint-verify-opt-in").toFile()
        try {
            File(dir, "settings.gradle.kts").writeText("""rootProject.name = "runtime-verify"""")
            File(dir, "build.gradle.kts").writeText("""plugins { id("io.github.dev-vikas-soni.viewlint") }""")
            val result = GradleRunner.create().withProjectDir(dir).withPluginClasspath().withArguments("viewlintVerify", "--dry-run").build()
            assertTrue(result.output.contains(":viewlintVerify"))
            assertTrue(result.output.contains(":viewlintRuntime"))
            assertTrue(result.output.contains(":viewlint"))
        } finally { dir.deleteRecursively() }
    }
}

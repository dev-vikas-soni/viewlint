plugins {
    id("io.github.dev-vikas-soni.viewlint") version "2.0.0"
}
viewlint {
    enabled = true
    runOnCheck = false
    reportFormats = listOf("json", "html", "sarif")
    outputDir = layout.buildDirectory.dir("reports/viewlint").get().asFile
    failOn = "NEVER"
}

plugins {
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    api(project(":viewlint-api"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

tasks.test {
    useJUnit()
}

plugins {
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    api(project(":viewlint-api"))
    implementation("org.json:json:20240303")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
}

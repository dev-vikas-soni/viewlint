plugins {
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    api(project(":viewlint-api"))
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
}

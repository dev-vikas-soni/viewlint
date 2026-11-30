plugins {
    id("org.jetbrains.kotlin.jvm")
}

dependencies {
    implementation(project(":viewlint-core"))

    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
}

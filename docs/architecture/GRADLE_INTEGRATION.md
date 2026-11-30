# Gradle Integration & Configuration Cache

`viewlint-gradle-plugin` integrates static analysis seamlessly into Android Gradle builds:
- **Lifecycle Wiring**: Automatically hooks into `./gradlew check` when `enabled && runOnCheck`.
- **Configuration Cache**: Utilizes Gradle lazy property APIs (`DirectoryProperty`, `RegularFileProperty`, `Property`) to support full configuration caching.
- **AGP Adaptation**: Inspects Android Gradle Plugin variant metadata via reflection to resolve targetSdk and compileSdk without strict compile-time coupling.

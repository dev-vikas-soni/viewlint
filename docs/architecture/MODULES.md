# Module map

The Gradle build includes four production modules and one sample module.

- `:viewlint-api`: public SPI contracts, finding types, metadata types, and severity/confidence/priority enums.
- `:viewlint-core`: engine, internal analysis context, custom-rule loader, scoring, baseline comparison, quality gates, module attribution, and report serialization.
- `:viewlint-analyzer`: manifest and XML analyzers, Compose source parser/analyzers, semantic UI model, and built-in rule registry.
- `:viewlint-gradle-plugin`: plugin entry point, extension types, task implementation, file discovery, AGP metadata adapter, and task wiring.
- `:samples:custom-rules`: example custom rule provider and rule implementation.

The analyzer and core modules depend on the API contracts; the Gradle plugin composes the modules into the consumer-facing Gradle task.

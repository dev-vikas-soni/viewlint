# Module map

The Gradle build includes five production modules and one sample module:

- :viewlint-api: public SPI contracts, finding types, metadata types, and severity/confidence/priority enums.
- :viewlint-core: static analysis engine, internal analysis context, custom-rule loader, scoring, baseline comparison, quality gates, module attribution, report serialization, and M4 scenario-planning contracts/logic.
- :viewlint-runtime: runtime execution contracts and local adapters, ADB/emulator inspection, APK session lifecycle, scenario execution, visual evidence capture, screenshot comparison, hierarchy parsing, and source/runtime correlation.
- :viewlint-analyzer: manifest and XML analyzers, Compose source parser/analyzers, semantic UI model, and built-in rule registry.
- :viewlint-gradle-plugin: plugin entry point, static/runtime extension types and task implementation, AGP variant integration, file discovery, platform metadata adapter, and task wiring.
- :samples:custom-rules: example custom rule provider and rule implementation.

The analyzer and core modules depend on the API contracts. The runtime module depends on core scenario input types but the static core does not depend on runtime. The Gradle plugin composes these modules into the consumer-facing static and opt-in runtime tasks.

The runtime module is separate so a static-only build does not need to execute an emulator workflow. The sample module demonstrates the public custom-rule SPI and is not a production dependency.

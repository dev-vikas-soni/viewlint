# Contributing to ViewLint

Thanks for helping improve ViewLint. Contributions are welcome from Android developers, Kotlin engineers, Gradle plugin authors, static-analysis researchers, and technical writers.

## Before opening an issue

Search existing [issues](https://github.com/dev-vikas-soni/viewlint/issues). For a bug report, include the ViewLint version, Gradle wrapper version, JDK, AGP/Kotlin plugin versions if present, project shape, expected behavior, actual behavior, and a minimal reproduction.

Do not upload proprietary application source code, credentials, signing material, or customer data.

## Development setup

The repository is a multi-project Gradle build. Use the checked-in wrapper:

```bash
git clone https://github.com/dev-vikas-soni/viewlint.git
cd viewlint
./gradlew clean build
./gradlew check
./gradlew check --configuration-cache
```

Use a JDK compatible with the Gradle wrapper. The project compiles JVM bytecode for Java 17.

## Module responsibilities

- `:viewlint-api`: public rule SPI and data contracts.
- `:viewlint-core`: engine, baselines, scoring, quality gates, and report writers.
- `:viewlint-analyzer`: manifest, XML, and Compose source analyzers and built-in rules.
- `:viewlint-gradle-plugin`: Gradle extension, task, discovery, and plugin integration.
- `:samples:custom-rules`: sample custom rule implementation.

## Adding or changing a rule

1. Give the rule a stable `FF` identifier; the `FF` namespace is reserved for built-in rules.
2. Define exactly what source pattern is detected and what platform assumptions apply.
3. Add positive, negative, and boundary fixtures.
4. Verify the reported rule ID, severity, confidence, evidence, and line number.
5. Document remediation and known false-positive/false-negative cases.
6. Update the rule catalog and the dedicated rule page.
7. Avoid claiming universal accuracy from a synthetic fixture set.

## Testing

Run the relevant module tests and the full verification suite:

```bash
./gradlew :viewlint-analyzer:test
./gradlew :viewlint-gradle-plugin:test
./gradlew clean check --configuration-cache
```

When changing rule semantics, run the analyzer accuracy benchmark and review its fixture definitions and assertions. A benchmark result only describes the corpus and evaluation method used; it does not establish real-world production accuracy.

## Pull request checklist

- [ ] Scope and behavior are explained.
- [ ] Tests cover positive, negative, and boundary cases.
- [ ] Rule documentation and examples are updated.
- [ ] Configuration-cache and consumer integration tests pass where relevant.
- [ ] Public SPI compatibility is considered.
- [ ] Documentation claims match implementation and tests.
- [ ] No secrets, private source, or unrelated generated files are included.

Please also follow the [Code of Conduct](CODE_OF_CONDUCT.md).

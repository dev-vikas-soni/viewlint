# Contributor onboarding

## 1. Understand the project

ViewLint is a Gradle plugin for adaptive Android UI risk analysis. Main contains static analysis, Android variant integration, scenario planning, and opt-in local-emulator runtime/visual evidence. Read the [documentation hub](README.md), [architecture overview](architecture/README.md), [module map](architecture/MODULES.md), and [rule catalog](rules/README.md). Check [ROADMAP.md](../ROADMAP.md) before treating a merged capability as emulator-accepted or published.

## 2. Build and test

Use the checked-in Gradle wrapper and a supported JDK. CI exercises JDK 17 and JDK 21.

~~~bash
git clone https://github.com/dev-vikas-soni/viewlint.git
cd viewlint
./gradlew clean check
./gradlew check --configuration-cache
~~~

For module-specific testing and emulator prerequisites, see [testing](contributing/testing.md).

## 3. Find the right module

- Public contracts and custom-rule SPI: :viewlint-api
- Static engine, scoring, baselines, gates, and report serialization: :viewlint-core
- Runtime contracts, ADB adapter, scenario engine, visual evidence: :viewlint-runtime
- Built-in rules, manifest/XML/Compose parsers, semantic UI model: :viewlint-analyzer
- Gradle plugin, extensions, static/runtime tasks, AGP integration: :viewlint-gradle-plugin
- Example custom rule provider: :samples:custom-rules

The runtime module depends on core scenario input types; the static core must not acquire a dependency on runtime.

## 4. Change a rule

Add positive, negative, boundary, and adversarial fixtures. Assert rule ID, severity, confidence, evidence, and line number. Update the dedicated rule page and rule index. Do not describe a source heuristic as runtime validation or treat synthetic fixture counts as production-wide accuracy.

## 5. Change runtime behavior

Keep runtime execution explicit and opt-in. Add deterministic tests for adapter/session/driver behavior and failure paths. Never infer arbitrary UI navigation, clear app data implicitly, or count skipped/unsupported scenarios as passed. Visual changes should cover capture failures, missing baselines, dimension mismatches, and pixel-diff behavior. Emulator-backed validation must be recorded separately from JVM/TestKit success.

## 6. Submit a pull request

Run relevant tests plus:

~~~bash
./gradlew clean check --configuration-cache
~~~

Explain the behavior change, test coverage, limitations, and compatibility impact. Keep docs and roadmap status aligned with what is implemented and what has actually been validated. See [CONTRIBUTING.md](../CONTRIBUTING.md).

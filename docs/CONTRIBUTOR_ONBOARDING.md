# Contributor onboarding

## 1. Understand the project

ViewLint is a static adaptive-UI analyzer delivered as a Gradle plugin. Read the [documentation hub](README.md), [architecture overview](architecture/README.md), and [rule catalog](rules/README.md).

## 2. Build and test

```bash
git clone https://github.com/dev-vikas-soni/viewlint.git
cd viewlint
./gradlew clean check
./gradlew check --configuration-cache
```

## 3. Find the right module

- Public contracts: `:viewlint-api`
- Engine, reporting, baseline, scoring, gates: `:viewlint-core`
- Built-in rules and parsers: `:viewlint-analyzer`
- Gradle tasks and integration: `:viewlint-gradle-plugin`

## 4. Change a rule

Add positive, negative, and boundary fixtures. Assert rule ID, severity, confidence, evidence, and line number. Update the dedicated rule page and rule index. Do not describe a source heuristic as runtime validation.

## 5. Submit a pull request

Run relevant tests plus `./gradlew clean check --configuration-cache`. Explain the behavior change, test coverage, limitations, and any compatibility impact. See [CONTRIBUTING.md](../CONTRIBUTING.md).

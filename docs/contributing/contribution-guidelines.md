# Contribution Guidelines

We welcome contributions to ViewLint. Keep implementation, tests, documentation, and claims aligned.

## Guidelines

1. New or changed rules must include positive, negative, boundary, and adversarial tests. Update the rule catalog and dedicated rule page.
2. Assert rule ID, severity, confidence, evidence, remediation, and source location. Fixture results are regression evidence, not production-wide precision/recall claims.
3. Preserve public configuration properties, custom-rule SPI contracts, and report formats unless a deliberate compatibility change is documented.
4. Keep dependencies scoped to the module that needs them. Runtime/emulator dependencies must not leak into the static core.
5. Runtime behavior must remain opt-in. Do not add implicit emulator execution to check or assemble, infer arbitrary UI navigation, or clear app data without explicit configuration.
6. Treat unknown, skipped, unsupported, timed-out, and failed outcomes distinctly. Do not count missing evidence as a pass.
7. Update architecture, configuration, contributor guidance, and roadmap status when behavior changes. Distinguish merged implementation from emulator-backed acceptance and published release support.

## Verification before opening a pull request

~~~bash
./gradlew clean check
./gradlew check --configuration-cache
~~~

Run focused module tests while iterating. If a change affects AGP integration, TestKit, runtime adapters, or visual evidence, add the relevant integration/failure-path coverage. Real emulator acceptance must be recorded separately from host-side CI results.

## Pull request description

Include:
- Problem and intended behavior.
- Implementation boundary and affected modules.
- Tests run and their actual outcomes.
- Compatibility implications.
- Known limitations and any validation that remains outstanding.

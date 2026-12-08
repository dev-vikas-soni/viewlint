# M15 — Distribution, benchmarks, and Maven Central readiness

M15 hardens the release path for the ViewLint 3.0 engineering programme. It does not publish a new plugin version or change the published 2.0.0 coordinate.

## Goals

1. Make the reusable ViewLint libraries publishable as conventional Maven artifacts with complete POM metadata, source JARs, and Javadoc JARs.
2. Produce a deterministic local Maven staging layout that can be inspected without publishing to a remote repository.
3. Support optional in-memory PGP signing from CI secrets without storing signing material in the repository.
4. Validate Gradle plugin metadata independently with `:viewlint-gradle-plugin:validatePlugins`; the Gradle plugin remains distributed through the Gradle Plugin Portal.
5. Run analyzer and large-build performance benchmarks with environment and artifact provenance.
6. Preserve the existing plugin ID, task names, rule IDs, report schemas, and 2.0.0 consumer behavior.

## Maven publication scope

The first Maven Central publication set contains these reusable library modules:

- `io.github.dev-vikas-soni:viewlint-api`
- `io.github.dev-vikas-soni:viewlint-core`
- `io.github.dev-vikas-soni:viewlint-runtime`
- `io.github.dev-vikas-soni:viewlint-analyzer`

Each publication uses the Java component and includes binary, sources, and Javadoc artifacts. POM metadata includes project URL, Apache-2.0 license, developer identity, and SCM coordinates. Project dependencies are represented by Gradle's Maven publication metadata.

The Gradle plugin module is intentionally excluded from this library publication set. Its supported distribution remains the Gradle Plugin Portal under `io.github.dev-vikas-soni.viewlint`. Plugin marker validation remains part of the release preflight.

## Local publication rehearsal

Run:

```bash
./gradlew verifyMavenCentralPublication
```

This publishes all four libraries to `build/maven-central-staging/<module>/` and verifies:

- POM, binary JAR, sources JAR, and Javadoc JAR exist for the current project version.
- Required POM metadata is present.
- The release version is not silently rewritten or inferred from a remote service.

For a signed release rehearsal, configure `SIGNING_KEY` and optionally `SIGNING_PASSWORD`, then run:

```bash
./gradlew verifyMavenCentralPublication -Pviewlint.requireSigning=true
```

The signing key must be an ASCII-armored private key in the format supported by Gradle's in-memory PGP signing. CI should inject it through encrypted secrets. Never commit signing keys, passwords, Central Portal tokens, or generated credentials.

This task deliberately stages to a local file repository. It does not upload to Maven Central and does not claim that credentials, namespace ownership, publisher verification, or Central Portal release approval have been completed. Remote publication is a separate release operation after the namespace and publisher account are verified.

## Benchmark suite

Run the complete M15 preflight:

```bash
bash benchmarks/run_m15_release_readiness.sh
```

The script performs:

1. Gradle plugin validation.
2. Maven publication staging and POM/artifact checks.
3. Analyzer performance benchmark execution.
4. The 100-module Gradle task-scale benchmark.
5. A provenance JSON report at `build/reports/viewlint/m15-release-readiness.json`.

The report records commit, JDK, Gradle, operating system, architecture, benchmark report paths, file sizes, and SHA-256 hashes. The original benchmark reports remain the source of numeric measurements.

### Benchmark interpretation

- Accuracy fixtures measure agreement with the checked-in synthetic corpus. They do not establish production precision or recall.
- Analyzer performance results describe the exact benchmark harness and machine. Compare only equivalent environments and revisions.
- Gradle scale results describe the checked-in synthetic multi-module topology. They are not a universal guarantee for arbitrary Android builds.
- CI uploads evidence separately for JDK 17 and JDK 21. A missing benchmark report fails the M15 script rather than being silently treated as a pass.

## CI

`.github/workflows/m15-release-readiness.yml` runs on pull requests, pushes to main, and manual dispatch. It executes the same preflight on JDK 17 and JDK 21 and uploads the local Maven staging artifacts and benchmark provenance.

No workflow publishes remotely. A release workflow must be explicitly reviewed and added only after Central Portal namespace verification, credential ownership, signing-key custody, and release approval are in place.

## Acceptance criteria

- [ ] All four library publications produce valid POM, binary, sources, and Javadoc artifacts.
- [ ] POM metadata and inter-module dependency coordinates are reviewed.
- [ ] Signed staging passes with a test signing key; unsigned local rehearsal remains possible.
- [ ] Gradle plugin validation passes with zero validation errors.
- [ ] Analyzer and 100-module benchmark reports are generated on JDK 17 and 21.
- [ ] Benchmark provenance JSON is generated and uploaded for both JDKs.
- [ ] A clean external consumer resolves the staged library artifacts and exercises their published dependency graph.
- [ ] Central Portal namespace ownership and publisher verification are confirmed before any remote release.
- [ ] Remote publication and plugin version release remain manual, credential-gated actions.

## Validation commands

```bash
./gradlew :viewlint-api:publishToMavenLocal
./gradlew :viewlint-core:publishToMavenLocal
./gradlew :viewlint-runtime:publishToMavenLocal
./gradlew :viewlint-analyzer:publishToMavenLocal
./gradlew :viewlint-gradle-plugin:validatePlugins
./gradlew verifyMavenCentralPublication
bash benchmarks/run_m15_release_readiness.sh
```

A green local or CI preflight demonstrates artifact construction and validation only. It does not mean a remote Maven Central release has occurred.

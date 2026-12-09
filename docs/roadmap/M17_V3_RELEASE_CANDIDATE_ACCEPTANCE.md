# M17 — ViewLint 3.0 release-candidate acceptance

## Goal

Close the remaining release-critical validation gaps after M16 and establish one reproducible, versioned release candidate. M17 does not claim universal Android compatibility or require every exploratory ecosystem proposal to ship.

## Included

- Provision a clean Android API 35 Google APIs x86_64 emulator in GitHub-hosted CI.
- Build the runtime smoke consumer against the repository's shaded plugin artifact.
- Install and launch the APK, execute the registered scenario driver, capture screenshot and UIAutomator hierarchy evidence, and run cleanup.
- Validate runtime result state, screenshot PNG signature/dimensions/SHA-256, hierarchy content, source/runtime correlation, and cleanup diagnostics.
- Retain the runtime evidence artifact for every successful acceptance run.
- Keep the self-hosted emulator action available for downstream consumer workflows.
- Correct roadmap and release documentation so merged implementation, CI acceptance, environment-specific coverage, and deferred proposals are not conflated.

## Acceptance gates

- [x] M16 clean published-plugin consumer workflow passes on JDK 17 and 21 (PR #92).
- [ ] Main static/TestKit CI passes on JDK 17 and 21.
- [ ] API 35 hosted emulator job passes from a clean runner.
- [ ] Runtime result reports exactly one expected smoke scenario as PASSED.
- [ ] Screenshot exists, is a valid PNG, has non-zero dimensions, and matches its recorded SHA-256.
- [ ] UIAutomator hierarchy contains the expected smoke label.
- [ ] Source/runtime correlation matches the checked-in resource-id anchor.
- [ ] Runtime cleanup diagnostics are empty.
- [ ] Runtime evidence artifact is uploaded and retained.
- [ ] AGP/Gradle compatibility claims match the explicit checked-in matrix.
- [ ] 3.0.0 changelog, migration guide, release notes, and release checklist are reviewed against the final candidate commit.
- [ ] Publication is performed only from the exact commit whose release gates passed.

## Explicit non-goals and limits

- The API 35 emulator smoke is a controlled integration test, not proof of broad Android API, OEM, foldable, accessibility, or real-application compatibility.
- Self-hosted emulator workflows remain optional for downstream projects; they are not required for the repository's hosted smoke gate.
- Paparazzi/Roborazzi import adapters (the closed M8 proposal) are not silently treated as implemented. They require a renewed user/problem case, artifact-format fixtures, provenance rules, and a separate scope decision. M6's own screenshot/hierarchy evidence remains supported.
- Maven Central publication of reusable libraries is independent from Gradle Plugin Portal publication of the Gradle plugin. Do not upload library artifacts unless their namespace, consumer need, signed bundle, and publisher account have been independently verified.
- A skipped, cancelled, or missing emulator job is not a pass.

## Release sequence

1. Merge M16 only after its JDK 17/21 consumer checks pass.
2. Merge M17 only after static and hosted runtime acceptance pass on the final PR head.
3. Freeze source and prepare a dedicated 3.0.0 release PR: version, changelog, migration notes, release notes, compatibility matrix, and checklist.
4. Run the complete release-candidate matrix on the exact release commit.
5. Publish the Gradle plugin to the Gradle Plugin Portal using configured publisher credentials.
6. Create and verify the annotated `v3.0.0` tag and GitHub release against the published commit.
7. Verify a fresh external consumer resolves `io.github.dev-vikas-soni.viewlint:3.0.0`.

The plugin release is not complete until the Portal publication and clean 3.0.0 consumer resolution are both verified.

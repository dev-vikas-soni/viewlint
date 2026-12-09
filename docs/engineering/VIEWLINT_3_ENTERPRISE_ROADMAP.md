# ViewLint 3.0 — Enterprise Engineering Programme

> Status: active engineering programme; M11–M15 are merged. M16 external consumer acceptance is in progress.
> Current milestone branch: `feat/m16-external-consumer-acceptance`
> Release policy: no 3.0.0 release until the acceptance gates in this document are met.

## 1. Product and engineering objective

Evolve ViewLint from a production-ready Android adaptive-UI auditor into a dependable tool for large Android repositories (including 100–1,500+ Gradle projects) without compromising the 2.0.0 consumer contract.

The objective is not to promise a universal 100% cache-hit rate or zero false positives. Those are outcomes that depend on task inputs, build topology, source patterns, and evidence quality. The engineering contract is:

- no ViewLint-owned eager filesystem traversal during Gradle configuration or task input snapshotting;
- complete and relocatable task input declarations;
- configuration-cache compatibility and deterministic task behavior;
- parallelism that is measured and bounded rather than assumed;
- syntax-aware parsing with explicit uncertainty and evidence;
- suppressions, baselines, SARIF, and IDE diagnostics that are predictable and auditable;
- compatibility claims backed by an explicit Gradle / AGP / Kotlin / JDK test matrix.

## 2. Baseline audit and corrections to the proposal

The current `main` branch is the 2.0.0 release baseline (commit `9988b4e`). The plugin implementation is concentrated in `viewlint-gradle-plugin/.../ViewlintPlugin.kt`; `ViewlintTask` is declared in that file rather than a standalone `ViewLintTask.kt`.

Observed issues and decisions:

1. **AGP integration:** variant registration already uses `pluginManager.withPlugin` and public Android Components concepts, but obtains AGP objects through a reflection adapter. This was deliberately used to avoid hard-linking AGP classes across Gradle plugin classloader scopes. Do not blindly add `compileOnly(gradle-api)` and cast to `AndroidComponentsExtension`: compile-time visibility does not prove runtime classloader identity. First isolate and contract-test the adapter. A typed adapter is acceptable only after consumer tests prove it works across supported AGP/Gradle combinations.
2. **Task input correctness precedes caching:** the current task declares source collections but its action still performs root-based discovery. Marking it `@CacheableTask` before every read is derived from declared inputs would risk stale/incorrect cache hits. First make declared file collections the sole source of analysis inputs and preserve root only as internal path context.
3. **Path sensitivity:** use `RELATIVE` for source/resource trees. Use `NONE` only for file content whose location is semantically irrelevant. The merged manifest and baseline semantics must be tested before changing their sensitivity. Never put an absolute project root into an `@Input`.
4. **Deterministic outputs:** report metadata currently contains generation time. Decide whether to remove it from cacheable output, derive it from a stable input, or explicitly accept restored timestamps. Validate byte-for-byte reproducibility before enabling caching.
5. **Worker API:** Gradle already parallelizes independent module tasks when parallel execution is enabled. Worker API is not automatically faster. Benchmark in-process analysis against bounded worker execution; use classloader/process isolation where it solves a real dependency or isolation problem.
6. **Kotlin parser:** compiler PSI/LightTree introduces Kotlin compiler version, size, startup, and classloader risks. Prototype parser accuracy and throughput in an isolated module/worker before selecting PSI, LightTree, or a smaller syntax parser. Do not add compiler artifacts to the public plugin runtime classpath.
7. **False positives:** zero false positives cannot be guaranteed across arbitrary Kotlin/Compose programs by lexical or syntax-only analysis. Findings must carry evidence/confidence; uncertain cases should be suppressed from hard failures or downgraded according to documented rule policy.
8. **Gradle Problems API:** treat as an optional, version-gated integration until the minimum supported Gradle version and API stability are established. SARIF remains the portable CI contract.

## 3. Architecture target

### 3.1 Gradle-facing layer

Split the current monolithic plugin source into focused components without changing public task names:

- `ViewlintPlugin`: plugin entry point, lifecycle wiring only.
- `ViewlintExtension`: provider-backed, backwards-compatible DSL.
- `AgpVariantAdapter`: narrow AGP boundary; reflection, if still required, lives only here.
- `ViewlintTask`: declarative task inputs/outputs and work submission.
- `ViewlintAnalysisWorkAction`: isolated analysis execution, no Project/Gradle model access.
- `ViewlintQualityGateTask`: policy evaluation over versioned analysis artifacts.
- `ViewlintProblemsReporter`: optional IDE/build diagnostics adapter.

The analysis engine remains independent of Gradle APIs. Runtime/emulator tasks remain explicitly non-cacheable because they interact with mutable external devices.

### 3.2 Data flow

```text
Gradle configuration
  └─ plugin callbacks + AGP variant adapter
       └─ lazy Providers / FileCollections
            └─ ViewlintAnalyze<Variant> (declared inputs only)
                 └─ Worker API (after benchmark + isolation proof)
                      └─ analysis engine
                           ├─ Compose frontend
                           ├─ XML/resources/manifest frontend
                           └─ semantic model + rules
                 ├─ reports (JSON / HTML / SARIF)
                 └─ versioned quality-gate input
                      └─ variant / aggregate quality gates
```

### 3.3 Compatibility rules

- Keep plugin ID, task names, FF rule IDs, report schemas, and the 2.0.0 DSL behavior compatible by default.
- Convert extension values to Gradle properties additively; retain assignment-style DSL helpers where possible and test Groovy and Kotlin DSL consumers.
- Do not add Kotlin compiler classes to the plugin's public runtime graph.
- Custom Rule SPI remains a versioned public boundary. Worker isolation must preserve ServiceLoader discovery, classpath ordering, error reporting, and deterministic cleanup.
- New findings and report fields are additive and schema-versioned.

## 4. Milestones and implementation sequence

### M11 — Gradle execution foundation

**Goal:** trustworthy configuration, input modelling, and task execution.

Work packages:

- M11-A: extract plugin registration and AGP reflection into `AgpVariantAdapter`; no behavior change.
- M11-B: migrate top-level extension values to `Property`, `ListProperty`, `SetProperty`, `DirectoryProperty`, and `RegularFileProperty`; preserve DSL compatibility.
- M11-C: replace root scans with declared source, resource, and manifest file collections. Exclude build/generated/unrelated source roots at provider wiring, not by walking the project tree in task actions.
- M11-D: add task input/output validation and relocation tests; remove absolute paths from task fingerprints. Separate baseline generation from analysis (or declare it as an explicit output) so analysis has no hidden file-writing side effect.
- M11-E: prove deterministic analysis artifacts; only then enable `@CacheableTask` for static analysis and quality-gate tasks where all outputs are deterministic.
- M11-F: prototype Worker API execution behind an internal feature switch; compare throughput, memory, cache behavior, and custom-rule classloader behavior before making it default.

Acceptance gates:

- configuration cache: first run and reused run pass for Kotlin DSL and Groovy DSL consumers;
- relocatable build cache: populate cache in checkout A and restore in checkout B with identical relative project layout; verify tasks are `FROM-CACHE` and reports/findings are identical apart from explicitly non-semantic metadata;
- no undeclared file reads in task action;
- no ViewLint-owned filesystem walk during configuration or Gradle input snapshotting;
- AGP variant source/resource/manifest wiring verified against each declared matrix entry;
- custom-rule SPI tests pass in the selected isolation mode;
- 100+ module synthetic build benchmark recorded before/after, with task count, wall time, CPU, heap, and cache hit data.

### M12 — Syntax-aware and resource-aware analysis

**Goal:** increase parser correctness and source evidence without tying ViewLint to consumer compiler internals.

Work packages:

- M12-A: adversarial Kotlin corpus: braces in normal/raw/interpolated strings, char literals, nested lambdas, comments, annotations, extension functions, multiline calls, malformed/incomplete source.
- M12-B: compare PSI, LightTree, and existing parser on accuracy, cold-start, warm throughput, memory, and dependency isolation. Select one only after results.
- M12-C: preserve exact source ranges (file, line, column, offsets) in a stable parser-neutral syntax model.
- M12-D: XML streaming parser with exact line/column and secure parser configuration (disable external entities/DTD).
- M12-E: project-wide resource index for `@dimen`, aliases, qualifiers, and resource precedence. Track unresolved/ambiguous values explicitly.
- M12-F: Material 3 Adaptive and Window APIs: `currentWindowAdaptiveInfo`, adaptive scaffolds, pane values, and configurable custom adaptive containers.
- M12-G: migrate FF008–FF010 to shared semantic facts only when the semantic model has enough evidence; keep frontend-specific facts where semantics genuinely differ.

Acceptance gates:

- parser adversarial suite passes with no boundary corruption;
- parser reports uncertainty rather than silently inventing syntax;
- exact source location tests for XML and Kotlin;
- resource qualifier and alias resolution fixtures cover default and qualified resources;
- Material 3 Adaptive positive and negative fixtures, including delegated Boolean state and unrelated flags;
- Now in Android, NewPipe, Mihon, and a representative Views project are included in repeatable regression corpus.

#### M12 implementation status — merged (PR #88)

M12 is merged into `main`. It adds exact lexical declaration coordinates for supported Compose block-body declarations, XML element line/column/offsets, a secure XML-backed dimension-resource index with alias and selected width/height qualifier resolution, resource-aware XML semantic projection, and additional Material 3 Adaptive evidence categories.

The merge closes the implementation delivery, not every long-term parser-quality research item. Measured PSI/LightTree comparison, complete Android qualifier precedence, broader Gradle variant resource-index validation, the full Now in Android/NewPipe/Mihon/Views corpus, and FF008–FF010 semantic migration remain separate engineering gates. See [M12 implementation notes](M12_SYNTAX_RESOURCE_ANALYSIS.md).

### M13 — Developer workflow and diagnostics

**Goal:** make findings actionable in editors and CI, while keeping every ignored finding reviewable.

Work packages:

- M13-A: suppression model with Kotlin `@Suppress` / file-level suppression and XML `tools:ignore`; define scope, rule-ID validation, expiry/reason metadata, and suppression reporting.
- M13-B: baseline generate/update/verify commands with stable fingerprints, variant awareness, and diff output.
- M13-C: SARIF rule metadata, source locations, partial fingerprints, help URIs, and supported fixes; GitHub annotations validated on a real PR.
- M13-D: Gradle Problems API adapter when supported, with clickable source locations and a clean fallback on older Gradle versions.
- M13-E: suppression/baseline audit report so ignored findings remain visible to maintainers.

#### M13 implementation status — single consolidated PR #89

The implementation is consolidated on `m13/developer-workflow-diagnostics` in one PR: [#89 — Developer workflow, suppressions and diagnostics](https://github.com/dev-vikas-soni/viewlint/pull/89). Code and focused TestKit/unit coverage are in place; the PR remains draft while the full CI matrix and Code Scanning upload complete.

The current PR includes Kotlin and XML source suppressions, reason/expiry and unknown/stale-rule auditing, separate suppressed-finding reporting, SHA-256 v2 baseline fingerprints with legacy compatibility, project/variant baseline diff and verification tasks, SARIF source regions, partial fingerprints, rule help links, accepted suppressions, and optional verified one-file text edits; precise finding coordinates; and an optional capability-detected Gradle Problems API adapter. JSON, HTML, and SARIF retain suppressed findings as auditable evidence while quality gates evaluate only active findings.

The PR remains draft until the following acceptance work is complete:

- end-to-end suppression scope/inheritance and metadata tests pass on the full suite;
- baseline generation, diff, verification, and Android variant task behavior pass TestKit;
- SARIF output validates against the 2.1.0 schema and is uploaded successfully to GitHub Code Scanning from a PR;
- Gradle Problems API behavior is tested on the minimum and latest supported Gradle versions, including fallback behavior;
- configuration-cache, AGP, JDK 17/21, and existing regression suites pass;
- public docs, migration notes, and examples match the final implementation.

Acceptance gates:

- suppression scope and inheritance tests;
- unknown rule IDs and stale suppressions are reported clearly;
- expired suppressions do not hide findings;
- baseline is stable across checkout paths and line shifts where the semantic fingerprint remains valid, and legacy baselines remain readable;
- SARIF validates against the supported schema and produces PR annotations;
- Problems API is tested against minimum and latest supported Gradle versions.
### M14 — Preview and runtime bridge

**Goal:** connect static analysis to visual evidence without making ordinary builds device-dependent.

Work packages:

- M14-A: generate an optional Compose preview/screenshot harness only for supported projects and explicit opt-in.
- M14-B: integrate Paparazzi/Roborazzi as evidence importers; do not duplicate their rendering engines.
- M14-C: integrate Gradle Managed Devices / GMD as an optional execution backend, retaining local ADB support.
- M14-D: correlate static findings with screenshot/hierarchy evidence and record provenance, device configuration, and tool versions.
- M14-E: keep runtime and visual tasks non-cacheable unless a future hermetic execution contract proves otherwise.

Acceptance gates:

- static `viewlint` remains emulator-free;
- runtime execution requires explicit opt-in and a declared device;
- screenshot/hierarchy artifacts include reproducibility metadata;
- cleanup is verified on success, failure, timeout, and cancellation;
- no false claim that a preview or screenshot proves full device compatibility.

### M15 — Enterprise validation and distribution

**Status: merged — PR #91.** Local Maven staging, optional signing, plugin validation, and JDK 17/21 benchmark provenance are implemented. Remote Maven Central publication of reusable libraries remains separately gated and is not required to distribute the Gradle plugin through the Plugin Portal.

**Goal:** publish defensible compatibility and scale claims.

Work packages:

- M15-A: Gradle TestKit matrix for supported Gradle / AGP / Kotlin Gradle Plugin / JDK combinations.
- M15-B: synthetic 100, 500, and 1,500-module performance fixtures; include warm/cold cache and parallel on/off runs.
- M15-C: real-project validation suite for Compose, Views, mixed, convention-plugin, included-build, and custom-rule scenarios.
- M15-D: plugin validation, configuration-cache report review, build scan diagnostics, dependency/license/security review.
- M15-E: publish versioned plugin marker/implementation artifacts to Plugin Portal; Maven Central only if a separately consumable library/API artifact is a real user requirement.
- M15-F: migration guide and compatibility table; 3.0.0 release only after all release gates pass.

Acceptance gates:

- all declared compatibility matrix jobs green;
- reproducible benchmark results checked into docs;
- no known cache correctness defect;
- no configuration-cache regressions;
- dependency graph and shaded artifact inspection clean;
- published consumer smoke test passes from a clean Gradle user home.

## 5. Cross-cutting engineering standards

### Performance

Record baseline before optimization. Report configuration time, task execution time, analysis throughput (files/sec), peak heap, worker count, cache hit rate, and total wall time. Do not optimize solely for synthetic microbenchmarks.

### Cache correctness

A cacheable task must read only declared inputs, write only declared outputs, avoid undeclared environment/clock/network inputs, and produce relocatable outputs. Baseline creation/update must be an explicit output-owning operation; analysis must not opportunistically create or mutate a baseline. A 100% cache hit rate is not a valid product promise: changed inputs, non-cacheable tasks, cache eviction, and remote-cache policy can legitimately miss.

### Parallelism

Use Gradle project/task parallelism first. Worker API is justified when profiling shows useful intra-task parallelism or when classloader/process isolation is required. Bound concurrency and avoid multiplying Gradle workers by unbounded parser threads.

### Analysis quality

Every rule must have positive, negative, uncertainty, and regression fixtures. Do not equate a syntax match with semantic proof. Rules that cannot prove a condition should emit a lower-confidence advisory or no finding, not a hard failure.

### Observability

Provide stable task outcomes, actionable logs, structured diagnostics, deterministic report schemas, and benchmark provenance. Avoid logging absolute paths into cacheable artifacts.

## 6. Delivery discipline

- Work on one milestone branch at a time; do not mix M11 infrastructure changes with the existing FF009 PR.
- Keep PRs narrow and independently reviewable (prefer one work package per PR).
- Each PR includes scope, compatibility impact, tests, benchmark evidence where relevant, and known limitations.
- Do not merge solely because code compiles. Require CI and the milestone's acceptance gate; explicitly record any environment-dependent validation that remains.
- Preserve the 2.0.0 release line. ViewLint 3.0.0 is a release target, not a version bump for unfinished infrastructure.

## 7. Initial implementation status (PR #86)

The first M11 implementation slice is intentionally conservative:

- **AGP adapter boundary:** public-API reflection and complete `onVariants` registration/model extraction live in `AgpVariantAdapter`. Task registration consumes a provider-backed `AgpVariantDescriptor`; task wiring no longer reflects over AGP objects. Unit tests exercise real AGP artifact singleton tokens, selector registration, manifest/source/APK/application-ID providers, and error handling. A full Android application/library TestKit matrix is still required.
- **Managed extension DSL:** legacy scalar assignments are backed by `Property`, `ListProperty`, `DirectoryProperty`, and `RegularFileProperty`. Compatibility setters preserve String/File/Directory/RegularFile and provider-valued configuration paths. TestKit coverage verifies the legacy DSL and custom output directory.
- **Declared input discovery:** project-wide manifest discovery filters the declared project source file collection; non-Android layout/Kotlin discovery starts from declared project files. Android layout/Kotlin discovery is scoped to AGP-selected declared directories. The task fingerprints the stable Gradle project name, not the absolute checkout directory.
- **Lazy manifest source wiring:** AGP source manifest entries are mapped through Providers instead of resolving `allManifestsProvider.get()` during plugin configuration.
- **Baseline side effects:** analysis no longer creates a missing baseline as a hidden side effect. An explicit baseline task owns the baseline output and consumes the versioned analysis artifact; Android variants receive variant-qualified baseline files.
- **Regression coverage:** TestKit cases cover undeclared nested manifests, explicit baseline generation, legacy DSL configuration, and identical analysis artifacts across different checkout roots.

Not yet complete: real AGP application/library TestKit integration, complete input/output relocation validation, deterministic report presentation, static task caching, Worker API evaluation, and the full Gradle/AGP/KGP/JDK compatibility matrix. The available successful CI run predates this implementation slice; the latest branch head must pass a fresh CI run before merge.

## 8. First execution order

1. Close the current FF009 PR independently after its CI and regression tests are reviewed.
2. M11-A: validate the extracted AGP adapter against real application and library variants.
3. M11-B: finish declared-input modelling and run relocation/configuration-cache tests.
4. M11-C: separate deterministic semantic analysis artifacts from timestamped presentation reports.
5. M11-D: enable cacheability only after deterministic output and input completeness are proven.
6. M11-E: benchmark Worker API and adopt only if it wins or is needed for isolation.

This order intentionally places correctness before caching and profiling before parallelism changes.


## 9. M11 closeout work (PR #87)

The follow-up closeout adds the following verification:

- Real AGP 8.13.2 Android library configuration-cache reuse across four build variants.
- Groovy DSL configuration-cache reuse, in addition to the existing Kotlin DSL coverage.
- Forced re-execution comparison of the versioned quality-gate semantic artifact.
- The separate quality-gate evaluation task is marked cacheable and tested for a cross-checkout FROM-CACHE restore using a shared local build cache.
- An opt-in 100-module TestKit benchmark comparing Gradle task-level execution with `--parallel` disabled and enabled; CI uploads its JSON result for JDK 17 and 21.

The benchmark deliberately measures Gradle's existing project/task parallelism before introducing Worker API complexity. Worker API adoption remains conditional on profiling evidence of a single-task bottleneck and a separately tested custom-rule isolation strategy.

**Cacheability remains deliberately disabled for the combined analysis/report task.** The current JSON/HTML/SARIF outputs include wall-clock `generatedAt` metadata. The quality-gate semantic artifact is tested for determinism and relocation, but the presentation outputs are not yet deterministic. Do not enable build-cache restoration for the combined analysis/report task until semantic analysis and timestamped report generation have separate, correctly declared task boundaries. The separate deterministic quality-gate evaluation task is cacheable and has a cross-checkout restore test.

PR #87 was merged after its latest head passed the JDK 17/21 CI matrix and produced the 100-module benchmark artifacts. The closeout evidence is recorded in the merged PR and M11 execution-foundation document.


## 10. M15 — Distribution, benchmarks, and Maven Central readiness

M15 establishes a reproducible publication rehearsal for the reusable API, core, runtime, and analyzer libraries. It adds complete Maven POM metadata, binary/source/Javadoc artifacts, optional in-memory signing, and a local staging verification task. The Gradle plugin remains published through the Gradle Plugin Portal and is independently checked with `validatePlugins`.

The M15 CI profile runs analyzer and 100-module Gradle-scale benchmarks on JDK 17 and 21 and uploads the benchmark reports with commit and environment provenance. These measurements are tied to the exact benchmark harness and runner; they are not universal throughput or production-accuracy guarantees.

Remote Maven Central publication remains intentionally gated until namespace ownership, publisher verification, credentials, signing-key custody, and a separately reviewed release workflow are confirmed. M15 staging and CI do not upload artifacts to a remote repository. See [M15 distribution and release readiness](../roadmap/M15_DISTRIBUTION_AND_RELEASE_READINESS.md).


## 11. M16 — External consumer acceptance

M16 adds a standalone Gradle consumer that resolves the published 2.0.0 plugin marker
from the Gradle Plugin Portal with a fresh Gradle user home. It applies the plugin
without TestKit, composite builds, local Maven staging, or repository module
dependencies; runs report-only analysis over representative manifest, XML, and Kotlin
inputs; and validates JSON, HTML, and SARIF output.

The CI matrix runs on JDK 17 and 21 and retains the generated reports. This is a
published-artifact smoke test for the generic Gradle project path. It does not replace
the explicit AGP/Gradle TestKit compatibility points, Android APK builds, or
developer-controlled emulator acceptance. Runtime jobs that are skipped or lack an
online emulator remain unvalidated, not passed.

See [M16 external consumer acceptance](../roadmap/M16_EXTERNAL_CONSUMER_ACCEPTANCE.md)
and [the standalone consumer sample](../../samples/consumer-smoke/README.md).


## 11. M16 closeout — external consumer acceptance

**Merged — PR #92.** A standalone consumer resolves the published 2.0.0 plugin from a fresh Gradle user home and runs `viewlintReport`. JSON, HTML, and SARIF outputs are validated on JDK 17 and JDK 21, with report artifacts retained. This proves the generic Gradle consumer path only; it does not substitute for Android variant integration or emulator-backed runtime acceptance.

## 12. M17 — 3.0 release-candidate acceptance

**In progress — `feat/m17-v3-release-candidate`.** The release-candidate work provisions an API 35 Google APIs emulator in hosted CI and validates the runtime smoke scenario, screenshot SHA-256, UIAutomator hierarchy, source/runtime correlation, cleanup diagnostics, and evidence artifact retention. The exact release gates and boundaries are tracked in [M17 acceptance](../roadmap/M17_V3_RELEASE_CANDIDATE_ACCEPTANCE.md).

The Paparazzi/Roborazzi import proposal (M8) remains deferred and is not part of 3.0.0 scope unless a separately approved implementation proposal is created. The native M6 ADB screenshot and hierarchy workflow remains the supported visual-evidence path.

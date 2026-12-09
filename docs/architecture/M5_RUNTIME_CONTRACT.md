# M5-A — Runtime execution contract

M5 implementation is merged to main. This document records the runtime execution contract and the implementation that realizes it. The contract preserves the static-analysis path while adding explicitly requested local-emulator execution.

## Scope

The M5-A contract defines execution lifecycle states and legal transitions, target capability semantics, the scenario-driver boundary, timeout and cancellation behavior, observations, logs, and terminal outcomes. Later M5 work implements the local adapter, app session, scenario engine, and Gradle task integration.

Those later implementation stages are now present in the main-branch runtime module and Gradle plugin. Screenshot/hierarchy evidence and pixel comparison are documented in M6.

## Dependency and module rule

The runtime contract must remain independent of Gradle, AGP, Android SDK classes, ADB process APIs, emulator implementations, and screenshot libraries. It consumes a runtime-neutral scenario descriptor projected from M4's selected scenario. The projection preserves the M4 scenario ID, environment dimensions, tags, description, and selection reasons; it must not rerun risk selection or reinterpret planner semantics.

The static core does not depend on the runtime module. Runtime tasks are explicitly requested and are not wired to check or assemble.

## Execution lifecycle

| State | Meaning | Terminal |
| --- | --- | --- |
| QUEUED | Accepted for execution but not started | No |
| PREPARING | Runtime target and app session are being prepared | No |
| RUNNING | A scenario driver is executing | No |
| PASSED | Driver completed and declared assertions passed | Yes |
| FAILED | Driver or runtime operation failed | Yes |
| SKIPPED | Execution was deliberately not attempted, with a reason | Yes |
| TIMED_OUT | A configured deadline elapsed | Yes |
| CANCELLED | Cancellation was requested and acknowledged | Yes |
| UNSUPPORTED | Required target capability or driver support is absent | Yes |

Allowed transitions:

- QUEUED -> PREPARING, SKIPPED, TIMED_OUT, CANCELLED, or UNSUPPORTED
- PREPARING -> RUNNING, FAILED, SKIPPED, TIMED_OUT, CANCELLED, or UNSUPPORTED
- RUNNING -> PASSED, FAILED, TIMED_OUT, or CANCELLED

Terminal states cannot transition. A timeout or cancellation must not later be rewritten as FAILED merely because cleanup also failed; retain cleanup failures as secondary diagnostics. Invalid transitions are programming errors and must be rejected.

## Runtime target capabilities

Capabilities describe what a selected target can actually do, not what a device model is expected to support. Unknown values remain unknown; they must not be treated as false or replaced with defaults.

Represent API level and build fingerprint when available; logical display width/height in dp and density; current orientation; font-scale override support; multi-window/resizable-window support; display-feature and fold/posture support, including whether current posture is known; locale and layout-direction override support; and theme override support.

Capabilities that may be unavailable use tri-state semantics: supported, unsupported, or unknown. Numeric/environment values are nullable when not observed. The adapter probes and validates values. The planner's requested environment and target's observed capabilities remain separately available for reporting.

## Scenario driver boundary

A driver is developer-authored and explicit. There is no automatic UI crawling or inferred navigation.

A driver declares a stable ID, supported scenario tags or requirements, and an execution method. The runtime engine supplies an immutable execution context containing the scenario descriptor, observed target capabilities, a monotonic deadline, cancellation signal, and observation/log sinks.

Driver support is evaluated before execution and returns SUPPORTED, with an optional explanation, or UNSUPPORTED, with a stable reason code and explanation.

The driver returns a structured outcome rather than throwing for expected test failures. Unexpected exceptions are converted by the engine to FAILED with a diagnostic. Drivers do not own device discovery, app installation, app cleanup, or Gradle task state.

## Timeouts

Timeouts are explicit and bounded: an overall run timeout, a per-scenario timeout, and an optional per-driver operation timeout.

Deadlines use a monotonic clock, not wall-clock time. The effective scenario deadline is the earliest applicable deadline. Timeout is a terminal TIMED_OUT outcome. The engine requests cancellation when a deadline expires and proceeds to cleanup; it must not wait indefinitely for an uncooperative driver. Cleanup has its own bounded timeout and reports incomplete cleanup independently.

Invalid, zero, negative, or overflowing timeout values are rejected during configuration validation, not silently normalized.

## Cancellation

Cancellation is cooperative and observable through the execution context. The engine checks cancellation before preparation, before each scenario, and after driver completion. A cancellation request before a scenario starts yields CANCELLED; a request during execution signals the driver and produces CANCELLED once acknowledged or once the bounded cancellation grace period expires.

Cancellation is not a test failure. Cleanup is still attempted after cancellation, within its own deadline.

## Observations and logs

Observations are structured, timestamped records with a stable type, source, and payload. The initial contract supports driver-defined assertions/checkpoints and runtime lifecycle events. It does not define screenshot or hierarchy evidence; those are M6.

Logs retain level, message, source, and timestamp. Sensitive values such as environment secrets, signing credentials, and user data must not be emitted by default. The runtime engine preserves the distinction between driver output and adapter diagnostics.

## Result model

Each scenario result records scenario ID and requested environment; observed target capabilities reference/snapshot; selected driver ID, if any; start/end instants and elapsed duration; terminal execution state; stable outcome/reason code and human-readable message; structured observations and bounded logs; primary failure plus secondary cleanup/cancellation diagnostics.

The run result records a stable run ID, variant/artifact identity when later supplied by M5-D, tool/runtime versions, aggregate state, ordered scenario results, and summary counts. Aggregate state must not hide individual outcomes: report passed, failed, skipped, timed out, cancelled, and unsupported counts independently. A run is successful only when every required scenario is PASSED; skipped/unsupported scenarios are never silently counted as passed.

## Determinism and safety

- Preserve M4's selected scenario order unless an explicit execution-order policy is supplied.
- Never execute a scenario without an explicit driver.
- Never install or clear app data as an implicit side effect of scenario execution; install/data policy is a separate M5-D decision.
- Keep logs and result ordering deterministic where timestamps are not semantically required.
- Bound log/observation volume and record truncation.
- Do not claim runtime coverage from queued, selected, skipped, or unsupported outcomes.

## M5-A acceptance criteria

- Lifecycle transitions and terminal-state behavior have exhaustive unit tests.
- Capability tri-state and unknown-value behavior have tests.
- Driver support and structured outcome contracts have tests.
- Deadline calculation, invalid timeout rejection, timeout, and cancellation races have deterministic tests using an injectable monotonic clock.
- Result aggregation preserves every terminal category and cannot count skipped/unsupported as passed.
- Runtime contract compilation does not require Gradle, AGP, Android SDK, ADB, emulator, or screenshot dependencies.
- Static analysis tests and tasks remain unchanged and do not resolve runtime tooling.


## M5 implementation record (merged to main)

The M5-A through M5-F implementation was merged. This status records implementation presence; it does not claim developer-emulator acceptance. The remaining end-to-end acceptance run must validate local emulator discovery, APK installation, launch, driver execution, result reporting, and cleanup.

The implementation was delivered in six work packages: M5-A contract/tests; M5-B module boundary; M5-C emulator adapter; M5-D install/launch/cleanup; M5-E scenario execution; and M5-F Gradle integration.

### M5-B — Runtime module

The `viewlint-runtime` JVM module owns runtime contracts and adapters and depends on `viewlint-core` only for M4 scenario input types. The static core does not depend on the runtime module. Runtime execution uses JDK process APIs; no Android SDK or ADB library is added as a build dependency.

### M5-C — Local emulator adapter

`LocalEmulatorAdapter` invokes ADB with argument lists (never a shell command string), accepts only serials matching `emulator-[0-9]+`, filters for the `device` state, sorts discovery deterministically, and probes API level, build fingerprint, display size and density. Failed ADB commands remain errors; unobserved capability values remain UNKNOWN.

### M5-D — Install, launch and cleanup

The APK session validates the artifact and application ID, installs with `adb install -r`, launches an explicit component or the package's launcher activity, and always attempts `am force-stop` during cleanup. Uninstall is disabled by default and is only performed when explicitly configured. App data is never cleared implicitly. Cleanup diagnostics are retained separately from the primary failure.

### M5-E — Scenario execution

The engine accepts the ordered selected descriptors from M4, checks explicit driver support, applies run/scenario deadlines, supports cooperative cancellation, records observations and logs, and returns per-scenario plus aggregate outcomes. It does not call the M4 planner, crawl UI navigation, infer interactions, or collect screenshots.

### M5-F — Gradle integration

- `viewlintRuntime` aggregates configured Android application variant runtime tasks and supports an explicitly configured project-level APK.
- `viewlintRuntime<Variant>` resolves the AGP APK artifact directory and requires an unambiguous single APK output.
- `viewlintVerify` explicitly combines static analysis and runtime verification.
- No runtime task is attached to `check` or `assemble`.
- Configure `viewlintRuntimeConfig` with `scenarioPlanFile` (the selected M4 plan JSON), `emulatorSerial`, and, for a non-AGP project, `apkFile` and `applicationId`. Runtime drivers are supplied through the `viewlintRuntimeDrivers` configuration as `ScenarioDriver` ServiceLoader providers.
- The M4 plan file must contain the planner's original `selected` list. Each entry has a `scenario` object plus its `score` and `reasons`; ViewLint preserves this order and metadata rather than planning again.

The repository's M17 release-candidate workflow provisions an API 35 emulator and validates install/launch/scenario execution, result reporting, screenshot/hierarchy evidence, source correlation, and cleanup. Additional API levels, physical devices, and downstream consumer environments remain separate validation. M6 adds optional screenshot and hierarchy capture through the scenario completion callback; see [M6 visual verification](M6_VISUAL_VERIFICATION.md).

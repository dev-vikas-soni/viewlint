# M14 — Runtime workflow ergonomics and evidence diagnostics

M14 improves developer-authored runtime verification without changing the M4 planner contract, the M5 execution state machine, or the opt-in nature of emulator tasks.

## Goals

1. Reduce Kotlin scenario-driver boilerplate while preserving the existing ScenarioDriver SPI.
2. Make driver checkpoints, assertions, and logs appear in the structured runtime result.
3. Explain why runtime evidence is incomplete or difficult to interpret.
4. Keep execution outcomes separate from evidence quality.
5. Keep emulator use explicit; no runtime task is attached to check or assemble.

## Kotlin driver API

The scenarioDriver factory creates an ordinary ScenarioDriver and preserves ServiceLoader registration:

~~~kotlin
import com.viewlint.core.runtime.*

val homeDriver = scenarioDriver(
    id = "sample.home",
    support = { scenario, _ ->
        if ("HOME" in scenario.tags) DriverSupport.supported()
        else DriverSupport.unsupported("SCENARIO_TAG_NOT_SUPPORTED")
    }
) { context ->
    context.checkpoint("navigation-started", mapOf("route" to "home"))
    val titleVisible = waitForHomeTitle(context.deadline)
    context.recordAssertion(
        name = "home-title-visible",
        passed = titleVisible,
        message = "Expected the home title to be visible"
    )
    if (titleVisible) DriverOutcome(OutcomeStatus.PASSED)
    else DriverOutcome(OutcomeStatus.FAILED, "HOME_TITLE_MISSING", "Home title was not visible")
}
~~~

Context helpers are evidence-only:

- checkpoint(name, payload) records a CHECKPOINT observation.
- recordAssertion(name, passed, message, payload) records an ASSERTION and emits an ERROR driver log for a failed assertion with a message.
- log(level, message) records a driver-originated log.

They do not throw, stop execution, or choose the terminal scenario state. The driver owns assertion policy and returns a structured DriverOutcome. Existing hand-written ScenarioDriver implementations remain source-compatible.

## Evidence diagnostics

When visual evidence is enabled, each visualEvidence entry includes diagnostics. Each diagnostic contains a stable code, severity (INFO/WARNING/ERROR), message, and remediation.

Current classifications cover empty UIAutomator hierarchy captures, missing screenshot baselines, screenshot dimension mismatches and pixel differences, and unmatched, ambiguous, or medium-confidence source/runtime correlations.

Scenario entries also include diagnostics for FAILED, TIMED_OUT, CANCELLED, and UNSUPPORTED outcomes. The original state, reason code, primary failure, observations, logs, and cleanup diagnostics remain authoritative.

## Interpretation rules

- A missing baseline is informational; it is not a visual pass.
- A screenshot difference is a review signal, not proof of a product defect.
- An empty hierarchy is a warning because capture may be unsupported or the app may not have reached its expected screen.
- Source/runtime correlation is evidence linkage, not proof of causal ownership.
- Ambiguous and unmatched correlations remain visible and are never upgraded to confident matches.
- Runtime scenario state is computed independently from evidence diagnostics.

## Validation

M14 adds unit coverage for the driver factory, context evidence helpers, blank-ID rejection, diagnostic classification, and quiet behavior for complete/matching evidence. Existing runtime engine, screenshot comparison, hierarchy parsing, source correlation, Gradle task opt-in, and M4 plan-order tests remain regression gates.

Run:

~~~bash
./gradlew :viewlint-runtime:test :viewlint-gradle-plugin:test
~~~

Emulator-backed validation remains a separate acceptance step on a developer-controlled Android emulator. A green JVM test suite does not claim end-to-end emulator acceptance.

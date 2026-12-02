# Quality gates

ViewLint can fail a Gradle task when findings exceed configured thresholds. By default, `failOn = "NEVER"` and the nested quality gate is disabled, so analysis does not fail the build.

## Legacy severity threshold

```kotlin
viewlint {
    failOn = "WARNING" // NEVER, ERROR, WARNING, NEW
}
```

- `NEVER`: do not fail based on finding severity.
- `ERROR`: fail if an ERROR finding exists.
- `WARNING`: fail if a WARNING or ERROR finding exists.
- `NEW`: fail when new findings are detected relative to an existing baseline.

## Priority and score thresholds

```kotlin
viewlint {
    qualityGate {
        enabled.set(true)
        maxCriticalFindings.set(0)
        maxHighFindings.set(3)
        maxMediumFindings.set(Int.MAX_VALUE)
        maxLowFindings.set(Int.MAX_VALUE)
        minimumScore.set(80)
        failOnNewFindings.set(true)
        failOnSeverity.set("NEVER")
        rulePolicies.put("FF007", 5)
    }
}
```

Priority limits, minimum score, baseline regression policy, severity threshold, and per-rule maximums can be combined. Use conservative thresholds initially and inspect the report before enforcing them in CI.

## Android variant aggregation

Android projects evaluate gates per variant using that variant's own report and baseline. The aggregate task does not fail on the first failing variant. It waits until variant analyses have generated reports and gate outcomes, then emits one deterministic failure summary with failing variant names sorted alphabetically.

Reports for all analyzed variants remain available even when one or more variants fail. A baseline or gate result from one variant cannot mask or contaminate another variant's result.

Non-Android projects retain direct task-level quality-gate failure behavior. The adaptive UI score is derived from static findings; it is not a runtime correctness or device-coverage metric.

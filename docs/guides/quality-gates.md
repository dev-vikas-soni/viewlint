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

Priority limits, minimum score, baseline regression policy, severity threshold, and per-rule maximums can be combined. Use conservative thresholds initially and inspect the generated report before enforcing them in CI.

The score is derived from static findings. It is not a runtime UI correctness metric.

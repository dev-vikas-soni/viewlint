# Baselines

Baselines let a team adopt ViewLint without immediately treating every existing finding as a new regression.

## Configure

```kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
```

## First run

If the configured baseline path does not exist, ViewLint writes the current findings to that path. Ensure the parent directory exists if your build setup requires it, then review and commit the generated baseline.

## Later runs

When the file exists, ViewLint compares current findings with the stored signatures. The report summarizes unchanged, new, and resolved findings. With `failOn = "NEW"`, the quality gate rejects newly introduced findings when a baseline comparison is available.

## Updating

Update a baseline intentionally after reviewing the changes. Do not regenerate it automatically on every CI run; doing so would erase the distinction between accepted debt and regressions.

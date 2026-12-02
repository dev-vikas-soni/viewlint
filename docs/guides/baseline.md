# Baselines

Baselines let a team adopt ViewLint without immediately treating every existing finding as a new regression.

## Configure

For non-Android projects, or as the base path from which Android variant paths are derived:

```kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
```

## First run

If the configured baseline path does not exist, ViewLint writes the current findings to that path. Review and commit the generated baseline.

For Android projects, each variant uses a variant-suffixed baseline path derived from the configured base path. For example, with `config/viewlint-baseline.txt`, variants named `demoDebug` and `prodRelease` use:
- `config/viewlint-baseline-demoDebug.txt`
- `config/viewlint-baseline-prodRelease.txt`

The suffix is the AGP variant name. One variant's baseline is never used for another variant.

## Later runs

When a baseline exists, ViewLint compares current findings with stored signatures. Reports summarize unchanged, new, and resolved findings. With `failOn = "NEW"`, the gate rejects newly introduced findings when a baseline comparison is available.

Each Android variant writes its own report and evaluates its own baseline/gate outcome. The aggregate task waits for variant outcomes before reporting a combined failure, so reports remain available for diagnosis.

## Updating

Update a baseline intentionally after reviewing changes. Do not regenerate it automatically on every CI run. Commit each variant baseline separately when accepted findings legitimately differ by variant.

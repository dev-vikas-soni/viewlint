# Baselines

Baselines let a team adopt ViewLint without immediately treating every existing finding as a new regression. A baseline is an explicit, reviewable file; analysis never creates or mutates it implicitly.

## Configure

For non-Android projects, or as the base path from which Android variant paths are derived:

```kotlin
viewlint {
    baselineFile = file("config/viewlint-baseline.txt")
    failOn = "NEW"
}
```

## Generate or update

Run:

```bash
./gradlew viewlintBaseline
```

This runs analysis and explicitly writes the configured baseline. Review the diff and commit the baseline only after accepting the findings.

For a non-Android project, `viewlintGenerateBaseline` is also available as the explicit generation task. For Android projects, use the `viewlintBaseline` lifecycle task; it generates a separate baseline for every configured variant.

Each Android variant uses a variant-suffixed path derived from the configured base path. For example, with `config/viewlint-baseline.txt`, variants named `demoDebug` and `prodRelease` use:

- `config/viewlint-baseline-demoDebug.txt`
- `config/viewlint-baseline-prodRelease.txt`

One variant's baseline is never used for another variant.

## Review baseline changes

Run:

```bash
./gradlew viewlintBaselineDiff
```

The diff reports unchanged, new, and resolved findings, including the source location and rule ID for new findings. Android projects report each variant independently.

To make CI fail when a new finding is introduced:

```bash
./gradlew viewlintVerifyBaseline
```

The verification task fails when the baseline is missing or new findings remain. It never rewrites the baseline.

## Fingerprints and migration

New baselines use the version 2 format with SHA-256 fingerprints over the rule ID, normalized project-relative path, and normalized evidence. Line and column numbers are deliberately excluded, so moving a finding without changing its semantic evidence does not create a new regression. Checkout-specific absolute paths and evidence-only whitespace changes do not affect the fingerprint.

Legacy text baselines remain readable and continue matching their original signatures. The next explicit generation writes the version 2 format. Review that generated diff before committing it.

## CI guidance

- Commit baseline files alongside the source change that intentionally accepts existing findings.
- Use `viewlintBaselineDiff` during review to understand newly introduced and resolved findings.
- Use `viewlintVerifyBaseline` as a separate CI gate when the team wants strict no-new-findings behavior.
- Do not regenerate baselines automatically on every CI run.
- Keep Android variant baselines separate and review each variant's changes independently.

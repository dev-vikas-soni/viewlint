# Platform context

ViewLint models a small set of platform metadata used by manifest rules. The public `PlatformContext` contains target SDK, compile SDK, game-category, and compatibility opt-out values, each with resolution metadata.

## Large-screen behavior modeled

For the orientation, aspect-ratio, and resizability rules, the platform context evaluates whether Android's large-screen compatibility behavior is expected to ignore the relevant restriction on displays with smallest width at least 600dp.

The current implementation uses target SDK, game category, and the compatibility opt-out value. API 36 behavior is conditional on the opt-out; API 37+ is treated as having no temporary opt-out. If required metadata is unresolved, the analyzer cannot make a fully qualified platform claim.

## Important boundaries

- This is rule-level platform interpretation, not device detection.
- ViewLint does not know the actual window size or current device configuration during analysis.
- The 600dp condition is modeled as a platform rule condition; it is not measured from a running app.
- Source manifest parsing may not represent the final merged manifest or every product flavor.
- Platform behavior evolves. Consult the linked Android platform documentation in each relevant rule before relying on a diagnostic.

See [FF001](../rules/FF001.md), [FF002](../rules/FF002.md), and [FF011](../rules/FF011.md).

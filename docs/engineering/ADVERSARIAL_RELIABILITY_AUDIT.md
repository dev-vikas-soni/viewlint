# Historical analyzer reliability notes

This file preserves historical design observations from earlier ViewLint development. Its version-specific metrics and implementation descriptions are not a current release specification.

For ViewLint 1.1.1 behavior, use:
- [Compose analysis](../architecture/COMPOSE_ANALYSIS.md)
- [Built-in rule catalog](../rules/README.md)
- [Benchmark methodology](benchmark-methodology.md)
- [Compatibility notes](compatibility.md)

All analyzer heuristics are static and may produce false positives or false negatives. Synthetic fixtures protect known behavior but do not establish production-wide accuracy.

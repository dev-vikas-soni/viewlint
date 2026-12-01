# Built-in rule registry

The analyzer registers FF001–FF011. The rules are grouped as follows:

- Manifest: FF001 orientation, FF002 aspect ratio, FF011 resizability.
- XML layout: FF003 fixed root width, FF004 large fixed inner dimensions, FF005 missing qualified variants, FF006 absolute positioning.
- Compose source: FF007 fixed dimensions, FF008 restrictive required size, FF009 missing recognized adaptive handling, FF010 combined restrictive modifier chain.

See the [rule catalog](../rules/README.md) for current summaries and dedicated pages. Rule registration does not imply runtime UI verification; all built-in rules in 1.1.1 are static source analysis.

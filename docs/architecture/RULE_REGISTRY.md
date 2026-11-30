# Rule Registry & Execution

ViewLint registers built-in rules FF001 through FF011 alongside custom rules loaded via Java `ServiceLoader`.
- **Manifest Rules**: FF001 (orientation), FF002 (aspect ratio), FF011 (resizability).
- **XML Layout Rules**: FF003 (root width), FF004 (large inner dimensions), FF005 (complex layout adaptive variants), FF006 (absolute positioning).
- **Compose Rules**: FF007 (hardcoded dimensions), FF008 (required size), FF009 (missing adaptive handling), FF010 (restrictive modifier combinations).

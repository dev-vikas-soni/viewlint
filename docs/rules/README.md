# Built-in rule catalog

ViewLint 1.1.1 ships eleven built-in static rules across manifests, XML layouts, and Jetpack Compose source.

| ID | Rule | Area | Default severity |
|---|---|---|---|
| [FF001](FF001.md) | Activity orientation is restricted | Manifest | WARNING / INFO depending on platform context |
| [FF002](FF002.md) | Activity aspect ratio is restricted | Manifest | WARNING / INFO depending on platform context |
| [FF003](FF003.md) | Root layout has fixed width | XML | WARNING |
| [FF004](FF004.md) | Fixed large inner dimensions | XML | INFO |
| [FF005](FF005.md) | Complex layout lacks adaptive variants | XML | INFO |
| [FF006](FF006.md) | AbsoluteLayout or absolute coordinates | XML | WARNING |
| [FF007](FF007.md) | Composable uses hardcoded dimensions | Compose | WARNING |
| [FF008](FF008.md) | Composable uses restrictive required size | Compose | WARNING / INFO |
| [FF009](FF009.md) | Missing adaptive layout handling | Compose | INFO |
| [FF010](FF010.md) | Restrictive modifier chain combination | Compose | WARNING |
| [FF011](FF011.md) | Activity window resizability is disabled | Manifest | WARNING / INFO depending on platform context |

Severity and confidence are rule outputs. Priority is derived from those values and is used by the report and quality-gate score model.

## Reading a finding

A finding indicates that a source pattern matched a rule's detection logic. Review the source context, platform assumptions, confidence, and known limitations before treating it as a defect. Static analysis cannot establish actual runtime clipping or device behavior.

## Rule authoring

New built-in rules should have stable IDs, clear platform conditions, positive and negative fixtures, boundary tests, remediation guidance, and documented false-positive limitations.

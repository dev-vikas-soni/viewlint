# Platform Context & Intelligence

`PlatformContext` models operating system behavior overrides across Android platform versions:
- **API 35 or lower**: Strict enforcement of manifest orientation, aspect ratio, and resizability restrictions.
- **Android 16 (API 36)**: On displays with smallest width $\ge 600\text{dp}$, orientation, aspect ratio, and resizability restrictions are ignored by the OS unless opted out via `PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY` or for games (`android:appCategory="game"`).
- **Android 17 (API 37)**: Permanent platform disregard of orientation and resizability restrictions on large displays ($sw \ge 600\text{dp}$), with developer opt-out attributes removed by the platform.

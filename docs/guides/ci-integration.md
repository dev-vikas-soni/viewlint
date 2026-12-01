# CI integration

ViewLint can run as a normal Gradle verification task in CI. The plugin does not require an emulator or external service.

## GitHub Actions example

```yaml
name: ViewLint
on:
  pull_request:
  push:
    branches: [ main ]

jobs:
  adaptive-ui-analysis:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - name: Run ViewLint
        run: ./gradlew viewlint
      - name: Upload SARIF
        if: always()
        uses: github/codeql-action/upload-sarif@v3
        with:
          sarif_file: build/reports/viewlint/viewlint-report.sarif
```

To make ViewLint part of the normal verification lifecycle, keep `runOnCheck = true` and run `./gradlew check`.

Configure the desired SARIF output in `reportFormats`. If SARIF is not selected, the upload step will not find a report. Configure an appropriate `failOn` or nested `qualityGate` policy if findings should fail the job.

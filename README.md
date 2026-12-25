# Found Footage

An original native Android camera and non-destructive Studio for believable personal found footage. The project emphasizes authentic camera behavior, horror through ordinary liminal spaces, and a professional archival instrument aesthetic.

**Current state:** product specification and implementation plan approved, repository foundation and reference documentation prepared. Task 1 adds a development shell. Physical feasibility, calibration and final visual approval are pending. See [development progress](docs/development-progress.md).

## Start here

- [AGENTS.md](AGENTS.md) — standing instructions and quality gates for Codex.
- [Master development prompt](MASTER-DEVELOPMENT-PROMPT.md) — paste into the first Codex Cloud task after importing the repository.
- [Codex Cloud handoff guide](docs/codex-cloud-handoff.md) — import, configure, resume.
- [Approved design specification, revision 1.1](docs/superpowers/specs/2026-12-25-found-footage-design.md).
- [Approved implementation plan](docs/superpowers/plans/2026-12-25-found-footage-implementation.md) — 24 tasks and 127 checklist steps.
- [Creative direction](docs/creative-direction.md) and [decision log](docs/decision-log.md) — intent, decisions and explicit boundaries.
- [Reference calibration](qa/reference/README.md), [capture targets](qa/fixtures/chart-spec.md) — preparatory, not calibrated footage.
- [Toolchain preflight](docs/adr/001-toolchain.md) — last scratch sandbox observations; recheck in actual Cloud environment.

## Architecture at a glance

```
app → capture + media + projects + presets + render-core + render-gl
capture → render-core
render-gl → render-core
media → render-core + render-gl
projects → render-core + presets
presets → render-core
```

These modules establish dependency boundaries. The libraries have no production functionality yet. Camera profiles are evaluated against real physical recording references before production claims. Source media and rendered derivatives never overwrite each other.

Do not add secrets, private footage, licensed references without rights, binaries, SDK caches or signing keys to Git. Build on a development branch, preserve the approved design and document evidence as tasks execute. No public release is authorized.

## Task 1 development

Use JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and platform-tools. Set JAVA_HOME and ANDROID_HOME to their installation roots. In the prepared Cloud workspace run `source /workspace/scratch/activate` in each new Bash session. Run from the repository root.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew :app:assembleDebugAndroidTest
adb devices
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.BootstrapTest
```

The debug APK at `app/build/outputs/apk/debug/app-debug.apk` opens a single heading, “Engineering preview”. The connected test requires an authorized API 29 or newer Android target. The JVM tests inspect the source manifest. Inspect the packaged permissions separately because dependencies contribute to the merged manifest.

Build downloads use Gradle distributions, Google Maven and Maven Central. For intentional dependency upgrades review the official compatibility notes, regenerate locks and SHA-256 metadata with `./gradlew assembleDebug testDebugUnitTest lintDebug :app:assembleDebugAndroidTest --write-locks --write-verification-metadata sha256`, inspect changes against trusted sources and repeat the checks without write flags.

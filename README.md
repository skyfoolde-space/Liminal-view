# Found Footage

An original native Android camera and non-destructive Studio for believable personal found footage. The project emphasizes authentic camera behavior, horror through ordinary liminal spaces, and a professional archival instrument aesthetic.

**Session 01 engineering build** · D20 allows implementation before physical qualification. CameraX capture, shared GLES processing, experimental looks, Studio, Archive and MediaStore export are integrated. Hardware and visual qualification remain open. See the latest entry in [development progress](docs/development-progress.md).

## Use the personal build

1. Install the debug APK on Android 10 or newer with OpenGL ES 3. The primary test phone is a Pixel 10. Allow camera access for recording, or choose **Import media** to work with an existing clip. The microphone starts off.
2. Choose **Photo** or **Video**, then **Looks** for equipment, scenes, atmosphere and wear. **Adjust** controls texture, grade, wear, optional graphics and sound. Tap the preview to meter or focus when supported. Hold to lock on supported hardware.
3. Capture with the center button. Stop video with the same button. Studio opens the private clean source. Use **Compare**, **Trim & crop**, **Undo** or **Redo**, then **Export**. Keep the screen open during export. **Defer** keeps the source and edit for a fresh export from **Archive**.
4. Find published JPEG or H.264 copies in the device gallery under Found Footage. **Archive** keeps the edit and previous exports. Use its item menu to view or share a specific copy. Back up important exports before uninstalling. Uninstalling removes private projects, sources and saved looks.

Supported imports are SDR AVC MP4 with AAC or silent audio, up to 1080p, 60 fps, 10 minutes and 2 GiB, or JPEG and PNG stills up to 24 MP. All eight camera profiles are experimental. Source retention starts on. An imported file is copied and never edited in place.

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

The app connects independently testable camera, render, catalog and storage modules. The same frozen edit drives preview and derivative processing. The media module accepts a renderer factory so it can be tested independently of Android GPU behavior.

Do not add secrets, private footage, licensed references without rights, binaries, SDK caches or signing keys to Git. Build on a development branch, preserve the approved design and document evidence as tasks execute. No public release is authorized.

## Development

Use JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and platform-tools. Set JAVA_HOME and ANDROID_HOME to their installation roots. In the prepared Cloud workspace run `source /workspace/scratch/activate` in each new Bash session. Run from the repository root.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew :app:assembleDebugAndroidTest
adb devices
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.BootstrapTest
```

The personal build is `app/build/outputs/apk/debug/app-debug.apk`. Host UI tests use Robolectric API 35. Set `FOOTAGE_QA_DIR` to an absolute folder and run `./gradlew :app:testDebugUnitTest --rerun` to save the permission and Archive screens. On Linux with Mesa and NumPy, `python3 qa/gl/check_shaders.py` renders synthetic chart checks in an offscreen GLES context. Connected tests require an authorized Android device. See the progress log for the distinction between compiled device tests and executed host checks. The JVM tests inspect the source manifest. Inspect the packaged permissions separately because dependencies contribute to the merged manifest.

Build downloads use Gradle distributions, Google Maven and Maven Central. For intentional dependency upgrades review the official compatibility notes, regenerate locks and SHA-256 metadata with `./gradlew assembleDebug testDebugUnitTest lintDebug :app:assembleDebugAndroidTest --write-locks --write-verification-metadata sha256`, inspect changes against trusted sources and repeat the checks without write flags.

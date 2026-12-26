# Found Footage — Development progress

**Latest checkpoint · 2026-12-26** · [Session 01 engineering APK](#session-01-engineering-apk) is the current status. Earlier entries describe previous builds. D20 is approved. Pixel 10 qualification and final visual approval remain open.

## Historical milestone · 2026-12-25

- Product design specification v1.1 approved (visual direction only; final visual design pending).
- Engineering plan approved; owner authorized development.
- Prior scratch sandbox Git branch: `development/foundation`.
- Prior source commits: `2fded06` approved design and plan; `936d85c` sandbox toolchain/device preflight; `ad948c4` Astra 6.3 reference calibration documentation.
- Current handoff adds standing instructions, creative memory, decision log, master prompt and Cloud import procedure.
- **No Android project modules, Kotlin production code, Gradle wrapper, APK, compile or real-device test exist yet.**
- Spec and plan are authoritative; do not start over or invent completed work.

## Historical task status

| Range | State | Evidence / next action |
|---|---|---|
| 1 | OPEN; prior preflight only | Inspect actual Codex Cloud environment, obtain official stable tools, implement and test minimal engineering shell per Task 1. No prior verified Android build. |
| 2 | BLOCKED pending real Pixel 10 | Gate F needs actual device capture, preview/render geometry, codec timing and performance. Not emulator-substitutable. |
| 3–12 | NOT STARTED | Production tasks depend on Task 2 according to approved current sequence. Do not bypass. |
| 13 | PARTIAL, docs only | `qa/reference/manifest.json` valid JSON, eight experimental profiles, 24 missing required scene slots, zero authorized reference clips. Dossier, rubric, README and chart specification exist. No gate code, test or reviewer scores. |
| 14–15 | NOT STARTED | Reference calibration and recipe/audio/overlay production depend on earlier gates. |
| 16–18 | NOT STARTED | Studio and export workflow not built. |
| 19–20 | NOT STARTED; final concept pending | Visual research and original concepts according to plan's dependency order. Direction approved, final UI not. |
| 21 | BLOCKED pending final owner visual approval plus Studio | Must not implement final production styling before V0. |
| 22–24 | NOT STARTED | Functional, performance, authenticity and device qualification remain outstanding. |

## Verified preparatory results

- Original sandbox preflight: Linux x86_64, JDK 21 found; JDK17, Gradle, Android SDK, ADB, KVM-backed emulator and physical device not established. Official Google URL responded, Gradle distribution redirect timed out during bounded check. Those are observations of the old sandbox only. See `docs/adr/001-toolchain.md`.
- Astra 6.3 delegated documentation work returned five requested files. Controller inspected docs and parsed manifest; verified 8 profiles, 24 missing scene slots, zero fabricated clips. Git commit `ad948c4`.
- Git archive and bundle of prior checkpoint verified; this current handoff preserves the tracked documentation and adds context. No APK or device test falsely marked passing.
- No reference acquisition, hardware purchase, paid reviewer recruitment or external publication authorized or performed.

## Historical first Cloud task

Read root AGENTS and master prompt; inspect actual repository, branch, environment and dependencies; do Task 1 according to the approved plan as far as real evidence permits. Task 1 test gate cannot pass without actual required instrumentation. Record partial status if unavailable. Task 2 requires a real Pixel. If unavailable, present an explicit narrowly scoped proposed reordering of platform-independent work (no production device assumptions) for owner approval. The earlier suggestion to reorder was not approved. Documentation reference work may proceed in parallel under the existing plan. Do not silently weaken gates.

## Update format for future tasks

- UTC or local date and exact branch/commit.
- Task ID and status: NOT STARTED, IN PROGRESS, PARTIAL, BLOCKED, FAILED, PASS.
- Files and behavior implemented; affected specification IDs; decisions/ADRs.
- RED command and result; GREEN command and result; regression result; actual device/environment used.
- Reviewer and findings or unavailable review; explicit unresolved evidence and limitations.
- Verified output paths or artifact hashes (not private data), next allowed task, owner approval required if any.

Keep detailed logs outside Git if private or enormous, but commit concise reproducible evidence. Do not overwrite this history when resuming a new session.

## 2026-12-25 UTC · Task 1 · Cloud checkpoint · PARTIAL

Branch `development/foundation`, handoff base `94985aa`. This entry supersedes the initial Task 1 preflight. The earlier planning hold is superseded by D14 and the owner's explicit Task 1 instruction. The remote was empty. Verified the supplied bundle, fetched its development branch into the existing checkout, and compared the tree to the extracted archive with no differences. All four prior commits are present locally.

Added the seven-module Android build, pinned wrapper and catalog, debug locks and verification metadata, GitHub Actions host checks, labeled Compose heading, source manifest tests and BootstrapTest. Q12 has a manifest check only. Accessibility and camera qualification remain open. No production UI or capture path. Task 13 inventory still has 8 experimental profiles, 24 missing slots and zero clips.

- RED then GREEN on the host. Before manifest creation, both tests failed with Missing app manifest. After implementation, both passed. Scratch mutations adding INTERNET or removing LAUNCHER each failed the corresponding assertion. Commands from app, with JDK 17 active and out=/workspace/scratch/shell-tests containing Maven Central JUnit 4.13.2 and Hamcrest Core 1.3, were `javac -classpath "$out/*" -d "$out" src/test/java/com/foundfootage/app/ManifestTest.java` and `java -classpath "$out:$out/*" org.junit.runner.JUnitCore com.foundfootage.app.ManifestTest`.
- PASS `./gradlew assembleDebug testDebugUnitTest lintDebug :app:assembleDebugAndroidTest --write-locks --write-verification-metadata sha256` (338 tasks). PASS repeated without write flags. The app ran 2 JVM tests, zero skipped or failed. Empty libraries have no tests. Lint found zero errors and 11 warnings across seven modules, covering SDK currency, compiler plugin currency, backup policy and missing launcher icon. GitHub-hosted CI NOT RUN.
- PASS `aapt dump permissions app/build/outputs/apk/debug/app-debug.apk` lists only the app-specific dynamic receiver permission. No network, camera, microphone or location permissions. Debug APK SHA-256 at first verification was f65c892d1994159a4886629d23b8b7300af6cd36c4063c1e2eff574898aeecec. Debug signing is machine-specific.
- Independent agent review found no blocking Linux debug defects. Documented Linux AAPT2 scope in ADR-001. Official compatibility page review is blocked by the current network policy. The draft proposes developer.android.com and kotlinlang.org. POM and local build verification are separate evidence.
- Instrumentation target `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.BootstrapTest`. Before implementation the wrapper was absent. A subsequent negative control on a scratch copy without setContent built offline, but Gradle timed out querying properties on the API 29 software emulator. Direct adb install also failed as Android's UI watchdog terminated system_server. Neither attempt ran the assertion.
- Logs on the working machine are in /workspace/scratch (build.log, strict.log, install.log, repeat.log, negative-test.log, direct-red.log and emu3.log). See ADR-001 for tool versions and verification.
- FAILED runner, BLOCKED instrumentation. The first API 29 x86 emulator boot took 357 seconds with two CPUs. After reducing to one CPU and 320×480 with SwiftShader, boot took 177 seconds. On the actual project the connected command above with `--write-locks --write-verification-metadata sha256` timed out in PropertyFetcher. `adb -s emulator-5554 install -r -t app/build/outputs/apk/debug/app-debug.apk` returned Broken pipe (32). The Android event and crash buffers recorded SystemUI ANRs and DeadSystemException. BootstrapTest executed zero times. Stopped the software emulator. Logs are in connected.log, direct-green.log (failed attempt) and emu4.log. PASS final locked host rerun in finalbuild.log.
- Next, complete official documentation review and run BootstrapTest on a responsive API 29+ device or accelerated emulator. Task 2 and Gate F require the physical Pixel 10 and owner evidence review. Proposal for D20 only after Task 1 passes, pending explicit approval: allow Task 3 host JVM work for immutable snapshots, precedence, reference rejection, compatibility notices, selection and output sizes. Keep actual source transforms, camera, codec, rendering, timing, device performance, Tasks 4 onward and the visual workstream gated. Reconcile contracts after F.

Verified Linux build checkpoint `83145a5` on `development/foundation`. Task 1 remains partial.

## 2026-12-26 UTC · Session 01 · development/foundation from 760f166

D20 approved. Tasks 3–12 and 14–18 may progress before physical qualification. Tasks 2 and 13 still require external evidence. The engineering interface may exercise real controls. The approved visual identity process still applies.

- Tasks 3 and 10, host contracts. RED missing models and functions in Kotlin compiler. PASS `./gradlew :render-core:testDebugUnitTest --offline --rerun-tasks` (9 tests including immutability, precedence, domain, timing, overlap, crop and canvases). Added module definitions for Task 11. Native passes still pending at this checkpoint. CameraX 1.5.3, Room 2.8.5 with KSP 2.3.4, JSON and coroutines resolved for integration. The first dependency build hit unfinished camera and media tests, tracked by each implementer.

### Session 01 · 2026-12-26 · Development under D20

On `development/foundation`, the owner authorized implementation in parallel with Gate F (`a234af6`). This entry supersedes earlier sequential holds. All device and visual gates remain open.

| Tasks | Integrated checkpoints | Evidence in this environment |
|---|---|---|
| 3, 4, 14, 15 · partial | `c053afd`, `5c5aba8` · resolved recipe, event time, eight experimental profiles, sixteen scenes, grades, domain-specific wear, saved presets | `./gradlew :render-core:testDebugUnitTest :presets:testDebugUnitTest --offline` (modules exercised separately). 9 core and 10 preset tests passed. No reference qualification. |
| 5, 6 · partial | `4e98cc8`, `5bf36e7` · Room, source ownership, snapshot and restart handling | `./gradlew :projects:testDebugUnitTest :projects:assembleDebugAndroidTest --offline` · 24 JVM tests passed and Android tests compiled. |
| 7, 8 · partial | `1dced09`, `0ac0e67`, `436d565`, `0671cb3` · CameraX, Camera2, lifecycle, controls, permissions and clean capture | `./gradlew :capture:testDebugUnitTest :capture:assembleDebugAndroidTest --offline` · 21 JVM tests passed and Android tests compiled. |
| 9–12 · partial | `69eae06` · EGL targets, source transforms, temporal clock, fused GLES3 passes and deterministic graphics | `./gradlew :render-gl:testDebugUnitTest :render-gl:lintDebug :app:testDebugUnitTest --offline --continue` passed at this checkpoint, including five renderer and two manifest tests. `python3 qa/gl/check_shaders.py` compiled and linked five programs on Mesa llvmpipe, drew synthetic fields and verified repeatability, grain, field motion and tape behavior. |
| 16, 17 · partial | `981b8f0` · SDR media validation, VFR and trim rules, MediaCodec AVC, AAC passthrough, cancellation | `./gradlew :media:testDebugUnitTest :media:assembleDebugAndroidTest :media:lintDebug --offline --max-workers=2` · 21 JVM tests passed, Android tests compiled and no lint errors. Trim uses complete AAC packets. |

The Android tests have not run on hardware. Earlier software emulator attempts failed to boot reliably. Next integration work covers the shared viewfinder, editor, explicit publication and functional shell. The profile values are experimental, with no authorized camera reference material added.

## Session 01 engineering APK

2026-12-26 · `development/foundation` · Tasks 1, 3–12, 14–18, 22 and 24 **partial**. This is the first integrated personal build, version 0.2 (2), package `com.foundfootage.app`. The previous Task 1 APK was a shell.

- `1cf3167`, `14cb9f2`, `884a898` connected CameraX, shared GLES rendering, bounded local import, Room projects, timed video encoding, verified MediaStore publication and the functional camera, Looks, Adjust, Archive and Studio surfaces.
- `c995966`, `6910912`, `9a9420f` addressed microphone permission declaration in the library, private backup exclusions, capture surface stability, safe retries and host integration coverage. A test-only adapter supplies the same PNG bytes to the native Linux decoder because Android file descriptors are unavailable. Host tests use private picker and gallery providers. The separate device test uses actual MediaStore.
- Initial failures included missing library permission lint, a Linux image decoder file-descriptor limitation, and a race looking up a recipe name before it loaded. The final runs below passed after fixes.
- **PASS** `source /workspace/scratch/activate` then `./gradlew assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest --offline --continue`. All 105 host tests passed with no skips. App 15, capture 21, media 21, presets 10, projects 24, render-core 9, render-gl 5. Lint reported zero errors and 25 warnings across the modules, primarily version currency, storage estimates, platform EXIF and API style suggestions. **PASS** `./gradlew :app:testDebugUnitTest --rerun --offline` ran the 15 app tests again, including undo, redo, deferred reopen, external-source preservation, interrupted gallery copy and receipt checks.
- **PASS** `python3 qa/gl/check_shaders.py` on Mesa ES 3.2 llvmpipe. **PASS** Build Tools 37.0.0 `apksigner verify --verbose --print-certs`, `zipalign -c -P 16 4`, `aapt dump permissions` and ZIP integrity. ARM64 native load segments are aligned to 16 KiB. The APK contains all six shader assets. Permissions are camera, microphone and the app-private AndroidX receiver permission. APK SHA-256 `205d443d715f1a39a74365ec6a685d7b0f42cdb110880b087f5d25da6233f2d7`.
- **NOT RUN** connected tests, actual Pixel 10 recording and MediaStore output, codec and audio timing, sustained performance, thermal qualification, accessibility review and physical profile calibration. `adb devices` listed no devices. The earlier software emulator failed before instrumentation. Tasks 2 and 23 remain hardware-gated. No reference media or owner-approved final visual system has been supplied. DSP beyond original AAC or mute, seek history parity, HEVC and 4K qualification remain open.
- Next, install on the Pixel 10, retain sources and check both rotations for photos and audible and silent video. Run the app device suite and the permission-gated camera fixture, then record Q1–Q16 evidence against the approved matrix. The launch UI remains an engineering design pending the three concepts and owner approval.

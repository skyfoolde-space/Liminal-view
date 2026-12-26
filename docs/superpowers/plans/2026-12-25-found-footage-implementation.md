# Found Footage Implementation Plan

**Session 01 · 2026-12-26 · Owner authorization D20.** Development may proceed in dependency-aware parallel slices including camera, rendering, experimental catalogs, Studio, storage and a functional engineering interface before physical qualification. The earlier sequential implementation holds below are historical. Gate F still requires measured Pixel 10 evidence and owner review. Calibration, safety, visual approval and release gates still apply.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a native, offline, camera-first found footage creator with convincing calibrated camera emulation, editable source-based Studio and a separately approved original archival visual identity.

**Architecture:** Use a clean camera capture path and a GPU-filtered preview, then render the frozen recipe from the captured source in a single foreground job. Share deterministic rendering semantics across live, Studio and export. Store immutable versioned recipes and transactionally managed media separately from the UI; independently qualify actual equipment emulation and visual identity.

**Tech Stack:** Kotlin, native Android Jetpack Compose, CameraX and capability-gated Camera2, OpenGL ES 3/EGL, Media3 with MediaCodec/Surface where the spike proves necessary, Room, JSON, Gradle Kotlin DSL, JUnit, Android instrumentation.

**Spec:** `docs/superpowers/specs/2026-12-25-found-footage-design.md` (approved revision 1.1). Read both artifacts; do not treat the plan as a replacement for the spec.

**Status:** Proposed engineering plan for approval. No setup, spike, app implementation, calibration or design production has commenced.

## Global Constraints

- Native Android Kotlin and Jetpack Compose; minimum Android API 29 (Android 10); reference device Pixel 10; at least one other physical Android device. Personal/test APK first.
- "No cloud or external subscription required; no internet requirement for core operation." No account, analytics, location permissions or hidden/background recording/rendering.
- "Source retention default ON." OFF means delete only app-owned temporary source after a derivative is verified and published successfully; never delete an external imported original.
- "One heavy render runs at a time." No rendering concurrently with active camera capture; defer/restart with persisted job/source; no false success.
- "Default compatible video: MP4, H.264/AVC video and AAC audio when enabled, SDR, progressive 30 fps delivery container." Default graphics burn-in none, audio original.
- HD output 1920×1080 (16:9), 1440×1080 (4:3); SD 1280×720 or 960×720; transpose for portrait. No stretch; preserve true source duration and negotiated clean pixels. JPEG stills.
- Required imports: standard SDR H.264/AVC MP4, AAC or silent, up to 1920×1080 (or transposed), 60 source fps, 10 minutes and 2 GiB; JPEG/PNG ≤24 MP. Pixel 10 capability-gated SDR HEVC and 4K30 within same duration/space limits; unsupported input clearly rejected or safely converted where verified.
- Eight camera profiles, sixteen scene looks, six independent atmospheres, four conditions. No production profile without calibration; scope reduction requires explicit approval.
- Default pristine media, no forced horror effects, no forced audio soundtrack, no fabricated scenes or generative service, no copied media or proprietary interface.
- "No decorative slashes anywhere in app-facing headings, labels, controls, navigation, or copy." Actual technical syntax, system content, user content and literal filenames are not rewritten. Original charcoal, muted black, fine material grain, restrained amber/ivory/recording red; no gradient/glow gimmicks, AI-generated thumbnails, fake badges, excess pills or unreadable distress.
- **Final visual identity approval mandatory before production visual styling.** Only a labeled accessible test shell until the user approves three-concept review and prototype. Functional path can proceed independently.
- No hardware acquisition, paid references, paid location or reviewer recruitment authorized. Do not claim measurements or qualifications not performed.
- Stable pinned dependencies; no alpha bridge, FFmpeg, cloud SDK, analytics or experimental framework by default. No CPU bitmap round-trips for normal video.
- No source change, setup, dependency installation, commands below or implementation until user approval of this plan.

## Review Focus

These five silent failure modes receive dedicated tests as well as the standard acceptance matrix:
1. Process death between successful publication and source cleanup (Task 6): reconcile idempotently; never publish duplicate files or lose the sole valid copy.
2. A camera disconnect or late finalization callback after backgrounding or choosing a different lens (Task 8): stale generation cannot mutate the next session; valid prior source recovered.
3. Variable-frame-rate/rotated video with a trim between frames and seek near clip start (Tasks 10, 16): monotonic time, bounded pre-roll, no black border or previous-clip history, correct crop.
4. Malicious or oversized preset, incompatible module, and stale older version at import (Task 4): reject atomically, do not fetch URLs or apply code, and retain existing project.
5. Deferred export followed by user selecting capture, storage exhaustion or app termination (Tasks 6, 17): exclusive heavy work, pending job restorable, only validated output visible.

---

## 1. Execution map

The spec is a broad product, not a single sprint. This master document is organized into individually testable subproject plans. Execute task dependencies in order; stop after each gate. Do not work on the next vertical slice while feasibility, calibration, or owner approval is missing. Workstream V is independent after the contracts in Task 3; its approval is a prerequisite only for production styling, not the functional shell.

| Workstream | Tasks | Release evidence and gate |
|---|---|---|
| A. Foundation and feasibility | 1–2 | Real Pixel feasibility, ADR, dependency lock; gate F |
| B. Data and device camera | 3–8 | Immutable recipes, safe store, neutral camera, physical capture; gate C |
| C. Shared production render spine | 9–12 | Geometry/color/time, neutral and physical families, source-based export; gate R |
| D. Camera and scene library | 13–15 | Dossiers and calibrated profiles/scenes, overlays/audio; gate K |
| E. Hybrid Studio and derivative lifecycle | 16–18 | Import, trim/reframe, review, deferred export, offline archive; gate S |
| V. Original interface identity | 19–21 | References, concepts, explicit owner approval, native design system; gate V |
| F. Qualification and test APK | 22–24 | Full acceptance matrix, sustained physical-device tests, release audit; gate P |

Dependencies: 1→2→3→4→5→6→7→8→9→10→11→12. Reference acquisition Task 13 may proceed as documentation during A–C after approval, but camera production qualification waits for 12 and 13. 14→15→16→17→18. 19→20 can run after 3; 21 requires 18 and 20. 22→23→24 require all applicable preceding gates. Do not advance a failed gate on the strength of emulator-only testing or placeholder presets.

If implementation begins and the feasibility route changes a material interface or cannot honor source-first capture, update this plan explicitly and return for approval before production work. The spike is intentionally a bounded experiment, not the app architecture.

## 2. Repository topology and build baseline

Empty project at planning time. Create the following only when execution is approved. Do not initialize a second repository if an existing user repository is supplied; preserve its root. Package namespace proposal `com.foundfootage` (personal app, not a registered public trademark); use module path as package suffix, replacing hyphens with underscores.

```text
found-footage/
  AGENTS.md                               # approved constraints, review rules
  README.md                               # setup, build, testing, limitations
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  gradle/libs.versions.toml
  gradle/wrapper/gradle-wrapper.properties
  gradlew, gradlew.bat
  app/                                    # Compose; device adapters wired here
    src/main/AndroidManifest.xml
    src/main/kotlin/com/foundfootage/app/
      MainActivity.kt
      AppGraph.kt
      capture/
      archive/
      studio/
      looks/
      design/
    src/main/res/values/strings.xml
  capture/                                # CameraX lifecycle, controls, clean source
  render-core/                            # logical graph, schemas, timing, contracts
  render-gl/                              # GPU passes, EGL, shared engine
  media/                                  # import/decode/encode, still, audio, publish
  projects/                               # Room, files, job/state and recovery
  presets/                                # validated catalog and custom file IO
  qa/
    reference/                            # manifests and rights only; non-bundled footage
    fixtures/                             # synthetic charts and authorized test clips
    device/                               # real-phone evidence
    design/                               # art references, prototypes, approval record
  docs/
    adr/                                  # confirmed spike decisions
    superpowers/specs/
    superpowers/plans/
  .github/workflows/ci.yml                # build, lint, JVM checks (if GitHub selected)
```

For compact file lists, a bare filename after a full path refers to that preceding directory until another directory is given; brace lists enumerate separate files, not literal filenames. Each library is an Android Gradle module with its own src/main, src/test, src/androidTest; namespace per package rule. Render-core and presets logic must be testable on the host JVM. App depends on capture, media, projects, presets, render-core and render-gl. Capture consumes core contracts and app-provided surfaces, not media/project SQL. Render-gl depends only on render-core. Media consumes core and GL. Projects consumes core/presets and storage interfaces, not UI or GL. Presets consumes core. App coordinates services explicitly. No global mutable recipe singleton, circular dependencies, unrelated generic framework, unbounded worker pools or camera logic inside Compose.

### Version baseline (verified stable starting pins, not performance-qualified)

| Item | Pin or rule | Official verification source |
|---|---|---|
| Android Gradle plugin | 9.4.0 | https://developer.android.com/build/releases/agp-9-4-0-release-notes |
| Gradle wrapper | 9.6.0 | same compatibility table |
| JDK | 17 | same compatibility table |
| Built-in Kotlin tooling baseline | 2.2.10; use compatible Compose compiler plugin, no duplicate Kotlin Android plugin | same compatibility table |
| compileSdk and targetSdk | 36 (proposed personal APK); minSdk 29 | SDK installation and spike |
| CameraX | 1.5.3 stable baseline (core/camera2/lifecycle/video/view together) | https://developer.android.com/jetpack/androidx/versions/stable-channel |
| Compose UI/foundation/runtime | 1.10.2 stable baseline, align groups; Material dependencies only if needed | same stable channel |
| Room | 2.8.5 stable baseline | same stable channel |
| Media3 | 1.11.1 (ExoPlayer and Transformer where qualified) | https://developer.android.com/jetpack/androidx/releases/media3 |

Pins are selected from official stable release documentation as reviewed for planning, not assertions that these are the newest compatible versions on execution day. Pin remaining supporting artifacts (Activity, Lifecycle, coroutines, serialization, KSP2 with AGP built-in Kotlin and Room, JUnit and test runner) in Task 1 after checking official compatibility. Record exact versions and checksums in the version catalog and lockfiles; no floating/dynamic versions or stale copied snippets. If the validated build needs a different stable combination, record version change in ADR-001 and re-run all foundational checks before advancing. Do not silently choose an alpha or install a toolchain during planning. No cloud dependency required at app runtime; building may require an authorized dependency download.

### Test and commit convention

All commands are future execution commands from repository root. JVM: `./gradlew :<module>:testDebugUnitTest --tests 'com.foundfootage.<package>.<Class>'`; Android instrumentation: `./gradlew :<module>:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<fully qualified class>`. The task blocks specify the module, class and named assertions; each test method is created in the listed test file, using task-local fixtures and idiomatic JUnit assertions. Test setup helpers (synthetic chart/PCM/clip, fake services, temp directories) belong beside tests; do not implement app functions to satisfy mocks only. For device visual/codec tests, first establish a known failing threshold or absent behavior; do not force meaningless artificial failures in a physical measurement.

Each task ends by reviewing its exact changed files, running the stated checks, checking git diff, and committing only that task's files with its stated message. If no repo yet, Task 1 may initialize only after user confirms destination and plan execution. Never commit secrets, SDK caches, real private footage, licensing-restricted footage, signing keys or generated APKs. No numerical visual calibration values are invented: measured values are captured in a dossier and frozen through review.

## 3. Stable cross-module contracts

All time in microseconds relative to source start, geometry normalized in [0,1] relative to oriented source, colors explicitly tagged. Data classes immutable; lists/maps defensively copied. Stable IDs use underscores and lowercase. No file URI or arbitrary shader source in shareable recipe data.

| File in render-core/src/main/kotlin/com/foundfootage/render_core | Contract |
|---|---|
| Model.kt | `data class Ref(val id:String,val version:Int)`; `enum class Domain { ANALOG, DIGITAL, FILM, CCTV }`; `enum class Stage { NORMALIZE, OPTICS, SENSOR, GRADE, SAMPLE, GRAPHICS_PRE, MEDIUM, GRAPHICS_POST, PRESENT }`; `enum class Aspect { FOUR_THREE, SIXTEEN_NINE }`; `enum class Tier { HD, SD }`; `data class Size(val width:Int,val height:Int)`; `data class Crop(val left:Double,val top:Double,val right:Double,val bottom:Double)`; `data class Trim(val startUs:Long,val endUs:Long)`. |
| Recipe.kt | `data class ModuleSpec(val ref:Ref,val stage:Stage,val compatible:Set<Domain>,val params:Map<String,ParamSpec>,val cost:Cost,val historyFrames:Int)`; `data class ParamSpec(val min:Double,val max:Double,val default:Double)`; `enum class Cost { LOW, MEDIUM, HIGH }`; `data class Node(val ref:Ref,val params:Map<String,Double>,val enabled:Boolean)`; `data class CameraProfile(val ref:Ref,val domain:Domain,val fpsNumerator:Int,val fpsDenominator:Int,val aspect:Aspect,val nodes:List<Node>,val dossierId:String,val calibrated:Boolean)`; `data class Atmosphere(val ref:Ref,val nodes:List<Node>)`; `data class MediaCondition(val ref:Ref,val perDomain:Map<Domain,List<Node>>)`; `data class SceneRecipe(val ref:Ref,val camera:Ref,val atmosphere:Ref,val condition:Ref,val atmosphereStrength:Double,val conditionStrength:Double,val overrides:List<Node>)`. |
| Recipe.kt (continued) | `data class Selection(val camera:Ref,val atmosphere:Ref,val condition:Ref,val atmosphereStrength:Double,val conditionStrength:Double,val scene:Ref?,val overrides:List<Node>,val aspect:Aspect,val seed:Long,val overlay:Overlay,val audio:AudioRecipe)`; `data class Overlay(val kind:OverlayKind,val customDate:String?,val beforeMedium:Boolean)`; `enum class OverlayKind { NONE, CAPTURE_DATE, CUSTOM_DATE, ELAPSED, REC }`; `data class AudioRecipe(val mode:AudioMode,val mono:Boolean,val lowHz:Double?,val highHz:Double?,val hiss:Double,val drive:Double,val dropout:Double)`; `enum class AudioMode { ORIGINAL, MUTE, CUSTOM }`; `data class ResolvedRecipe(val schemaVersion:Int,val profile:CameraProfile,val nodes:List<Node>,val seed:Long,val aspect:Aspect,val overlay:Overlay,val audio:AudioRecipe,val colorContract:ColorContract)`. |
| Frame.kt | `enum class ColorContract { SDR_BT709_LIMITED, SDR_BT709_FULL, SRGB }`; `data class SourceInfo(val size:Size,val rotationDegrees:Int,val mirrored:Boolean,val durationUs:Long,val color:ColorContract,val hasAudio:Boolean)`; `data class FrameTime(val ptsUs:Long,val durationUs:Long,val clipId:String)`; `data class OutputSpec(val size:Size,val fps:Int=30,val tier:Tier)`; `data class SourceHandle(val uri:String,val owned:Boolean,val info:SourceInfo)`; `data class Publication(val uri:String,val jobId:String)`. |
| Resolver.kt | `fun resolve(selection:Selection,catalog:Catalog,available:Set<Ref>):Resolution`; `data class Resolution(val recipe:ResolvedRecipe,val notices:List<String>)`; `interface Catalog` with `camera(ref):CameraProfile?`, `atmosphere(ref):Atmosphere?`, `condition(ref):MediaCondition?`, `scene(ref):SceneRecipe?`, `module(ref):ModuleSpec?` (all ref parameters type Ref). |
| Frame.kt (continued) | `fun outputSize(aspect:Aspect,tier:Tier,portrait:Boolean):Size`; `fun orientedCrop(source:SourceInfo,crop:Crop,output:Size):Crop`; `fun cadenceIndex(ptsUs:Long,numerator:Int,denominator:Int):Long`; `fun eventSeed(seed:Long,module:Ref,eventIndex:Long):Long`; `fun preRollStart(trim:Trim,historyUs:Long):Long`. |

Across app adapters, expected failures return explicit sealed results; user-visible notices map to localized strings, not exception dumps. For codecs/GL APIs that spike proves differ, refine private adapter signatures in the ADR; keep semantic contracts unchanged. `SourceHandle`, `Publication` etc. defined in owning tasks, passed by explicit dependency injection. Physical data from Photo Picker remains separate from owned source path. No production render relying on missing parameter placeholders.

## Workstream A — Foundation and feasibility

### Task 1: Reproducible Android skeleton and test harness

**Files:** Create `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, wrapper scripts/properties/lockfiles, each module build.gradle.kts, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/com/foundfootage/app/MainActivity.kt`, `app/src/androidTest/kotlin/com/foundfootage/app/BootstrapTest.kt`, `README.md`, `AGENTS.md`, `.gitignore`, `docs/adr/001-toolchain.md`. Create workflow only if user's repository supports it.

**Interfaces:** produces installed debug shell and documented commands; no camera claims, no finished styling.

- [ ] Check installed SDK/JDK and repository destination. Validate stable pins against official release/compatibility docs; resolve exact supporting versions, stable lockfile and JDK 17; document why.
- [ ] Write `BootstrapTest.launchesFunctionalShell`: launch MainActivity and assert text "Engineering preview" is displayed; invoke on API 29+ emulator. Expected initial fail because Activity/shell is missing.
- [ ] Configure module graph, minimal Compose Activity with one real route and no unsupported controls; manifest initially no network/location permission. Add real lint and unit test CI commands (if CI provider known).
- [ ] Run `./gradlew assembleDebug testDebugUnitTest lintDebug` and `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.BootstrapTest`. PASS; note absent device, block instrumentation if unavailable.
- [ ] Commit task files: "establish reproducible Android foundation".

### Task 2: Bounded Pixel 10 feasibility experiment

**Files:** Create `app/src/debug/kotlin/com/foundfootage/app/spike/CaptureSpike.kt`, `app/src/androidTest/kotlin/com/foundfootage/app/FeasibilityTest.kt`, `docs/adr/002-camera-render-route.md`, `qa/device/pixel10-feasibility.md`. Debug-only route, removed or excluded from production.

**Interfaces:** consumes build, produces ADR specifying CameraX clean encoder, preview surface/EGL route, decoder/encoder path, geometry transform and PTS correlation, supported stream combinations, storage and thermal baselines.

- [ ] Create device test `FeasibilityTest.cleanSourceAndRenderedDerivative`: shoot 60 s with authorized chart, moving sync marker and audio; verify source and rendered derivative both readable, source neutral, geometry matching, elapsed duration and A/V offset measured; compare effect-on preview/output; record throughput. Before spike, test cannot obtain outputs.
- [ ] Implement one obvious reversible illustrative grade in preview, clean capture, offline derivative (not a production camera filter). Compare Media3 Transformer versus explicit MediaCodec route if temporal state or output geometry cannot be preserved. Verify photo mode, landscape/portrait, front/rear where available. Establish feasible fallback before any promise.
- [ ] Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.FeasibilityTest` on actual Pixel; capture PTS, stream combos, 60 s ≥27 displayed fps target, p95 GPU ≤33.3 ms target, A/V offset ≤80 ms, first frame, source retention, export speed and initial thermal/device limitations. Record actual failures too.
- [ ] **Gate F:** owner reviews ADR and evidence; if unavailable Pixel or route cannot satisfy source-first promise, stop; do not claim qualification. If render path changes semantic contracts, update plan and obtain approval.
- [ ] Commit task files: "document validated capture and rendering feasibility".

## Workstream B — Data and device camera

### Task 3: Immutable contracts and recipe resolver

**Files:** Create `render-core/src/main/kotlin/com/foundfootage/render_core/Model.kt`, `Recipe.kt`, `Frame.kt`, `Resolver.kt` (same directory), `render-core/src/test/kotlin/com/foundfootage/render_core/ResolverTest.kt`, `render-core/src/test/kotlin/com/foundfootage/render_core/GeometryTest.kt`.

**Interfaces:** produces Section 3 contracts except the cadence/time functions owned by Task 10; consumers Tasks 4 onward.

- [ ] Write tests: `precedence` (profile 0.1, atmosphere 0.2, condition 0.3, scene 0.4, user 0.5 → 0.5); `incompatibleNotice` (film-only module in analog profile disabled and notice nonempty); `zeroAtmosphereAndCondition` (camera inherent retained, damage absent); `missingRefRejected` (no substitution); `snapshotImmutable` (mutating caller list cannot change snapshot); `outputCanvases` asserts all 8 sizes including portrait and 1440×1080, 960×720 4:3.
- [ ] Run `./gradlew :render-core:testDebugUnitTest --tests '*ResolverTest' --tests '*GeometryTest'`; expected fail on missing contracts.
- [ ] Implement contracts and resolver with explicit range validation, ordered Stage then stable module order, parameter scaling on atmosphere/condition only, domain compatibility and visible unsupported notice; freeze resolved profile/version/seed. Geometry uses oriented dimensions and centered safe crop, no stretching. Cadence/time functions in Task 10 can be deferred until then.
- [ ] Repeat test command, PASS; add tests for switching camera retaining independent selections and full scene replacing defaults.
- [ ] Commit "define immutable recipe and presentation contracts".

### Task 4: Version-safe preset catalog and import/export

**Files:** Create `presets/src/main/kotlin/com/foundfootage/presets/PresetStore.kt`, `PresetCodec.kt`, `CatalogImpl.kt`, `presets/src/test/kotlin/com/foundfootage/presets/PresetCodecTest.kt`, `presets/src/main/resources/catalog/schema-v1.json`.

**Interfaces:** `class PresetCodec { fun encode(selection:Selection, snapshot:ResolvedRecipe):String; fun decode(json:String,catalog:Catalog):PresetImport }`; `sealed interface PresetImport` with Accepted(selection,snapshot) or Rejected(reason); `interface PresetStore { fun duplicate(ref:Ref,name:String):Ref; fun favorite(ref:Ref,enabled:Boolean); fun saveCustom(selection:Selection,snapshot:ResolvedRecipe):Ref; fun load(ref:Ref):ResolvedRecipe? }`; catalog implements core Catalog.

- [ ] Test `roundTrip` asserts exact snapshot/seed equality, `builtInImmutable` duplicate distinct ID and unchanged original, `atomicReject` unknown version/missing required module prevents changes, `maliciousInput` path/URL/script and >1 MiB JSON rejected without I/O, `outOfRange` explicit rejection for imported params, `oldVersion` known v1 retains frozen version; unsupported future schema preserves existing project.
- [ ] Run `./gradlew :presets:testDebugUnitTest --tests '*PresetCodecTest'` expected FAIL.
- [ ] Implement strict allowlisted JSON, 1 MiB limit as proposed protection, schemaVersion 1, ref compatibility checks, atomic custom storage metadata, duplicate/favorite/reset; no network, custom code or executable shaders. Unknown future schema rejected, migration registry initially v1 identity; never rewrite frozen historical recipes.
- [ ] Repeat tests PASS; review fixture JSON round-trip independently.
- [ ] Commit "validate versioned presets and custom recipes".

### Task 5: Project store, ownership and state transitions

**Files:** Create `projects/src/main/kotlin/com/foundfootage/projects/Project.kt`, `ProjectRepository.kt`, `ProjectDatabase.kt`, `OwnedFiles.kt`, `projects/src/test/kotlin/com/foundfootage/projects/ProjectStateTest.kt`, `projects/src/androidTest/kotlin/com/foundfootage/projects/ProjectPersistenceTest.kt`.

**Interfaces:** consumes SourceHandle and Publication from render-core; `enum class ProjectState { DRAFT,CAPTURING,SOURCE_FINALIZING,SOURCE_READY,RENDERING,READY,FAILED,CANCELED }`; `data class MediaProject(val id:String,val source:SourceHandle?,val recipe:ResolvedRecipe,val state:ProjectState,val retainSource:Boolean,val trim:Trim?,val crop:Crop,val derivatives:List<Publication>)`; `interface ProjectRepository { suspend fun get(id:String):MediaProject?; suspend fun create(recipe:ResolvedRecipe,retainSource:Boolean=true):MediaProject; suspend fun transition(id:String,expected:ProjectState,next:ProjectState):Boolean; suspend fun attachSource(id:String,source:SourceHandle); suspend fun saveEdit(id:String,recipe:ResolvedRecipe,trim:Trim?,crop:Crop); suspend fun list():List<MediaProject> }`.

- [ ] Tests: `illegalTransition` DRAFT→READY false, `defaultRetain` true, `sourceNeverDeletedOnFailure` true, `databaseReopen` project and recipe unchanged across reopen, `unownedNeverDeleted` attempts external delete produce no deletion.
- [ ] Run `./gradlew :projects:testDebugUnitTest --tests '*ProjectStateTest'` and device test class ProjectPersistenceTest; fail initially.
- [ ] Implement Room schema with exported migrations, atomic transitions, owned path confined to app-owned root, separate source/derivative references. Persist actual creation and capture metadata separately from overlay. Verify file before claiming source-ready.
- [ ] Repeat tests PASS; include Room reopen/migration test and manual corrupt/missing-row handling.
- [ ] Commit "persist immutable projects and protect source ownership".

### Task 6: Durable render jobs, publication and recovery

**Files:** Create `render-core/src/main/kotlin/com/foundfootage/render_core/PublicationPort.kt`, `projects/src/main/kotlin/com/foundfootage/projects/RenderJobs.kt`, `Recovery.kt`, `projects/src/test/kotlin/com/foundfootage/projects/RecoveryTest.kt`; modify `ProjectDatabase.kt`.

**Interfaces:** `data class RenderJob(val id:String,val projectId:String,val source:SourceHandle,val recipe:ResolvedRecipe,val output:OutputSpec,val trim:Trim?,val crop:Crop,val state:JobState)`; `enum class JobState { QUEUED,RUNNING,DEFERRED,CANCELED,FAILED,PUBLISHED }`; `interface PublicationPort { suspend fun find(jobId:String):Publication?; suspend fun publish(jobId:String,validatedTemp:String):Publication; suspend fun validate(temp:String):Boolean }`; `interface RenderQueue { suspend fun enqueue(job:RenderJob); suspend fun claimNext(cameraActive:Boolean):RenderJob?; suspend fun defer(id:String); suspend fun finish(id:String,temp:String,port:PublicationPort):Publication?; suspend fun recover(port:PublicationPort) }`.

- [ ] Test `exclusiveWork` claim when camera active null and second claim null; `crashAfterPublishBeforeDb` simulated persisted publication then recovery finds same job ID, exactly one derivative; `failedValidationKeepsSource` no published output or deletion even retention off; `deferSurvivesRestart` queued/deferred source persists; `externalSourceNeverDeleted` true; `cancelRace` finalization once.
- [ ] Run `./gradlew :projects:testDebugUnitTest --tests '*RecoveryTest'`, FAIL.
- [ ] Implement transactional state, durable publication token, idempotent recovery, temp ownership guard, source deletion only app-owned after successful verified publication; persist error/retry and reconcile orphan temps safely. Queue does not launch a background service.
- [ ] Repeat tests PASS; exercise crash injection at all three boundaries (before validation, after publish, after metadata commit).
- [ ] Commit "make derivative jobs recoverable and idempotent".

### Task 7: Capability negotiation and capture state controller

**Files:** Create `capture/src/main/kotlin/com/foundfootage/capture/Capabilities.kt`, `CaptureController.kt`, `capture/src/test/kotlin/com/foundfootage/capture/CaptureControllerTest.kt`.

**Interfaces:** `data class CapabilityReport(val lenses:List<String>,val torch:Boolean,val flash:Boolean,val focus:Boolean,val exposure:Boolean,val zoomRange:ClosedFloatingPointRange<Float>,val sizes:List<Size>,val fps:Set<Int>,val audioAllowed:Boolean)`; `data class CaptureRequest(val lensId:String,val recipe:ResolvedRecipe,val output:OutputSpec,val audio:Boolean,val retainSource:Boolean)`; `sealed interface CaptureState` (Idle, Starting, Recording, Finalizing, Success, Error); `interface CaptureController { suspend fun capabilities():CapabilityReport; suspend fun start(request:CaptureRequest); suspend fun stop(); suspend fun photo(request:CaptureRequest):CaptureResult; suspend fun focus(x:Float,y:Float):ControlResult; suspend fun zoom(ratio:Float):ControlResult; suspend fun exposure(index:Int):ControlResult; suspend fun torch(enabled:Boolean):ControlResult; val state:StateFlow<CaptureState> }`; CaptureResult carries validated source URI/info or error, ControlResult applied/unavailable/error. Camera session generation token internal.

- [ ] Test `deniedCameraBlocks`; `deniedMicAllowsSilent`; `noTorchUnavailable`; `duplicateStopIgnored`; `freezeRecipeOnStart` (later user change absent from recorded snapshot); `lowStorageBlocks`; `backgroundStops`; assert explicit states and no hidden recording.
- [ ] Run `./gradlew :capture:testDebugUnitTest --tests '*CaptureControllerTest'`, FAIL.
- [ ] Implement controller over fakeable camera/storage adapters; camera-only permissions, capability-driven actual controls, estimate source+derivative storage, generation-aware stop/error, immutable settings per clip. Explicit disabled reasons; optional front/torch/flash/lock only when supported.
- [ ] Repeat PASS; ensure 2nd start while finalizing rejected.
- [ ] Commit "enforce camera capabilities and capture lifecycle".

### Task 8: Native clean photo and video source capture

**Files:** Create `capture/src/main/kotlin/com/foundfootage/capture/CameraXSource.kt`, `CaptureTransform.kt`, `capture/src/androidTest/kotlin/com/foundfootage/capture/CameraSourceTest.kt`, `app/src/main/kotlin/com/foundfootage/app/capture/CaptureScreen.kt`, `app/src/main/kotlin/com/foundfootage/app/AppGraph.kt`; add explicit permissions to manifest.

**Interfaces:** Implements Task 7 controller against validated ADR route; returns capture source via Task 5 SourceHandle adapter in AppGraph; `CaptureTransform` exposes `fun sourceInfo():SourceInfo` for negotiated stream and display crop. Task 5 repository stores finalized source. Test shell only.

- [ ] Device tests `cleanPhotoAndVideo` photo/60s video readable and neutral, source dimensions truthful; `rotateAndMirror` portrait/landscape and front preview matches geometry; `lateFinalizeIgnored` stale session cannot replace new source, valid prior source persisted or recovery recorded; `interruptionFinalizes` no camera in background; `noMicStillCaptures`.
- [ ] Run `./gradlew :capture:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.capture.CameraSourceTest`, initial FAIL.
- [ ] Implement CameraX binding/unbinding per lifecycle, validated finalization, real tap meter/zoom/exposure/torch/flash/lock and capability state. Wire shell record, photo/video, lens/flip controls and timer; preserve clean source with full negotiated pixels. Use app-private temp storage and check bytes/metadata before transition.
- [ ] Run device tests on Pixel plus manual proof 20 s normal photo/video, focus/zoom and low space interruption.
- [ ] **Gate C:** Q1 source portion, Q2 clean, Q3 retention, Q7 and Q8 evidence; no final-ready until derivative exists.
- [ ] Commit "capture clean media through native device lifecycle".

## Workstream C — Shared production render spine

### Task 9: Shared GPU frame graph, color and geometry

**Files:** Create `render-gl/src/main/kotlin/com/foundfootage/render_gl/GlEngine.kt`, `EglOwner.kt`, `TexturePool.kt`, `GlPass.kt`, `render-gl/src/main/assets/shaders/normalize.frag`, `present.frag`, `render-gl/src/androidTest/kotlin/com/foundfootage/render_gl/NeutralRenderTest.kt`.

**Interfaces:** `interface GlEngine : AutoCloseable { fun configure(recipe:ResolvedRecipe,source:SourceInfo,output:OutputSpec,crop:Crop); fun reset(clipId:String); fun render(inputTexture:Int,time:FrameTime,target:RenderTarget); override fun close() }`; `sealed interface RenderTarget` for texture FBO and EGL surface with explicit ownership; GPU-thread-only operations. `interface GlPass { fun configure(node:Node); fun draw(input:Int,output:Int,time:FrameTime); fun reset(); fun close() }`.

- [ ] Tests `neutralChart` RGB patches within ≤2/255 per channel interior after known SDR conversion (proposed fixture tolerance), `safeCrop` checkerboard no unexpected black, `rotateMirror` source landmarks correctly positioned, `releaseStable` 20 configure/render/close cycles resource counters return baseline. Tests initially fail absent engine.
- [ ] Run `./gradlew :render-gl:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.render_gl.NeutralRenderTest`.
- [ ] Implement EGL on dedicated worker, texture pooling/bounded lifetime, source YUV→RGB normalized contract with known range and transfer, linear operations as appropriate, explicit gamma signal-domain operations, orientation/crop then presentation. Normalize staging guaranteed once; neutral bypass only normalization/presentation. No CPU round-trip outside test readback.
- [ ] Repeat PASS on emulator where GL works and physical Pixel. Document color conversion tolerances and no accidental black corners.
- [ ] Commit "share neutral GPU graph and source geometry".

### Task 10: Deterministic cadence, events and bounded histories

**Files:** Create `render-core/src/main/kotlin/com/foundfootage/render_core/Timeline.kt`, `EventSchedule.kt`, `render-core/src/test/kotlin/com/foundfootage/render_core/TimelineTest.kt`; modify Frame.kt, `render-gl/src/main/kotlin/com/foundfootage/render_gl/HistoryBuffer.kt`.

**Interfaces:** define Section 3 timing functions; `data class Event(val startUs:Long,val endUs:Long,val strength:Double)`; `fun events(seed:Long,module:Ref,intervalUs:Long,fromUs:Long,toUs:Long):List<Event>`; `HistoryBuffer` uses bounded module historyFrames and explicit reset.

- [ ] Tests `cadence15`: at 0/33333/66667 µs indices 0/0/1; `cadence2997` rational, no drift over 60 s; `eventRepeat` overlapping queried intervals same event timing; `seedChange` changes schedule; `trimAtStart` preRollStart(Trim(10000,20000),50000)==0; `vfr` increasing source/output timestamps; `resetNoCarry` clip B has no clip A history; bounded history frame count.
- [ ] Run `./gradlew :render-core:testDebugUnitTest --tests '*TimelineTest'`, FAIL.
- [ ] Implement integer rational time sampling and event schedule keyed by recipe seed/module/version/event index, separate persistent and transient states, first-frame warmup, cap bounded history and explicit reset. Avoid integer overflow for required durations. For scrub pre-roll, decode from prior sync frame and discard presentation before target. No wall-clock randomness.
- [ ] Repeat PASS and add GL history reset instrumentation using neutral source.
- [ ] Commit "make virtual recording cadence and events reproducible".

### Task 11: Physical effect families with measurable behavior

**Files:** Create `render-gl/src/main/kotlin/com/foundfootage/render_gl/EffectRegistry.kt`, `OpticsPasses.kt`, `SensorPasses.kt`, `FilmPasses.kt`, `AnalogPasses.kt`, `DigitalPasses.kt`, `GradePasses.kt`, `render-gl/src/main/assets/shaders/{optics,diffusion,sensor,film,analog_signal,analog_transport,digital,grade}.frag`, `render-gl/src/androidTest/kotlin/com/foundfootage/render_gl/EffectBehaviorTest.kt`; core module registry `render-core/src/main/kotlin/com/foundfootage/render_core/Modules.kt`.

**Interfaces:** `fun moduleSpecs():List<ModuleSpec>`; `fun createPass(ref:Ref):GlPass`; each pass declares version 1, domain, stage, typed scalar bounds and cost/history. All adjustable strengths use [0,1], zero bypass for optional processing, other physical params documented in registry (units and measured values from dossiers). Exact normative module ID map below; do not build missing IDs as no-op.

| Stage | Version-1 module IDs | Testable behavior |
|---|---|---|
| OPTICS | optics_softness, distortion, vignette, diffusion, halation, aberration | impulse edge broadened, radial warp safe crop, local highlights spread, center channels aligned |
| SENSOR | film_grain, film_weave, film_flicker, sensor_noise, tone_response, edge_enhance, exposure_lag, wb_drift | grain scales in virtual pixels with luminance and time; coherent motion; bounded lag; separate luma/chroma noise |
| GRADE | atmosphere_grade | zero equals camera-only; controls preserve identifiable color/detail |
| SAMPLE | virtual_cadence, field_motion, luma_chroma_bandwidth, chroma_delay, digital_sampling | sample on source PTS, use moving edge history, chroma edges softer/shifted, discrete virtual resolution/quantization |
| MEDIUM | film_wear, tape_jitter, head_switch, tape_dropout, digital_block, frame_hold | film-only wear events, coherent line jitter, localized bottom noise, bounded tape/digital event envelopes; no malformed MP4 |

- [ ] Write tests `opticsImpulse` blur radius increases and vignette center unchanged; `grainStatistics` successive frames differ and seed repeats, luminance changes variance; `shadowNoise` dark patch stronger than bright, chroma and luma differ; `analogEdges` chroma edge width > luma; `headSwitchLocalization` disturbance only configured bottom band; `coherentDropout` bounded event duration; `filmPristine` no wear at zero; `digitalNoTape` incompatible tape pass refused; `cadenceHistory` moving edge changes, static frame no arbitrary comb mask; `highlightDiffusion` bright source only; `zeroBypass` every optional module zero neutral within fixture tolerance.
- [ ] Run `./gradlew :render-gl:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.render_gl.EffectBehaviorTest` before modules; fail. Run each family as its own reviewable test/implement/verify/commit cycle using the same test class (filter method names as necessary), in order: optics, electronic and film, grade, sampling, analog transport, digital transport. Each family must pass and be reviewed before the next; do not wait until all effects are implemented.
- [ ] Implement registry and ordered passes: separable filtering, film coordinate grain, controlled weave and exposure variation, luminance/chroma-dependent electronic noise, profile tone, signal bandwidth/delay, jitter and damage events, digital blocks/holds. Use validated source frame history, not decorative scanline masks or random frame-wide glitches. Every parameter changes measured input where supported; classify unqualified creative overrides explicitly.
- [ ] Repeat tests PASS; keep representative analog/digital/film experimental slices for Task 12. Verify registry has exactly all launch IDs and zero extension modules exposed.
- [ ] Commit each completed family with "implement physical <family> effect passes"; final registry verification commit "validate effect family registry".

### Task 12: One renderer across live preview, Studio frame and offline encode

**Files:** Create `media/src/main/kotlin/com/foundfootage/media/RenderPipeline.kt`, `FrameDecoder.kt`, `DerivativeEncoder.kt`, `StillRenderer.kt`, `media/src/androidTest/kotlin/com/foundfootage/media/RenderParityTest.kt`; modify `capture/src/main/kotlin/com/foundfootage/capture/CameraXSource.kt` and `app/src/main/kotlin/com/foundfootage/app/AppGraph.kt`.

**Interfaces:** `data class RenderRequest(val source:SourceHandle,val recipe:ResolvedRecipe,val trim:Trim?,val crop:Crop,val output:OutputSpec,val tempPath:String)`; SourceHandle is defined in render-core (Task 3); media never imports projects. `interface RenderPipeline { suspend fun render(request:RenderRequest,onProgress:(Double)->Unit):RenderOutcome; fun cancel(); suspend fun previewFrame(request:RenderRequest,ptsUs:Long,target:RenderTarget) }`; `RenderOutcome` success temp path or canceled/error. Implement ADR-proven codec path.

- [ ] Test `sameRecipeFrame` same source/time/tier neutral and active passes agree within test-fixture tolerance (proposed mean absolute channel error ≤3/255 pre-encode, report codec differences separately), crop and overlay placement identical, defect event onset agrees within one output frame; `jpegValid` rotation/crop correct, no history from another clip; `monoSilent` valid no-audio video; `exportDuration` 60 s matches source ±1 frame plus mux tolerance, timestamps monotonic.
- [ ] Run `./gradlew :media:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.media.RenderParityTest`, FAIL.
- [ ] Implement same render-core/GL engine for live preview and offline decode/render/encode, with explicit tier, fixed seed, source PTS, bounded pre-roll, normalized source geometry. Live preview may lower internal sample resolution, not change recipe meaning. Write validated temporary progressive AVC MP4 and JPEG; buffer/encode timestamps not real interlaced files. No duplicate UI rendering into video.
- [ ] Repeat PASS physical Pixel; compare film/analog/digital experimental samples in motion and source metadata. Record unqualified modules.
- [ ] **Gate R:** source neutral, shared frame/temporal contracts, render/playback parity. Do not build finished presets on a failed spine.
- [ ] Commit "unify camera preview and source-based derivative rendering".

## Workstream D — Camera, reference and scene collection

### Task 13: Reference provenance, calibration targets and measurements

**Files:** Create `qa/reference/manifest.json`, `qa/reference/dossier-template.md`, `qa/reference/review-rubric.md`, `qa/reference/README.md`, `qa/fixtures/chart-spec.md`, `presets/src/main/kotlin/com/foundfootage/presets/CalibrationGate.kt`, `presets/src/test/kotlin/com/foundfootage/presets/CalibrationGateTest.kt`.

**Interfaces:** `data class ReferenceClip(val id:String,val profile:Ref,val scene:String,val durationUs:Long,val origin:String,val rights:String,val distributionAllowed:Boolean,val sha256:String?,val observations:List<String>)`; `data class Review(val device:Int,val restraint:Int,val plausibility:Int)`; `fun profileQualified(clips:List<ReferenceClip>,reviews:List<Review>,observedTraits:Int,temporalTrait:Boolean,obviousMismatch:Boolean):Boolean`; `fun sceneQualified(reviewsBySource:Map<String,List<Review>>):Boolean`.

- [ ] Test `insufficientRights` clip missing authorization/rights rejected, `threeScenesRequired` daylight/indoor_lowlight/motion_transition each required and target ≥10 seconds; `medianDeviceAndRestraint` ≥3 independent reviewers and median ≥4 for both; `nearestNeighborTraits` ≥3 traits including temporal/signal, no unresolved mismatch; `twoDistinctSceneSources` median ≥4 on each of ≥2 sources; `restrictedInternalOnly` must not enter bundled manifest.
- [ ] Run `./gradlew :presets:testDebugUnitTest --tests '*CalibrationGateTest'`, FAIL.
- [ ] Implement gate with strict manifest validation and evidence refs; collect lawful references only after approval to execute. For each camera, record actual equipment, transfer, format, lighting, unknowns, rights, checksums and observations; three scene types. Chart: neutral/color patches, saturated edges, fine text, foliage/sky, moving edges, fluorescent, point lamps, pan/bright transition. Measure edge widths, noise power/temporal spectra, tone curve/clipping, cadence, event shape under matched conditions; document uncertainty and transfer differences. Do not fabricate data, copy protected scenes or use generative assets. Mark unavailable references and independent reviewers as blockers, no paid acquisition presumed.
- [ ] Repeat PASS. Produce manifest counts and a dossier for each camera or explicit missing-evidence report. No real footage checked into repository unless permitted; use reference IDs and local ignored paths.
- [ ] Commit "define calibration evidence and authenticity qualification".

### Task 14: Calibrate eight distinct camera profiles

**Files:** Create `presets/src/main/resources/catalog/cameras-v1.json`, `qa/reference/profiles/{vhs_home,vhsc_family,hi8_field,minidv_handheld,pocket_digital,super8_color,film16_documentary,cctv_analog}.md`, `presets/src/test/kotlin/com/foundfootage/presets/CameraCatalogTest.kt`; modify CatalogImpl.kt (Task 4).

**Interfaces:** Catalog.camera(Ref) returns profile including complete node refs/params, dossier ID, calibration status. Launch exposure only when Task 13 gate passes; separately labeled experimental views permitted in debug/personal tests.

- [ ] Write `CameraCatalogTest.exactProfileSet`: asserts all IDs below, cadence and 4:3 aspect, mandatory real modules, compatible domain and degrees of differentiation; `pristine` no active damage by default; `unqualifiedHidden` catalog launch query excludes profiles failing evidence; `vhsSharedMedium` VHS/C tape modules same family, distinct front-end metrics; `digitalNoAnalogTransport`; `filmNoTape`.
- [ ] Run `./gradlew :presets:testDebugUnitTest --tests '*CameraCatalogTest'`, FAIL.
- [ ] For every row, instantiate full inherent recipe, calibrate against Task 13 dossier (no invented calibrated constants). Record module version, parameter values/ranges and observed references; review motion and neutral baseline. Complete in separate reviewable commits per profile or paired VHS family.

| ID | Domain | Virtual cadence | Required differentiation |
|---|---|---|---|
| vhs_home | ANALOG | 30000/1001 | soft luma/chroma, limited response, field-aware movement |
| vhsc_family | ANALOG | 30000/1001 | same medium, consumer optics and autoexposure lag distinct front end |
| hi8_field | ANALOG | 30000/1001 | higher apparent detail, CCD shadow/chroma texture |
| minidv_handheld | DIGITAL | 30000/1001 | sharper edges, field-aware movement and digital sampling |
| pocket_digital | DIGITAL | 15/1 | low detail/cadence, hard highlights, compact electronics |
| super8_color | FILM | 18/1 | film grain/halation, weave and exposure variation |
| film16_documentary | FILM | 24/1 | narrower grain response, distinct cadence and modest weave |
| cctv_analog | CCTV | 15/1 | low detail/narrow range, optional monochrome, no false stabilization |

- [ ] Repeat tests PASS; independently assess matched clips, camera-only and condition enabled. Run blinded review (≥3 reviewers, median ≥4 device behavior and restraint); calculate differences honestly. Release flag only when observed evidence passes. If any fail, keep experimental, report missing facts and obtain explicit approval before reducing eight-camera scope.
- [ ] Commit "calibrate eight versioned camera profiles" (record subcommits for each dossier).

### Task 15: Atmospheres, medium conditions, sixteen scenes, overlay and audio

**Files:** Create `presets/src/main/resources/catalog/atmospheres-v1.json`, `conditions-v1.json`, `scenes-v1.json`, `presets/src/test/kotlin/com/foundfootage/presets/SceneCatalogTest.kt`, `render-gl/src/main/kotlin/com/foundfootage/render_gl/OverlayPass.kt`, `media/src/main/kotlin/com/foundfootage/media/AudioProcessor.kt`, `media/src/test/kotlin/com/foundfootage/media/AudioProcessorTest.kt`, `media/src/androidTest/kotlin/com/foundfootage/media/OverlayTest.kt`; modify Modules.kt, CatalogImpl.kt and RenderPipeline.kt.

**Interfaces:** Catalog.atmosphere/condition/scene; `fun selectScene(ref:Ref,catalog:Catalog,seed:Long):Selection`; `fun switchCamera(selection:Selection,ref:Ref):Selection`; `fun adjustStrength(selection:Selection,atmosphere:Double,condition:Double):Selection`; `fun processPcm(input:FloatArray,channels:Int,sampleRate:Int,recipe:AudioRecipe,seed:Long,startSample:Long):FloatArray` with documented same-duration output, optional mono; overlay nodes Stage.GRAPHICS_PRE or GRAPHICS_POST.

- [ ] Write tests `exactSceneIDs` all sixteen below, `independentGradeCondition`, `pristineNoDamage`, `completeSelectVsCameraSwitch`, `zeroGradeBaseline`, `noDecorativeDefaults` overlay NONE/audio ORIGINAL across catalog unless user explicitly adds; `audioBypass` exact samples, `mute` zero/missing track, `duration` sample frames unchanged, `boundedPeaks` abs≤1, `seededHiss` same seed identical; `graphicsPlacement` pre effects degrade overlay vs post does not, custom date leaves actual metadata unchanged, no UI labels captured.
- [ ] Run `./gradlew :presets:testDebugUnitTest --tests '*SceneCatalogTest' :media:testDebugUnitTest --tests '*AudioProcessorTest'` and `./gradlew :media:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.media.OverlayTest`, FAIL.
- [ ] Implement six grades neutral, liminal, nostalgia, dream, uncanny, dread; condition IDs pristine, used, recovered, corrupted mapped by domain. Build scenes exactly from spec §8.3 camera/grade/condition mapping: lot_last_car, lot_b2, lot_closing, lot_watch; hotel_corridor, hotel_pool, hotel_play, hotel_memory; resort_1997, resort_forgotten, resort_monsoon, resort_last_day; forest_archive, forest_lost; corridor_empty, mall_dead. Tune scene overrides with two distinct authorized real source clips each, not random presets. Add controlled audio EQ, optional mono, compression, hiss only on compatible analog conditions, limiter/dropouts, no fabricated voices/music. Original overlay graphics and optional actual/custom date/elapsed/REC, before/after medium; no provider branding.
- [ ] Repeat tests PASS; obtain independent scene median ≥4 plausibility on two sources each, record restrictions, concept differences, play at normal speed; clear source and default bypass.
- [ ] **Gate K:** eight calibrated cameras and sixteen justified scene recipes, or explicit scope-change approval; no decorative thumbnail assets yet.
- [ ] Commit "curate complete scenes and independent audio graphics controls".

## Workstream E — Hybrid Studio and derivative lifecycle

### Task 16: Import validation, source geometry, trim and non-destructive Studio edits

**Files:** Create `media/src/main/kotlin/com/foundfootage/media/ImportValidator.kt`, `ImportSource.kt`, `media/src/test/kotlin/com/foundfootage/media/ImportValidatorTest.kt`, `media/src/androidTest/kotlin/com/foundfootage/media/ImportTimelineTest.kt`, `app/src/main/kotlin/com/foundfootage/app/studio/StudioModel.kt`, `app/src/test/kotlin/com/foundfootage/app/studio/StudioModelTest.kt`.

**Interfaces:** `data class MediaFacts(val mime:String,val bytes:Long,val size:Size,val durationUs:Long,val maxFps:Double,val isHdr:Boolean,val codecSupported:Boolean,val rotation:Int,val hasAudio:Boolean)`; `fun validateImport(facts:MediaFacts,qualifiedHevc4k:Boolean):ImportDecision` (accept or rejection reason); `interface ImportSource { suspend fun importUri(uri:String):SourceHandle }`; `data class EditSnapshot(val recipe:ResolvedRecipe,val trim:Trim?,val crop:Crop)`; `class StudioModel` exposes StateFlow<EditSnapshot>, `fun changeRecipe(recipe:ResolvedRecipe)`, `fun trim(value:Trim)`, `fun crop(value:Crop)`, `fun undo()`, `fun redo()`, `fun compare(enabled:Boolean)`, `suspend fun save()`.

- [ ] Tests `boundaryImport` 2 GiB/600000000 µs/1080p60 accepted, each over limit rejected; 24 MP accepted, >24 MP rejected; `hevc4kRequiresQualification`; unsupported HDR/codec returns explicit reason; `vfrRotateTrim` imported 90° rotation, variable PTS and non-frame-aligned trim valid monotonic output, correct orientation; `seekWarmup` no prior clip contamination; `undoRedo` exact prior recipe/trim/crop restores, redo cleared after fresh edit; `immutableOriginal` hash unchanged after edits and export.
- [ ] Run `./gradlew :media:testDebugUnitTest --tests '*ImportValidatorTest' :app:testDebugUnitTest --tests '*StudioModelTest'`; device ImportTimelineTest; expected FAIL.
- [ ] Implement Photo Picker access via persistable grant or consented app-owned copy, never rewrite user file. Validate metadata before decoding, no size integer overflow; reject unsupported HDR with conversion suggestion unless tested converter. Crop normalized source, trim bounds and durations, bounded history warmup for VFR; stills no fabricated temporal frames. Persist exact recipe/edit state in repository, session undo/redo, compare source if present; if source removed explain further-effect-only limitation.
- [ ] Repeat PASS in JVM/instrumentation; qualify Pixel SDR HEVC/4K30 separately; reject unsupported cases until evidence.
- [ ] Commit "support safe media import and reversible Studio edits".

### Task 17: End-to-end foreground derivative workflow and publication

**Files:** Create `media/src/main/kotlin/com/foundfootage/media/MediaStorePublisher.kt`, `app/src/main/kotlin/com/foundfootage/app/studio/RenderCoordinator.kt`, `app/src/androidTest/kotlin/com/foundfootage/app/RenderLifecycleTest.kt`; modify RenderJobs.kt in Task 6, RenderPipeline.kt in Task 12.

**Interfaces:** PublicationPort is defined in render-core by Task 6; MediaStorePublisher implements this core port, using unique job association and pending visibility; `interface RenderCoordinator { suspend fun renderNow(projectId:String); suspend fun defer(projectId:String); suspend fun cancel(projectId:String); suspend fun retry(projectId:String); val progress:StateFlow<RenderStatus> }`; states include pending, active(progress in [0,1]), success(publication), error(reason).

- [ ] Tests `captureToDerivative` 60s clean retained, valid derivative opens standard player, audio sync marker offset at start/end ≤80 ms, length ±1 output frame plus documented mux tolerance; `cancelRetry` no published partial, source and recipe preserved; `deferThenRecord` explicit state and next capture accepted; `backgroundNoRender` stop/defer and restore pending after restart; `storageExhausted` failure no source loss, retry; `retentionOffAfterSuccess` deletes only valid owned temp after successful publication; `shareMediaStore` content URI readable through standard share intent without leaking file path.
- [ ] Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.RenderLifecycleTest`, FAIL.
- [ ] Wire coordinator to exclusive queue, source validation, progress/ETA, render temp, validated MediaStore pending→published, recover job by durable association, Share sheet. Cancel at safe boundary, run foreground only, support restart from beginning. No background notification service. Use actual metadata without sensitive location by default; custom timestamps no effect on real file date.
- [ ] Repeat PASS, test process termination before/after publish on physical device and storage pressure. Validate playable AVC/AAC SDR progressive output (or silent) and JPEG.
- [ ] Commit "publish safe derivatives through foreground render jobs".

### Task 18: Full camera, Looks, Adjust, Studio and Archive functional shell

**Files:** Create `app/src/main/kotlin/com/foundfootage/app/looks/LooksScreen.kt`, `app/src/main/kotlin/com/foundfootage/app/looks/AdjustScreen.kt`, `app/src/main/kotlin/com/foundfootage/app/studio/StudioScreen.kt`, `app/src/main/kotlin/com/foundfootage/app/archive/ArchiveScreen.kt`, `app/src/main/kotlin/com/foundfootage/app/AppNavigation.kt`, `app/src/main/res/values/strings.xml`, `app/src/androidTest/kotlin/com/foundfootage/app/CreatorFlowTest.kt`; modify MainActivity.kt, CaptureScreen.kt, AppGraph.kt.

**Interfaces:** Screen state from CaptureController, Catalog/PresetStore, StudioModel, repository and RenderCoordinator. `AppNavigation` routes Capture, Looks, Adjust, Studio(projectId), Archive; Looks/Adjust can appear over viewfinder; all controls real or disabled with reason.

- [ ] Tests `offlineCaptureReviewExport` navigate to snapshot, record, review, save, share with network unavailable; `permissionDeniedImportOnly` import and edit with camera denied; `presetFavoriteDuplicateReset` catalog/live state changes correctly; `deleteSourceWarning` confirmation independent from derivative deletion; `unavailableFocusDisabled`; `photoVideoMode`; `progressCancelDefer`; `sourceCompareLostState` explains absence, not blank fake comparison. TalkBack semantic labels available; engineering preview explicitly marked.
- [ ] Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.CreatorFlowTest`, FAIL.
- [ ] Implement accessible unstyled functional shell: source retention/storage, timer/mic, hardware controls, look cards, camera/atmosphere/condition independent controls, quick strengths, advanced parameter sliders/reset/disable, Studio trim/crop/compare/undo/redo, Archive source/derivative availability and error/retry, actual render results. Permit only real thumbnails from authorized source or neutral target in test shell. No production visual design yet.
- [ ] Repeat PASS on physical device and emulator appropriate cases; no network permission, no mocked production result. Validate primary workflow in portrait/landscape.
- [ ] **Gate S:** full functional hybrid path, Q3/Q5/Q8/Q9/Q10/Q11/Q12/Q15; owner can assess unstyled workflow without approving visuals.
- [ ] Commit "connect operational camera and non-destructive Studio".

## Workstream V — Professional original interface identity

### Task 19: Reference collection and three original concepts

**Files:** Create `qa/design/reference-manifest.md`, `qa/design/concepts/concept-a.md`, `concept-b.md`, `concept-c.md`, `qa/design/concept-review.md`. Concept mockups may be approved original design-tool artifacts stored as documented references; actual imagery original/authorized, no AI thumbnails.

**Interfaces:** concept packages define typographic hierarchy, materials/texture, color palette, navigation, recording controls, Looks/Adjust, Archive/Studio and error/permission/progress states; no production component styles.

- [ ] Establish checklist before design: 3 genuinely distinct directions, source provenance, no cloned proprietary layout, no decorative slash in UI copy, fine grain outside media, clear controls, legible labels and real footage assets.
- [ ] Collect hardware/control surface and archival typography references with attribution/rights; use as inspiration only. Develop three substantially different original designs (e.g. field instrument, archive editorial, compact optical device), not cosmetic recolors. Keep all interaction requirements common.
- [ ] Inspect concepts against checklist; reject generic card grids, glow, faux telemetry, gratuitous grain and nonfunctional controls; identify what each sacrifices in density/readability. Provide comparison to owner.
- [ ] **Stop for concept selection.** Do not implement production visuals. Record owner decision (not implied by selection of professional hybrid).
- [ ] Commit concept docs only: "explore original archival interface concepts".

### Task 20: Prototype chosen design and obtain explicit final visual approval

**Files:** Create `qa/design/design-system.md`, `qa/design/prototype-checklist.md`, `qa/design/approved-visual-identity.md`, `qa/design/asset-manifest.json`; save prototype screenshots/artifacts in `qa/design/prototypes/` with rights and exact versions.

**Interfaces:** approved tokens for colors, type, scale, grain texture, spacing, component states, motion and accessibility; copy inventory; reference package for production code.

- [ ] Start rubric test: actual camera composition clear; record state unmistakable; Looks/Adjust on demand; source retention and Studio actions understandable; every control maps to existing function; all important states visible at device size; portrait/landscape and large type; zero decorative slash labels.
- [ ] Prototype camera, Looks, Adjust, Archive, Studio and permission/error/render/defer/empty states; use genuine authorized matched frames rendered by engine when available, otherwise neutral calibration target explicitly labeled. No generated footage, fake equipment readouts or imitation of commercial software.
- [ ] Inspect device-sized mockups in bright/dark conditions, high contrast, TalkBack semantic intent, 48dp target, reduced-flash behavior. Revise until checklist passes. Record exact approved fonts/license, texture provenance/procedural texture parameters, icons, token values and component anatomy.
- [ ] **Gate V0: ask owner to explicitly approve final concept, component system and prototypes.** Record exact reviewed version and approval; unresolved approval blocks Task 21 only. No agent may approve on owner's behalf.
- [ ] Commit approved docs/assets: "record approved visual identity and interaction prototypes".

### Task 21: Production Compose design system and visual integration

**Files:** Create `app/src/main/kotlin/com/foundfootage/app/design/ArchiveTheme.kt`, `DesignTokens.kt`, `CameraControls.kt`, `GrainSurface.kt`, `app/src/androidTest/kotlin/com/foundfootage/app/VisualIdentityTest.kt`, `app/src/test/kotlin/com/foundfootage/app/CopyPolicyTest.kt`; modify Task 18 screens and strings.xml; add only approved assets under app/src/main/res.

**Interfaces:** Compose theme and reusable components (control enabled/disabled, recorded state, status/progress, sheet, thumbnail, grain material); consumes approved tokens and existing screen/model contracts. No engine or persistence behavior change.

- [ ] Tests `approvedTokens` values from actual approval record match; `noDecorativeSlash` scan all app-owned localized labels/accessibility/error strings and rendered text including dynamic format templates; assert no "/" or Unicode slash-like decorative separator except documented necessary external/technical/user literal content; `thumbnailProvenance` bundled thumbnails are authorized and processed engine outputs; `largeTextAndLandscape` critical action visible, no clipping, text scaling, contrast; `reducedFlash` no auto-flashing preview thumbnail or unsolicited UI glitch; `controlsWork` retain functional instrumentation.
- [ ] Run `./gradlew :app:testDebugUnitTest --tests '*CopyPolicyTest'` and `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.VisualIdentityTest`, FAIL before approved design integration. Do not run against unapproved aesthetic.
- [ ] Implement reusable original native components matching approved prototypes, fine grain as subtle UI material (not record output), meaningful type and functional markings; adapt each screen without excess labels, generic gradients/glows/pills or random glitch animations. Preserve accessibility, daylight contrast, layout and no decorative slashes.
- [ ] Repeat PASS. Capture screenshots for each screen/state at actual device size and large text in both orientations. Compare against approved references, perform hands-on visual inspection, fix overlaps, color contrast, readability and unwanted filler.
- [ ] **Gate V:** owner reviews implemented visual identity and Q16; no approval inferred from automation.
- [ ] Commit "apply approved original native archival interface".

## Workstream F — Qualification and personal release

### Task 22: Full integration regression and error matrix

**Files:** Create `app/src/androidTest/kotlin/com/foundfootage/app/AcceptanceTest.kt`, `qa/device/functional-matrix.md`, `qa/fixtures/fixture-manifest.json`; update CI workflow, README and targeted tests as bugs found.

**Interfaces:** all previous modules; Q1–Q16 in spec, each marked pass/fail/blocked with evidence.

- [ ] Write regression assertions for Q1–Q16 (traceability table below). Include real camera/mic denied, lens unavailable, orientation and front mirror, background, interruption, thermal notification, camera busy, external-uri revocation, disk/mux failure, restart/recovery, wrong preset version, offline import/export, no UI burn-in and original hash. Inject failures through fakeable services in host/device tests; real-device media outputs must be inspected.
- [ ] Run `./gradlew assembleDebug testDebugUnitTest lintDebug` and per-module connectedDebugAndroidTest, then `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.AcceptanceTest`. New regression when a real bug discovered must first fail. Record initial observed deficits rather than manufacturing a failure.
- [ ] Implement only fixes necessary to satisfy checks; follow systematic debugging and test-first approach; no scope expansion or threshold weakening.
- [ ] Repeat all checks PASS. Verify dependency lock, no unauthorized media, no network/location permissions, no release debug routes or placeholder controls. Record unavailable devices/reference reviewers as blocked; don't label them passed.
- [ ] Commit "qualify end-to-end functional acceptance and recovery".

### Task 23: Physical device performance, calibration and accessibility qualification

**Files:** Create `qa/device/pixel10-release.md`, `qa/device/secondary-release.md`, `qa/device/gpu-timing.csv`, `qa/device/visual-review.md`, `qa/device/accessibility.md`, `app/src/androidTest/kotlin/com/foundfootage/app/SustainedCaptureTest.kt`; edit relevant renderer/app code only if evidence demands.

**Interfaces:** measured calibration and physical devices evidence; no fabricated result.

- [ ] Before testing define cases and log exact OS/revision, room temperature, thermal status, tier/source resolution/duration and profile. Release-mode build and real physical Pixel plus one non-Pixel API≥29. Test 60s AV marker, normal preview, sustained 10 min HD representative analog/digital/film, 20 capture/stop/review cycles, repeated import/export; no invalid files/locks/crashes; report memory/GPU disposal, throughput separate from creative cadence, interruptions/thermal fallback disclosed. Test warmed first valid frame ≤2.0 s target, ≥27 displayed fps, p95 ≤33.3 ms, 60s offline export ≤2× duration target, A/V offset ±80 ms.
- [ ] Run `./gradlew :app:assembleRelease` with authorized test signing configuration (never commit keys), install test release APK locally with user authorization, run the qualified release benchmark harness (instrumentation variant matching release optimization or explicit external timer/logging). Run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.foundfootage.app.SustainedCaptureTest` for lifecycle regressions; do not substitute DEBUG throughput for release evidence.
- [ ] If metrics fail, investigate and optimize pass fusion/texture allocation/internal preview tier. Keep recipe semantics, duration and crop identical. If thermal/codec/storage limitation requires explicit stop or lower tier, validate and disclose; no undisclosed quality drop. Do not weaken gates silently.
- [ ] Replay Task 13–15 blind/physical comparison evidence: ≥3 reviewers, median ≥4, three distinguishable traits, two scene sources, no must-have mismatches; inspect all production recipes and every visual state. TalkBack, large text, target sizes, reduced-flash, color contrast, no decorative slash. Record test results, screenshots and dataset provenance without bundling restricted footage.
- [ ] **Gate P0:** metrics/acceptance evidence complete; missing physical second device, reference clips, independent reviewers or approval = blocked, not release-ready. Discuss deviations/necessary scope change with owner.
- [ ] Commit "document physical device and calibration qualification".

### Task 24: Personal/test APK packaging and release audit

**Files:** Create `docs/release/personal-test-checklist.md`, `docs/release/known-limitations.md`, `docs/release/build-manifest.md`; modify README, app build config and packaging rules only as needed.

**Interfaces:** validated signed personal/test APK, reproducible source revision and manifest, install instructions; no public release or account.

- [ ] Review checklist: all Q1–Q16 passed or explicitly approved exception, signed artifact version/checksum documented, no unqualified profiles advertised, no test assets/licenses bundled improperly, no fake recording claims, no debug flags or hidden background permissions, source deletion policy and local/offline guarantee verified. Test audit fails until every gate has evidence.
- [ ] Run `./gradlew clean assembleRelease testDebugUnitTest lintDebug`; verify package manifest via Android build tooling and artifact signature with `apksigner verify --verbose`; compute SHA-256. Install and open on reference device only with user authorization; no public Play upload. Verify airplane-mode workflow after fresh install.
- [ ] Write truthful known limitations: exact supported hardware/tier, simulation not genuine historical hardware/IR/interlacing or full-sensor RAW, deferred render, supported media, no dual encoding unless qualified. No forced watermarks. Preserve build provenance and exact dependency lock.
- [ ] **Gate P:** present tested APK and evidence to owner; do not call project production-complete when any mandatory gate is blocked. Commit "prepare qualified personal test APK".
- [ ] Follow superpowers:verification-before-completion and appropriate finishing workflow only after actual execution; user has not authorized it yet.

---

## 4. Acceptance traceability

| Spec requirement | Owning tasks | Evidence |
|---|---|---|
| Q1 Capture and release | 8, 12, 17, 22, 23 | 60s clean/filtered device output; readable, geometry, time |
| Q2 Photo | 8, 12, 22 | JPEG orientation and retained source |
| Q3 Retention | 5, 6, 17, 22 | ON/OFF, failure, cancel, crash, external immutable |
| Q4 Preview/export | 9–12, 23 | same source/time/recipe, neutral chart, codec tolerances |
| Q5 Presets | 3, 4, 14, 15, 18, 22 | catalog counts, reset, compatibility, clone and JSON |
| Q6 Temporal | 10, 11, 12, 16 | deterministic seed, event schedule, VFR, reset/pre-roll |
| Q7 Hardware | 7, 8, 22 | actual camera controls and absence cases |
| Q8 Lifecycle | 6–8, 17, 22, 23 | permissions/background/orientation/storage/thermal |
| Q9 Export/defer | 6, 17, 18, 22 | exclusive jobs, cancellation, durable pending and idempotence |
| Q10 Audio | 15, 17, 23 | DSP duration/limit, silent, sync ≤80ms |
| Q11 Data safety | 3–6, 16, 22 | schema rejection, immutable store and file ownership |
| Q12 Offline | 1, 18, 22, 24 | no runtime network dependency, real airplane-mode flow |
| Q13 Accessibility | 18, 20–23 | TalkBack/large text/contrast/reduced-flash |
| Q14 Neutral | 9, 11, 12, 22 | color charts, black borders, transform bypass, clean hash |
| Q15 Import | 9, 10, 16, 22 | size/duration/codec/VFR/rotation/source pixels |
| Q16 Visual identity | 19–21, 23 | 3 concepts, owner approval, real assets, no slash and screen audit |
| §7 and §14.3 authenticity | 13–15, 23 | rights manifests, camera dossiers, comparisons, blind ratings |
| §14.2 performance | 2, 9, 12, 23 | actual reference-device timings, thermal and resource checks |
| §15 extensibility | 1, 3, 4, 11, 24 | dependencies locked, schema/module versions, tests and release evidence |

## 5. Gate protocol and owner decisions

- **Do not start implementation yet.** Approval of the product spec is not permission to run this plan.
- On execution, gate F needs access to the Pixel 10, USB/debugging authorization or user-provided test session, and a working SDK/JDK. No assumption of remote physical-device access.
- Gate K depends on a lawful reference collection and independent reviewers. Authorized/appropriately licensed clip shortage is a blocker for production classification, not an instruction to obtain footage or equipment at cost. The user must decide whether an experimental build, acquisition or narrower catalog is acceptable.
- Gate V requires a separate user decision on the actual visual design. The prior approval was for the direction and constraints only. No design-system theme implementation beyond functional shell before final visual approval.
- Gate P requires at least one non-Pixel physical device and qualification artifacts; optional optimized dual-stream recording remains an extension, as does 4K60 capture, public distribution, multi-track editing and iOS.
- Each task's reviewer should check correct file boundaries, tests with real assertions, evidence, no fake features, no accidental source deletion, module contracts and spec conformance. Any planned deviation changing user-visible promise requires explicit approval, not a silent implementation choice.

## 6. Self-review and plan handoff

- Spec coverage: Q1–Q16 mapped; data model and media constraints represented; all launch effect families in Task 11 and audio/graphics Task 15; all environmental look IDs and camera cadences listed; references/visual review and actual-device gates assigned.
- File and interface check: exact primary files supplied; SourceHandle and Publication have one definition in render-core to preserve one-way imports. Private codec/GL adaptation deliberately gated by ADR-002; no assumption that an alpha integration or simultaneous stream encoding works. Use resolved snapshot rather than live mutable selections. Source state and derivative state separated.
- Failure review: five Review Focus classes explicitly tested in Tasks 4, 6, 8, 10, 16, 17; Q16 tests and visual/manual checks both required.
- Dependencies: pins listed where verified; remaining exact supporting pins must be resolved and recorded before code scaffold verification; no version or qualification result asserted without evidence.
- Scope: staged vertical slices, not a generated monolithic app. The engine and UI visual direction separate. Track checkboxes only after actual successful execution and retain failure evidence.
- Choices proposed in this plan: package namespace, module names, 1 MiB preset import ceiling, fixture parity tolerances, SDK 36 target for personal/test APK, version baselines and foreground scheduler design. These are engineering decisions for review, not previously user-specified exact values.
- No Git repository was present when planning. Exact repository location and real device/reference access must be confirmed before execution; this document and approved spec are presently the project artifacts, not a committed application.

**Execution recommendation after approval:** subagent-driven task-by-task development and fresh independent review, due to the tightly linked state, timing, codec, rendering and source-retention contracts and high cost of losing original footage. Native sequential execution is a viable lower-overhead alternative, with equivalent gates and final review. Confirm plan and execution approach before starting; do not consume implementation resources in this planning turn.


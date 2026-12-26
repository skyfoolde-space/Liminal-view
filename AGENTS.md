# AGENTS.md — Found Footage

**Session 01 · 2026-12-26 · Owner authorization D20.** Development may proceed in dependency-aware parallel slices including camera, rendering, experimental catalogs, Studio, storage and a functional engineering interface before physical qualification. The earlier sequential implementation holds below are historical. Gate F still requires measured Pixel 10 evidence and owner review. Calibration, safety, visual approval and release gates still apply.

This file is the permanent project contract for Codex and other development agents. Read it before doing work. Found Footage is an original Android camera and non-destructive Studio for personal, believable found footage. It is **not** an AI horror generator, a generic VHS filter, a game, a social platform, or a copy of an existing app.

## 1. Required context and authority

At the beginning of every task, read:

1. `docs/superpowers/specs/2026-12-25-found-footage-design.md` — approved revision 1.1, the authoritative product specification.
2. `docs/creative-direction.md` — the owner's aesthetic intent, differentiation and anti-slop rules.
3. `docs/decision-log.md` — approved, proposed, rejected and still-pending decisions.
4. `docs/development-progress.md` and relevant Git history — verified state, blockers and the next permissible task.
5. `docs/superpowers/plans/2026-12-25-found-footage-implementation.md` — the approved 24-task implementation plan; read the relevant task and its dependencies in full before editing.
6. For camera research and calibration, `qa/reference/README.md`, its manifest, dossier and rubric; `qa/fixtures/chart-spec.md`.
7. For setup, `docs/adr/001-toolchain.md` and `docs/codex-cloud-handoff.md`.

The approved spec has precedence over implementation suggestions. An explicit owner-approved later decision may change requirements; update the spec, plan and decision log together. Do not silently reinterpret them. The creative guide preserves intent and examples; it does not expand approved release scope. If a document appears contradictory, identify exact text and seek a decision only when it changes product behavior, gate sequencing or approved scope.

## 2. Non-negotiable product rules

- Camera-first hybrid: live filtered preview, clean photo/video capture and a source-based final render. Source retention ON by default; original stays intact on failure. One shared deterministic recipe and GPU graph across live, Studio and export. Optional simultaneous direct filtered encoding is NOT launch-required.
- Native Android Kotlin, Jetpack Compose, CameraX with capability-gated Camera2, OpenGL ES 3/EGL, Media3 or MediaCodec where validated, local JSON and Room. API 29 minimum, Pixel 10 primary qualification, one additional physical Android device. Use stable maintained dependencies, pin compatible versions after checking official documentation; no alpha-only core route without approval.
- Offline core. No accounts, network uploads, analytics, background recording/render, location permission, forced watermark or soundtrack. Use real hardware controls only when supported.
- Eight distinct camera profiles, sixteen environmental looks, six atmospheres, four media conditions at launch; do not expand count before quality or silently reduce approved scope. Keep unqualified profiles experimental. Default pristine, neutral audio, no burn-in. Real footage and real surroundings remain recognizable.
- Default compatibility export: progressive SDR H.264 MP4, AAC if enabled, 30 fps; JPEG stills; 4:3 and 16:9 with correct portrait equivalents. Source retention, import bounds, exact sizes and temporal requirements in spec section 12 are binding.
- Save source and derivative as separate artifacts, validate before publish, safely recover after interruption, preserve external originals, never claim success on a partial file. One heavy render at a time; defer with persistent state. No hidden simultaneous heavy capture/export.

## 3. Creative standards

- Simulate recording equipment rather than just coloring images. Each profile needs physically plausible optics, grain/noise, color response, virtual cadence, medium and damage behavior. Grain must be scale-, light- and time-aware; distinguish film, electronic and analog signal noise. VHS/C share VHS medium physics but have distinct front ends. Digital artifacts are not VHS glitches.
- Horror comes from ordinary vacant spaces, uncertainty, believable camera movement, atmosphere and original environmental audio. Make good footage with deterioration disabled. No generated entities, invented locations, forced shake, static dust overlays, random whole-frame glitch spam, universal green night vision, or cloned film scenes. Simulated night vision is not real infrared.
- Genuine, authorized photos/frame captures for thumbnails, processed by our own engine. Use real camera references, provenance, matched neutral source, motion review and blind evaluation. No fabricated film claims, calibration numbers, rights, scores or generated reference footage.
- UI: professionally authored, tactile archival camera instrument. Charcoal/matte black, restrained fine grain, legible distinct typography, restrained amber/ivory and recording red as direction only. No generic gradients/glow, excess cards/pills, random glitch animations, fake readouts, unnecessary badges or VHS decoration beyond the actual viewfinder.
- **NO decorative slashes in app-authored headings, labels, navigation, controls, error text or accessibility strings.** Use natural words, spacing, a centered dot or a meaningful separator. Technical paths, genuine filenames, user/system content, ratios with colons and required literal syntax are exempt. No artificial blanket slash substitution or rewriting actual source names.
- Final visual identity is NOT approved. Produce three substantially different original concepts, then a chosen prototype and exact design system; obtain explicit owner approval before production styling. A labeled accessible engineering shell is allowed. Do not copy proprietary layouts or use generated thumbnails.
- The owner's quality bar: professional, restrained, authentic, maintainable, coherent, and useful. State uncertainty; fewer well-qualified effects beat many look-alikes. See creative direction for detailed application.

## 4. Execution workflow

- Resume the approved task sequence from actual progress, not from memory. No redoing completed verified work or initializing a second repository. Work on a task branch, not main by default. Keep small reviewable commits and do not push, merge, publish, spend money, access personal accounts or acquire media/equipment without authorization.
- Apply Superpowers subagent-driven-development for independent task implementation and fresh review when available. Read actual task brief and governing files; no subagent may invent a decision or dispatch redundant reviewers. If Superpowers is unavailable in Codex Cloud, emulate the same checkpoints using explicit task briefs, TDD, code review, evidence and ledger; disclose the substitution. Do not install a third-party skill without approval.
- Owner prefers GPT-6.3 Astra when available, particularly for design, rendering and complex reviews. Model choice and allowance depend on the actual Codex interface; do not assume a model switch or quote unverified usage multipliers. Use appropriate effort and avoid unnecessary duplicate context or reviews.
- Read test before implementation; observe RED when meaningful, implement minimal behavior, observe GREEN, run relevant regression tests, inspect diff, independently review and commit. A compile is not proof of camera hardware, visual quality or throughput.
- Use the exact acceptance matrix Q1–Q16. Preserve source safety, deterministic times, capability errors, cancellation/recovery, permissions, offline operation and accessibility. Any new exception must be explicitly recorded with consequences and owner decision.
- Never claim a test passed if command was not run. Report FAILED, BLOCKED, NOT RUN and PASS distinctly. Physical devices, licensed references, independent reviewers and final visual approval are real external gates. Do not bypass them with mocks, AI references or screenshots alone.
- Every task update `docs/development-progress.md` with task ID/status, date, commit, exact commands/results, unresolved issues and next step. Preserve prior evidence. Record significant approved changes in `docs/decision-log.md`, and ADRs in `docs/adr/`. Reviewers need not repeat already evidenced passing runs on unchanged code, but must examine actual evidence and diff.
- Stop before an unapproved change to scope, destructive source operations, paid acquisition, public distribution, deployment, or final styling. Otherwise work through the authorized task; do not ask about minor decisions already settled by the documents.

## 5. Build and verification

Initial handoff is a documentation-only source repository, not a runnable Android app. **Do not claim build tooling already exists.** Task 1 sets up the Gradle wrapper, version catalog and modules after environment checks. Once present, use repository root:

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew :app:connectedDebugAndroidTest
```

Run targeted module or class tests listed in the plan and full regression checks at gates. Fix regressions at source; never replace meaningful tests with always-green stubs. Audit source hashes, timing, output orientation, storage transitions, real UI functionality and no decorative slash errors as appropriate. Qualify physical devices using actual results and release-build metrics. Keep restricted footage, personal files, credentials, SDK caches and signing keys out of Git.

## 6. Cloud-first starting point

The owner clarified that "cloud" means **Codex Cloud**, not the home PC or this preparatory scratch sandbox. Reinspect the actual Codex Cloud environment; the older sandbox's missing SDK/ADB/JDK17 are historical observations, not assertions about another container. Reproduce the Android toolchain with authorized official dependencies and record the exact result. The home PC and physical Pixel are not presumed accessible. Task 1 is open; Task 2 (gate F) needs real hardware. Documentation preparation for Task 13 is partial only. Do not commence production camera/renderer work after a failed gate; propose a narrowly scoped sandbox-only sequence change for owner approval if it would permit useful platform-independent work.

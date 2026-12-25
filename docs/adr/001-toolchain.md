# ADR 001 — Android toolchain and sandbox readiness

**Status:** Preflight recorded; not accepted as a verified Android build.
**Date:** 2026-12-25
**Branch:** development/foundation

The user approved the implementation plan and elected sandbox-first work while away from the home PC. Astra 6.3 is requested for delegated creative/engineering work where appropriate. The initial repository contains the approved specification and plan. No production code is authorized beyond the plan's required feasibility gates.

## Observed environment

- Linux x86_64; approx. 19 GB free in workspace at inspection.
- `java -version`: OpenJDK 21.0.13.1. Approved baseline is JDK 17, not verified here.
- No `gradle`, `adb`, `sdkmanager`, `kotlinc`, Android SDK env vars or populated Gradle cache found.
- No `/dev/kvm` observed. Hardware acceleration for Android emulator is not established.
- No physical Pixel 10 connected or other real device accessible.
- Official Google Android repository and AGP 9.4.0 POM HEAD checks responded HTTP 200. Gradle distribution redirected to GitHub and timed out within the bounded check. Binary downloads and build dependency resolution have not been verified.

## Decision and next steps

Do not claim Task 1 complete. A standard verified build still needs JDK 17, Gradle wrapper 9.6.0, SDK 36, API 29+ test target, a compatible stable compiler/plugin combination, Android platform/build tools and actual dependency resolution. Use official distribution sources and verify checksums rather than substituting an unrelated toolchain. Verify compatibility and exact supporting pins before scaffolding; keep app runtime offline.

When the build environment is available, execute Task 1 from the approved plan: configure versioned build, write and observe RED for BootstrapTest, implement minimal labeled engineering shell, run assembleDebug/testDebugUnitTest/lintDebug and connected instrumentation, commit and independently review. Do not claim an APK works without installing and testing it.

Task 2 remains blocked until a real Pixel 10 can capture clean input plus filtered preview and validated derivative, with actual geometry, timing, thermal, performance and retention measurements. Until then no production camera or render route is approved. A documentation-only reference-calibration workstream may advance as explicitly permitted by the plan. No camera emulation or UI is calibrated by this record.

If the owner wants to authorize a different order for sandbox-only pure domain work, propose a narrowly scoped plan revision separating platform-independent tests from the physical feasibility gate. Do not silently relax the gate.

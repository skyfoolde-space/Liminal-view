# ADR 001 — Android toolchain and sandbox readiness

**Historical status:** Scratch preflight only. See Cloud observations below for the verified Linux debug build.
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

## Cloud observations, 2026-12-25 UTC

The handoff bundle at 94985aa verifies and matches the supplied tree. The selected GitHub repository had an unborn work branch and no remote refs. The bundle's development/foundation branch was fetched locally into that checkout.

The Cloud host has four CPU equivalents, 32 GiB memory, OpenJDK 21 and no initial Android SDK, Gradle, KVM, USB bus or DRI node. Surfaceless EGL initialized with Mesa advertising OpenGL ES. This describes the host only. The SDK's adb initially listed zero devices.

Use Temurin 17.0.17+10 for this build. The [Temurin release](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.17%2B10) Linux x64 JDK matched SHA-256 992f96e7995075ac7636bb1a8de52b0c61d71ed3137fafc979ab96b4ab78dd75. The [Gradle distribution](https://services.gradle.org/distributions/gradle-9.6.0-bin.zip.sha256) digest is in the wrapper properties. The generated wrapper JAR matched the [published digest](https://services.gradle.org/distributions/gradle-9.6.0-wrapper.jar.sha256) 497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7.

The Linux packages below matched the SHA-1 digests published in Google's [SDK index](https://dl.google.com/android/repository/repository2-3.xml) and [system image index](https://dl.google.com/android/repository/sys-img/android/sys-img2-3.xml).

| Archive | Digest |
| --- | --- |
| platform-36_r02.zip | 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576 |
| build-tools_r36_linux.zip | b0b6376977657e8ad9b969bacf4093601da2c6fb |
| build-tools_r37_linux.zip | 70954e99f4c3d9d46ee70fa32624672fe7cd6ebe |
| platform-tools_r37.0.3-linux.zip | e1579b288a7ae4e9bc28dedec6a154d78b3c04ed |
| emulator-linux_x64-16970787.zip | 5f7314368fc6c05c937f6991bb4106214dc389e7 |
| x86-29_r08-linux.zip | cc4fa13e49cb2e93770d4f2e90ea1dd2a81e315b |

The [Google Maven AGP 9.4.0 POM](https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/9.4.0/gradle-9.4.0.pom) declares Kotlin Gradle plugin 2.2.10. Match the Compose compiler to that version and use AGP built-in Kotlin. The plan's release note URL returned proxy CONNECT 403. Official web documentation review remains open. Use the catalog for active dependencies and the lockfiles for resolved versions. Verification metadata records the initial artifacts observed over TLS for subsequent change detection.

Google Maven returned POMs for CameraX core, camera2, lifecycle, video and view 1.5.3, Room runtime and compiler 2.8.5, Media3 ExoPlayer and Transformer 1.11.1 and Lifecycle runtime 2.10.0. Maven Central returned POMs for coroutines Android 1.10.2, serialization JSON 1.9.0 and KSP 2.3.4. These are candidates only. Check compatibility before applying them to later tasks, especially KSP2 and Room. Keep unused libraries out of the bootstrap APK.

AGP selected Build Tools 36.0.0, verified by querying android.buildToolsVersion. The Cloud build also had 37.0.0 installed. The locked debug graph resolves Lifecycle runtime 2.9.4 transitively. The verification file covers Linux AAPT2. Before building on a different OS, verify and add the relevant native artifact checksums from official sources. Release configurations and later feature dependencies require their own validation.

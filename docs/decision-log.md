# Found Footage — Decision log

This is the durable record of product intent; it distinguishes owner decisions, approved direction, proposed engineer defaults and unresolved constraints. The full specification and plan contain exact acceptance details. Do not silently change the status of a decision. Record later owner approvals with date, affected docs and reason.

| ID | Status | Decision | Reason / evidence |
|---|---|---|---|
| D01 | Owner approved | Personal found footage, horror and Backrooms-inspired mood in real places | Initial request: multiple camera styles, grain, effects; empty parking lots, children's hotels, tropical places. |
| D02 | Owner approved | Professional hybrid: live camera plus non-destructive one-clip Studio | Owner selected professional hybrid over live-only or post-only. |
| D03 | Owner approved | Native Android first, Pixel 10 reference, API 29 minimum, personal/test APK | Full specification approved after proposal. Public distribution and iOS are excluded. |
| D04 | Owner approved | Live filter preview, clean source default, deferred rendered derivative, conditional dual encode later | Preserves editability and avoids unproven two-encoder hardware capability. |
| D05 | Owner approved | Eight launch cameras, sixteen environmental recipes, six atmospheres and four conditions | Profile count is bounded by authenticity; no reduction without approval. Initial larger catalog research was exploratory. |
| D06 | Owner approved | Physical recording behavior, not generic retro LUTs; pristine defaults, real-world ambience, user explicitly selects overlays/damage | Critical requirement against AI-style slop. |
| D07 | Owner approved | Offline core, original retained by default, no cloud/AI service, account, subscriptions, watermark, uploads or location permission | Camera authenticity, privacy and source ownership. Build tool network is a separate concern. |
| D08 | Owner approved | Source pixels negotiated by device, not RAW; explicit import envelope, foreground single render and defer/retry | Independent engineering review resolved source framing, limits, scheduling and delivery. |
| D09 | Owner approved | Reference-first calibration and independent reviews; real evidence only | No fabricated source, rights, measurements, ratings or claim of authenticity. Resources not yet obtained. |
| D10 | Rejected as final UI | Initial text wireframe and generic/minimal UI direction are not visual sign-off | Owner approved everything except UI and requested professional grain-themed authentic design. Wireframe is functional reference only. |
| D11 | Owner approved direction | Subtle material grain, industrial precision, archival photography, restrained typography/color/motion, real thumbnails | Owner accepted revised interface direction. Exact styling remains pending. |
| D12 | Strict owner requirement | NO decorative slashes in app-authored UI copy | Owner said "I absolutely hate slashes"; technical syntax/user content exception defined in spec. |
| D13 | Owner approved process | Three original concepts, selected prototype, exact token/component system, separate owner sign-off before production style | Owner said "This works" to the revised visual workflow. Functional shell allowed; final visual identity not approved. |
| D14 | Owner approved | Superpowers 24-task engineering plan and strict gates, test-first and independent review | Owner said "Let's go this is good" after receiving plan. Keep all evidence and source safety. |
| D15 | Owner preference | Use Astra 6.3 for development/design if model available, mindful of usage | Owner specifically prefers Astra 6.3 for visual environments and believes usage multiplier; actual allowance not verified. Astra 6.3 completed documentation-only calibration preparation in former sandbox. |
| D16 | Owner clarified | Work in Codex Cloud; home PC unavailable while away | "When I said cloud, I meant the Codex cloud." Do not presume old scratch workspace or connected physical device. |
| D17 | Proposed engineering defaults in approved plan | Package namespace, module names, 1 MiB preset import ceiling, test tolerances, compile/target SDK 36 and pinned stable baseline | Review official compatibility during Task 1. These are planned design values, not proof of current toolchain behavior. |
| D18 | Pending | Actual historical references, review participants and physical secondary device | No paid licenses, equipment, location or recruitment authorized. Document missing evidence; request owner choice if blocked. |
| D19 | Pending | Final chosen visual identity, tokens and prototypes | Direction approved; production styling gate V0 remains closed. |
| D20 | Pending, not approved | Reorder pure platform-independent work ahead of the physical feasibility gate for Cloud-only access | Suggested after sandbox lacked SDK/phone; owner has not approved a change to task ordering. Follow current plan; ask before changing this gate. |
| D21 | Pending | Actual supported encoder/GPU path, Android dependency resolution, physical device performance | Establish Task 1 and Task 2 with evidence. Proposed stack is not a verified build. |
| D22 | Rejected / non-goals | Exact app/game/scene copies, excessive glitch overlays, generative horror, full editor, cloud accounts, true infrared, 4K60 guarantee, public store launch | Product's identity and scope must remain distinct and practical. |

## History of handoff

- Design revision 1.0: initial approved hybrid proposal; independently reviewed for engineering ambiguities.
- Design revision 1.1: recorded owner-approved interface direction and separate visual design gate; added Q16 to acceptance matrix.
- Implementation plan accepted: workstreams, 24 tasks, 127 checklist steps, tests, evidence and commit gates.
- Prior scratch sandbox: initialized documentation-only Git branch `development/foundation`; observed unavailable Android toolchain and no physical device; Astra 6.3 prepared reference intake docs. No task complete, code or APK.
- Codex Cloud handoff: preserve project knowledge in the repo. No external repository creation or push is assumed from this document.

## Record subsequent decision

Date | Decision ID | Status | Owner approval or evidence | Affected files | Consequence and next verification

Only mark owner approval if explicit. Record actual technical findings separately from subjective direction or creative speculation.

### 2026-12-25 · D17 and D21 · Task 1 Cloud evidence

The proposed seven Android modules, API 29 minimum, compile and target 36, and Gradle 9.6.0 with AGP 9.4.0 built the labeled shell on Linux. See ADR-001 for toolchain evidence and outstanding compatibility review. D20 remains pending. Physical rendering decisions and production UI approval remain open.

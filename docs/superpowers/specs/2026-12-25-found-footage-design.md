# Found Footage — Product Design Specification

**Session 01 · 2026-12-26 · Owner authorization D20.** Development may proceed in dependency-aware parallel slices including camera, rendering, experimental catalogs, Studio, storage and a functional engineering interface before physical qualification. The earlier sequential implementation holds below are historical. Gate F still requires measured Pixel 10 evidence and owner review. Calibration, safety, visual approval and release gates still apply.

**Revision:** 1.1 · Product and interface direction approved; final visual identity pending  
**Date:** 2026-12-25  
**Product:** Found Footage (working name)  
**Target:** Native Android, camera-first hybrid with a non-destructive studio  
**Reference device:** Google Pixel 10  
**Status:** Approved product specification and interface direction. Final visual identity requires separate approval. No implementation or device-performance claim.

---

## 1. Product intent

Build a serious creative camera for recording original, personal found footage: ordinary places seen through believable recording equipment from different eras. The user can turn an empty parking lot, a hotel corridor, a children's recreation area, a tropical resort, a forest, or a quiet suburban street into footage that feels like a lost home movie, an unexplained recording, security evidence, or an unsettling liminal memory.

The product is not a horror generator. The user supplies the place, light, movement, framing, and story. The app supplies the optical, electronic, media, and environmental characteristics that make the result feel recorded rather than digitally decorated. Subtlety, context, timing, and ambiguity matter more than visible effects.

**Product promise:** Select a believable virtual camera, choose how the location should feel, and record footage that looks like it came from that equipment. Change the interpretation later without damaging the original when source retention is enabled.

### 1.1 Primary user and workflow

The initial product is designed for an individual creator filming real places with an Android phone. The primary user is not required to understand color spaces, encoding, tape standards, or shader mathematics. A motivated user can, however, control these systems precisely.

Typical workflow:

1. Open into the live camera, ready to record.
2. Select a camera family or a complete scene preset.
3. Decide whether to capture a photo or video. Adjust focus, zoom, and exposure if desired.
4. Record with a responsive, believable live preview.
5. Immediately review the clip. When a clean source was retained, change the camera, atmosphere, deterioration, or overlays in Studio.
6. Save a compatible shareable file; optionally save the editable preset or project recipe.

### 1.2 Confirmed choices and proposed calls

The user explicitly selected the professional hybrid: real-time camera and capture, optional clean recordings, editable post-processing studio, and multiple authentic camera types/presets with a found-footage, horror and Backrooms-inspired emphasis.

The user approved these initially proposed product decisions: Android-first with a Pixel 10 qualification target; local/offline operation; the staged release scope; 8 core camera profiles; 16 first-release scene recipes; simple one-clip editing initially; compatibility-first MP4/JPEG export; open, human-readable preset files, and an initial personal/test APK rather than a commitment to public store distribution. Do not expand these silently.

## 2. Design pillars and anti-goals

| Pillar | Required behavior | Anti-goal |
|---|---|---|
| Recording authenticity | Model the capture device, signal chain and medium separately. | One noise layer and a tinted LUT pretending to be multiple cameras. |
| Personal authorship | Real footage and user-controlled effects; no generated monsters, locations, fabricated event narrative, or mandatory soundtracks. | An AI horror scene generator or automatic scary-object overlay. |
| Mundane plausibility | Start with an undamaged camera and let useful physical flaws emerge naturally. | Permanent obvious glitches, permanent red REC text, constant camera shake. |
| Atmosphere without manipulation | Grade, light response and texture help a real location feel nostalgic or unsettling. | Scene replacement, synthetic people, arbitrary fog pasted over the entire image. |
| Consistency | Same profile and recipe should behave consistently from preview to saved output. | Preview looks compelling but exported clip is unfiltered or materially different. |
| Creative control | A quick preset workflow and deeper parameter controls coexist. | An intimidating professional editor or an oversimplified novelty camera. |
| Trust | Recording and storage are explicit; original material is never destructively overwritten. | Silent deletion, unexpected uploads, incidental recording in background. |
| Longevity | Versioned profiles, reproducible recipes, modular effects, well-tested pipeline. | A large stack of loosely coupled demo filters with no maintenance strategy. |

### 2.1 Definition of “not AI-generated slop”

This is enforced by product behavior, asset policy, and release gates, not marketing copy.

- No generative image or video service is required for the core camera, presets, or editing. Procedural image processing is allowed and expected.
- Historical effects have independently defensible mechanisms and parameters. If an effect only looks vaguely old but cannot be associated with a physical, electronic, recording, or deliberate creative cause, it does not ship as authentic emulation.
- No unrelated overlay textures repeated over an entire clip. Noise must change in a physically plausible way, and stable defects remain stable only when the simulated mechanism is stable.
- Real references take precedence over memories of copyrighted productions. Film and web-series references are aesthetic research, not source assets, named product presets, copied sequences, or identical graphics.
- A small, excellent preset library is better than 100 look-alike filters. New presets require references, substantive differentiation, and review.
- Do not simulate damage when clean media would not exhibit it. All camera defaults must look credible even with deterioration disabled.
- Temporal behavior must survive normal playback, motion, cuts, and changing illumination; attractive still screenshots alone are not evidence.
- No stock music, forced captions, fake VHS menus, brand logos, or decorative timestamps in the default picture.
- The important horror mechanism is familiar, vacant architecture plus plausible footage, not “horror” graphics.

## 3. Approaches considered

| Approach | Strength | Cost or weakness |
|---|---|---|
| Camera-only | Fast immersion, low complexity, immediate footage | No meaningful non-destructive reinterpretation; difficult to refine a look afterward |
| Post-processing-only | Highest freedom, repeatable experimentation | Fails the creative act of filming through a virtual camera |
| Hybrid (selected) | Live look and optional retained source, unified effects in Studio and export | Higher engineering cost; requires shared rendering, capture lifecycle, rigorous preview/export qualification |

The user selected the hybrid approach. Implement one camera-first product, not two separate apps bolted together. The live camera and Studio use one versioned recipe model and effect semantics.

The engineering plan will first validate capture, synchronization, source retention and a shared effect engine before spending time on the full effects library or interface polish.

## 4. Scope, priorities, and release boundaries

### 4.1 Launch requirements

**Capture**
- Live real-time filtered preview, rear camera as default; front camera where available.
- Photo and video modes; tap-to-focus/meter, optical lens selection when accessible, zoom, exposure compensation, focus/exposure lock where supported, torch (video)/flash (photo) as available.
- Start and stop recording with visible timer; explicit microphone status and silent capture.
- Landscape and portrait capture. Viewfinder clearly shows output framing rather than cropping unexpectedly.
- Editable Studio source retained by default; clear user setting to retain or remove it. Produce a shareable rendered result after processing completes; allow deferring the render to continue filming.

**Creative system**
- Eight deliberately differentiated camera profiles (Section 6).
- Sixteen curated complete scene recipes (Section 8).
- Six atmospheric grades and four media-condition levels, independent of camera profiles.
- Quick adjustment interface and advanced effect categories; user can disable and reset individual effects.
- Explicit overlay controls; timestamp optional, never mistaken for the actual file date.
- Preset duplication, favorites, reset, local persistence and JSON import/export.

**Studio and archive**
- Local gallery and device media import via system picker; editable clip or photo records.
- Single-clip review, trim, crop/framing, camera and scene selection, individual effect adjustments, comparison to clean source, and compatible export.
- Imported media remains unmodified. Locally recorded original can be deleted only via an explicit action or the disclosed retention setting.
- Export rendered photos/video to system media collection with a standard share sheet.
- Cancel export and retain the project; retain valid originals after recoverable failures.

**Audio**
- Original environmental audio preserved by default; mute or apply a controlled audio profile in Studio.
- Basic device-appropriate mono/stereo, frequency response, hiss, clipping/soft limiting, gain response, and degradation. Optional effects only; no forced ambient score.

### 4.2 Deliberate exclusions from launch

Do not ship multi-track timeline editing, cloud accounts/sync, social network, AI image/video generation, generated entities, voice cloning, geolocation presets, direct live streaming, compositing scenes, genuine infrared, exact reproduction of specific commercial camera firmware, real interlaced tape file encoding, native 4K/60 fps capture guarantee, an unlimited preset marketplace, or public-store distribution as part of this initial scope.

These are not prerequisites for a good personal camera. Native iOS is a later product; the Kotlin/Android integration is allowed to be platform-specific while profile schemas and shader logic remain portable.

## 5. Product experience and interaction design

### 5.1 Navigation

The main screen is the camera. Keep the composition visible and interactions one-handed. Use four bottom destinations or entry points: **Archive**, **Looks**, **Capture**, **Adjust**. Lens selection, exposure and camera flip are directly accessible; settings are secondary. “Looks” opens a sheet, not a screen that loses the viewfinder.

Functional wireframe only — not an approved visual layout:

    ┌──────────────────────────────────┐
    │ Settings    HI8 · 1995    Mic ◉  │
    │                                  │
    │       LIVE CAMERA VIEWFINDER     │
    │          visible crop            │
    │                                  │
    │       [optional exposure]        │
    │       0.5×   1×   2×             │
    │                                  │
    │ Forgotten Resort     Looks ▾     │
    │ Archive    Adjust      ●  Flip   │
    │        PHOTO     VIDEO           │
    └──────────────────────────────────┘

No fake buttons. Controls visible in UI must work or be disabled with a clear reason. The interface itself is not recorded. Optional graphics are rendered separately in the media pipeline. Keep contrast high in sunlight. The wireframe is not permission to reproduce this layout in production; use Section 5.6 for approved direction and the visual approval gate.

### 5.2 Looks library

A “Look” is a chosen recipe, not a destructive change to source media. Browse:
- **Complete looks:** curated scene recipes, grouped by environment.
- **Cameras:** neutral examples of camera profiles; selecting a camera preserves the independent environment/atmosphere/condition unless the user chooses a complete look.
- **Atmosphere:** six independent creative grades.
- **Media condition:** four deterioration levels.
- **My presets:** saved variations and favorites.

Each card shows a short, truthful description, camera family, and aspect/cadence where relevant. Thumbnails use the same licensed calibration scene across profiles for meaningful comparison, not unrelated photos. On long press or detail, show how it differs from neutral and the supported camera behavior. Do not promise effects absent from the selected device. Presets remain searchable with descriptive tags.

### 5.3 Adjust

Default “Quick” controls: texture, color/atmosphere intensity, and media deterioration; exposure remains a physical camera control while live. Quick controls interpolate a documented subset within the current recipe; they do not introduce unrelated artifacts. Zero scene strength restores camera-neutral grading. Zero deterioration disables damage, not all inherent characteristics. Provide visual before/after bypass.

Advanced controls: Camera/optics; sensor/film; color; motion/temporal; medium; overlay; audio. Each exposes actual typed parameters with meaningful names, ranges, defaults and reset. Only controls relevant to the profile or explicitly added creative override are shown. Advanced changes mark the look as modified. Save as new never overwrites a built-in preset.

### 5.4 Capture, review, Studio, archive

- Enter capture immediately after required permission steps. Permission denial leaves imported-media Studio available; mic denial leaves silent video available.
- Lock camera family, framing, output quality, and preset revision for a recording. User can stop and choose a new look. Live camera hardware zoom, exposure and focus can change mid-clip. Profile supports such changes but does not invent missing capture metadata.
- Show conspicuous recording state and elapsed time. App backgrounding, interruptions and low-storage/thermal thresholds safely stop and finalize when possible; never continue secretly.
- After stop show result state: finalizing, processing if applicable, success or actionable error. After source finalization the user can explicitly defer processing and immediately start another recording; the pending item remains in Archive. A raw-source/recipe item and rendered derivative are distinct; neither is falsely labeled the other.
- Studio: preview/scrub from source, change look, trim, aspect crop, compare, export; undo/redo for edits during current session; durable saved state.
- Archive: thumbnails, source/render availability, date recorded, duration and optional look name. Delete rendered derivative or source independently with confirmation; deleting source makes later camera replacement impossible and must be explained.
- Show source retention and storage estimate before recording. Never use an import URI that expires without either persisting access or copying into controlled storage with consent.

### 5.5 Accessibility and usability

TalkBack-compatible labels and state; meaningful controls with at least 48 dp target size where practical; orientation-aware safe insets; text scaling and high contrast; no interaction dependent on color alone. Limit intense flicker/glitch by default. Clearly warn when a user deliberately enables aggressive flashing, offer disable/reduced-flash mode, and avoid autoplay of such thumbnails. Keep sound effects optional and provide silent mode.

### 5.6 Approved interface art direction and visual qualification

**Intent:** A professionally authored, grain-textured camera instrument with a credible archival identity. The interface must feel like designed recording equipment, not a generated horror-themed dashboard. This is an original design; research hardware controls, archival photography and professional camera software without reproducing a proprietary interface, logos or exact layouts.

- Use textured charcoal and muted black as the foundation, fine material grain at a restrained scale, distinctive legible typography, restrained amber and ivory accents, and reserved recording red. These are direction, not approved exact tokens.
- Controls should feel tactile, precise and responsive, with clear operational hierarchy, restrained animation, consistent recognizable icons, and purposeful functional markings. Grain must never reduce contrast, legibility, touch precision, or contaminate the picture.
- Preset thumbnails must use genuine authorized photographs or frame captures processed by our own engine. Compare matched inputs where practical. No AI-generated thumbnails, fake gear photographs, or fabricated references.
- **No decorative slashes anywhere in app-facing headings, labels, controls, navigation, or copy.** Use natural words, spacing or a meaningful separator such as a centered dot. Technical syntax, source code, machine IDs, numeric ratios expressed with colons and external content remain unaffected. Real filenames or user-provided content may be shown truthfully without rewriting it.
- Prohibit generic AI-style gradients and glowing borders; excessive rounded cards and pill-shaped controls; gratuitous monospace; invented technical readouts, filler badges and labels; random interface glitches; excessive VHS decoration outside the viewfinder; and textures that impair readability.
- Optional footage overlays are visually and operationally distinct from the app interface. The app interface is never burned into captured or exported media.

**Required separate visual workstream:** Collect lawful references with provenance; develop three substantially different original interface concepts; compare typography, texture, layout, navigation and interaction; propose component/token system; prototype camera, Looks, Adjust and Archive/Studio, including record, permission, busy, offline and error states. Prototype may use genuine authorized source frames or neutral test charts, not AI-generated footage. Review in portrait and landscape, typical daylight/dark conditions, large text and reduced-flash state. The user must explicitly approve the final concept, component system and prototypes before production visual styling. Until then, engineering may use a clearly labeled accessible functional test shell only. Do not misrepresent such a shell as finished design.

Add a UI review record describing the chosen concept, rationale, exact visual assets and provenance, tokens, accessibility results and user approval. Check all app-owned localized strings for decorative slash characters (exceptions documented for genuinely necessary technical facts, literal user content or system content), including accessibility labels and error messages. The style review must also inspect actual rendered screens at device size; a text scan alone is insufficient. No approval implied by functional tests.

## 6. Virtual camera collection

A camera profile is composed of an optics model, sensor or film model, recording format, cadence, audio character, baseline color response, and default restrictions. It is not a LUT. The eras are representative product labels rather than claims about a specific model. The first release models consumer NTSC-like examples where applicable; no exact broadcast, camera, codec, or proprietary stock fidelity is claimed before comparison. Default output is progressive and modern-player-compatible.

| ID / name | Era & default frame | How it should behave | Distinctive calibration target | Do not fake |
|---|---|---|---|---|
| vhs_home / Home VHS | Late 1980s, 4:3, nominal 29.97 video frames/s | Low-bandwidth luma/chroma, soft edges, warmer limited response, analog field-aware motion | Colored edges spread more than luma; soft but intelligible picture | Constant tracking bars, fixed scanline mask |
| vhsc_family / Compact VHS-C | Early–mid 1990s, 4:3, 29.97 | Same VHS medium family; consumer optics, exposure lag, smaller-operator-camera feel | A distinct camera-front-end behavior, not a different invented tape standard | Claim VHS-C is a fundamentally different video signal from VHS |
| hi8_field / Hi8 Field Camera | Mid–late 1990s, 4:3, 29.97 | Higher apparent detail than VHS; analog chroma noise, CCD-like shadow noise and highlight behavior | More legible edges; still analog temporal texture | Make it look identical to VHS with stronger glitches |
| minidv_handheld / MiniDV | Early 2000s, 4:3, 29.97 | Crisper electronic edges, field-aware capture, digital quantization, format-aware dropout optional | Digital block/field behavior without analog tape tracking defects | VHS head switching or true encoded corruption by default |
| pocket_digital / Pocket Digital | Early–mid 2000s, 4:3, nominal 15 video frames/s | Low-res detail, compact lens softness, hard clipped highlights, electronic noise, compressed look | Deliberately uneven low-light response and low cadence, not modern HDR | Universal flash aesthetic in every clip |
| super8_color / Super 8 Color | 1960s–1980s aesthetic, 4:3 presentation, nominal 18 fps | Film grain, highlight shoulder, halation, slight gate weave and varying registration | Organic grain and photochemical-style color; subtle physical motion | Electronic tape noise or mandatory scratches |
| film16_documentary / 16mm Field Archive | 20th-century documentary visual character, 4:3 presentation, 24 fps | Fine-to-medium grain, controlled highlight rolloff, modest gate weave; optional monochrome | Distinct grain scale and motion cadence from Super 8 | Excessive damage and faux silent-film speed |
| cctv_analog / Analog Surveillance | 1990s-inspired security recording, 4:3, nominal 15 fps | Static or mounted-camera use, low detail, narrow dynamic range, optional monochrome and timestamp | Plausible low-cadence surveillance model, not physically stabilizing all motion | Actual night vision, identifying real provider logos, or a perfect stationary result while hand-held |

Cadence targets are creative emulations, not a claim all cameras of each family recorded at those rates. Analog/DV field simulation uses frame history where possible; shipping output remains progressive. Frame repetition at export cadence simulates lower source cadence while preserving elapsed time. No slowing or speeding audio unless a future explicit speed control is added.

For a profile with film grain, simulated grain lives at the virtual film sampling scale rather than at arbitrary display resolution. For electronic profiles, noise is tied to luminance, gain proxy and sensor dimensions; chroma behaves independently. For analog media, degradation happens after virtual signal encoding; digital blocking happens after virtual sampling. For each profile the approved reference dossier must identify its known limitations and distinguish simulated traits from real hardware facts.

### 6.1 Planned extensions (not release promises)

Digital8; clean standard-definition DV variant; PAL-like 25 fps/50-field timing; 2000s low-resolution mobile video; early HD camcorder; simulated low-light monochrome/night-vision aesthetic; CRT receiver and broadcast playback; black-and-white film; more refined interchangeable camera fronts/media backs. Genuine infrared requires a suitable physical sensor and illuminator; a green overlay cannot create visibility in total darkness. Torch mode is ordinary visible light.

## 7. Reference and calibration methodology

### 7.1 Aesthetic references

Research these works as examples of different recording grammars, not as exact looks for resale. Use only legally usable excerpts or publicly documented descriptions during research. Do not bundle copyrighted clips, titles, graphics, characters, audio, maps or scene recreations.

| Research direction | What to study | What not to copy |
|---|---|---|
| The Blair Witch Project | Rough documentary framing, contrasting analog video and monochrome film, authentic equipment limits, dark woodland | Recognizable scenes or named proprietary filters |
| Paranormal Activity | Long, still surveillance-like takes, ordinary rooms, absence, low-light texture | Film-specific timestamp design or sound cues |
| [REC] | Camera-mounted light, focus/autoexposure behavior, transition from documentary to constrained low light | Reconstructed scenes and recognizable audio |
| Cloverfield | Amateur continuous digital capture and incidental framing | Action sequences or film-specific graphics |
| Lake Mungo | Ambiguous degraded images, low-quality zoomed details and quiet presentation | Imagery from the film |
| V/H/S anthology | Distinct recording generations and corruption styles | A universal “VHS horror glitch” overlay or copied title treatments |
| Internet analog horror and liminal footage traditions, including Backrooms-inspired works | Empty repetitive architecture, fluorescent environments, plausible amateur video, sustained atmosphere | Specific fictional levels, entities, logos, scripts, or signatures of individual creators |
| Childhood-memory / dreamlike horror works | Darkness, unusual framing, memory and grain | Existing film imagery or copied grades presented as calibrated camera simulations |

Film references above are broad observations, not independently measured camera specifications or a source of asset rights.

### 7.2 Ground truth is physical media

A reference dossier is mandatory for every release camera. Resource availability is not assumed: no camera purchase, paid license, paid location, or reviewer recruitment is authorized by this document. Start with the user's authorized footage, freely usable references and project-shot calibration footage; record missing camera examples and independent-review availability as launch blockers. Where the project lacks a lawful reference or qualified reviewers, report the gap and seek a decision on sourcing or deferring that profile rather than inventing measurements. The initial personal/test build can mark these profiles experimental.

Required dossier:
- At least **three authorized or appropriately licensed reference clips per profile**, from different scenes: daylight with fine detail/color, indoor mixed low light, and motion or bright-light transition. Target at least 10 seconds per clip; reference footage should not already have heavy unknown editing.
- Collect original recordings from actual equipment where achievable; document camera/model, lens, sensor/recording media, format, capture or transfer method, aspect, cadence, lighting and known processing. If a medium is represented with more than one front-end, document both.
- Prioritize footage the project can use lawfully (user-shot, project-shot, permission, or license). A reference lacking distribution permission may inform internal observations but must not be bundled, used in promotional imagery, or uploaded without authorization.
- Store a source/licensing manifest: clip ID, source URL or local path, rights/permission scope, attribution, acquisition date, observed traits, unknowns, and checksum where available.
- A licensed or original calibration target set is reusable across every camera: neutral chart, color chart, fine text, saturated red/blue edges, foliage, sky, moving edges, fluorescent interior, high-contrast point lights, and pan. Shoot the same scenes where possible.
- Record neutral Pixel input with matching framing and compare output to references side by side in motion. Avoid false precision when the lighting, framing, lens, or transfer differs.

Each profile earns “calibrated” only when ground truth and review in Section 14 are completed. Until then it is explicitly experimental and may not appear in production preset marketing.

### 7.3 Technical research sources

These are engineering/reference starting points, not copied assets or substitutes for measuring real footage:

- BAVC AV Artifact Atlas, physical artifact forms: https://github.com/bavc/avaa and https://www.avartifactatlas.com/
- AV Artifact Atlas, bottom-frame head switching: https://github.com/bavc/avaa/blob/master/_artifacts/head_switching_noise.md
- Canadian Conservation Institute, *Digitization of VHS Videotapes*, video format/transfer context: https://www.canada.ca/en/conservation-institute/services/conservation-preservation-publications/technical-bulletins/digitization-vhs-video-tapes.html
- Android CameraX architecture and capabilities: https://developer.android.com/media/camera/camerax/architecture
- CameraEffect and SurfaceProcessor API: https://developer.android.com/reference/androidx/camera/core/CameraEffect and https://developer.android.com/reference/androidx/camera/core/SurfaceProcessor
- CameraX recording lifecycle: https://developer.android.com/media/camera/camerax/video-capture
- Jetpack Media3 Transformer and transformations: https://developer.android.com/media/media3/transformer and https://developer.android.com/media/media3/transformer/transformations

## 8. Environmental and atmosphere design

The app should not detect, generate, or alter the location's identity. A preset is an intentional interpretation of real input. Environment recipes choose an atmosphere, profile, condition, and a handful of justified overrides. They work on any location but labels describe the intended shooting opportunity. They are compatible with other camera profiles unless a selected override is impossible, in which case the resolver disables it with an explanation.

### 8.1 Atmosphere foundations

| ID | Name | Design intent and controls |
|---|---|---|
| neutral | Clean Archive | Camera-only neutral response. No added scene grade. |
| liminal | Liminal | Subdued color, restrained contrast, area-light tint; do not artificially erase people or objects. |
| nostalgia | Home Memory | Gentle warm shifts, soft highlights and modest lifted lower mids; preserve natural details. |
| dream | Dreamlike | Pastel separation, local highlight diffusion, restrained saturation and softness. |
| uncanny | Uncanny Realism | Nearly natural color, selective cool/warm contrast and small contrast changes; little media damage. |
| dread | Night Unease | Darker but legible, restrained low-light chroma and contrast, carefully controlled highlights. |

Atmosphere strength is continuous from 0 to 1; no atmosphere creates real darkness vision or artificial scene content. Grading does not replace the hardware exposure response. Twilight magenta, sodium-like amber, fluorescent cyan-green, humid daylight and window-light grading are scene-level variations, not indiscriminate whole-frame color washes. Preserve colored objects and usable highlights.

### 8.2 Media condition

| Condition | Meaning |
|---|---|
| Pristine | No damage overlay; retain intrinsic camera/film/tape response. Default neutral condition. |
| Used | Mild, intermittent medium-appropriate defects; no mandatory permanent damage. |
| Recovered | More noticeable but intermittent age/transfer artifacts appropriate to medium. No generic cross-format glitches. |
| Corrupted | Optional visibly degraded creative result; warnings for potentially intense disruptions; never default. |

Condition strength is independent of scene grade. A film camera uses film wear, analog tape uses aging and playback artifacts, MiniDV uses digital artifacts, CCTV uses only its applicable signal model. If a user deliberately enables incompatible creative modules, label the result as a custom effect rather than authentic calibration.

### 8.3 Sixteen first-release complete looks

The suite deliberately contrasts high sunlight, twilight, fluorescent, warm interior, and true low-light environments. Every entry is a starting recipe that will be tuned using references; no precise numerical values are “calibrated” before testing.

| ID / look | Intended real place | Default camera | Atmosphere / condition | Key differentiator and shooting guidance |
|---|---|---|---|---|
| lot_last_car / Last Car | Night parking lot | Hi8 | Dread / Pristine | Warm point-light bloom and dark but legible asphalt; hold wide shots rather than invent shake |
| lot_b2 / Level B2 | Underground garage | MiniDV | Liminal / Used | Green-cyan cast, hard electronic edges; depth and receding columns |
| lot_closing / After Closing | Vacant retail lot at blue hour | Pocket Digital | Uncanny / Pristine | Low cadence, softened twilight noise, small bright signs |
| lot_watch / Lot Watch | Fixed exterior security viewpoint | CCTV | Uncanny / Used | Stable framing when physically mounted, low-cadence footage; optional timecode |
| hotel_corridor / Room 214 | Warm hotel hall | MiniDV | Liminal / Pristine | Warm fixtures, slightly cool recesses, slow focus transitions |
| hotel_pool / Pool After Hours | Indoor pool | Hi8 | Liminal / Pristine | Cyan water, diffuse lights, preserve tiled detail; actual environmental sound |
| hotel_play / Forgotten Playroom | Empty indoor recreation | VHS-C | Nostalgia / Used | Pastel primary colors, soft detail; unsettling absence, not overt horror |
| hotel_memory / Summer Memory | Empty water park or childhood holiday location | Super 8 | Dreamlike / Pristine | Soft sunlit highlights, film grain and slight weave |
| resort_1997 / Paradise, 1997 | Sunny tropical resort | VHS-C | Nostalgia / Pristine | Warm daylight, sun response, faded foliage without washed-out faces/sky |
| resort_forgotten / Forgotten Resort | Unoccupied resort pool/corridor | Hi8 | Liminal / Pristine | Muted turquoise and shadow detail, slightly uncertain color response |
| resort_monsoon / Monsoon | Rainy tropical walkway | Hi8 | Uncanny / Used | Lower contrast, cool greenery, moisture-inspired softness; no fabricated rain |
| resort_last_day / Last Day of Vacation | Tropical beach at dusk | Pocket Digital | Nostalgia / Pristine | Compact-camera highlight clipping and low cadence; retain ambient surf |
| forest_archive / Field Archive | Woodland or remote trail | 16mm | Clean Archive / Pristine | Organic grain and restrained rolloff; optional monochrome in advanced controls |
| forest_lost / Lost Trail | Dense forest / low light | Hi8 | Dread / Used | Electronic shadow noise, highlight exposure lag; no imaginary objects |
| corridor_empty / Service Corridor | Windowless fluorescent corridor | VHS | Liminal / Used | Yellow-green ambient bias, analog color bandwidth; long empty geometry |
| mall_dead / Early Opening | Empty mall, school or arcade | VHS | Uncanny / Pristine | Restrained fluorescent cast and soft edges; no intrusive timestamp |

**Curation rule:** Every scene recipe must demonstrate a distinct look on at least two unrelated original test clips and remain plausible on neutral input. Arbitrary camera-profile copies differentiated solely by name do not count as new presets.

## 9. Render engine and effects

### 9.1 Ordered render semantics

A versioned render recipe compiles into an ordered graph. Profile-specific order matters: optical effects before sensor/film and signal processing; grading before recording-medium degradation; overlays have explicit insertion positions. A graph can fuse compatible passes for performance without changing semantics.

    Physical camera or decoded source
          ↓
    Source transform & color normalization
          ↓
    Virtual optics (lens, diffusion, vignette, distortion)
          ↓
    Virtual sensor/film response (tone, grain/noise, exposure behavior)
          ↓
    Atmosphere / scene grading
          ↓
    Virtual sampling / cadence / signal separation
          ↓
    Emulated in-camera overlay, if selected
          ↓
    Medium and playback defects / temporal corruption
          ↓
    Optional post-playback annotation
          ↓
    Presentation geometry → live preview OR encoded derivative

For source-retention preview, clean input is physically recorded through unmodified capture output, and the same resolved recipe is carried to Studio and offline export. Baked live output is a separate supported route after qualification. The mandatory shared behavior is matching crop, grade, grain scale, cadence semantics, overlay semantics, and plausible temporal response; literal pixel parity across resolutions is not promised.

Source color boundaries: first-release processing/export SDR, with normalized source RGB/known transfer; explicit matrix/range handling for input YUV and video output as required by the backend. Work in a documented working space (linear-domain operations where physically appropriate, defined gamma-domain/video-signal operations where analog simulation requires it). Convert and clamp at intentional boundaries, avoid accidental double gamma or clipped floating-point passes. HDR/unrecognized inputs must be properly converted to SDR or rejected with a clear reason; never silently process wrong colors.

### 9.2 Effect catalog and launch quality

Status **L** = launch (subject to validation), **E** = extension. Most are distinct modules, though related modules may share GPU passes or state.

| Family | Effect | Required model | Status |
|---|---|---|---|
| Optics | Lens softness, barrel/pincushion distortion, vignette | Spatial falloff; calibrated sampling; distortion has safe crop and no accidental blank corners | L |
| Optics | Bloom / halation | Brightness-dependent local spread; film halation separated from broad haze; no flat overlay | L |
| Optics | Chromatic aberration | Mild radial wavelength offset; preserve image center alignment | L |
| Optics | Condensation / haze | Restrained local contrast/diffusion; artistic mark, not generated moisture simulation | E |
| Film | Fine/coarse grain | Grain at virtual medium scale, seeded, clustered and luminance dependent; avoid static identical pattern | L |
| Film | Gate weave / flicker | Correlated slight translation/rotation and low-frequency exposure variation; safe frame crop | L |
| Film wear | Dust, scratches, light leaks | Sparse, event duration/lifetime; only when selected; different from frame noise | L (subtle; severe E) |
| Electronic | Luminance and chroma noise | Separate channel amplitudes, shadow/gain-sensitive; distinguish random and fixed noise | L |
| Electronic | Fixed pattern / hot pixels | Stable across clip, optional low amplitude; no fabricated dead pixels by default | E |
| Electronic | Tone & highlight clipping | Profile-specific response, quantization curve, highlight shoulder/clipping; no double exposure | L |
| Electronic | Oversharpening | Controlled edge-local response, not global contrast | L |
| Temporal | Cadence and field-aware simulation | Time-based sampling/hold and motion-dependent alternating field separation when possible | L |
| Temporal | Exposure lag, white-balance drift | Bounded smooth response to scene luminance or real metadata where supported; no random strobing | L |
| Temporal | Focus hunting | Optional optical softness animation; actual camera focus behavior preferred; no duplicated strong pumping | E |
| Temporal | Handheld instability, zoom motor | Prefer the user's real camera motion; optional controlled transforms later with overscan | E |
| Temporal | Low shutter / smear | History blend with documented limitations; don't claim true shutter effect | E |
| Analog signal | Luma/chroma bandwidth limits | Separate channel-domain filtering with camera-specific bandwidth; safe edge sampling | L |
| Analog signal | Chroma bleed/delay and noise | Color spread/offset independent of luma; related temporal variation | L |
| Analog transport | Time-base distortion/jitter | Low-frequency line-dependent horizontal offset, stable waveform/event durations | L |
| Analog transport | Head switching | Bottom-frame disturbance from a defined playback stage; crop/small severity default | L |
| Analog transport | Tracking loss/dropout | Sparse bounded bursts and horizontal streaks; coherent event envelope, no perpetual tearing | L |
| Analog transfer | Ghosting/generational loss | Documented signal duplication/resampling/compression with bounded parameters | E |
| Digital signal | Subsampling, quantization, banding | Process virtual sampling grid and controlled bit depth; avoid random added tile texture | L |
| Digital damage | Block artifacts/dropouts | Controlled virtual-block spatial or history corruption; not real malformed codec output | L |
| Digital damage | Frame hold/drop and recovery | Deterministic temporal state; output timestamps remain monotonic; duration unchanged | L |
| Digital behavior | Rolling shutter/datamosh | Only after history-based, motion-aware implementation can be validated; no false claims of true sensor/codec behavior | E |

Each module supplies ID, version, compatible domains, typed parameter definitions, default values, cost tier, supported backends, temporal-state requirements, and tests. Parameters are clamped to schema-defined ranges with clear user-facing feedback; unsupported values are not silently accepted.

### 9.3 Time and determinism

- Use monotonic presentation time from capture or decoding, not system-clock jitter. Convert to a clip-relative timebase, retain the source media timeline and source seed.
- Separate persistent per-recording defects (e.g. fixed-pattern noise) from per-frame innovations, coherent transition events, and persistent tape damage patterns. Do not redraw long-lived defects randomly each frame.
- Seed event generation from recipe seed, module ID/version and clip-relative time or deterministic state. Re-export the same recipe with known source and seed reproduces event timing and appearance within implementation-defined tolerances.
- A scrub or export from a trim has a defined history start: warm up temporal state with bounded pre-roll from preceding source frames when available; reset deterministically at true clip start. Never carry state from a different clip. Where pre-roll unavailable (first frame), initialize with the first frame and suppress invalid history artifacts.
- Preview shortcuts may reduce internal sampling or non-critical visual precision but must retain event timing; don't change grade/preset meaning silently. Show high-quality Studio frame preview when precision matters.
- Imported variable-frame-rate media: preserve presentation time; create deliberate virtual cadence holds but output monotonic timestamps and correct duration. Do not calculate elapsed time solely by frame counts.
- For live exposure proxy, use actual supported camera metadata where available and/or smoothed frame luminance. Record sidecar samples when necessary for reproducibility; in Studio estimate from source if unavailable and label approximation when materially relevant.
- Profiles model optical/hardware behaviors approximately; app cannot recover crushed highlight details, genuine sensor spectral response, unavailable focus metadata, or raw infrared data.

### 9.4 Camcorder graphics and audio

Graphics library: optional simple date/time, elapsed timecode, REC, SP/LP-like labels (only appropriate fictional/generic options), minimal viewfinder framing. Original interface designs and type; no brands or copied UI. Default **no burn-in**. User chooses actual capture date display, custom fictional display date, or elapsed time, and chooses whether graphic is recorded before medium defects or applied afterward. The app records actual timestamps as media metadata independently; custom display dates never rewrite capture metadata.

Audio source is local microphone or imported audio. Every profile begins neutral unless user enables its audio character; gain/bandwidth/channel choices are independent of visual atmosphere. Launch DSP: optional mono mix, EQ/band-limit, modest gain compression, seeded hiss (analog only), soft clipping/limiting and intermittent dropouts (when condition permits). Apply it in offline derivative with the same recipe; live audio monitoring is not required and default route does not play mic back through speaker. Effects preserve duration, do not fabricate voices or plot events, and bound peaks to avoid unpleasant output. No soundtrack by default. When microphone is disabled the result is a valid silent video.

## 10. Preset system and project data

### 10.1 Definition model

Data objects are immutable at the point of use and versioned. Built-in packs are read-only. Users duplicate built-ins or save custom recipes.

- **CameraProfile**: stable ID, version, supported aspect/cadence defaults, compatible medium domain, inherent module configurations, native camera preferences, required module IDs, fallback rules, reference dossier ID and calibration status.
- **Atmosphere**: stable ID/version; grade-only module overrides plus compatible control ranges.
- **MediaCondition**: stable ID/version; medium-domain defect defaults and intensity mapping.
- **SceneRecipe**: stable ID/version, camera/atmosphere/condition refs, intended environment tags, explicit overrides, enabled and disabled modules, overlay settings, audio settings and human-readable description.
- **ResolvedRecipe**: canonical ordered list of typed module versions/params and fixed profile facts, seed, geometry/cadence, graphics/audio configuration, source color contract, and renderer schema version. Snapshots are stored for each recorded/import project and each render.
- **MediaProject**: stable ID, creation/capture facts, clean source URI/owned path (optional if not retained), rendered derivative records, current resolved recipe, trim range/crop, source metadata, capture hardware/capability snapshot, retention preference, processing state/errors, persistence timestamps.
- **RenderJob**: source snapshot, immutable recipe, requested output settings, job status, progress/cancel state and transactional artifact paths.

Resolution precedence:
1. Camera profile's inherent effects and defaults.
2. Chosen atmosphere grade.
3. Applicable medium condition.
4. Scene-recipe explicit overrides.
5. User overrides.
6. Device capability constraints (not creative re-interpretation; report unsupported operations).

Full scene selection loads its defaults; independent camera switch changes the profile and reconciles incompatible overrides rather than wiping independent choices without notice. Quick controls map to explicit parameters. Save recipe records stable references plus fully resolved snapshot so future profile updates never silently alter old projects. Import validates file size, schema, IDs/versions, parameters, compatibility, and all required references before committing. No executable code, network URLs fetched on import, or arbitrary embedded shaders from untrusted presets.

### 10.2 Example (conceptual schema, not calibrated values)

    {
      "schemaVersion": 1,
      "id": "resort_forgotten",
      "revision": 1,
      "name": "Forgotten Resort",
      "camera": {"id": "hi8_field", "version": 1},
      "atmosphere": {"id": "liminal", "version": 1, "strength": 0.65},
      "condition": {"id": "pristine", "version": 1, "strength": 0.0},
      "overrides": {
        "optics.highlightDiffusion": 0.16,
        "color.shadowCyan": 0.08,
        "signal.chromaBleed": 0.12
      },
      "presentation": {"aspect": "4:3", "graphics": "none"},
      "audio": {"mode": "original"},
      "calibrationStatus": "experimental"
    }

Values illustrate structure only. The implementation plan will define exact typed classes, serialization, migration, and tests. Ship only modules and params actually supported. Unknown future schema versions are rejected safely with explanation; known older versions have explicit migrations. If an older recipe cannot be faithfully rendered, preserve it and explain the incompatibility rather than silently substituting effects.

## 11. System architecture

### 11.1 Proposed platform and dependency policy

- Native Android Kotlin and Jetpack Compose, Gradle Kotlin DSL and standard Android tooling. Proposed minimum Android API 29 (Android 10); Pixel 10 as the initial must-qualify reference, with at least one other physical Android device for compatibility. Initial distribution is a personal/test APK, not a promise to support every device at the minimum API or to publish to Google Play. Use explicit compatibility checks and refuse unsupported capture/codec/GL combinations with an actionable message; public distribution requires a separate broader qualification, security/privacy and release review.
- CameraX for lifecycle and camera use cases, with Camera2 interoperability only for genuinely available hardware controls. CameraX documents effect injection and surface-based processors; actual support for desired simultaneous stream combinations, format and aspect is device dependent.
- OpenGL ES 3.x/EGL custom GPU rendering as the first backend. Use fragment shaders, render targets, separable passes, bounded frame-history textures; no per-frame CPU bitmap round trips in normal video capture.
- Media3 for decoding/preview and Transformer editing/export where it meets graph and temporal requirements; MediaCodec/Surface path where justified. A Phase 0 feasibility spike must decide integration and prove the chosen path. Avoid reliance on unstable/alpha bridges for the core without explicit review.
- MediaStore and system Photo Picker/access mechanisms. App-private project state and Room metadata; JSON for recipes and snapshots, preferably platform-standard serialization tools.
- Pin current verified stable dependency versions in the implementation plan and lock build tooling reproducibly. Favor widely adopted actively maintained dependencies. No cloud or external subscription required; no internet requirement for core operation. Do not add FFmpeg, experimental shaders framework, cloud SDK, or analytics package by default.

### 11.2 Boundaries

| Component | Responsibility and ownership |
|---|---|
| app/mobile-ui | Compose screens, navigation, accessibility, observable states, permission UX; no shader or codec logic |
| capture | Camera session lifecycle, device capability report, control commands, monotonic source timestamps, original capture, stop/finalize, interruption |
| render-core | Pure recipe resolver, frame contracts, logical graph, effect registry, clock/seed, module support and state |
| render-gl | EGL/thread ownership, textures/frame history, shader compilation, render graph execution, GPU resource release |
| media | decoder/player interfaces, preview/export surfaces, audio DSP, encoder/muxer integration and media-format validation |
| presets | read-only catalog, schema validation, typed parameter metadata, migrations, import/export, favorites/versions, reference manifests |
| projects | persistent project and job state, source/derivative ownership, atomic writes, cleanup, archive queries |
| qa/reference | authorized clips, manifest, calibration test scenes, screenshot/video fixtures, device qualification reports |

Use dependency direction UI → domain services → platform adapters. Rendering isolates GPU work on its own worker/context with explicit surface lifecycle. No business logic in Compose views or direct file I/O from shaders. Modules have minimal dependencies and tests independent of device when practical. In production, reference clips are not automatically included; ship only authorized small thumbnails/examples or synthetic calibration graphics when needed.

### 11.3 The hybrid capture strategy (critical path)

**Required launch path:** live filtered preview plus clean source video/photo capture, then apply the frozen recipe to the stored source for a rendered derivative. When retention is off, the source remains temporary until derivative is successfully validated; it can be deleted only after safe finalization. This path gives honest non-destructive editing and a stable shared pipeline. It need not encode two streams simultaneously.

**Optional optimized path:** live GPU-rendered output encoded directly in a second surface while also capturing the clean source, only on verified device/stream combinations. If this path is not supported, no “keep original” toggle silently lies; use the required source-first path. Do not require simultaneous dual encoding to launch. If a directly baked result lacks clean source, explain that the user can only apply further effects to the already-processed asset.

Preview and source may use different resolutions or camera surfaces. Qualification must establish matching sensor crop/rotation/mirroring, output geometry, timing semantics and usable capture capability. CameraEffect with a custom SurfaceProcessor is a candidate for GPU preview/output; native CameraX recording events provide success/failure finalization. Media3 Transformer supports effects and encoding but temporal multi-frame custom modules may need a controlled GL path. Choose during technical spike and record an architecture decision with evidence rather than asserting APIs solve arbitrary graphs.

**Output policy:** capture states and export states are independent. Save source and recipe transactionally; create derivative in a temporary file, verify playable metadata and nonzero duration/content, then publish to media collection. Do not mark success until file/URI is finalized. If derivative fails, preserve the source even when retention was off and offer retry or explicit deletion.

### 11.4 Device capability rules

Enumerate available lenses, supported stream sizes, frame rates, focus/meter modes, white balance/exposure options, stabilization/torch, encoder support, and available space. Use capability-driven UI; unsupported hardware control disabled with reason. Capability-dependent effects use documented alternatives, not false manual claims. Real zoom/optical lens and real stabilization should not be conflated with virtual optics. Simulated motion should be optional.

## 12. Media, persistence, and privacy contract

### 12.1 Output

- Default compatible video: MP4, H.264/AVC video and AAC audio when enabled, SDR, progressive 30 fps delivery container. For the launch, virtual camera cadence is simulated using sampling/holds/field-aware effects, not literal interlaced encoding. Preserve real elapsed time.
- Target quality tier “HD”: 1920×1080 for 16:9 landscape, 1440×1080 for 4:3 landscape; portrait transposes respective dimensions. Lower tier “SD” for compatibility: 1280×720 (16:9), 960×720 (4:3). Chosen dimensions are target canvases, with device-validated fallback before capture/export. Camera profiles simulate internal bandwidth/resolution separately from output resolution. Clean source retains all pixels provided by the negotiated clean capture stream, without the app's creative crop or effect graph, where the platform supports matching preview/source transforms. It is not a raw sensor file and does not guarantee uncropped sensor coverage, a wider field of view, or higher resolution. Studio can only reframe within actual retained pixels; the framing tool shows those limits.
- No unexpected stretching. Aspect crops are honest (live framing matches resolved crop). Landscape/portrait including imported rotation stored and exported correctly; front mirroring policy matches preview and is explicit in the app.
- Still output: standard JPEG with correct orientation and same effective framing; target 1080 short edge for 4:3/16:9 HD, subject to camera source and encoder capability. Preserve a clean source where enabled. Photo rendition freezes time-dependent effects at deterministic capture time rather than introducing motion trails from unrelated frames.
- Preserve audio timing; when muted, produce video with no track or valid silent track, consistently indicated. Export metadata uses actual project creation and capture facts; location not included by default. Optional custom overlay date is artistic content only.
- No mandatory watermark. Save and share use normal Android media mechanisms. App-produced derivative is not claimed to be an unmodified historical recording.

### 12.2 Import support envelope

The launch system must support standard SDR H.264/AVC MP4 (AAC audio or silent), landscape/portrait, constant or variable source cadence, up to 1920×1080 or transposed dimensions, 60 source frames/s, 10 minutes, and 2 GiB per clip, subject to available storage. JPEG and PNG stills up to 24 megapixels are required. The app must validate metadata and length before processing and support source scale-down internally rather than stretching. On Pixel 10, qualify additional hardware-decoded SDR HEVC and 4K input up to 30 source frames/s within the same duration and storage limits; those input modes produce the standard HD/SD derivative and are available only when capability tests pass. 4K60, unsupported codecs, images above the stated limit, longer clips and HDR are not mandatory at launch; the app may accept capability-verified additional cases or reject them with a clear compatible-conversion suggestion. Never advertise unsupported imports; original files are never transcoded in place.

### 12.3 Persistence and failure

Project state transitions: Draft → Capturing → SourceFinalizing → SourceReady → Rendering → Ready; recoverable error or canceled states preserve valid inputs. Use atomic metadata updates; unique temporary files; startup reconciliation for interrupted jobs. Never assume file exists just because a database row exists. Delete orphan temp files only after determining they are not an active valid source or export. Distinguish source storage from output storage.

One heavy render runs at a time. The first release does not render concurrently with an active camera capture session or run hidden background exports. After finalizing a capture, the user can render now or defer; pending jobs persist across app restarts and are visible in Archive. The user can leave the app with a clear paused/pending state; a running derivative job requests cancellation or stops at a safe boundary and retains the job/source for an explicit restart from the beginning when foregrounded. Returning to capture while processing offers defer/restart before releasing render resources. No partial file is published and no requirement for a resumable codec checkpoint or foreground-service notification at launch. If a job completes before cancellation, finalize it once and show the actual result.

Source retention default ON. OFF means only the finished derivative is kept after successful verified publication, with a clear message that future clean-source editing is lost. Never delete a user-supplied existing device file when retention is OFF. Import copies should be managed separately from external asset originals. When storage is too low before starting, block recording with estimate and actions; during clip, stop and finalize safely where platform permits. Disk/encryption/file/codec errors have understandable recovery paths.

### 12.4 Privacy

- Camera and microphone permission only when needed; app opens into permission-aware camera. Camera can record without audio; import-only Studio usable without camera.
- Photos/videos/projects/presets remain local by default. No upload, background recording, analytics, account, or location permission, unless separately requested in a future design.
- Exports and sharing are explicit. Metadata minimizes sensitive location data. No unnecessary broad storage access.
- Include concise guidance to film lawfully and obtain permission where necessary; emphasize avoiding recording in private spaces or identifiable people without permission. Scene names such as playroom/hotel refer to vacant architecture, not people.
- No stealth recording UI or fake evidence mode. Creative overlay labels alone cannot establish factual capture date.

## 13. Development stages (design-level, not task plan)

Each stage delivers something independently demonstrable. Estimates intentionally excluded until feasibility results exist.

| Stage | Deliverable | Exit gate |
|---|---|---|
| 0 — Feasibility and references | Device and capture/export spike; source+preview framing/time checks; sample acquisition protocol; design decisions | Prove reference device can capture clean source with responsive effect preview and produce matching export; establish thermal and storage baseline, decide GL/encoding path; no production scaffolding before design approval |
| 1 — Reliable neutral camera | Native capture lifecycle, capabilities, permission handling, photo and video, source retention and archive skeleton | Real device recording, clean import, interruption and low storage tests pass |
| 2 — Shared engine and first vertical slices | Resolver, graph, deterministic test fixtures; neutral and representative VHS, MiniDV, Super 8 slices | Reference comparison and live/Studio/export consistency on these distinct media families |
| 3 — Core collection | Complete 8 camera profiles, condition bindings, audio and overlay controls and 16 curated scenes | Each profile and scene meets reference and differentiation gates |
| 4 — Hybrid Studio | Import, trim/crop, compare, recipe editing, undo/redo, local presets, export/recovery | Source immutability and deterministic rerender; imported VFR, rotation, SDR/HDR handling tests; user flow verified |
| 5 — Qualification and polish | Performance passes, accessibility, graceful fallback, offline, device matrix and calibration manifest | All release-critical acceptance criteria pass; uncalibrated looks removed or explicitly kept outside release list |

The visual workstream in Section 5.6 runs independently of engine development; production styling is blocked until explicit visual approval. Stage 0 is an engineering spike executed only after plan approval, not a release promise. If the target cannot support full-raster effects or specific stream combos, document the result and choose a lower preview tier or validated encoding route. Preserve the central hybrid promise; escalate a change to that promise rather than quietly dropping it.

## 14. Quality gates: how we know it works

These are proposed release/qualification targets, not measurements of the current nonexistent implementation. Exact fixtures, thresholds refinement and test command mapping are decided in the implementation plan, but cannot weaken the product promise without review.

### 14.1 Functional acceptance matrix

| ID | Case | Pass criterion |
|---|---|---|
| Q1 | Capture and release | Record a 60-second clip with audio, rendered output opens, plays, correct orientation/framing, length within one output frame plus platform muxing tolerance; no invalid timestamps. |
| Q2 | Photo | Capture neutral and filtered photos; output correct orientation, crop, no invalid/black borders, derivative opens; retained source unchanged. |
| Q3 | Original retention | ON: valid source available and derivative separate. OFF: source removed only after verified render success. Any failure keeps valid source for retry. Import never overwrites external original. |
| Q4 | Preview/export | Same source, resolved recipe and a fixed time: grade, crop, overlay placement, cadence and defect event timing agree; resolution-dependent differences documented. Visual regression test per medium family. |
| Q5 | Presets | All 8 cameras and 16 complete looks load using real implemented modules; selecting a camera preserves standalone grade/condition where compatible; incompatibility explicit. Preset round-trip, duplicate, favorites, reset, offline import/export validated. |
| Q6 | Temporal | Seek/scrub/re-export with fixed seed yields matching event timing; clip boundaries reset state, no artifacts from prior clips, no non-monotonic output stamps, correct durations with synthetic variable-frame-rate source. |
| Q7 | Hardware capability | Missing torch, focus, physical lens or encoder capability never crashes or misrepresents the control; UI clearly states unavailable behavior. |
| Q8 | Device lifecycle | Denied permissions, mic denied, backgrounding, orientation change, interruption, camera busy, disk pressure and thermal warnings handled; no false success or silent background recording. |
| Q9 | Export cancel/failure and defer | Cancel mid-job preserves source and project. No incomplete file published as successful. Retry generates valid derivative. Defer allows another capture after source finalization; backgrounding/reopening or restart preserves the pending job and allows a fresh render. |
| Q10 | Audio | Silent capture works. 60-second moving sync marker test has start/end A/V offset within ±80 ms on reference device. DSP does not materially shift duration or overload final output. |
| Q11 | Data safety | Invalid JSON, unknown schema, out-of-range params, missing profile or modules, malicious file references give clear error; valid existing projects remain unchanged. |
| Q12 | Offline | Fresh install after dependencies bundled on the device: without network, live capture, presets, import, Studio, share/export all function. No external service dependency. |
| Q13 | Accessibility | Main path operable with TalkBack, enlarged text and keyboard/switch where applicable; high-contrast states, no color-only meaning, reduced-flash option. |
| Q14 | Render correctness | Neutral bypass preserves source colors/framing within documented conversion tolerances; no accidental gamma shifts, clipped borders, swapped channels, or effects contaminating clean source. |
| Q15 | Import limits and source framing | All required standard import formats/limits handled, including VFR and rotation; optional hardware-gated formats enabled only after test; unsupported media returns explanation. Source contains negotiated clean pixels; Studio never implies unavailable out-of-frame information. |
| Q16 | Interface design | Three distinct concepts, approved final original visual identity, traceable real thumbnails, no decorative slashes in app-authored copy, all critical screens and states inspected in portrait and landscape at device size; accessibility and readability pass. No production styling before approval. |

### 14.2 Performance and stability on reference device

Test release build, not debug; record exact device OS, app revision, preset, room temperature, starting thermal status, source output size, duration and tier.

- Start camera and display a usable live preview within 2.0 seconds in a warmed application after permissions have been granted (target, measure from user action to first visible valid frame); cold start independently reported.
- Standard launch profiles: 1080-short-edge HD capture/presentation target at 30 fps where feasible. Preview on reference device averages at least 27 displayed frames/s during a 60-second typical clip, excluding intentional virtual cadence holds; measure actual renderer throughput independent of creative frame repetition.
- For the standard profile set, GPU render p95 frame processing latency at configured preview tier targets ≤33.3 ms in a stable 60-second run. Report observed skipped/repeated frames separately from simulated holds. Lower internal preview resolution or fuse passes before sacrificing expected look.
- Sustained 10-minute HD test on Pixel 10 for representative analog, digital and film profiles; no crash, no invalid output, no unnoticed quality change. If thermal/space constraints require stopping, provide explicit state and preserve source or finalized result.
- Offline export of 60-second representative clips: report processing speed and ETA; initial target ≤2× clip duration for common launch profiles on reference device. If a heavier effect exceeds, show progress and communicate cost rather than freezing the UI.
- Show space needs before capture/export, include temporary source and derivative; no unbounded history textures or accumulating resources across repeated captures.
- At least 20 consecutive capture/stop/review cycles and repeated import/export cycles without persistent camera locks, corrupted source files, resource leak symptoms, or crash. Measure memory trend and GPU resource disposal.
- Qualification matrix includes reference Pixel 10 plus at least one physical non-Pixel Android at supported version/tier. Emulators cover non-camera logic but do not substitute for real-device capture/thermal/optical testing.

### 14.3 Visual calibration gates

Automated checks catch structural errors; they cannot alone judge authenticity.

1. **Physical trait checklist:** each profile dossier documents relevant observed traits. Compare profile against reference scenes under similar conditions. Rate each trait as present/plausible, wrong, or not verifiable; no unresolved obvious mismatches in must-have traits. A mislabeled format fails release.
2. **Neutral baseline:** review a clean frame/clip, camera-only output, and camera+condition output. Camera-only must stand on its own. No default damage, default decorative overlays, or unmotivated flicker.
3. **Differentiation:** use matched calibration source. A profile earns its place only if a trained reviewer can explain at least three distinguishing characteristics relative to nearest profile, including at least one temporal or signal-response distinction. VHS/C and VHS must differ due to front-end behavior, not invented tape physics.
4. **Motion review:** watch at normal speed and frame-by-frame; inspect daylight, indoor, dark transitions, pans, and moving edges. Reject grid-stuck grain, every-frame random warps, static overlay scratches, inaccurate global smear, and inconsistent history.
5. **Blind review:** at least three reviewers not told the recipe label independently rate representative exports on believable recording-device behavior, scene plausibility and restraint (1–5, anchors: 1 obvious digital filter; 3 mostly plausible with conspicuous errors; 5 plausible throughout). Each launch profile targets median ≥4 on device behavior and restraint. Scene recipes target median ≥4 scene plausibility on two distinct source clips. Document disagreements and limitations; this is structured aesthetic evaluation, not proof experts cannot distinguish the simulation.
6. **Calibration measurements:** compare color/channel edge spread, luma/chroma texture, tone/clipping, temporal spectra/cadence and spatial-frequency response with physical references as conditions allow. Document ranges and mismatches rather than inventing exact numeric historical specifications.
7. **A/B bypass:** no corruption of clean source, controls must audibly/visibly change what they claim, neutral settings restore baseline. Run a mix of at least one saturated object, moving edge, grain target, and real location for every release profile.

If a profile cannot achieve these gates, keep it as experimental outside the release collection or reduce launch count with explicit approval. Quality takes precedence over marketing counts.

## 15. Engineering review and expansion policy

- Unit tests for schema resolution, precedence, determinism, state transitions, bounds, retention, migration and timeline logic; Android instrumentation for permissions, file publishing and capture UI; GPU reference images and short clips with tolerances; physical-device tests for performance, codec and sensor behaviors.
- Use small stable interfaces, feature slices, TDD for deterministic logic and updates to defect tests with each bug. Real-time GPU/device capabilities require instrumented integration tests and documented manual checks; do not declare “tested” based solely on build success.
- Continuous integration: compile/lint/unit tests and deterministic validation fixtures on each relevant change; real-device qualification at stage gates. Keep dependencies pinned, documented, and upgradable.
- Change control: any new preset must reference implemented modules and review evidence; any effect with insufficient evidence is clearly creative/experimental; any change to resolved recipe semantics increments module/schema version as needed and supplies compatible migration or explicit unsupported notice.
- No massive generated presets, auto-generated copy, fabricated footage sources, or “placeholder” functionality counted as completed. Features remain hidden or labeled experimental until working.
- Future candidates after launch: wider camera catalog, deeper audio, flexible layer sequencing, realistic controlled external capture devices, optional multi-clip editing, pro resolutions, richer calibration datasets, and iOS. Each gets a separate design and tests; none may undermine local/offline and source safety.

## 16. Approved decisions and remaining approval gates

1. Product scope and initial camera-first hybrid path: live filtered preview, clean capture, rendered derivative after recording, independent source retention; optional real-time dual encoding only when proven.
2. Eight launch camera profiles and 16 environment recipes: fewer if authenticity gates fail, with explicit approval.
3. Neutral/clean defaults, no forced graphic or horror overlay, local operation and capture sound preserved.
4. Android-first, Pixel 10 qualification, API 29 proposed minimum, progressive MP4/JPEG export with explicit simulation limits and no genuine infrared claim.
5. One-clip Studio, not a full video editor; no cloud, generative content, or mobile subscription requirement for the core.
6. Reference-first calibration and the release quality gates in Section 14. Availability of physical references, secondary test device and independent reviewers is not yet established; no acquisition budget is presumed.
7. Review-added proposed boundaries: retain the complete negotiated clean stream (not hypothetical full-sensor RAW); support a defined import envelope; queue/defer renders and avoid concurrent/background heavy processing in launch; distribute a personal/test APK initially. A future public version is separately qualified.

8. The approved interface direction is in Section 5.6. The user approved the direction, not the final visual identity. Production styling requires further explicit approval.

The next artifact is a staged implementation plan with separate testable sub-projects: capture/persistence, render core and integration, camera/scene library, Studio and export, qualification. Each will include concrete files, interfaces, tests, verification commands and commits appropriate to the actual workspace and proven feasibility. Do not write production code before implementation plan approval; final production visual styling requires its own approval.


# Found Footage — Creative direction and design memory

**Source:** owner conversation, initial reference research, approved product specification revision 1.1, and the owner's interface correction. This is a fidelity guide, not additional release scope. Prior research ideas that are not launch requirements are marked exploratory. No final visual design is approved.

## The product we are actually making

The owner wants a genuinely good app that records personal found footage with a horror and Backrooms-inspired aspect: empty parking lots, children's or family hotel recreation spaces, tropical resorts, deserted pools, forests, malls, corridors and similar familiar places. The product should make these real surroundings feel as if recorded by another era's equipment. The atmosphere comes from place, light, absence, movement, ambiguity and imperfect recording, not generated monsters or automatic scare scenes.

Core principle: **simulate the recording equipment, not just the appearance of its footage**. A late-1990s Hi8 camera, MiniDV camcorder, early pocket digital camera, surveillance recording and film camera should respond differently to changing light, edges, motion and darkness. The result should look believable even when damage is switched off. The ideal output makes the viewer question the age and context of an ordinary image rather than immediately recognize a filter.

The owner selected the professional hybrid over camera-only and studio-only. Primary experience is live camera capture. Studio is available afterward with clean material when retained. It is not intended to become a complicated full editing suite at launch.

### Core examples of desired outcomes

| Setting | Direction | Example approved recipe |
|---|---|---|
| Night parking lot | Sodium-like amber light, real darkness, point-light bloom and legible pavement; stillness over spectacle | Last Car |
| Underground parking | Hard greenish/cyan fluorescent cast, receding columns, electronic edges | Level B2 |
| Empty retail at twilight | Cool low-cadence early digital memory, subtle noise rather than heavy glitches | After Closing |
| Children's hotel recreation | Pastel colors, worn familiarity, a place normally occupied now empty; avoid including identifiable children without permission | Forgotten Playroom |
| Hotel or resort pool | Cyan water, ordinary fluorescent fixtures, natural room ambience, empty tiled architecture | Pool After Hours |
| Tropical vacation | Sunny warm home-video nostalgia with faded vegetation and real sunlight, not mandatory darkness | Paradise, 1997 |
| Vacant resort | Muted turquoise, humid atmosphere, restrained shadow treatment; contrast between cheerful architecture and absence | Forgotten Resort |
| Rainy tropical walkway | Lower contrast, cool greenery and plausible diffusion; no fabricated rain | Monsoon |
| Forest | Field archive or disquieting trail, real foliage and changing exposure | Field Archive, Lost Trail |
| Windowless hallway | Repetitive architecture, mundane fluorescent lighting, subtle analog response | Service Corridor |

The full approved list is in specification §8.3. Do not replace it with a large automatically generated preset list.

## Aesthetic research grammar — not material to copy

Earlier discussion considered these films/works as references. The observations are high-level research leads, not exact calibrated camera specifications or authorized assets. Study original physical media before finalizing effects. Do not copy a specific scene, fictional level, character, title graphics, music, sound cue or proprietary interface; do not name product filters after productions.

| Reference direction | Study |
|---|---|
| The Blair Witch Project | Rough documentary handheld framing, dark woodland, contrasting analog video and monochrome film |
| Paranormal Activity | Stationary recording, long stretches of ordinary space, low-light surveillance and restrained electrical ambience |
| [REC] | Documentary camera grammar, camera-mounted visible light, focus/exposure transitions, restricted low-light view |
| Cloverfield | Amateur digital handheld capture and abrupt movement, plausible clipped exposure |
| Lake Mungo | Low-quality digital zoom and ambiguous details, quiet presentation |
| V/H/S anthology | Multiple recording generations, distinct media conditions; avoid universal VHS glitch stamp |
| Kane Pixels' Backrooms-inspired aesthetic and broader liminal footage | Empty repetitive architecture, fluorescent interiors, sustained stillness and amateur recording feel; original locations only |
| Marble Hornets and Local 58 | Digital corruption vs broadcast signal defects; use medium-specific logic, no copied broadcast graphics |
| Skinamarink and childhood-memory horror | Dark negative space, unconventional framing, grain and familiar spaces rendered uncanny; not a claim of conventional found footage |

Research leads from the first conversation included Super 8, 16mm, VHS, VHS-C, Video8, Hi8, Digital8, MiniDV, early compact digital, surveillance, early mobile/HD and CRT playback. Eight are approved for launch; the remaining families are future options subject to a separate decision. The earlier broad ideas of 60+ looks/50+ modules were exploratory, not the launch count.

## Camera realism

Treat a complete look as four separable choices: equipment, environment, atmosphere and recording condition. A camera is optics + sensor/film + sampling/cadence + signal response + optional audio character. An atmosphere is a grade, not a medium. Condition is degradation, not the camera's innate character. Complete looks compose these with justified overrides. User can adjust texture, grade, condition, actual camera exposure/focus where supported, then advanced parameters. Default pristine condition and no burned timestamp or audio processing.

| Medium family | Distinguishing traits | Red flags |
|---|---|---|
| VHS and VHS-C | Lower color bandwidth, softer luma, color delay/bleed, optional coherent tracking/head-switch noise localized at bottom, shared tape physics with distinct front ends | VHS-C portrayed as unrelated tape standard, permanent random full-frame noise |
| Hi8 | Greater apparent detail than VHS, analog chroma and CCD-type shadows, point-light/exposure response | Same VHS LUT plus extra grain |
| MiniDV | Electronic edges, field-aware motion, digital sampling/blocking, optional digital dropout | Tape tracking bars or fake corrupt codec output |
| Pocket digital | Low cadence/resolution, hard highlights, compact electronic noise | Modern HDR with retro tint, universal harsh flash |
| Super 8 / 16mm | Organic medium-scale grain, different cadence/grain/rolloff, restrained weave/halation, optional physical age | Static noise overlay, electronic tape defects, obligatory scratches |
| CCTV | Low detail/cadence, deliberately mounted viewpoints, optional monochrome/date | Forced stabilization, actual infrared claim, real provider branding |

Noise and grain are not interchangeable. Film grain follows virtual film scale and brightness; electronic luma/chroma noise responds to exposure and gain proxies; analog noise and bandwidth affect signal channels differently; persistent defects stay stable only if their mechanism warrants it. Temporal variation follows timestamp and seeded states. Optical diffusion is local to highlights, not a flat fog layer. Damage occurs only when selected, with time-coherent intervals rather than repetitive spectacle. A valid progressive export simulates cadence/field appearance; it is not actual interlaced tape encoding.

The earlier effects library also explored focus breathing/hunting, camera movement, shutter smear, rolling shutter, datamoshing, fixed pattern/hot pixels, ghosting, generational damage, condensation, CRT and night-vision aesthetics. Follow §9.2 launch/extension classification. Do not promote extensions until separately approved. Never imply a green image can see in unilluminated darkness.

## Audio

The user's own environmental sound is most convincing: hum, water, footsteps, waves, wind, silence. Preserve it by default. Optional vintage character includes mono, frequency response, hiss, bounded gain/limiting, and compatible dropouts. Do not layer forced ambience, commercial music, generated voices, dramatic sound cues or fake evidence. Optional stronger creative effects must not become a default or be mislabeled authentic.

## Original interface direction

The owner explicitly rejected the initial interface sketch as final styling, asked for a **professionally grainy themed and authentic interface without an AI-generated appearance**, and said **"I absolutely hate slashes."** The revised direction and separate visual approval workflow were accepted.

Design references discussed: precision industrial hardware (e.g. Teenage Engineering's equipment), restrained professional camcorder controls, matte textured camera bodies, 1990s archival contact sheets. They are inspiration for control ergonomics, surface, hierarchy and typography; never reproduce an existing proprietary interface.

The intended identity is an original archival camera instrument: textured charcoal and muted black, fine material grain, distinctive readable type, reserved amber/ivory/recording red, precise tactile controls, strong hierarchy, subtle responsive transitions, legible even in daylight. These are direction, **not** approved final palette/tokens/layout. The actual scene is the focal point. UI material grain differs from simulated video grain and never enters output. Use real photos of comparable subject matter processed through our renderer for thumbnail comparisons. Avoid generic dark SaaS dashboards and fake aged-card decoration. 

### Reject these interface traits

- Decorative slashes and slash-like separators anywhere in app-authored text. Use natural words, spacing or a centered dot. Ratios use colon; real machine syntax, paths, filenames and user/system content are unchanged.
- Generic gradients/glow borders, excessive rounded cards and pills, gratuitous monospace typography, decorative numbering, labels and badges, fake technical readings, filler explanations or redundant headings.
- Random UI glitch animation, intrusive VHS graphics outside the viewfinder, noisy grain impairing legibility, stock-looking or AI-generated thumbnail imagery, repeated no-purpose iconography, controls with no real behavior.

### Visual approval process

1. Collect genuine authorized hardware, archival and camera-software references with provenance.
2. Explore **three distinct original design concepts**, not recolorings. Compare materials, typography, layout, focal hierarchy, viewfinder ergonomics, navigation and controls.
3. Owner selects a concept; prototype Camera, Looks, Adjust, Archive and Studio in portrait and landscape, including capture, empty, busy, error, permission, large text and reduced-flash states.
4. Establish exact approved component system, spacing, font licenses, texture construction, colors, states, animation and contrast. Obtain explicit user approval for final prototypes and design system before production styling.
5. Implement reusable Compose components only after that gate. Validate actual device-size rendering, accessibility and no-decorative-slash copy. A functional engineering shell is not marketed as the finished look.

## What makes the work professional

Quality is more important than numerical scope. Each camera profile requires three authorized physical references across daylight, interior low light and motion/transition, plus matched neutral test input and meaningful differences from neighbors. Each scene needs two distinct sources. Reviewer scores, measurements and gates in the specification govern release classification. Do not fabricate camera history, rights, visual assets or measurements merely to fill a table. An unqualified profile is experimental.

Development should favor mature, widely adopted, actively maintained frameworks. The owner is not expected to be an Android engineer; communicate in plain verifiable terms. Preserve approved decisions, small reversible commits, real tests, original file safety and transparent unknowns. An aesthetically impressive static demo is not a working camera.

**Creative success:** a real empty place filmed through a convincing virtual device, with an atmosphere the person intended, and a professional, usable interface that does not look generated. If the user looks at it and thinks "just another VHS filter", the product has failed even if all basic controls work.

# Matched physical capture protocol

Planned takes only. Use an authorized original or licensed physical target and a permitted real location. Record the target ID, rights reference, dimensions and any measured patch values. An uncharacterized print supports relative comparisons only.

## Setup

Mount the physical camera and then the neutral Pixel 10 at the same marked viewpoint. Log height, subject distance, field of view, lens, focus, exposure, gain, white balance, stabilization and automatic processing. Match the visible frame using corner marks and preserve native aspect and timing. Note parallax, crop, weather or setting differences. Avoid baked graphics and added grades. Repeat takes when practical.

Place a matte neutral step wedge from dark to light beside color patches. Include broad flat shadow and middle-gray areas, a slightly tilted black-white edge, saturated red and blue boundaries against gray, fine text of decreasing size and horizontal and vertical line pairs of increasing frequency. Keep the plane square to the lens and light evenly without glare. Check center and corners. Note light positions, source types, dimmer settings, flicker, and measured illuminance and color temperature when available.

## Shot list

Aim for at least 10 usable seconds per scene after settling. Record a visual timing cue outside the analysis interval and log actual event times. Repeat the same sequence with both cameras.

| Scene key | Planned take | Inspect |
|---|---|---|
| daylight | In steady daylight, frame chart and textured foliage with open sky above. Hold still for 12 seconds. Log cloud changes and wind. | Color bleed, fine detail, sky clipping and flat-patch noise |
| indoor_lowlight | In a dim room, mix a fluorescent ceiling fixture with a warm side lamp. Place a small bright point lamp against a dark background away from the chart. Hold 12 seconds with shadow patches visible. | Fluorescent bands, gain, grain, highlight spread and shadow detail |
| motion_transition | Hold 3 seconds in the dim area. Sweep a contrasting card between two marks over 2 seconds. Pan to a bright window over 3 seconds, hold 4 seconds, return over 3 seconds and settle for 4 seconds. | Moving edges, fields, cadence, exposure lag and recovery |

For fixed surveillance equipment keep the mount still, move the target and reveal a bright area in frame. Record the change and capture a separate controlled pan for the rendering test. Note any missing comparisons. Never infer capture cadence from a transferred file alone.

## Measurement procedure

Compare the physical transfer, clean input and camera-only export at matched scale and elapsed time. Preserve native data, log any resampling, color conversion, levels or deinterlacing, and use the same analysis method on each. Record rectangles in normalized image coordinates and time windows in seconds.

- Average edge-normal profiles over adjacent rows. Report 10–90% step widths and midpoint offsets for luma and each usable color channel in pixels at stated dimensions. Compare line-pair contrast across frequencies in cycles per picture height.
- In stationary flat patches subtract the local mean and report residual luma and chroma variance in squared code units at stated bit depth. Track per-pixel residuals across time, average power spectra over the patch and report peaks in Hz with window length and sampling rate. Flag irregular timestamps or lamp flicker.
- Plot median patch values against known reflectance or ordinal step. Record shadow and highlight plateaus, channel clipping fractions at declared limits and point-light halo extent.
- Inspect presentation times and moving edges for unique frames, holds, field order and discontinuities. Trace brightness through the pan and return. Record onset, peak, overshoot and recovery time with a stated baseline band. For defects record event duration, shape and affected rows or region.

Report ranges across repeats, sample counts, transfer artifacts and uncertainty in the [dossier](../reference/dossier-template.md). Leave unsupported comparisons explicitly unverified.

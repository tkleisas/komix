# Camera video

Komix can turn a comic into a short motion piece by moving a virtual camera over
the pages. This is not screen recording and not character animation. It is a
deterministic camera tour rendered from the same page data as the editor and
PDF.

## Goals

- Pan and zoom across pages and panels with professional-feeling timing.
- Hold on a panel for reading, then move to the next beat.
- Preview the tour in the editor before exporting.
- Export a silent MP4 at 1080p or 1440p, 30 or 60 fps.
- Exclude guides, selection UI, and non-exporting layers.
- Deterministic output: the same tour and page data produce the same frames.
- Work on the target tablet without a desktop renderer.

## Non-goals (v1)

- Audio, music, voice-over, or subtitles.
- Dialogue animation, character motion, or parallax layers.
- Scene transitions other than cuts (fade/slide can come later).
- Video inside a panel scene (v1 moves over the page).
- 4K or HDR.
- Cloud rendering.

## Tour model

```kotlin
data class CameraTour(
    val id: TourId,
    val projectId: ProjectId,
    val name: String,
    val shots: List<CameraShot>,
    val output: VideoOutput = VideoOutput.Default
)

data class CameraShot(
    val pageId: PageId,
    val durationMs: Long,
    val keyframes: List<CameraKeyframe>,
    val easing: Easing = Easing.EASE_IN_OUT,
    val label: String? = null
)

data class CameraKeyframe(
    val atFraction: Float,          // 0..1 within the shot
    val rect: RectPt,               // page-space camera rectangle
    val easing: Easing = Easing.EASE_IN_OUT
)

data class VideoOutput(
    val widthPx: Int = 1920,
    val heightPx: Int = 1080,
    val fps: Int = 30,
    val bitrateKbps: Int = 10_000,
    val backgroundArgb: Int = 0xFFFFFFFF.toInt()
)

enum class Easing { LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT, HOLD }
```

A shot targets one page. The camera rectangle is the part of the page shown in
the output frame. A tour is a sequence of shots; a cut happens at the shot
boundary. A hold is a keyframe with `easing = HOLD` that keeps the previous
rectangle for a duration, or two identical keyframes.

### Frame aspect and camera rectangle

The output has an aspect ratio (default 16:9). The camera rectangle's aspect
should match it for a clean frame. If it does not, the renderer fits the
rectangle inside the output frame and fills the rest with a chosen background
(paper, black, or a colour). The UI highlights a mismatch and offers "fit to
frame".

Camera rectangle semantics:

- `rect` is in page points, top-left origin.
- Zoom is implied by the rectangle size: a smaller rectangle is a closer shot.
- Pan is the rectangle position.
- The camera never rotates in v1 (no Dutch angle). Page rotation could be a
  later keyframe field.

### Timing

- Each shot has a duration in milliseconds.
- Keyframes are fractional positions within the shot, not absolute project
  times. This makes retiming a shot easy.
- Easing interpolation uses a cubic ease curve. `HOLD` uses the previous
  keyframe's rectangle and does not interpolate until the next non-hold
  keyframe.
- Minimum shot duration: 600 ms. Maximum: 60 s.
- A "beat" template: 1.5 s hold, 2.5 s slow push-in, 1.0 s settle.

## Auto-tour

The one-tap tour builds a sequence from the page's panels in reading order:

1. For each panel, create a shot that frames the panel with a small margin
   (for example, 4% of the panel size).
2. If consecutive shots are on the same page and the panels are reasonably
   close, animate the camera between them over 600–900 ms instead of cutting.
   If the panels are far apart or on different pages, cut.
3. Hold each panel long enough to read: base 1.8 s plus 0.15 s per 100
   characters of lettering, capped at 6 s.
4. Optionally add a slow push-in (2–4%) per panel for life.
5. Start with a page-establishing shot if the page has more than three panels.

The generated tour is a normal `CameraTour`; the user can edit every shot,
reorder, delete, or replace it. Auto-tour is a starting point, not a locked mode.

## Preview

- The preview renders through the shared page renderer at the preview surface
  size.
- Controls: play/pause, scrub, previous/next shot, loop, safe-area overlay.
- A timeline lists shots with page thumbnails and durations.
- The preview shows the final frame crop and background fill, not the full page.
- Safe-area guides (title-safe/action-safe) are editor-only.
- Preview quality can drop to half resolution during scrubbing; playback uses
  the real renderer.

### Page fit in the output frame

- A page is usually portrait (A4) while video is landscape (16:9). A camera
  rectangle can be landscape inside the page, showing a band of the page.
- The default auto-tour camera rectangle is landscape, centered on each panel.
  For a tall panel, the rectangle covers the panel's width and a 16:9 height,
  possibly showing more of the page above/below.
- A "show full page" pose fits the whole page in the frame with pillarboxing.
- Background fill options: paper colour, black, or a solid colour.

## Export pipeline

```text
CameraTour
   │
   ▼
frame scheduler (fixed time step, output resolution)
   │
   ▼
shared PageRenderer → Bitmap (ARGB_8888)
   │
   ▼
colour convert → YUV420 / encoder input
   │
   ▼
MediaCodec (H.264) → MediaMuxer → .mp4
```

### Encoding

- `MediaCodec` hardware encoder, H.264 AVC, baseline/main profile for
  compatibility.
- `MediaMuxer` writes the MP4 container.
- Default: 1920×1080, 30 fps, 10 Mbps.
- Optional: 2560×1440, 30 fps, 16 Mbps; 1080p60, 14 Mbps.
- Keyframe interval: 2 seconds.
- No audio track in v1.
- One reusable frame bitmap; no per-frame allocation in the loop.
- The encoder output orientation is fixed; no rotation metadata.

### Rendering frames

- Render each frame at the output resolution, not by upscaling a preview.
- The page renderer draws the camera rectangle into the frame. It can use a
  high-resolution page cache for repeated frames, but correctness comes first.
- For a slow pan, the vector page is redrawn each frame. If profiling shows a
  bottleneck, cache the page at 2× output resolution and crop; the cache must
  not blur text or halftone.
- Tone patterns are generated at output scale with supersampling to avoid
  shimmer.
- Guides, selection, and non-exporting layers are excluded.
- The background outside the page uses the selected fill colour.

### Determinism

- Frame time is derived from a fixed step (`1/fps`), not wall-clock time.
- The camera interpolation uses the same easing functions as the preview.
- Floating-point rounding is consistent within the same build; golden tests
  compare selected frames with a tolerance.
- The encoder is not deterministic byte-for-byte; the rendered frames are.

### Progress and cancellation

- Export runs in a coroutine on a background dispatcher.
- A foreground service is a 0.6+ decision; v1 keeps the app open and shows a
  progress notification/screen. If the user backgrounds the app, the export
  pauses or cancels with a clear message.
- Cancellation stops the encoder, releases resources, and deletes partial
  output.
- Thermal throttling: measure frame time; if the encoder cannot keep up, the
  app can render slower than real time (the output duration and frame rate stay
  fixed) or pause and resume. It must not silently drop frames and change the
  timing.

## Data and persistence

- `camera_tour` and `camera_shot` tables store the tour, shot, and keyframes.
- A project can have multiple tours (for example, a teaser and a full trailer).
- The current tour is selected in the export screen; the document itself does
  not depend on a selected tour.
- Video output settings are stored with the tour but can be overridden at
  export.
- Export files are written through the Storage Access Framework; a share intent
  follows.

## UX

### Tour editor

- A bottom timeline with shots as cards: page thumbnail, duration, camera
  framing.
- Tap a shot to preview it; drag to reorder; long-press to duplicate/delete.
- "Add shot" picks a page and a panel; "Auto-tour" fills the timeline.
- A shot editor shows the page with a draggable camera rectangle, aspect lock,
  duration, easing, and hold controls.
- A "record camera" mode is out of scope; keyframes are explicit.

### Preview

- Full-screen 16:9/9:16 preview with play/pause and scrub.
- Safe-area toggle.
- "Preview from here" for a single shot.
- A warning when a camera rectangle crosses the page edge or includes a
  panel border unintentionally.

### Export

- Resolution, fps, bitrate preset (Standard/High), background fill.
- Estimated duration and file size.
- Export button with progress, cancel, and a share/open action.
- A "include construction" option is absent for video; scaffolding is never
  included.

## Performance and thermal budgets

- 1080p30 export must run at least at real time on the target tablet (30 frames
  per second rendered and encoded, sustained).
- 1440p30 may run slower than real time but must complete without thermal
  shutdown.
- Memory: one output bitmap, one page cache, encoder buffers; no full-video
  buffering.
- Long tours (5+ minutes) must stream; no all-frames-in-memory design.
- Export must not corrupt the project if cancelled or the app is killed.

## Testing

Unit tests:

- camera interpolation and easing,
- keyframe validation and clamping,
- aspect-ratio fit and background fill,
- shot timing and auto-tour duration heuristics,
- tour serialization.

Golden frames:

- first/middle/last frame of a pan,
- a cut between pages,
- a portrait page in a landscape frame,
- a tone-heavy page at output resolution,
- guide/selection exclusion,
- preview vs export frame parity.

Instrumented tests:

- create a tour, add/reorder/delete shots,
- edit a camera rectangle and duration,
- scrub and play preview,
- export a short MP4 to a temp file and validate with MediaMetadataRetriever,
- cancel an export and verify cleanup.

Device checks:

- 60-second tour at 1080p30 on the Lenovo Tab Plus,
- 1440p30 thermal run,
- output plays in Android Photos, Chrome, and a desktop player,
- no dropped frames in the preview.

## Phasing

### 0.5.0

- Tour model, manual shots, keyframes, holds, easing.
- Auto-tour from panel reading order.
- Preview with play/scrub/safe area.
- 1080p30 MP4 export, silent, H.264.
- Progress, cancellation, share.

### 0.6.0 / 0.7.0

- 1440p and 60 fps options.
- Shot transitions (fade/slide) if requested.
- Optional audio track (music/voice-over) and subtitles.
- Background export via a foreground service.
- More auto-tour templates (cinematic, manga-style).
- Panel-scene camera moves (inside a scene) if the panel viewport model needs it.

## Open questions

- Is silent MP4 enough for the first release, or is a music bed required?
- Should the tour be page-level only, or should a shot be able to move inside a
  panel scene (a "camera push" into the artwork)? Page-level is the v1 plan.
- Do we need vertical 9:16 output for social media, or is 16:9 enough? The
  model supports any aspect; the UI can start with 16:9 and 9:16.
- Should video export continue in the background as a foreground service?
- Do we need transitions at 1.0, or are cuts sufficient for a motion comic?

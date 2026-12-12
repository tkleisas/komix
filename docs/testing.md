# Testing strategy

Komix is a drawing app, so correctness is both geometric and perceptual. The test
strategy combines fast unit tests for math and transforms, golden images for
rendering, instrumented tests for gestures, and real-device performance checks.

## Principles

- Test the document and the renderer, not just the UI.
- Every new object kind gets a golden image and an export parity test.
- Every coordinate transform gets a round-trip test.
- Every persisted payload gets a serialization and migration test.
- Wet ink latency is measured on the target tablet, not inferred from unit
  tests.
- Tests must be deterministic; no wall-clock or random data without a seed.
- Exports must be compared with the screen renderer, not reviewed by eye alone.

## Test layers

### 1. Pure unit tests (`:core:model`, `:scaffold`, `:color`, camera math)

- `PageViewport` / panel scene transform round-trips:
  screen → page → scene → page → screen.
- Panel frame resize does not change scene coordinates.
- Ink stroke transforms (translate, rotate, scale, flip) preserve point count and
  metadata.
- `StrokeInputBatch` encode/decode round-trip.
- Geometry and bounds validation.
- Scaffold:
  - vector/matrix/quaternion identities,
  - forward kinematics for a known pose,
  - projection of known 3D points,
  - depth ordering,
  - proportion presets,
  - template parameter evaluation,
  - display-list determinism.
- Colour/tone:
  - dot/line screen geometry,
  - coverage-to-radius math,
  - page-space to output-pixel mapping,
  - gradient tone interpolation.
- Lettering:
  - bubble path generation,
  - tail base placement,
  - auto-fit measurement,
  - scope conversion.
- Camera:
  - keyframe interpolation and easing,
  - aspect fit,
  - auto-tour timing.
- Commands:
  - apply/inverse round-trips,
  - composite undo,
  - page-scoped history.
- Serialization:
  - CBOR payload round-trips,
  - unknown/missing fields,
  - schema migrations.

### 2. Golden-image tests (Android instrumentation)

Render a fixture page to a bitmap and compare it with a checked-in golden image.
Keep a small tolerance for antialiasing/font differences where appropriate.

Coverage:

- page background and paper texture,
- one panel, multiple panels, overlapping panels, panel borders,
- panel scene viewport pan/zoom,
- ink at several brush sizes/colours,
- image blocks with rotation/opacity,
- 2D scaffold templates,
- 3D mannequin front/¾/profile, solid/x-ray,
- flat colour under ink,
- dot/line/crosshatch/gradient halftone,
- bubbles of each shape and tail style,
- page-level caption crossing a gutter,
- guide/sketch exclusion on export,
- PNG/PDF/video frame parity.

Golden filenames include the device density-independent size and renderer
version. A renderer change that intentionally alters output updates the goldens
in the same commit with a note.

### 3. Instrumented UI tests

- Draw a stroke in a panel; verify it persists in scene coordinates and appears
  after reopen.
- Switch panels and verify the ink does not leak into the other scene.
- Move a panel and verify its scene content moves with the frame; resize it and
  verify content is revealed/cropped, not stretched.
- Lasso, move, rotate, delete ink; undo/redo.
- Place a scaffold, lock it, trace over it, hide it, export without it.
- Select a scaffold joint and pose it; one drag is one undo.
- Bucket-fill a region; undo/redo; edit the colour.
- Place a bubble, drag its tail, edit text, switch scope.
- Create a camera tour, edit keyframes, preview, export a short clip.
- Page navigation and autosave/reopen.

Use Compose test tags for stable selectors. Avoid pixel-coordinate taps where a
semantic selector is available; use pixel taps for canvas gestures with a
helper that maps page/scene coordinates.

### 4. Export parity

For a mixed fixture page:

1. Render the page on screen at 2×.
2. Export PNG at the same pixel size.
3. Export PDF and rasterise it at the same size.
4. Render a video frame at the same size.
5. Compare using a small per-pixel tolerance and a structural similarity check.

Guides, selection, and UI must be absent from every export. Halftone patterns
may differ by antialiasing; compare with a tolerance that still catches wrong
angles, frequencies, and clipping.

### 5. Performance and memory

Measure on the Lenovo Tab Plus 12.1 with the Lenovo Tab Pen Plus:

- pen-to-display latency at 90 Hz, wet and dry,
- page open with 1,000 strokes,
- panel switch with several scenes,
- scaffold redraw p95,
- bucket fill at 300 dpi,
- 1080p30 video export real-time factor,
- long-session memory after 30 minutes of drawing,
- project archive import/export of a 100-page project.

Budgets are in [engineering-baselines.md](engineering-baselines.md). A regression
above budget blocks a release unless documented and accepted.

### 6. Manual device checks

- pressure and tilt response,
- palm rejection while drawing near panel edges,
- stylus hover and eraser button (if exposed),
- multi-touch pan/zoom while a pen stroke is active,
- rotation/orientation changes,
- share/open PDF and MP4 in external apps,
- low-storage and cancelled-export behaviour,
- dark mode UI over a white page,
- Greek text rendering and UI localization.

## Test data and fixtures

- A small fixture project with:
  - a two-panel A4 page,
  - a three-panel 16:10 page,
  - a splash page,
  - one panel with a 3D mannequin,
  - one page with colour and halftone,
  - one page with lettering, including a page-level caption.
- Archive fixtures for every released format version.
- A stroke corpus with pressure/tilt variation.
- Font fixtures covering Latin and Greek.
- A long project fixture (100 pages) for archive and memory tests.

Fixtures live in `app/src/androidTest/assets` or a test-only module. Do not
commit large user artwork.

## CI

- `./gradlew check` on every push: unit tests, detekt, ktlint/spotless, lint.
- Architecture tests (dependency direction, pure-Kotlin boundaries).
- Instrumented tests on an emulator for PRs where feasible; golden tests may be
  device-specific and run on a dedicated emulator profile.
- A release build and APK artifact on tags.
- Archive round-trip tests against checked-in fixtures.
- Licence/dependency check (no proprietary core dependency).

Golden tests are skipped if the emulator's renderer/font set is not the pinned
one; they must run in the release verification job.

## Accessibility and localization

- Content descriptions for every tool, layer, and canvas action.
- Minimum touch target 48 dp for UI controls; canvas gestures are pen-first.
- Text scaling for dialogs and panels; canvas lettering is content, not UI.
- Colour is not the only indicator of layer state (visible/locked/exportable).
- All UI strings in resources; English default, Greek before 1.0.
- Test Greek text in bubbles, PDF, and rendering.
- A future alt-text field per panel/page can be extracted for screen readers.

## Definition of done for a feature

- Unit tests for new math/transforms and payloads.
- At least one golden image and one export parity case for new rendering.
- Instrumented coverage for the primary gesture(s).
- Undo/redo covered.
- Archive round-trip covered if persisted.
- Performance measured if it touches ink, page loading, export, or video.
- Accessibility labels for new controls.
- ADR updated if a decision changed.

# Changelog

All notable changes to Komix are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
semantic versioning.

## [Unreleased]

## [1.30.1] - 2026-12-15

### Fixed

- Bubble and caption text is now horizontally centred inside its shape instead
  of being shifted left by half its width, which made long text extend outside
  the bubble and visually detach from it when moved. The fix also corrects the
  outlined PDF text path and adds a rendered-pixel centring regression test.

## [1.30.0] - 2026-12-15

### Added

- Left and right anatomical versions for 3D hand and foot guides. The figure
  picker offers side chips, and **Edit construction** can switch an existing
  hand or foot between left and right later. The side persists in project data.

### Fixed

- Bucket flood fills now expand back to the ink boundary after gap-closing, so
  colour reaches the line instead of stopping several pixels short.

## [1.29.4] - 2026-12-15

### Fixed

- Switching tools now fully disposes and recreates the active canvas input
  surface, so selecting the Pen tool reliably replaces a previous Lasso Fill
  or other tool gesture handler.
- Lasso Fill only commits a fill while it is still the selected tool, and
  switching tools clears any pending fill-recolour target.

## [1.29.3] - 2026-12-15

### Fixed

- Undoing a fill no longer clears the active scene viewport, which had made
  the panel appear blank until switching panels; undo now preserves the current
  view and zoom and redraws the canvas immediately.
- Re-fitting the scene viewport after a page or panel restore now recovers
  immediately when the viewport was cleared.

## [1.29.2] - 2026-12-15

### Fixed

- Scrolled the fill dialog to the Bucket and Lasso Fill buttons in UI tests so
  the taller preset palette remains reachable on small emulator screens.

## [1.29.1] - 2026-12-15

### Fixed

- Stabilized the two-finger pinch-zoom instrumentation test by pinching around
  the canvas centre with timed pointer events, avoiding floating detail and
  palette controls on small CI emulator screens.

## [1.29.0] - 2026-12-15

### Added

- Expanded colour palettes with preset groups (**Basics**, **Skin tones**,
  **Ink & greys**, **Vivid**, **Earth & muted**, **Pastels**, and session
  **Recent** colours), wrapping swatch grids, and a custom RGB/hex colour picker.
- Fill colour is remembered between dialogs, shown on a compact palette dot,
  and can be changed later by tapping an existing fill with the bucket tool;
  fill recolouring is undoable.
- Quick detail controls for brush size (`−` / `+`) and zoom in/out/reset with a
  percentage indicator, usable in normal and focus modes.

### Fixed

- Each finished pen stroke is now recorded as a separate undo step even when
  multiple strokes arrive in one Ink callback.
- Undo/redo now navigates to the page and panel affected by the edit, so edits
  on another panel or page are visibly undone.
- Raised undo history depth from 50 to 200 actions.

## [1.28.0] - 2026-12-15

### Added

- Rebuilt the Loomis head, planar head, hand, and foot construction guides from
  a neutral MakeHuman body generated offline with MPFB2 in Blender. The hands
  keep separate fingers and thumb, the foot keeps toes and ankle form, and the
  Loomis head now has surface-following facial/ear guides generated from the
  actual mesh landmarks.
- Wrapping figure-mode chips, one-tap Front / 3/4 / Profile view presets, and
  guide opacity controls in the figure and Edit construction dialogs.
- Quick **Dim guide** palette toggle for the selected construction guide;
  guide opacity and dimming are undoable.

### Changed

- Edit construction now supports 3D orbit/tilt for planar head and mannequin
  guides as well as head, hand, and foot models, and its live preview reflects
  the chosen guide opacity.
- Updated the Blender generator to document and run the MPFB2 pipeline; builds
  still consume the committed low-poly Kotlin data without requiring Blender.
- Batched rendered scaffold facets by shade into cached paths so the detailed
  models stay responsive during editing and instrumentation runs.

## [1.27.1] - 2026-12-15

### Added

- Tool palette orientation toggle switches the expanded palette between a wide
  wrapping horizontal layout and a narrow vertical layout; the preference is
  persisted.

### Fixed

- Portrait/narrow layouts use a compact top toolbar with a single-line title,
  save state, and evenly spaced icon actions, eliminating the large gap caused
  by wrapping export/menu labels.

## [1.27.0] - 2026-12-15

### Added

- Rebuilt the Blender hand and foot as organic connected meshes with smoother
  silhouettes, better finger/thumb structure, and a lofted foot with toes.
- Added a faceted 3D planar head model with orbit/tilt controls, replacing the
  flat planar-head template in the figure picker.
- Per-layer opacity sliders in **Ink & layers** so scaffolding, reference/trace
  layers, colour, tone, ink, and lettering layers can be dimmed or strengthened.

### Changed

- Blender generator now emits separate mesh factory functions to keep generated
  class initialization within JVM method-size limits.

## [1.26.3] - 2026-12-15

### Added

- **Edit construction** now shows a fixed live preview at the top of the
  dialog, with all transform, orbit, lock, and delete controls in a scrollable
  area beneath it. Scale, rotation, flips, and 3D orbit/tilt update the preview
  as sliders move.

## [1.26.2] - 2026-12-15

### Added

- Existing 3D head, hand, and foot guides can be re-orbited and re-tilted from
  **Edit construction**.
- Quick **Delete guide** action appears in the contextual palette row whenever
  a construction guide is selected.

### Fixed

- Selected Loomis heads and other guides can be removed directly from the
  palette without opening the edit dialog.

## [1.26.1] - 2026-12-15

### Added

- 3D Loomis head now renders eye outlines and irises, nose bridge and tip
  contours, outer and inner ear outlines, and Loomis construction guidelines
  (center line, brow, eye, nose, mouth, chin, and jaw lines) that rotate with
  the model.

## [1.26.0] - 2026-12-15

### Added

- Blender-generated, faceted 3D construction models for Loomis heads, hands,
  and feet, rendered as depth-sorted shaded facets.
- Orbit/tilt controls for 3D head, hand, and foot models, with the live figure
  preview updating immediately.
- Reproducible Blender asset generator at
  `scripts/blender/generate_scaffold_models.py`.
- Sample Loomis guides now use the 3D head model.

### Fixed

- Scaffold selection bounds continue to follow transformed geometry for the new
  3D models, keeping pan, resize, and rotate handles aligned.

## [1.25.1] - 2026-12-15

### Fixed

- Scaffold selection bounds now follow the transformed geometry after rotation,
  so hit-testing, resize handles, and pan gestures stay aligned with the
  visible construction guide.
- Newly placed guides use their real rendered bounds instead of a fixed
  canonical box.

## [1.25.0] - 2026-12-15

### Added

- Fixed, always-visible scaffold preview at the top of the figure dialog, with
  scrollable controls beneath it.
- Live preview updates for mannequin pose, body type, height, joint, camera,
  planar, Loomis, hand, foot, and body-proportion controls.
- Loomis head mode in the figure picker with front, three-quarter, and profile
  views.

### Fixed

- Sample Loomis construction guides now start unlocked, so pan, resize, and
  rotate gestures work immediately.
- Added regression coverage for transforming every scaffold kind and keeping
  the preview visible while settings scroll.

## [1.24.0] - 2026-12-15

### Added

- Adaptive tool palette: icons wrap into additional rows instead of scrolling
  horizontally, and the expanded palette grows up to 720 dp on wide tablets so
  all tools and actions fit without scrolling.
- Scaffold transform coverage for Loomis head, face grid, body proportions,
  hand, foot, mannequin, and planar head guides.

### Fixed

- Construction move, resize, and rotate gestures now apply incremental drag
  deltas instead of compounding cumulative totals, so scaffolds follow the
  pointer accurately.

## [1.23.0] - 2026-12-14

### Added

- Full book, story, and page management: rename, duplicate, reorder, delete,
  move pages between stories, assign covers, and export the active book archive.
- Thumbnail page navigator with story selection, page creation, duplication,
  reordering, and deletion, plus active book/story/page titles in the editor.
- Optional release-identity signing for debug builds to test signed upgrades.
- Unified **Ink & layers** dialog with ink colour swatches, brush-size slider,
  live thickness preview, selected-ink actions, and scene-layer management;
  the collapsed palette colour dot opens the same dialog.

### Fixed

- Book, story, and page move controls disable at list boundaries and controller
  moves are safe no-ops instead of throwing.
- Moving a page within a story now reorders only that story's slots in the
  global page list.
- Duplicating a book includes cover-only pages; deleting a book removes its
  exclusive cover page; moving a cover page to another book clears the source
  cover.
- Page-navigator story chips scroll horizontally, thumbnails recycle bitmaps,
  and delete/boundary controls are disabled when unavailable.
- Book/story delete confirmations and labels are localized in English and Greek.

## [1.22.1] - 2026-12-14

### Fixed

- Split book, bubble, scaffold, reference-selection, and construction-transform
  responsibilities into focused controllers to satisfy the source-size budget
  without changing editor behavior.

## [1.22.0] - 2026-12-14

### Added

- Book library with undoable book creation, first-page generation, and active
  book/page navigation.
- Reference images on non-exporting guide layers, with bounded imports,
  downsampled rendering, portable serialization, opacity control, and export
  exclusion.
- Shared move, uniform-resize, and rotate gestures for reference images,
  Loomis heads, and mannequins, with numeric scaffold controls retained.

## [1.21.1] - 2026-12-14

### Added

- Adaptive, legacy, and monochrome launcher icons featuring a Loomis
  construction head.

### Fixed

- Continue generated stroke IDs from the highest persisted ID when opening a
  project, preventing duplicate IDs for new ink after an app restart.
- Disable Android cloud backup for project data; local archives and rotating
  backups remain available through the existing backup controls.
- Use auto-mirrored tool icons for right-to-left layouts.

### Changed

- Refreshed the README, release-process notes, testing documentation, and plan
  status for the 1.21.0 release, SQLDelight storage, quality gates, and the
  green API 29/API 35 CI matrix.

## [1.21.0] - 2026-12-14

### Added

- SQLDelight document store as the working source of truth, with transactional
  saves, schema/payload version checks, and three on-device store tests.
- Startup migration from the legacy atomic JSON file and a JSON mirror after
  successful saves; archives, backups, and the portable format are unchanged.
- ADR 0010 documenting the document-store decision and the deferred normalized
  table layout.
- Full 72-test pass on the Lenovo tablet and API 29 emulator.

### Notes

- No outstanding milestone backlog.

## [1.20.0] - 2026-12-14

### Added

- Page-scene bitmap cache with zoom bucketing, invalidation on page or view-flag
  changes, and cached-replay parity coverage.
- 1,000-stroke render, committed-stroke latency, and cached-replay benchmarks
  on the Lenovo tablet.
- PNG/direct-render parity and PDF/direct-render parity tests alongside the
  existing video-frame golden.
- Kover aggregate line-coverage floor at 40%, five Konsist architecture rules,
  a CI Kotlin file-size budget, and Detekt class/method budgets.
- CI instrumentation matrix for API 29 and API 35; the suite also passes on a
  local API 29 emulator (69 tests total).

### Notes

- Remaining backlog: SQLDelight persistence as the source of truth.

## [1.19.0] - 2026-12-14

### Added

- PDF print settings dialog with configurable page margin and bleed, crop-mark
  toggle, and an optional construction-guide overlay.
- PDF page geometry now expands by both margin and bleed; crop marks remain
  aligned to the trim box.
- PDF margin/bleed geometry and print-dialog UI tests (62 on-device tests
  total).

### Notes

- Remaining backlog: SQLDelight persistence, full page-scene cache,
  coverage/architecture gates, real-device ink latency benchmark, and a wider
  device matrix.

## [1.18.1] - 2026-12-14

### Fixed

- SAF providers that append `.zip` to MIME-named documents are now handled.
  SAF backups are named `komix-<timestamp>.komix.zip` and both `.komix` and
  `.komix.zip` names participate in rotation and restore-latest lookup.

## [1.18.0] - 2026-12-14

### Added

- User-selected SAF backup folder with persistable read/write permission,
  rotating five-file retention, restore-latest support, and an app-private
  fallback.
- Save-state indicator in the editor top bar: saved, unsaved, saving, and
  failed.
- Crash-recovery matrix: interrupted saves are recovered from a valid temporary
  file, corrupt main files fall back to that temporary file, and invalid
  temporaries are ignored.
- Backup rotation, save-state, and crash-recovery tests (60 on-device tests
  total).

### Notes

- Remaining backlog: SQLDelight persistence, full page-scene cache,
  coverage/architecture gates, real-device ink latency benchmark, PDF margin
  controls, and a wider device matrix.

## [1.17.0] - 2026-12-14

### Added

- Hand construction templates (palm, back, side) and foot construction
  templates (front, side, three-quarter) with optional finger/toe detail.
- Body-proportion guide picker with adjustable head units.
- Scaffold lock/edit dialog for scale, rotation, horizontal/vertical flips,
  locking, and deletion; locked guides cannot be posed or dragged.
- Bounded LRU cache for scaffold display lists keyed by spec and transform.
- Scaffold template, lock/edit, cache, and codec coverage (56 on-device tests
  total).

### Notes

- Remaining backlog: SQLDelight persistence, full page-scene cache,
  coverage/architecture gates, real-device ink latency benchmark, SAF backup
  directory, crash-recovery matrix, PDF margin controls, and a wider device
  matrix.

## [1.16.0] - 2026-12-13

### Added

- Scene layer creation from the Layers dialog with a labelled menu for all
  layer kinds.
- Panel settings dialog with border-style selection (none, line, double) and
  reading-order controls that move panels earlier or later.
- Layer creation, panel border, and reading-order UI tests (52 on-device tests
  total).

### Notes

- Remaining backlog: SQLDelight persistence, hand/foot templates, scaffold
  lock/cache, coverage/architecture gates, real-device ink latency benchmark,
  SAF backup directory, crash-recovery matrix, PDF margin controls, and a wider
  device matrix.

## [1.15.0] - 2026-12-13

### Added

- Lasso selection transform dialog with free rotation, ±90° quick rotation, and
  rotation about the selection centre.
- Cross-panel selection moving that preserves the ink's page position while
  remapping its scene coordinates into the target panel.
- Selection transform UI tests (50 on-device tests total).

### Notes

- Remaining backlog: SQLDelight persistence, layer creation UI, hand/foot
  templates, scaffold lock/cache, coverage/architecture gates, real-device ink
  latency benchmark, SAF backup directory, crash-recovery matrix, PDF margin
  controls, and a wider device matrix.

## [1.14.0] - 2026-12-13

### Added

- Page layout presets (2×2, 3×2, splash, top splash) with adjustable margins
  and gutters; applying a layout replaces panel frames/scenes as one undoable
  edit.
- Layer reorder controls in the Layers dialog; up/down swaps adjacent scene
  layers and is undoable.
- Layout and layer-reorder UI tests (48 on-device tests total).

### Notes

- Remaining backlog: SQLDelight persistence, layer creation UI, lasso rotation,
  hand/foot templates, scaffold lock/cache, coverage/architecture gates,
  real-device ink latency benchmark, SAF backup directory, crash-recovery
  matrix, and PDF margin controls.

## [1.13.0] - 2026-12-13

### Added

- Compact icon-only drawing palette with two horizontally scrollable rows,
  labelled icon controls, and an active-tool indicator.
- PDF text outline fallback: bubble glyphs are converted to vector paths so
  print PDFs do not require embedded fonts.
- Long-session memory check covering 300 edits, 300 undo/redo cycles, and
  repeated save/load cycles.
- Hardware TalkBack traversal documented, including the fixed unlabeled palette
  collapse control; TalkBack was disabled after the visual-workflow audit.
- Palette icon, PDF outline, memory, and accessibility coverage (46 on-device
  tests total).

### Notes

- Remaining backlog: SQLDelight persistence, layer reorder UI, grid/layout
  presets, lasso rotation, hand/foot templates, scaffold lock/cache, Kover and
  Konsist gates, a real-device ink-latency/page-cache benchmark, SAF backup
  directory, crash-recovery matrix, PDF margin controls, and a wider device
  matrix.

## [1.12.0] - 2026-12-13

### Added

- Four corner resize handles for selected panel- and page-scoped bubbles.
- Post-placement bubble text editing from the palette, with bold and italic
  controls; edits update runs and remain undoable.
- Bubble resize/text update tests (44 on-device tests total).

### Notes

- PDF font embedding/outline fallback, long-session memory checks, and a manual
  hardware TalkBack traversal remain follow-ups.

## [1.11.0] - 2026-12-13

### Added

- Rich text runs in bubble text with bold, italic, and per-run colour.
- Persistence and codec round-trips for bubble runs and font ids.
- Bubble editor toggles for bold and italic, creating a styled run.
- Bundled Comic Neue regular font under the SIL Open Font License, registered
  with the renderer and included in third-party notices.
- Rich-run rendering, persistence, and bundled-font tests (43 on-device tests
  total).

### Notes

- Bubble resizing, PDF font embedding/outline fallback, long-session memory
  checks, and a manual hardware TalkBack traversal remain follow-ups.

## [1.10.0] - 2026-12-13

### Added

- Numeric IK solve for dragged mannequin handles: arm, knee, elbow, and torso
  chains converge toward the projected drag target under joint limits.
- Three additional staging presets: leaning, kick, and falling (thirteen poses
  total).
- IK and preset coverage in scaffold and editor tests (41 on-device tests
  total).

### Notes

- Long-session memory checks, a manual hardware TalkBack traversal, rich text,
  and bundled fonts remain follow-ups.

## [1.9.0] - 2026-12-13

### Added

- Deterministic archive fuzz test covering bit flips, truncation, zeroed
  ranges, and random byte replacement; malformed archives reject without
  escaping as errors.
- Accessibility audit improvements: semantic labels for the camera-tour
  preview, ink colour, canvases, colour swatches, layer switches, and palette
  controls.
- Dynamic-type test at 2x font scale verifying primary editor controls remain
  visible.
- 41 on-device tests total.

### Notes

- Long-session memory checks and a manual TalkBack traversal on a physical
  device remain follow-ups.

## [1.8.0] - 2026-12-13

### Added

- Share actions for PNG, PDF, and MP4 exports through a FileProvider share
  sheet, with cache cleanup for old share files.
- `VideoFrameRenderer` shared by MP4 encoding and golden-frame verification.
- On-device golden-frame test comparing an encoded camera-tour frame with the
  renderer within H.264 compression tolerance.
- Share-intent and FileProvider URI tests (40 on-device tests total).

### Notes

- Archive fuzzing, a full TalkBack/dynamic-type audit, full IK, additional
  staging presets, rich text, and bundled fonts remain follow-ups.

## [1.7.0] - 2026-12-13

### Added

- Drag-on-canvas shot adjustment in the tour preview; dragging pans the
  selected keyframe focus and clamps it inside the page.
- Safe-area guide overlay in the tour preview with a toggle.
- 1440p and 60 fps output options in the tour editor; MP4 export uses the
  selected resolution and frame rate.
- Model and UI tests for shot dragging, resolution/fps persistence, and
  safe-area controls (38 on-device tests total).

### Notes

- Sharing and an on-device golden-frame comparison remain follow-ups.

## [1.6.0] - 2026-12-13

### Added

- Lying pose preset, bringing the mannequin library to ten poses.
- Optional anatomy overlay with muscle-group ellipses.
- Per-joint hinge limits that clamp final pose angles.
- Perspective-matching aid with a horizon, centreline, and converging ground
  rays driven by the mannequin camera.
- Full-screen immersive focus mode that hides editor chrome and system bars
  while drawing, with an in-canvas exit control.
- Scaffold, codec, and focus-mode UI tests (38 on-device tests total).

### Notes

- Additional staging presets and a full IK solve remain follow-ups.

## [1.5.0] - 2026-12-13

### Added

- Publication hierarchy: `Book`/issue → `Story` → `Page` → `Panel` → `Scene`,
  with optional cover-page IDs, persistence, validation, and normalization of
  legacy projects to one default book and story.
- Page paper textures: grain, fibre, and canvas with a strength control,
  procedural page-space rendering, persistence, and print/export coverage.
- 200-panel/1,000-item model and render benchmarks, plus a 1,000-stroke scene
  validation benchmark.
- Full Greek string resources, with a locale resource test.
- Accessibility labels for fill swatches, layer visibility/lock switches, and
  palette expand/collapse controls.
- 37 on-device tests total, including performance, localization, and
  accessibility coverage.

### Notes

- Archive fuzzing and a full TalkBack traversal/dynamic-type audit remain
  follow-ups.

## [1.4.0] - 2026-12-13

### Added

- Screen-space mannequin joint handles for chest, wrists, elbows, and knees;
  dragging a handle adjusts the mapped joint with one undoable edit.
- Custom pose save, rename, and delete stored in project settings, included in
  the codec, and undoable.
- Asaro-style planar head scaffold with front, three-quarter, and profile views,
  optional plane facets, and insertion from the figure dialog.
- Scaffold handle-projection tests, custom-pose/controller tests, planar head
  scaffold/codec tests, and a planar-head UI test (33 on-device tests total).

### Notes

- Lying pose, anatomy overlays, hinge/IK constraints, perspective matching,
  and additional staging presets remain follow-ups.

## [1.3.1] - 2026-12-13

### Fixed

- Tour editor uses a two-pane dialog with the preview/keyframe list and the
  selected-keyframe controls side by side, and a shorter preview so keyframes
  stay visible on landscape tablets.

## [1.3.0] - 2026-12-13

### Added

- Interactive camera-tour editor with a live frame preview, scrubber, keyframe
  list, add-page/add-panel views, travel/hold sliders, easing, reorder, delete,
  reset-to-auto, and save.
- Camera tours persist in project settings, support undo/redo, and round-trip
  through the project codec.
- Multi-page auto tours with per-keyframe page indices, page cuts, and an outro.
- Multi-page MP4 export through the shared compositor; instrumented test covers
  encoding both pages.
- Tour and playback tests (32 on-device tests total).

### Notes

- Dragging camera shots directly on the canvas, safe-area preview guides,
  1440p/60 fps, and sharing remain follow-ups.

## [1.2.0] - 2026-12-13

### Added

- Page-scoped lettering layers that persist, render above panel borders, cross
  gutters, and appear in PNG/PDF/video output.
- Bubble scope choice (panel/page) in the add-bubble dialog.
- Select tool with in-canvas bubble moving and tail-anchor dragging for both
  panel and page bubbles, with selection bounds and tail handles.
- Page-layer commands with invertible add/update/remove operations and codec
  round-trips.
- Model, codec, controller, export-render, and UI coverage (30 on-device tests
  total).

### Notes

- Rich text runs, bundled comic fonts, bubble resize handles, and PDF text
  embedding/outline fallback remain follow-ups.

## [1.1.0] - 2026-12-13

### Added

- Bucket fill tool that rasterises the ink layer, closes small gaps, flood-fills
  the tapped region, and stores the result as a cached PNG mask.
- Vector lasso fill tool for drawing a colour region directly.
- Layers dialog with visibility and lock switches; both are undoable.
- Eyedropper sampling of colour/tone fills.
- Fill expand and feather controls for flat colour and masked tone fills.
- Page-space tone pattern anchoring across panels and zoom levels.
- 300 and 600 dpi tone export coverage.
- Mask/flood-fill unit tests, controller tests, and bucket/lasso/layer UI tests
  (27 on-device tests total).

### Notes

- Fill masks are stored inline as base64 PNGs rather than content-addressed
  assets; the decoded-bitmap cache is bounded. A future asset store can move
  them out of the project JSON without changing the fill model.
- Bucket gap closing uses a fixed 2 px dilation at the working mask resolution;
  a user-facing gap/tolerance control remains a follow-up.

## [1.0.0] - 2026-12-13

### Added

- Stable 1.0 baseline covering drawing, panels, scaffolding, colour/tone,
  lettering, camera video, print export, archives, backups, and undo.
- Final documentation and release notes for the 0.1–0.7 milestone sequence.
- Verified migration from earlier project/archive schemas and an in-place app
  upgrade on Android 15.
- Print/export audit: 300/600 dpi PNG, PDF print with 9 pt bleed and crop marks,
  and a silent 1920×1080 30 fps H.264 MP4.

### Notes

- Known follow-ups remain: raster bucket/lasso fills, page-scoped lettering,
  an interactive camera-tour editor, paper textures, custom pose storage, a
  wider device matrix, Greek UI, accessibility, and large-project performance
  benchmarks. See PLAN.md.

## [0.7.0] - 2026-12-13

### Added

- Export presets in the Export menu: PNG 300 dpi, PNG 600 dpi, and PDF print
  with 9 pt bleed and crop marks.
- `PdfExportOptions` for bleed, crop marks, and optional construction guides.
- PDF print pages use physical page size plus bleed, with crop marks drawn
  outside the trim.
- Documented RGB/sRGB print guidance and the decision to defer CMYK separation
  until after 1.0 while retaining tone-channel metadata.
- Export test for bleed/crop-mark PDF output (21 on-device tests total).

### Notes

- Paper textures/grain, 200-panel and 1,000-stroke benchmarks, broader archive
  fuzzing, Greek UI, and the accessibility pass remain follow-ups.

## [0.6.0] - 2026-12-13

### Added

- Direct joint adjustment for the mannequin: torso lean, left/right arm swing,
  and left/right knee bend sliders layered on top of any preset.
- Joint adjustments are stored in the mannequin scaffold, included in codec
  round-trips, and covered by scaffold tests.
- Kneeling pose preset (nine presets total).
- Mannequin dialog remains scrollable with the expanded controls.

### Notes

- Screen-space joint handles, custom pose storage, a lying pose, planar head
  mode, anatomy overlays, and perspective matching remain follow-ups.
- 20 on-device tests continue to pass.

## [0.5.0] - 2026-12-13

### Added

- Deterministic camera tours with introduced page, per-panel travel/hold
  focuses in reading order, smooth easing, and an outro.
- Silent 1920×1080, 30 fps H.264 MP4 export through `MediaCodec`/`MediaMuxer`,
  rendered by the shared page compositor with guides excluded.
- Video export in the Export menu with a progress dialog and cancellation-safe
  coroutine work.
- Camera interpolation unit tests and an on-device MP4 encoding test (20 device
  tests total).
- Verified output: 7.37 s H.264 MP4, 1920×1080, 30 fps, 2.0 MB for the sample
  page.

### Notes

- The auto-tour is generated from panel reading order; an interactive tour
  editor, multi-page tours, preview, 1440p/60 fps, and sharing remain
  follow-ups.

## [0.4.0] - 2026-12-13

### Added

- Editable bubble objects on a lettering layer above ink: speech, thought,
  whisper, burst, and caption shapes.
- Triangle, curved, and thought-chain tails with stored anchor, base width, and
  curve parameters.
- Auto-fitting, centre-aligned text rendering with padding and line spacing.
- Empty-bubble support for hand lettering.
- Bubble add dialog with text input and shape selection.
- Persistence and codec round-trip for bubble text, style, and tails.
- Model, codec, controller, export-render, and UI tests (19 on-device tests
  total).

### Notes

- Bubbles are panel-scoped for now; page-scoped captions that cross gutters,
  in-canvas text/tail editing, rich text runs, and bundled fonts remain
  follow-ups.
- The system sans font is used until OFL comic fonts with Greek coverage are
  bundled.

## [0.3.0] - 2026-12-13

### Added

- Colour and tone layers under ink, with opacity and multiply/screen blend
  rendering.
- Fill dialog with a flat-colour swatch palette and panel-scoped fills.
- Procedural halftone: dots, lines, crosshatch, noise, and solid screens, with
  coverage, frequency, angle, dot-gain, background, and gradient controls.
- Atomic creation of missing colour/tone layers for projects created before
  0.3, keeping each fill a single undo step.
- Persistence and codec round-trip for colour fills, polygon fill shapes, tone
  settings, and gradients.
- Guides now render as an editing overlay above fills and ink while remaining
  excluded from export.
- Model, codec, controller, UI, and export-render tests (17 on-device tests total).

### Notes

- Bucket/lasso raster masks, eyedropper, fill expand/feather, layer-panel
  controls, and 300/600 dpi mask assets remain follow-ups.
- Tone patterns are currently scene-space and vector-clipped; print-space
  pattern locking and tone caching are planned before 1.0.

## [0.2.0] - 2026-12-13

### Added

- Figure dialog in the floating palette with eight preset poses, four body
  types, head-unit height, and an orbit camera (yaw/pitch sliders).
- 3D primitive mannequin rendered as a vector construction display list:
  joint rig, limb volumes, head, cross-contours, and a ground grid.
- Project/archive persistence for all mannequin settings, with codec round-trip
  coverage.
- Trace mode toggle that dims ink while leaving construction guides readable.
- Mannequin placement UI test and JVM tests for pose variation, orbit/body
  changes, upright projection, and scaffold bounds (13 on-device tests total).

### Notes

- Direct joint posing, kneeling/lying presets, hand/foot templates, guide lock
  modes, and an explicit include-construction export option remain follow-ups.
- The palette now uses three compact rows so every action fits a phone screen.

## [0.1.2] - 2026-12-13

### Added

- Page-layout panel drag-to-move and resize handles with undo.
- Panel add/delete actions and independent panel cloning.
- Lasso tool for selecting, moving, and deleting ink in the active panel.
- Face-grid guide insertion from the tool palette.
- Project-level undo coverage for panel layout, guide, and selection edits.
- Additional editor unit tests and on-device UI tests (12 total).

## [0.1.1] - 2026-12-13

### Added

- Portable `.komix` archive v1 (manifest + versioned project JSON, bounded
  entry/archive sizes).
- Export/import `.komix` through the Storage Access Framework.
- Rotating local backups (last 5, at most once every 2 minutes), with a
  restore-latest-backup action in Settings.
- Corrupt-save preservation and archive/backup tests.
- Settings dialog project-archive and backup actions.

### Notes

- SQLDelight remains a planned technical upgrade; the walking-skeleton JSON
  store and portable archive are intentionally decoupled.
- Automatic backups currently live in app-private storage; a user-selected SAF
  directory is a follow-up.

## [0.1.0] - 2026-12-13

### Added

- Initial two-panel walking skeleton:
  - minimal Gradle modules for the app, domain model, data codec, rendering, and
    scaffolding,
  - a fixed A4 page with independent panel scenes and clipping,
  - AndroidX Ink wet/dry handoff and immutable encoded stroke payloads,
  - pressure pen, whole-stroke eraser, and project-level undo/redo,
  - focal-point page zoom, two-finger pan, and pinch,
  - full-screen panel-scene focus with drag-to-frame viewport selection,
  - cloning the active panel/canvas with independent IDs,
  - a floating, draggable, collapsible tool palette with persisted placement,
  - a settings dialog with auto/portrait/landscape orientation lock,
  - PNG and PDF export through the shared renderer,
  - a versioned JSON project codec with atomic autosave and close/reopen
    recovery,
  - Loomis construction guides with an editor-only visibility toggle,
  - domain, viewport, editor-state, and scaffold tests.
- Initial design baseline:
  - product plan and phased roadmap,
  - architecture and module map,
  - domain model for pages, panels, scenes, layers, items, scaffolding,
    colour/tone, lettering, and camera tours,
  - figure/face scaffolding design (2D templates, 3D mannequin, planar head
    later),
  - colour and halftone design,
  - lettering design,
  - camera video design,
  - testing strategy and engineering baselines,
  - ADRs 0001–0008.
- GPL-3.0-or-later licence and third-party notices, including mnote reuse.
- Engineering policy:
  - test-driven development as the default workflow,
  - extensive unit/property/contract/golden/instrumented/export-parity/fuzz tests,
  - hard file/class/function/composable/complexity budgets and a no-god-class
    rule,
  - code review, static analysis, architecture tests, and coverage gates,
  - a pull request template and contributing guide with DCO sign-off,
  - ADR 0008 recording the policy,
  - ADR 0009 recording project-level history and project-vs-app ownership.
- CI/CD:
  - GitHub Actions CI for docs, versioning, and Android checks,
  - semantic versioning from git tags, starting at `v0.1.0`,
  - tag-triggered release workflow with signed APK/AAB artifacts and checksums,
  - `scripts/version.py`, `scripts/check_docs.py`, and `scripts/release.sh`,
  - release documentation in `docs/releasing.md`.

### Notes

- The walking skeleton uses a single versioned JSON project file. Transactional
  SQLDelight persistence, portable `.komix` archives, rotating backups, and
  export hardening are planned for 0.1.1.

# Komix — product plan

## Product

Komix is a tablet-first, local-first studio for creating comics.

Primary users:

- comic artists and illustrators who draw on an Android tablet with an active
  stylus
- people learning figure drawing who want construction scaffolding under their
  own line art
- small teams or solo creators who need pages, colour, lettering, and a short
  motion-comic video without a desktop pipeline

Core promise: drawing with a stylus feels immediate; panels are independent
scenes that are easy to compose; construction scaffolding makes faces and
anatomy easier to get right; colour, halftone, lettering, and PDF/video export
are part of the same local app.

## MVP

A usable drawing and page-composition app:

1. Create a project and pages. Use A4 portrait/landscape, B4, US comic, 16:10,
   and custom sizes; page templates provide margins, gutters, and panel grids.
2. Draw with an active stylus at native refresh rate, with pressure and tilt
   where the pen exposes them.
3. Pen, eraser, lasso, undo/redo, zoom/pan.
4. Panels are independent scenes: each panel has its own coordinate space,
   layers, and viewport; moving a panel moves its scene; resizing changes the
   visible window without distorting the artwork.
5. Construction scaffolding: 2D Loomis/head and proportion templates, plus a
   poseable 3D mannequin with preset poses, orbit camera, and proportion
   controls. Scaffolds are non-exporting by default.
6. Compose panels into pages, with border styles and reading order.
7. Colour with flat fills and halftone/screentone tones under the line art.
8. Letter with speech, thought, caption, and sound-effect bubbles; rich text and
   hand-lettered/empty bubbles.
9. Export pages as PNG and print-oriented PDF.
10. Export a silent camera-driven MP4 that pans and zooms across the pages.

Out of scope for v1:

- cloud sync, accounts, collaboration
- AI generation, automatic colouring, pose extraction from photos
- character animation, audio, dialogue recording, subtitles
- dynamic 3D scenes rendered into the artwork
- animation beyond a camera tour
- desktop/companion apps
- CMYK/ICC print separation in the first release (see the print decision below)

## Product principles

- **Local-first, offline by default.** No analytics, no account, no automatic
  upload. Network access is not required for any core feature.
- **Vector line art.** Ink strokes, scaffolding, bubbles, and camera tours are
  structured data. Bitmaps are used only for imported images, colour masks, and
  rendered output.
- **Panels are scenes, not page-shaped holes.** A panel owns its content and its
  own viewport. Page layout never rewrites scene coordinates.
- **Construction is non-destructive.** Scaffolding and construction ink are
  layers with explicit export flags. Hiding them is not an undo operation.
- **One renderer.** The interactive editor, thumbnails, PNG, PDF, and video all
  call the same page renderer with different output options.
- **Layers are visible and predictable.** Colour, tone, ink, lettering, sketch,
  and guides have a defined default order; users can reorder and lock them.
- **Undo is trustworthy.** Every mutation is a command with an inverse; a
  gesture becomes one undoable edit; page layout and scene edits share one page
  history.
- **Tablet-first, not phone-shrunk.** Controls float around a full-bleed page;
  no permanent sidebars that shrink the drawing area.
- **GPL-3.0-or-later.** The project stays free software; dependencies must be
  licence-compatible.

## Domain at a glance

```text
Project
└── ComicPage
    ├── Page background, margins, bleed, page spec
    ├── Page layers (page-level lettering, captions, SFX, textures)
    └── Panels (ordered)
        ├── Frame on the page, border, reading order
        └── Scene
            ├── Scene viewport (pan/zoom within the frame)
            └── Scene layers (guides, sketch, colour, tone, ink, lettering)
                └── Items (ink, image, scaffold, bubble, fill)
```

The detailed model is in [domain-model.md](docs/domain-model.md).

## Roadmap

Releases are tagged at the end of each phase. A version is only cut when its
acceptance tests and device checks pass. Version tags follow semantic versioning
and trigger the release workflow; the first tag is `v0.1.0`. See
[releasing.md](docs/releasing.md). The order puts the riskiest and most
distinctive feature — construction scaffolding — early, but not before the
panel-scene and ink foundations exist.

### 0.1.0 — walking skeleton

Target: delivered incrementally, not one large milestone. The first demo is a
two-panel drawing surface that survives app restart, not the full foundation.

Walking skeleton:

- [x] Minimal Gradle modules for the app, pure domain model, data codec,
  renderer, and scaffolding.
- [x] One fixed A4 page with two panels and an in-memory document state.
- [x] Panel scene mapping, clipping, active-panel focus, and panel isolation.
- [x] Pressure pen, whole-stroke eraser, wet/dry ink handoff, and undo/redo.
- [x] Focal-point page zoom, two-finger pan, and pinch.
- [x] Full-screen panel-scene focus: draw on the canvas, then frame the panel
  viewport with a drag selection; page layout remains a separate mode.
- [x] Clone the active panel/canvas with independent layer and item IDs.
- [x] Floating, draggable, collapsible tool palette with persisted placement.
- [x] Orientation-lock setting (auto/portrait/landscape), verified on-device.
  This uses the temporary Android 16 large-screen opt-out and must be revisited
  for targetSdk 37.
- [x] Minimal Loomis construction guides with an editor visibility toggle and
  non-exporting layer flag.
- [x] Project-level document history; page content commands are nested edits.
- [x] Versioned local project store with atomic autosave and close/reopen.
- [x] PNG and PDF export through the shared renderer, with on-device tests.
- [x] Detekt, ktlint, Android lint, unit tests, and on-device UI/export tests.
- [x] Documentation-vs-version checks, semantic-version script, and tag-driven
  release workflow.
- [x] First signed `v0.1.0` GitHub Release with the APK installed on the test
  phone.
- [x] Kover aggregate line-coverage floor (40%), Konsist architecture tests, and
  a CI Kotlin file-size check with Detekt class/method budgets.
- [x] Real-device ink latency and page-cache benchmark on the Lenovo tablet:
  1,000-stroke render ~1.3 s, committed-stroke redraw ~142 ms average, cached
  page replay ~50 ms average.

Acceptance: open the app, draw independently in two panels, zoom and pan, erase,
undo, close and reopen, and continue without losing alignment; export the same
page to PNG and PDF. **This acceptance is now met on the target tablet.**

### 0.1.1 — portable archives and backups

Target: delivered.

- [x] Versioned `.komix` archive v1 (manifest + project JSON + bounds checks).
- [x] Export/import `.komix` through the Storage Access Framework.
- [x] Rotating automatic local backups (last 5, throttled to one every 2 minutes).
- [x] Restore-latest-backup action in Settings.
- [x] Archive round-trip and invalid-input tests; backup rotation tests.
- [x] Corrupt latest save is preserved as a `.corrupt-*` file and reported as missing.
- [x] SQLDelight document store as the working source of truth, with legacy
  JSON migration and a recoverable JSON mirror; the portable archive and backup
  flow are unchanged.
- [x] User-selected SAF backup directory with persistable read/write permission,
  five-file rotation, restore-latest support, and a fallback to app-private
  storage.
- [x] Save-state indicator (saved, unsaved, saving, failed) and crash-recovery
  matrix covering interrupted saves, corrupt main files, valid temporary
  recovery, and invalid temporary files.
- [x] Golden/export parity: PNG matches the shared renderer exactly, PDF matches
  within raster tolerance, and the video first-frame golden remains; archive
  fuzzing is covered separately.
- [x] PDF print settings dialog with page margin, bleed, crop marks, and an
  optional construction guide overlay; PDFs expand to the requested print box.

Acceptance: draw, autosave, force-stop, reopen the latest state, restore a backup,
choose a SAF backup folder, export a `.komix` archive, re-import it, and continue
drawing. Save-state, interrupted-save recovery, archive round-trip, and backup
rotation are covered by unit and on-device tests; SAF folder selection is
verified manually on the tablet.

### 0.1.2 — page composition and ink editing

Target: delivered incrementally.

- [x] Panel creation, deletion, duplication/cloning with independent scene IDs.
- [x] Panel drag-to-move and resize handles in page layout.
- [x] Lasso selection with move and delete, one undo step for the operation.
- [x] Fit-page/per-panel scene reframing via the Frame tool.
- [x] Encoded stroke translation for selected ink.
- [x] Face-grid guide placement from the palette; Loomis/body/proportion code
  exists for the next template-library pass.
- [x] One project-level undo timeline covering panel edits and ink edits.
- [x] Grid/layout presets (2×2, 3×2, splash, top splash) with adjustable
  margins and gutters; applying a layout replaces panels undoably.
- [x] Layer creation, visibility/lock, and reorder UI for scene layers.
- [x] Panel border-style editing and reading-order controls in the panel settings
  dialog.
- [x] Full page-scene bitmap cache, cached-replay parity test, 1,000-stroke
  render benchmark, and committed-stroke latency benchmark.
- [x] Lasso rotation about the selection centre and cross-panel moving that
  preserves the ink's page position while remapping its scene coordinates.
- [x] Hand and foot construction templates with palm/back/side and
  front/side/three-quarter views, plus a body-proportion head-unit picker.

Acceptance: add/remove/move/resize panels, switch to panel focus, frame a scene,
lasso/move/rotate/delete ink, move a selection to another panel, hide
construction, and export the page. Verified by unit and 72 on-device tests.

### 0.2.0 — figure scaffolding

Target: delivered.

- [x] Loomis head front/¾/profile, face proportion grid, body landmark chart,
  and hand/foot construction templates.
- [x] 3D primitive mannequin: preset-driven joint rig, volumes, orbit camera,
  ground grid, cross-contours, body types, and height control.
- [x] Pose preset library: standing, contrapposto, walk, run, sit, crouch,
  reach, and punch. Kneeling and lying are follow-ups.
- [x] Scaffold object model, project/archive persistence, and undo.
- [x] Lock and edit modes for individual scaffolds: a settings dialog edits
  scale, rotation, flips, and locking; locked guides cannot be posed or dragged.
- [x] Separate LRU scaffold display-list cache keyed by spec and transform, so
  unchanged guides are not rebuilt while posing another figure.
- [x] Trace mode: dims ink so the construction scaffold reads clearly. Dimming
  the surrounding UI and raising guide contrast is a follow-up.
- [x] Export excludes guides by default; an explicit "include construction"
  option for tutorial/process output is a follow-up.

Acceptance: place a mannequin in a panel, choose a preset, orbit it with the
camera sliders, change height/body type, trace a figure, hide the scaffold, and
export without construction lines. Add hand, foot, and body-proportion guides,
then lock, scale, rotate, flip, or delete a selected guide. Verified by
unit/codec/render tests and the connected editor suite.

### 0.3.0 — colour and halftone

Target: delivered incrementally.

- [x] Colour and tone layers under ink with opacity and blend-mode rendering,
  plus a Layers dialog with visibility and lock switches.
- [x] Panel-scoped flat colour and procedural tone fills with one-step undo;
  missing colour/tone layers are created atomically for old projects.
- [x] Flat colour palette and swatches, bucket fill from a rasterised ink mask,
  vector lasso fill, eyedropper sampling, and fill edge expand/feather controls.
- [x] Procedural halftone: dot, line, crosshatch, noise, and solid screens with
  coverage, angle, frequency, dot gain, background, and gradient tone.
- [x] Page-space tone pattern anchoring so dots stay fixed across panels and
  zoom, with a tone-tile cache.
- [x] Base64 PNG fill masks with a decoded-bitmap cache; bucket masks work in
  the editor, PNG/PDF exports, and video frames through the shared compositor.
- [x] 300 and 600 dpi tone export covered by an instrumented test.
- [x] Same compositor path for the editor, PNG, PDF, and video exports; guides
  remain excluded from export.

Acceptance: bucket-fill or lasso-fill a panel, add a halftone shadow, expand or
feather a fill, sample a colour with the eyedropper, toggle layer visibility and
lock, hide scaffolding, and export at 300/600 dpi. Verified by 27 on-device
tests plus model, codec, controller, and pure mask/flood-fill tests.

### 0.4.0 — lettering

Target: delivered incrementally.

- [x] Bubble objects: speech, thought, whisper, burst, and caption box, with
  vector shapes and a lettering layer above ink.
- [x] Stored and rendered tails: triangle, curved, and thought chain, with base
  width and curve parameters. The Select tool drags the tail anchor in-canvas.
- [x] Text with centre alignment, line spacing, padding, and auto-fit down to a
  minimum size.
- [x] Rich text runs with bold, italic, and per-run colour; styles persist and
  render through `StaticLayout` spans.
- [x] Empty bubbles for hand lettering.
- [x] Panel-scoped and page-scoped lettering. Page layers persist, render above
  panel borders, cross gutters, and are included in PNG/PDF/video output.
- [x] Bundled Comic Neue (OFL) regular font with license and stable font id.
  Greek coverage remains a font-substitution follow-up.
- [x] In-canvas bubble moving and tail-anchor dragging with the Select tool.
- [x] Bubble resize handles on all four corners and post-placement text editing
  with bold/italic controls.
- [x] PDF text outline fallback: bubble glyphs are emitted as vector paths so
  print PDFs do not depend on embedded fonts.

Acceptance: add speech, thought, whisper, burst, and caption bubbles to a panel
or the page, edit their text in the add dialog, see auto-fit rendering above ink
and panel borders, move bubbles and drag tails on canvas, and export them.
Verified by model, page-layer command, codec, controller, export-render, and 46
on-device tests. PDF text is outlined for print fidelity.

### 0.5.0 — camera video

Target: delivered incrementally.

- [x] Auto-tour from panel reading order: page intro, per-panel travel/hold, and
  page outro with smooth easing.
- [x] Deterministic camera keyframes with travel/hold timing and focus
  interpolation, covered by unit tests.
- [x] Silent 1920×1080, 30 fps H.264 MP4 export through `MediaCodec` and
  `MediaMuxer`, with progress reporting and cancellation checks.
- [x] Export uses the shared page compositor and excludes guides and selections.
- [x] MP4 export option in the Export menu with a progress dialog.
- [x] Interactive tour editor with a live frame preview, keyframe list,
  add-page/add-panel views, travel/hold sliders, linear/smooth easing, reorder,
  delete, reset-to-auto, and save-to-project.
- [x] Tour persistence in project settings with undo/redo and codec round-trip.
- [x] Multi-page auto tours: page intro, panel focuses, page cuts, and an outro;
  multi-page MP4 export covered by an instrumented test.
- [x] Page-level preview at the selected tour time, with guides excluded.
- [x] Safe-area guides in the tour preview.
- [x] Drag-on-canvas shot adjustment: dragging the preview pans the selected
  shot focus, clamped to the page.
- [x] 1440p/60 fps output options in the tour editor; MP4 export uses the chosen
  size and frame rate.
- [x] Sharing for PNG, PDF, and MP4 through a FileProvider share sheet.
- [x] On-device golden-frame comparison: an encoded MP4 frame is compared with
  the shared camera-frame renderer within compression tolerance.

Acceptance: open the tour editor, preview the auto tour, add page/panel
keyframes, change travel/hold/easing, reorder/delete, save, and export a
multi-page 1920×1080 30 fps MP4. Verified by keyframe/multi-page unit tests,
multi-page MP4 encoding, and 40 on-device tests. Sharing and golden-frame
parity are covered.

### 0.6.0 — construction depth

Target: delivered incrementally.

- [x] Direct joint adjustment: torso lean, left/right arm swing, and left/right
  knee bend sliders add to any preset; adjustments persist with the scaffold.
- [x] Kneeling pose preset, bringing the library to nine poses.
- [x] Joint adjustments and kneeling are covered by scaffold and codec tests.
- [x] Screen-space joint handles for the chest, wrists, elbows, and knees.
  Dragging a handle adjusts the mapped joint and commits one undoable edit.
- [x] Custom pose save/rename/delete in project settings, with persistence,
  codec round-trip, and undo.
- [x] Planar (Asaro-style) head mode with front, 3/4, and profile views plus a
  plane-facet toggle, insertable from the figure dialog.
- [x] Ten preset poses including kneeling and lying.
- [x] Lying pose and anatomy overlays (muscle-group ellipses).
- [x] Hinge constraints: per-joint minimum/maximum limits clamp final pose angles.
- [x] Perspective matching aid: horizon, centreline, and converging ground rays
  driven by the mannequin orbit camera.
- [x] Full numeric IK solve for dragged handles: arm, knee, elbow, and torso
  chains minimize projected handle distance under hinge limits.
- [x] Additional staging presets: leaning, kick, and falling (thirteen total).

Acceptance: insert a mannequin, select it with the Select tool, drag joint
handles, use the lying pose, enable anatomy and perspective aids, save/rename/
delete a custom pose, insert a planar head in all views, persist and reopen the
project, and undo each edit. Verified by scaffold, codec, model, controller, and
41 on-device tests. IK, staging presets, and construction aids are covered.

### 0.7.0 — print and stability

Target: delivered incrementally.

- [x] PNG 300/600 dpi export presets and print-oriented PDF at physical page
  size with configurable bleed and crop marks.
- [x] Export menu presents PNG 300 dpi, PNG 600 dpi, PDF print (bleed + crop),
  and silent video choices.
- [x] CMYK decision documented: RGB sRGB print guidance for 1.0, CMYK
  separation deferred with tone-channel metadata retained.
- [x] Page background paper textures (grain, fibre, canvas) with a strength
  control, procedural rendering, and persistence.
- [x] 200-panel/1,000-item validation and render benchmarks, plus a 1,000-stroke
  scene validation benchmark.
- [x] Greek UI resources covering the full string catalogue, with a locale test.
- [x] Accessibility labels for canvases, colour swatches, layer visibility/lock
  switches, and palette expand/collapse controls.
- [x] Publication hierarchy: Book/issue → Story → Page → Panel → Scene, with an
  optional cover page and legacy-project normalization.
- [x] Expanded archive fuzzing and long-session memory checks.
- [x] Full-screen immersive focus mode that hides editor chrome and system bars
  while drawing, with an exit affordance.
- [x] Hardware TalkBack traversal and dynamic-type review, documented in
  `docs/accessibility-audit.md`; TalkBack was disabled after the visual audit.

Acceptance: apply and persist paper grain, run the 200-panel and 1,000-item
benchmarks and long-session memory check, switch the device to Greek and verify
translated core UI, navigate the palette and layer controls with TalkBack
labels, and confirm the Book/Story/Page hierarchy round-trips. Verified by
model, codec, render, localization, accessibility, and 46 on-device tests.

### 1.0.0 — stable release

Target: delivered baseline.

- [x] Full `check`, JVM tests, and 72 on-device tests pass.
- [x] Release signing and signed APK/AAB GitHub Releases.
- [x] Migration checks across the 0.1.x–0.7.x project/archive schemas; in-place
  app upgrade verified on the test phone.
- [x] Print/export audit: 300/600 dpi PNG, PDF with bleed and crop marks, and a
  silent 1920×1080 30 fps MP4.
- [x] Documentation, changelog, ADRs, and licence notices.
- [x] Device matrix: Lenovo TB361FU on Android 16, an 85-test pass on a local
  API 29 emulator, and green CI instrumentation for API 29 and API 35.
- [x] Greek UI and the accessibility pass.
- [x] 200-panel/1,000-item performance and long-session memory checks.
- [x] SQLDelight persistence as the source of truth.
- No outstanding milestone backlog.

`1.0.0` is the stability and interoperability milestone. All milestone work
listed above is implemented; new polish requests should be added as new plan
items rather than reopening completed milestones.

## De-risking spikes

These are time-boxed and may change the design:

1. **Ink over panel scenes.** Verify wet ink latency when the pointer is mapped
   through page viewport → panel frame → scene view, and when the page cache
   contains multiple clipped scenes.
2. **3D mannequin as vector display list.** Build a prototype rig with preset
   poses, orbit, and occlusion by painter's algorithm; test crossed limbs,
   self-overlap, and extreme foreshortening; measure redraw time at 2× page
   scale on the target tablet.
3. **Halftone performance and memory.** Generate dot/line screens at 300 dpi
   over an A4 page; measure mask generation, memory, and export time.
4. **Video encoding.** Render a 30-second page tour to 1080p30 and encode with
   `MediaCodec`; measure thermal throttling and output quality.
5. **Panel transform correctness.** Property-test screen ↔ page ↔ panel ↔ scene
   mappings across zoom, pan, frame resize, and non-1:1 panel views.

## Risks

- **3D posing UX is a product risk.** Direct joint manipulation can consume
  months and feel worse than presets. Mitigation: presets, orbit, proportions,
  and whole-scaffold transforms in 0.2; direct joints only after the vector
  renderer and pose model are proven.
- **Scaffolding can hurt ink latency if it is in the wet path.** Mitigation:
  separate scaffold cache; redraw only on pose/camera changes; never touch the
  ink authoring layer.
- **Nested coordinate spaces invite bugs.** Mitigation: one transform type,
  property-based round-trip tests, golden images, and a single pointer-mapping
  helper used everywhere.
- **Undo scope can drift into project-only or page-only operations.** Mitigation:
  one project-level history with nested page edits; project-scoped page/tour
  commands share the same timeline; tests cover both.
- **Painter's-algorithm mannequin occlusion can fail on crossed limbs.** Test
  crossed limbs, self-overlap, and extreme foreshortening in the vector-renderer
  spike; constrain intersections or add back-face culling if the artifact is
  visible.
- **Local-only data can be lost with the device.** Mitigation: atomic autosave,
  rotating backups, explicit export, archive round-trip tests, and recovery from
  a corrupt latest save.
- **Halftone masks are raster and can exhaust memory.** Mitigation: content
  budgets, 300 dpi default, lazy assets, panel-scoped masks, eviction, and
  streaming export.
- **Print expectations can exceed an RGB-first PDF.** Mitigation: decide CMYK
  in 0.7; offer 300/600 dpi RGB output with bleed and crop marks until then.
- **Video export can overheat the tablet.** Mitigation: 1080p30 default,
  background export with progress, thermal pacing, and an optional 1440p/60
  mode.
- **Scope creep from a general-purpose drawing app.** Mitigation: keep the
  roadmap anchored to panels, construction, colour, lettering, and camera video;
  reject features that do not serve comic production.

## Product decisions

- Local-first, offline by default. No analytics, account, or cloud dependency.
- Fixed pages, not an infinite canvas, because print, PDF, and video want
  discrete pages.
- Panels are independent scenes with their own coordinate space, viewport,
  layers, and content. Moving a panel moves its scene; resizing changes the
  visible window, never distorts content.
- Page-level layers exist for captions, sound effects, textures, and other
  elements that must cross panel borders.
- Ink remains vector. Bitmaps are only imported images, colour/tone masks, and
  rendered output.
- Scaffolding is a guide layer, not page content; it is excluded from export by
  default.
- Colour sits under black line art; tone and halftone are procedural fills, not
  painted-on pixels.
- Lettering is a structured bubble object; hand-lettered ink is also supported.
- The camera tour is a page-level camera, not screen recording.
- Open source under GPL-3.0-or-later; no proprietary dependency in the core.
- English is the default UI language; all strings are externalised from day one,
  and Greek is planned before 1.0.
- Target tablet: Lenovo Tab Plus 12.1 with Lenovo Tab Pen Plus. The app must
  remain portable to another active-stylus tablet without architectural change.
- Project-level document history is authoritative. Page content commands are
  page-scoped edits nested in the project timeline, so page creation/deletion,
  camera tours, and shared project data can be undone.
- Project data (palette, fonts, custom poses, default page setup) lives in the
  project database and `.komix` archive. App preferences (last tool, guide
  visibility, editor chrome) live in DataStore and are not document data.
- Local backups are a core feature, not an optional extra. Autosave protects
  against crashes; rotating backups protect against corruption, deletion, and
  device loss.
- Bounds and normalized ordering are derived caches. The authoritative order is
  the explicit z-order; decoded stroke bounds are validated against the payload
  rather than treated as an independent source of truth.
- Stroke payloads are immutable value objects with content equality, never raw
  mutable `ByteArray` references.

## Differentiation candidates

These are evaluated after the walking skeleton is stable, not committed to 1.0:

- **Reusable character and scene library.** Save proportions, head construction,
  named poses, backgrounds, props, palettes, and lettering styles. Offer linked
  reuse (edit the source, update instances) and duplicate-as-independent.
- **Script-aware comic workflow.** A lightweight per-page/panel script area;
  place selected dialogue into a bubble; reading-order editing; warnings for
  missing lettering or unclear sequence.
- **Excellent panel-focus mode.** Dim other panels, draw beyond the visible frame
  while the scene stays unbounded, toggle clipping to inspect cropped content,
  and use a clear scene-camera/reframe mode.
- **Curated comic toolset.** A small set of excellent presets rather than a large
  brush engine: blue pencil, G-pen, firm mapping pen, marker/fill pen, pressure
  curve, stabilization, barrel-button erase, and two-finger undo.
- **Better motion-comic pacing.** Configurable words-per-minute holds,
  bubble-by-bubble shots, and automatic 9:16 reframing for social output.

## Engineering commitments

- **TDD is the default.** Every production behaviour starts with a failing test;
  tests and production code land together. Bug fixes start with a regression
  test. See [testing.md](docs/testing.md).
- **Extensive tests are a deliverable.** Unit, property, contract, golden,
  instrumented, export-parity, fuzz, concurrency, performance, and migration
  tests are part of the feature, not an afterthought.
- **No god classes.** Production files target 300 lines (hard limit 500), classes
  target 200 (hard limit 300), functions target 30 (hard limit 50), and
  composables target 80 (hard limit 120). Responsibilities are split into focused
  collaborators before those limits are reached.
- **Quality gates are merge gates.** Detekt, ktlint, Android lint, Konsist
  architecture tests, Kover coverage floors, and size checks run in CI.
- **Small, reviewed changes.** Structural changes get an ADR; refactors are kept
  separate from feature changes; public APIs are minimal.
- **CI/CD is automated.** GitHub Actions runs docs/versioning checks now and the
  full Android suite when the Gradle project lands. Semantic version tags drive
  signed Android builds and GitHub Releases, starting with `v0.1.0`.
- **The rules are enforceable.** [engineering-baselines.md](docs/engineering-baselines.md)
  defines the budgets, review checklist, and definition of done; ADR 0008 records
  the decision.

## Open questions

- Should a panel frame allow non-rectangular shapes in v1, or stay rectangular
  until after 1.0? The current plan assumes rectangles.
- Is page-level lettering enough, or do users need bubbles that can be attached
  to a panel but overflow its border? (The page-layer model can express both.)
- Do we need CMYK/ICC separation at 1.0, or is 300–600 dpi RGB PDF sufficient
  for the target print workflow?
- Which bundled fonts are required for lettering, and do they need Greek?
- Should video export continue in the background via a foreground service, or
  require the app to stay open in 0.5?
- Do we need page spread view (two pages side by side) for print?
- Should the eraser stay whole-stroke in v1, or add a segment/pixel eraser later?
  The walking skeleton uses whole-stroke erase because it is predictable and
  cheap to undo.
- What is the default backup destination and retention policy (for example, the
  last 5 daily backups in a user-chosen SAF folder)?
- Should page-layout and panel-focus modes be explicit modes, or inferred from
  the selected tool and panel? The UX flow document proposes explicit modes with
  a fast toggle.

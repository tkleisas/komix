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

### 0.1.0 — foundation and drawing core

Target: 3–4 weeks.

- [ ] New Gradle project with `:app`, `:core:model`, `:core:data`, `:ink`,
  `:render`, and the first editor feature module.
- [ ] TDD and quality gates wired into CI: detekt, ktlint, Android lint,
  architecture tests, Kover coverage, and file/class size checks.
- [ ] Semantic versioning script, tag-triggered release workflow, and first
  signed `v0.1.0` GitHub Release.
- [ ] Project/page/panel/scene/layer model with commands and page-scoped undo.
- [ ] Ink port from mnote: wet ink, dry ink, encoded stroke storage, stroke
  transforms, page cache.
- [ ] Panel scenes: frame, viewport, clipping, per-scene layers.
- [ ] Page composition: panel creation, grid presets, gutters, margins, border
  styles, reading order.
- [ ] Pen, eraser, lasso, undo/redo, zoom/pan, fit-page.
- [ ] Minimal construction layer: 2D Loomis head and proportion grid, hidden and
  excluded from export by default.
- [ ] PNG and PDF export through the shared renderer.
- [ ] Project archive format v1 and autosave.
- [ ] Real-tablet ink latency and page-cache benchmark.

Acceptance: draw in two independent panels, compose them on one page, hide the
construction layer, export a PNG and a PDF, reopen the project, and continue
drawing.

### 0.2.0 — figure scaffolding

Target: 3–5 weeks.

- [ ] 2D construction template library: Loomis head front/¾/profile, face
  proportion grid, body landmark chart, hand and foot construction.
- [ ] 3D primitive mannequin: joint rig, volumes, orbit camera, ground grid,
  proportion presets, flip.
- [ ] Pose preset library (standing, contrapposto, walk, run, sit, crouch,
  reach, punch, kneeling, lying).
- [ ] Scaffold object model, persistence, undo, lock/edit modes.
- [ ] Separate scaffold render cache so posing does not rebuild the page cache.
- [ ] Trace mode: dim UI and artwork, raise scaffold contrast, keep the pen on
  the artwork layer.
- [ ] Export exclusion by default; explicit "include construction" option for
  tutorial/process output.

Acceptance: place a mannequin in a panel, choose a preset, orbit and scale it,
trace a figure, hide the scaffold, and export without construction lines.

### 0.3.0 — colour and halftone

Target: 3–4 weeks.

- [ ] Colour and tone layers under ink with visibility, lock, opacity, and blend
  mode.
- [ ] Bucket fill from a rasterised ink mask; lasso fill and manual fill.
- [ ] Flat colour palette, swatches, eyedropper, fill-gap controls.
- [ ] Procedural halftone: dot screen, line screen, crosshatch, noise; angle,
  frequency, dot size/gain, gradient tones.
- [ ] Print-space pattern coordinates so dots stay consistent across panels.
- [ ] Mask storage, cache, eviction, and export at 300 dpi (600 dpi option).
- [ ] Colour/tone export parity across PNG, PDF, and video frames.

Acceptance: flat-colour a page, add a halftone shadow, hide scaffolding, and
export the page with line art still vector and tone rasterised at the chosen
DPI.

### 0.4.0 — lettering

Target: 2–3 weeks.

- [ ] Bubble objects: speech, thought, whisper, burst, caption box.
- [ ] Draggable tail anchor with base width and curve.
- [ ] Rich text, alignment, line spacing, padding, auto-fit.
- [ ] Panel-scoped and page-scoped lettering layers.
- [ ] Bundled OFL comic fonts, Greek coverage, user font import later.
- [ ] Empty bubbles for hand lettering.
- [ ] PDF text output with font embedding or outlines.

Acceptance: letter a two-panel page with dialogue, a caption crossing the gutter,
and a sound effect; export without text clipping or broken tails.

### 0.5.0 — camera video

Target: 2–3 weeks.

- [ ] Camera tour editor with shots, keyframes, holds, and easing.
- [ ] Auto-tour from panel reading order.
- [ ] Page-level preview with safe-area guides.
- [ ] 1080p/1440p, 30/60 fps silent MP4 export through `MediaCodec`.
- [ ] Deterministic frame timing, cancellation, progress, and share.
- [ ] Export excludes guides, selection UI, and non-exporting layers.

Acceptance: create a 60-second tour over three pages, preview it, export an MP4,
and verify that panning, holds, and cuts match the preview.

### 0.6.0 — construction depth

Target: 3–5 weeks.

- [ ] Direct joint posing with screen-space handles and hinge constraints.
- [ ] Save/rename/delete custom pose presets.
- [ ] Planar (Asaro-style) head mode for plane changes and lighting study.
- [ ] Perspective matching: align the mannequin camera to a panel horizon and
  vanishing points.
- [ ] Optional anatomy overlays: muscle-group volumes, limb cross-sections,
  form-shadow direction.
- [ ] More pose presets from real comic staging.

Acceptance: pose a figure directly in a dramatic angle, match the panel
perspective, and save the pose for reuse in another panel.

### 0.7.0 — print and stability

- [ ] 300/600 dpi PDF export with bleed, crop marks, and physical page sizes.
- [ ] Page background paper textures and optional grain.
- [ ] Export presets for print, web, and video.
- [ ] Performance: 200-panel project, 1,000-stroke scene, long-session memory.
- [ ] Project migration and archive round-trip coverage.
- [ ] Accessibility pass, Greek UI, release signing, and licence notices.
- [ ] CMYK/ICC decision: implement separation or document RGB print guidance.

### 1.0.0 — stable release

Field testing, device matrix, migration checks, documentation, release signing,
and a final print/export audit. `1.0.0` is the stability and interoperability
milestone; the requested feature set is complete after `0.5.0`.

## De-risking spikes

These are time-boxed and may change the design:

1. **Ink over panel scenes.** Verify wet ink latency when the pointer is mapped
   through page viewport → panel frame → scene view, and when the page cache
   contains multiple clipped scenes.
2. **3D mannequin as vector display list.** Build a prototype rig with preset
   poses, orbit, and occlusion by painter's algorithm; measure redraw time at
   2× page scale on the target tablet.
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

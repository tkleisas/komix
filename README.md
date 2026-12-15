# Komix

[![CI](https://github.com/tkleisas/komix/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tkleisas/komix/actions/workflows/ci.yml)

Komix is a local-first Android tablet studio for making comics. It is
stylus-first: draw with the pen, construct faces and figures over adjustable
geometric scaffolding, turn scenes into page panels, colour them with flat tones
and halftones, letter them with bubbles and captions, and export the page as an
image, a print-oriented PDF, or a camera-driven video.

**Status:** 1.30.1 is the current release. Every milestone in
[PLAN.md](PLAN.md) is implemented; there is no outstanding milestone backlog.

Projects are organized as **Book/issue → Story → Page → Panel → Scene**, with an
optional cover page per book. The book library creates books and supports
renaming, duplication, reordering, deletion, story/page editing, page-to-story
moves, cover assignment, and active-book archive export. A thumbnail navigator
creates, duplicates, reorders, and opens pages in the active story. Reference
images can be imported onto non-exporting guide layers, dimmed for tracing, and
moved, resized, or rotated with the same gestures used for Loomis heads and
mannequins. The editor provides independent panel scenes,
pressure ink with wet/dry handoff, whole-stroke erasing, lasso selection with
move, rotation, deletion, and cross-panel moves, and a 200-step project-level
undo/redo timeline where each finished pen stroke is its own undo step and
undo/redo navigates to the affected page and panel. The compact icon-only
palette wraps all tools without horizontal scrolling when screen space allows,
shows ink and fill colour dots, and opens a unified Ink & layers dialog for
colour, brush size, selection actions, per-layer opacity, and layer management.
A quick brush-size and zoom control bar keeps detailed work accessible, and a
full-screen focus mode remains available.

Composition and construction include panel creation, cloning, moving, resizing,
2×2/3×2/splash layout presets, panel border styles, reading-order controls,
layer creation/reorder/visibility/lock, paper grain/fibre/canvas textures, and
Loomis, face-grid, planar-head, body-proportion, hand, foot, and poseable 3D
mannequin scaffolds. Loomis heads, planar heads, hands, and feet use detailed
MakeHuman-derived anatomical construction meshes generated offline with MPFB2
in Blender; hands and feet support explicit left and right anatomical versions,
and the procedural mannequin rig remains poseable with preset poses, joint
sliders, and numeric IK. The figure dialog keeps a live preview fixed above
wrapping mode chips, view presets (front, 3/4, profile), and scrollable
controls, so pose and camera changes are visible immediately. Edit
construction adds left/right limb switching, live scale/rotation/flip,
orbit/tilt for 3D guides, guide opacity, and quick palette dimming; scaffold
locks and a bounded display-list cache are included.

Colour and lettering include flat colour, bucket/lasso fills, procedural tone
fills, gap-closing flood masks that reach the ink line, grouped colour palettes
(basics, skin tones, ink/greys, vivid, earth, pastels, recent), a custom
RGB/hex colour picker, and tap-to-recolour existing fills with the bucket tool.
Editable panel/page bubbles use rich text runs and a bundled Comic Neue font,
with centred text, in-canvas bubble resizing, and tail editing.
Camera-tour editing supports safe areas, 1080p/1440p, and 30/60 fps silent
video export.

Persistence and output use a SQLDelight document store as the working source of
truth, with legacy JSON migration, a recoverable JSON mirror, atomic local
backups, user-selected SAF backup folders, a live save-state indicator, and
portable `.komix` archives. PNG export is shared-renderer exact; PDF export uses
outlined text with configurable page margins, bleed, crop marks, and optional
construction overlays; page-scene caching keeps editing responsive.

The UI is localized in Greek with accessibility labels and large-font coverage.
Quality gates include 100 connected tests on the Lenovo tablet, an API 29
emulator pass, green API 29/API 35 CI instrumentation, a 40% Kover line-coverage
floor, five Konsist architecture rules, Kotlin file-size budgets, Detekt class
and method budgets, export-parity/PDF golden checks, a 1,000-stroke render
benchmark, and page-cache/ink-latency measurements.

## Product pillars

- **Drawing feels immediate.** Wet ink runs at the tablet's native refresh rate;
  finished strokes are vector data in page or scene points, never a bitmap.
- **Panels are independent scenes.** Each panel has its own coordinate space,
  viewport, layers, and content. Page layout and panel content are separate
  concerns.
- **Construction is a first-class tool.** Loomis heads, proportion grids, and a
  poseable 3D mannequin live on non-exporting guide layers beneath the artwork.
  They help you draw; they do not become the artwork.
- **Everything stays editable.** Line art, lettering, scaffolding, and camera
  tours remain structured objects. Colour and halftone keep the line art vector
  and store masks as assets.
- **One renderer, many outputs.** The editor, thumbnails, PNG, PDF, and video
  frames use the same page painter, so exports cannot drift from the screen.
- **Local-first by default.** No account, no cloud, no analytics, no network
  dependency.

## Stack

- Kotlin 2.4.21, Jetpack Compose with Material 3, `minSdk 26`,
  `compileSdk 37`, targeting Android 16 / API 36.
- Jetpack Ink (`androidx.ink`) for wet ink and vector dry strokes.
- SQLDelight for the working document, with legacy JSON migration and a
  recoverable JSON mirror.
- Android `Canvas` shared renderer for screen, PNG, PDF, and video frames.
- `MediaCodec` / `MediaMuxer` for silent MP4 export.
- Verification devices: Lenovo TB361FU tablet on Android 16, plus API 29 and
  API 35 emulators in CI.

## Documents

- [Product plan](PLAN.md)
- [Architecture](docs/architecture.md)
- [Glossary](docs/glossary.md)
- [UX flows](docs/ux-flows.md)
- [Domain model](docs/domain-model.md)
- [Figure and face scaffolding](docs/scaffolding.md)
- [Colour and halftone](docs/color-and-halftone.md)
- [Lettering](docs/lettering.md)
- [Camera video](docs/camera-video.md)
- [Testing strategy (TDD)](docs/testing.md)
- [Engineering baselines](docs/engineering-baselines.md)
- [Accessibility audit](docs/accessibility-audit.md)
- [Versioning and releases](docs/releasing.md)
- [Changelog](CHANGELOG.md)
- [Architecture decision records](docs/adr)

## Build

The Android project builds with JDK 17+; Android Studio's JBR 21 is fine. Set
`JAVA_HOME` if a JDK is not already on `PATH`, then run:

```bash
./gradlew test
./gradlew :app:assembleDebug
./gradlew check
```

The documentation and versioning checks also run without Gradle:

```bash
python3 scripts/check_docs.py
python3 scripts/check_size.py
python3 -m unittest scripts.test_version -v
```

## CI, versioning, and releases

- GitHub Actions runs documentation, versioning, size, Android, Kover, Konsist,
  and emulator instrumentation checks on every push and pull request.
- Instrumentation runs as an API 29/API 35 matrix; the current suite is 83
  connected tests.
- Releases are cut from immutable git tags using Semantic Versioning, starting
  with `v0.1.0`.
- A tag push triggers a signed Android build and a GitHub Release with the APK,
  AAB, and checksums.
- The release process is documented in [docs/releasing.md](docs/releasing.md).
  Cut a release with:

  ```bash
  scripts/release.sh 1.22.1
  ```

The latest release notes, milestone history, and any future polish items are
tracked in the [product plan](PLAN.md) and [changelog](CHANGELOG.md).

## Licence

Komix is free software: you can redistribute it and/or modify it under the
terms of the GNU General Public License as published by the Free Software
Foundation, either version 3 of the License, or (at your option) any later
version.

Komix is distributed in the hope that it will be useful, but **without any
warranty**; without even the implied warranty of merchantability or fitness for
a particular purpose. See [LICENSE](LICENSE) for the full text.

SPDX-License-Identifier: GPL-3.0-or-later

Portions of the ink storage, wet/dry rendering, page cache, viewport, and export
architecture are adapted from the mnote project, also GPL-3.0-or-later. See
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Credits

- Project manager, designer, QA: Tasos Kleisas
- Software engineer: DeepSeek V4.1 Flash (AI agent)

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md), the product
plan, architecture, engineering baselines, testing strategy, and ADRs before
opening a pull request. Tests are written first, and the size/decomposition
budgets are merge gates. Komix uses the Developer Certificate of Origin (DCO),
not a CLA.

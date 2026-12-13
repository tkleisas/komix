# Komix

[![CI](https://github.com/tkleisas/komix/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tkleisas/komix/actions/workflows/ci.yml)

Komix is a local-first Android tablet studio for making comics. It is
stylus-first: draw with the pen, construct faces and figures over adjustable
geometric scaffolding, turn scenes into page panels, colour them with flat tones
and halftones, letter them with bubbles and captions, and export the page as an
image, a print-oriented PDF, or a camera-driven video.

**Status:** 1.6.0 is released. Projects are organized as **Book/issue → Story →
Page → Panel → Scene**, with an optional cover page per book. The app includes
paper grain/fibre/canvas textures, Greek UI resources, accessibility labels,
200-panel/1,000-item performance benchmarks, thirteen mannequin poses, numeric IK joint dragging,
anatomy and perspective construction aids, custom poses, planar heads, rich
text bubbles with a bundled Comic Neue font, in-canvas bubble resizing and text
editing, an icon-only compact drawing palette, page layout presets, layer creation and
reordering, panel border and reading-order controls, hand/foot/body construction
templates, lockable scaffold editing, lasso rotation and cross-panel ink moves,
outlined PDF text with configurable margins, bleed, and crop marks, SAF backup
folders, SQLDelight-backed persistence with legacy migration, a live save-state
indicator, a cached page compositor, and an immersive full-screen focus mode for
drawing, and drag-adjustable camera shots with
safe-area guides, 1080p/1440p 30/60 fps video options, PNG/PDF/MP4 sharing,
archive fuzzing, Greek resources, accessibility labels, and large-font layout
coverage. The app has independent panel scenes,
pressure ink with wet/dry handoff, whole-stroke erasing, lasso selection,
project-level undo/redo, face/body/mannequin construction scaffolding with planar heads and custom poses, flat
colour, bucket/lasso fills, procedural tone fills, layer visibility/lock,
editable panel/page bubbles with in-canvas tails, interactive camera-tour editing and silent video export,
print-oriented PNG/PDF export, atomic autosave, rotating backups, and portable
`.komix` archives. Known follow-ups are tracked in [PLAN.md](PLAN.md): rich text and bundled fonts,
an interactive tour editor, Greek UI, and large-project performance benchmarks.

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

## Planned stack

- Kotlin, Jetpack Compose, Material 3
- Jetpack Ink (`androidx.ink`) for wet ink and vector dry strokes
- JSON project store with atomic autosave and rotating archives; SQLDelight is a
  planned technical upgrade
- Android `Canvas` shared renderer for screen, PNG, PDF, and video frames
- `MediaCodec` / `MediaMuxer` for silent MP4 export
- Kotlin 2.4.21, AGP 9.3.1, Compose 1.12.1, `minSdk 26`, `compileSdk 37`,
  targeting Android 16 / API 36
- Target tablet: Lenovo Tab Plus 12.1 with the Lenovo Tab Pen Plus; current
  verification device: Realme RMX3760 (Android 15)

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
python3 -m unittest scripts.test_version -v
```

## CI, versioning, and releases

- GitHub Actions runs documentation, versioning, Android checks, and emulator
  instrumentation tests on every push and pull request.
- Releases are cut from immutable git tags using Semantic Versioning, starting
  with `v0.1.0`.
- A tag push triggers a signed Android build and a GitHub Release with the APK,
  AAB, and checksums.
- The release process is documented in [docs/releasing.md](docs/releasing.md).
  Cut a release with:

  ```bash
  scripts/release.sh 0.1.0
  ```

The latest release notes, milestone history, and known follow-ups are listed in
the [product plan](PLAN.md) and [changelog](CHANGELOG.md).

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

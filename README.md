# Komix

[![CI](https://github.com/tkleisas/komix/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tkleisas/komix/actions/workflows/ci.yml)

Komix is a local-first Android tablet studio for making comics. It is
stylus-first: draw with the pen, construct faces and figures over adjustable
geometric scaffolding, turn scenes into page panels, colour them with flat tones
and halftones, letter them with bubbles and captions, and export the page as an
image, a print-oriented PDF, or a camera-driven video.

**Status:** design baseline. The product plan, architecture, domain model,
scaffolding design, architecture decision records, TDD/maintainability policy,
and tag-driven CI/CD pipeline are in place. The Android project skeleton and the
ink port are the next implementation milestone.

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
- SQLite through SQLDelight, with content-addressed assets
- Android `Canvas` shared renderer for screen, PNG, PDF, and video frames
- `MediaCodec` / `MediaMuxer` for MP4 export
- Kotlin 2.4.21, AGP 9.3.1, Compose 1.12.1, `minSdk 26`, `compileSdk 37`,
  targeting Android 16 / API 36
- Target device: Lenovo Tab Plus 12.1 with the Lenovo Tab Pen Plus

## Documents

- [Product plan](PLAN.md)
- [Architecture](docs/architecture.md)
- [Glossary](docs/glossary.md)
- [Domain model](docs/domain-model.md)
- [Figure and face scaffolding](docs/scaffolding.md)
- [Colour and halftone](docs/color-and-halftone.md)
- [Lettering](docs/lettering.md)
- [Camera video](docs/camera-video.md)
- [Testing strategy (TDD)](docs/testing.md)
- [Engineering baselines](docs/engineering-baselines.md)
- [Versioning and releases](docs/releasing.md)
- [Changelog](CHANGELOG.md)
- [Architecture decision records](docs/adr)

## Build

The Gradle project is introduced with the 0.1.0 foundation milestone. Build and
test instructions will be added then. The project is expected to build with
JDK 17+; Android Studio's JBR 21 is fine.

The documentation and versioning checks run without Gradle:

```bash
python3 scripts/check_docs.py
python3 -m unittest scripts.test_version -v
```

## CI, versioning, and releases

- GitHub Actions runs documentation, versioning, and (once the Gradle project
  exists) Android checks on every push and pull request.
- Releases are cut from immutable git tags using Semantic Versioning, starting
  with `v0.1.0`.
- A tag push triggers a signed Android build and a GitHub Release with the APK,
  AAB, and checksums.
- The release process is documented in [docs/releasing.md](docs/releasing.md).
  Cut a release with:

  ```bash
  scripts/release.sh 0.1.0
  ```

The first `v0.1.0` tag is intentionally not created yet; it belongs to the 0.1.0
foundation milestone, not the design baseline.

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

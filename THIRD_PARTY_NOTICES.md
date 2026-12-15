# Third-party notices

Komix is licensed under GPL-3.0-or-later. The dependencies below are compatible
with that licence. This file is updated whenever a dependency, font, or model is
added.

## Adapted source

### mnote

- Project: mnote — a local-first Android tablet notes app.
- Licence: GPL-3.0-or-later.
- Use in Komix: the ink stroke storage, wet/dry rendering handoff, page content
  cache, viewport mapping, shared page renderer pattern, and export/archive
  patterns are ported and adapted. Komix is an independent application with a
  different domain model.
- Source: the mnote project.

## Runtime libraries

| Library | Licence | Use |
|---|---|---|
| AndroidX Ink (`androidx.ink`) | Apache-2.0 | Wet ink authoring, vector strokes, dry rendering |
| Jetpack Compose | Apache-2.0 | UI |
| AndroidX Core / Activity / Lifecycle | Apache-2.0 | Android app plumbing |
| Kotlin standard library / coroutines | Apache-2.0 | Language and concurrency |
| KotlinX Serialization (CBOR/JSON) | Apache-2.0 | Payload and archive encoding |
| SQLDelight | Apache-2.0 | SQLite schema and queries |
| MediaCodec / MediaMuxer | Android platform | Video encoding and muxing |

## Fonts

Fonts will be listed here with their licence and source when selected. Bundled
fonts must be OFL or GPL-compatible and must cover Latin and Greek before 1.0.

## Development tools

| Tool | Licence | Use |
|---|---|---|
| Gradle | Apache-2.0 | Build |
| Android Gradle Plugin | Apache-2.0 | Android build |
| Detekt | Apache-2.0 | Static analysis |
| ktlint / Spotless | Apache-2.0 | Formatting |
| MakeHuman system assets + MPFB2 | CC0 assets / GPL-3.0-or-later tool | Offline source of the decimated anatomical head, hand, and foot construction meshes. MPFB2 code is not bundled in the app. |

## Notes

- No proprietary dependency is part of the core build.
- No analytics, ad, or telemetry SDK is included.
- Model weights, if ever added, must be opt-in, checksum-verified, and
  licence-attributed; the core APK does not bundle them.


## Comic Neue

Bundled comic lettering font. Copyright © 2014–2024 Comic Neue authors
(Craig Rozynski and contributors). Licensed under the SIL Open Font License,
Version 1.1. The full license text is in
`app/src/main/assets/licenses/ComicNeue-OFL.txt`.
Source: https://github.com/google/fonts/tree/main/ofl/comicneue

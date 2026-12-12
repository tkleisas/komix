# 0001 — Tech stack and code reuse from mnote

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

Komix needs a stylus-first Android tablet app with low-latency ink, vector
storage, page composition, rendering for several outputs, and local
persistence. The mnote project already has a proven AndroidX Ink integration, a
wet/dry rendering handoff, a page content cache, viewport math, PDF/PNG export,
and an archive pattern. mnote is GPL-3.0-or-later; Komix will also be
GPL-3.0-or-later.

mnote's document model is notes-centric and flat: pages own a single z-ordered
set of ink, math, geometry, images, and plots. Komix needs panels as independent
scenes, layers, colour/tone, lettering, and camera tours. Reusing mnote modules
as dependencies would force Komix through the wrong model.

## Decision

- New Gradle project under `komix`, package `dev.komix`.
- Kotlin 2.4.21, AGP 9.3.1, Compose 1.12.1, AndroidX Ink 1.0.0, SQLDelight.
- `minSdk 26`, `compileSdk 37`, `targetSdk 36`.
- Port and adapt the small ink/render/export layer from mnote:
  stroke storage and transforms, wet/dry handoff, page cache, viewport,
  shared painter, PNG/PDF patterns, archive bounds/streaming patterns.
- Do **not** depend on mnote application modules. Keep Komix's domain model
  independent.
- Keep GPL-3.0-or-later and record the adaptation in
  `THIRD_PARTY_NOTICES.md` and source headers where code is substantially
  reused.
- Target the Lenovo Tab Plus 12.1 with the Lenovo Tab Pen Plus; keep the
  architecture portable to other active-stylus tablets.

## Consequences

- Komix can evolve its document model without dragging mnote's model along.
- The ink port is small (roughly six files / ~1,200 lines) and well understood.
- Fixes in mnote's ink layer will not flow automatically; port them deliberately
  when relevant.
- GPL compatibility is simple because both projects use the same licence.
- The project starts with a known-good toolchain instead of a new risk surface.

## Alternatives considered

- **Depend on mnote modules.** Rejected: the domain model and feature set are
  different; shared modules would become a compatibility burden.
- **Start the ink layer from scratch.** Rejected: mnote already covers the
  hard parts (wet/dry handoff, encoded strokes, cache) and the code is small
  enough to adapt.
- **Use a different licence.** Rejected by the project owner; Komix is
  GPL-3.0-or-later.

## References

- [Architecture](../architecture.md)
- [Engineering baselines](../engineering-baselines.md)
- mnote's `Ink.kt`, `InkMapping.kt`, `InkPage.kt`, `PageContentCache.kt`,
  `PageContentRenderer.kt`, and `PageViewport.kt`.

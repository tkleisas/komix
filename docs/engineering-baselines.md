# Engineering baselines

These are the non-negotiable engineering rules for Komix. They exist so the
drawing loop stays fast, the document stays safe, and the project stays
maintainable.

## Toolchain

- Kotlin 2.4.21, AGP 9.3.1, Compose 1.12.1, AndroidX Ink 1.0.0.
- `minSdk 26`, `compileSdk 37`, `targetSdk 36` (Android 16).
- JDK 17+ for Gradle; Android Studio's JBR 21 is fine.
- Version catalogs for all dependencies.
- Toolchain upgrades are deliberate and documented in an ADR or changelog; do
  not let a dependency silently raise the required compileSdk.
- Target device: Lenovo Tab Plus 12.1 with Lenovo Tab Pen Plus. Performance and
  pen behaviour are measured there.

## Architecture rules

- `:core:model` and the scaffold/colour model modules are pure Kotlin: no
  Android, SQL, Compose, or file-system types.
- Features never depend on other features. `:app` wires them.
- `:render` is the only module that knows how to paint every object kind.
- `:core:data` is the only module that knows SQLite and archive encoding.
- Domain objects are immutable data classes; mutations go through commands.
- A page has one undo timeline; commands are page-scoped.
- No service locator. Dependencies are injected from a single `AppContainer`
  using manual constructor injection.
- An architecture test enforces dependency direction and the pure-Kotlin
  boundary.

## Coordinates and geometry

- All document coordinates are floats in points (1/72 inch).
- Page points, scene points, output pixels, and screen pixels are never mixed
  without an explicit transform.
- One transform helper owns screen ↔ page ↔ scene mapping; no feature
  re-implements it.
- Bounds and hit tests use a small epsilon; handle degenerate zero-size shapes.
- Never clamp content as a side effect of rendering. Clamping is an explicit
  editing operation.
- Floating-point values must be finite; validate at model construction.

## Ink and rendering

- Wet ink is never rasterised, persisted, or sent through the page cache.
- Committed strokes are vector `StrokeInputBatch` data in page/scene
  coordinates.
- The dry renderer and wet renderer must agree geometrically; test the handoff.
- The editor, thumbnails, PNG, PDF, and video use the shared page renderer.
- Export options explicitly include/exclude guides, sketches, lettering, and
  backgrounds.
- No bitmap is the source of truth for line art.
- Page/scene caches are invalidated by content signature and scale, not by
  redrawing every frame.
- Scaffold and tone caches are separate from the ink/page cache.

## Performance budgets

Measured on the target tablet, p95 unless stated:

| Operation | Budget |
|---|---|
| Pen-to-display latency | Within the tablet's wet-ink capability; no added frame |
| Page open, 1,000 strokes | < 1 s |
| Panel switch | < 100 ms for a typical two-scene page |
| Scaffold redraw | < 8 ms at 2× page scale |
| Pose drag preview | ≥ 30 fps |
| Bucket fill, A4 at 300 dpi | < 300 ms |
| Tone generation, A4 at 300 dpi | < 500 ms |
| Page cache rebuild, mixed A4 page | < 150 ms |
| 1080p30 video export | ≥ real time |
| Long-session memory growth | Bounded; no leak over 30 minutes |

If a feature cannot meet a budget, it ships behind a setting or is redesigned;
it does not silently degrade the pen loop.

## Memory and assets

- Large images, masks, and thumbnails are lazy and evictable.
- Content-addressed assets are stored once and referenced by hash.
- Export streams page by page; video reuses one frame buffer.
- Colour masks default to 300 dpi; 600 dpi is opt-in and warned about.
- Do not hold decoded full-page bitmaps for every page in a project.
- Bitmap allocation uses `ARGB_8888` unless a verified reason exists; recycle
  or reuse caches deliberately.

## Data safety

- SQLite WAL mode and foreign keys on.
- Every command is a transaction.
- Autosave after each command; show save state.
- Migrations are versioned, tested, and backed up before destructive changes.
- Archive import validates bounds, entry counts, decompression ratios, asset
  sizes, and IDs before writing.
- Import is transactional: a failed import leaves the library unchanged.
- Deletion of assets is a separate garbage-collection step after references are
  gone.
- The database is an implementation detail; the portable `.komix` archive is the
  interoperability contract.

## Errors and logging

- User-facing failures are actionable: what happened, what was kept, what to do.
- No silent data loss. If a save fails, the UI says so and preserves the
  in-memory document.
- Logging is local and minimal; no analytics or telemetry.
- Debug logs are tagged and can be disabled in release.
- Crash recovery should be tested (process death during a stroke, export, or
  archive import).

## Offline, privacy, and security

- No network permission is required for core features.
- No accounts, cloud sync, analytics, or telemetry.
- File access through the Storage Access Framework; no broad filesystem
  browsing.
- Release signing material is never committed.
- Dependencies are licence-checked; no proprietary code in the core build.
- Archive files are untrusted input.

## Code style

- Kotlin official style, ktlint via Spotless.
- Detekt with the project config; fix warnings rather than suppressing broadly.
- Small files by responsibility; split long composables and view models.
- Immutable state, unidirectional data flow, explicit UI events.
- No magic numbers in rendering; named constants with units (`Pt`, `Px`, `Ms`).
- Public domain APIs have KDoc; internal code comments explain why, not what.
- Avoid Android types in pure modules; use adapters.
- Tests are named for behaviour, not implementation.

## Localization and accessibility

- All UI strings in resources; no hard-coded user-facing text.
- English default; Greek before 1.0. Fonts must cover Greek.
- Dates, numbers, and measurements use the active locale.
- Content descriptions for tools and canvas actions; 48 dp minimum touch targets.
- Layer state is conveyed by icon/text as well as colour.
- Support system font scaling in dialogs/settings; canvas lettering is content.

## Documentation

- Product decisions live in `PLAN.md`; technical decisions live in ADRs.
- A change that alters the domain model, rendering contract, storage format, or
  performance budget updates the relevant document in the same commit.
- Every ADR has status, context, decision, consequences, and alternatives.
- Public APIs and non-obvious algorithms have KDoc.

## Releases

- Semantic versioning. Patch releases are fixes; minor releases add features.
- A release requires: green CI, unit/instrumented/golden tests, archive
  round-trip, performance check, and a device smoke test.
- Release notes list user-visible changes, migrations, and known issues.
- Licence and third-party notices are updated when dependencies/fonts change.
- Tag the release and archive the signed APK/bundle.

## Definition of done

A feature is done when:

- its domain model and persistence are defined and tested,
- undo/redo is covered,
- the shared renderer draws it on screen and at least one export path,
- guides/selection are excluded from export,
- performance is measured if it is on the drawing/export path,
- accessibility labels exist,
- docs/ADRs are updated,
- the target tablet smoke test passes.

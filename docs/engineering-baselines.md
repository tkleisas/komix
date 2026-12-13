# Engineering baselines

These are the non-negotiable engineering rules for Komix. They exist so the
drawing loop stays fast, the document stays safe, and the project stays
maintainable as it grows.

## Toolchain

- Kotlin 2.4.21, AGP 9.3.1, Compose 1.12.1, AndroidX Ink 1.0.0.
- `minSdk 26`, `compileSdk 37`, `targetSdk 36` (Android 16).
- JDK 17+ for Gradle; Android Studio's JBR 21 is fine.
- Version catalogs for all dependencies.
- Toolchain upgrades are deliberate and documented in an ADR or changelog; do
  not let a dependency silently raise the required compileSdk.
- Target device: Lenovo Tab Plus 12.1 with Lenovo Tab Pen Plus. Performance and
  pen behaviour are measured there.

## Test-driven development

TDD is the default workflow, not an aspiration. Every production behaviour starts
with a failing test; production code and tests land in the same change. See
[testing.md](testing.md) for the full strategy, coverage floors, test layers, and
CI gates.

The short version:

1. Red — write the smallest failing test for the next behaviour.
2. Verify red — it must fail for the expected reason.
3. Green — implement the simplest change that passes.
4. Refactor — improve structure with the suite green.
5. Commit — tests and production code together.

Bug fixes start with a regression test. Exploratory spikes are time-boxed and
rewritten test-first before merge. "Tests later" is not accepted. A feature is
not done until its acceptance criteria are covered by tests.

## Architecture rules

- `:core:model` and the scaffold/colour model modules are pure Kotlin: no
  Android, SQL, Compose, or file-system types.
- Features never depend on other features. `:app` wires them.
- `:render` is the only module that knows how to paint every object kind.
- `:core:data` is the only module that knows SQLite and archive encoding.
- Domain objects are immutable data classes; mutations go through commands.
- The project has one undo timeline; page content commands are nested,
  page-scoped edits inside `ProjectEdit.EditPage`.
- No service locator. Dependencies are injected from a single `AppContainer`
  using manual constructor injection.
- An architecture test enforces dependency direction, pure-Kotlin boundaries,
  naming conventions, and forbidden APIs.

## Implementation and decomposition

### Single responsibility

A class should have one reason to change. If a class mixes orchestration,
rendering, persistence, gesture handling, and domain rules, it is wrong even if
it works. Split by responsibility, not by line count alone.

### Size budgets

These are merge gates, not suggestions. Counts are physical lines for files and
declaration lines for classes. Generated code, static data tables, and migration
lists are exempt with a note in the PR.

| Scope | Target | Hard limit | Notes |
|---|---:|---:|---|
| Production Kotlin file | ≤ 300 lines | 500 | One primary class per file |
| Class / state holder | ≤ 200 lines | 300 | Not a composable function |
| Function / method | ≤ 30 lines | 50 | One level of abstraction |
| Composable function | ≤ 80 lines | 120 | Split stateless sub-composables |
| Cyclomatic complexity | ≤ 10 | 10 | Detekt |
| Nesting depth | ≤ 3 | 3 | Guard clauses and early returns |
| Constructor parameters | ≤ 5 | 7 | Use a parameter object above target |
| Public functions per class | ≤ 15 | 20 | Cohesive API only |
| Class properties | ≤ 12 | 15 | Split state/controller objects |

Rules:

- No production class or file may approach 1,000 lines. A 1,000-line class is a
  design defect, not a style preference.
- A file at the hard limit must be split before the next feature is added to it.
- Exceptions require reviewer approval and a short justification in the PR; they
  are not allowed for view models, renderers, repositories, or archive codecs.
- Tests are not bound by production file limits, but they still follow
  Arrange–Act–Assert and focused test classes.
- Docs and resources are not subject to line budgets.

### No god classes

Split these before they grow:

| Risk | Decomposition |
|---|---|
| `EditorViewModel` / `EditorStateHolder` | `PageLayoutController`, `PanelEditorController`, `SelectionController`, `ScaffoldController`, `HistoryController`, `ExportController` |
| `PageRenderer` | `PageCompositor`, `PanelRenderer`, `PageBackgroundRenderer`, `InkRenderer`, `ImageRenderer`, `ColorFillRenderer`, `ToneRenderer`, `BubbleRenderer`, `ScaffoldRenderer` |
| `ProjectRepository` | `ProjectStore`, `PageStore`, `PanelStore`, `AssetStore`, `ArchiveStore`, `ThumbnailStore` behind a small facade |
| `ScaffoldEngine` | `RigEvaluator`, `Projection`, `PrimitiveBuilder`, `OcclusionSorter`, `ScaffoldDisplayListBuilder` |
| `ColorFillEngine` | `InkMaskRasterizer`, `FloodFill`, `MaskStore`, `TonePatternGenerator` |
| `CameraTourExporter` | `FrameScheduler`, `FrameRenderer`, `MediaCodecEncoder`, `Mp4Muxer`, `ExportProgress` |
| `ArchiveCodec` | `ManifestCodec`, `PageCodec`, `SceneCodec`, `AssetCodec`, `ArchiveValidator`, `ArchiveImporter`, `ArchiveExporter` |
| `BubbleRenderer` | `BubblePathBuilder`, `TextLayout`, `TailGeometry`, `BubblePainter` |
| `ToolPalette` screen | One stateless composable per tool group and a small palette state holder |

A renderer dispatches to focused item renderers. A new item kind adds a renderer,
not another branch in a 600-line `when`.

### Decomposition heuristics

Extract a collaborator when:

- the class has more than one reason to change,
- a test needs many unrelated fakes,
- a function has blank-line-separated phases or multiple abstraction levels,
- a composable mixes layout, business rules, and side effects,
- a file touches more than two or three domain concepts,
- a `when` over item kinds or screen modes keeps growing,
- a class name needs "Manager", "Helper", "Utils", "Base", or "Impl" to make
  sense,
- a public API exposes more than the feature needs.

Prefer many small, named domain objects over a few generic ones. A well-named
collaborator is documentation.

### Naming and units

- Use the domain language: `Panel`, `Scene`, `Scaffold`, `Bubble`, `ToneFill`,
  `CameraShot`.
- Suffix units: `widthPt`, `paddingPx`, `durationMs`, `angleDegrees`. Consider
  value classes (`Pt`, `Px`) at API boundaries to make mixing impossible.
- Avoid abbreviations except established ones (`id`, `pt`, `px`, `dpi`, `lpi`).
- Avoid boolean flags as parameters; use an enum/sealed type with meaning.
- Name functions for the operation and the object; name tests for behaviour.
- One primary top-level class per file, and the file name matches it. Small
  closely related value types may share a file if it stays under budget.

## Design and state

- Prefer composition over inheritance. Inheritance is for framework contracts,
  not for code reuse.
- Use sealed interfaces for variants; keep `when` exhaustive.
- Make illegal states unrepresentable. Validate at construction and fail fast.
- Immutable data classes and read-only collections. Mutate through commands.
- No static mutable state or singleton with mutable data. Inject what varies:
  clock, id generator, dispatchers, stores, renderers.
- Constructor injection only; no field injection, service locator, or
  `object` singletons that hide dependencies.
- Public API is minimal; use `internal` by default and expose only module
  boundaries.
- Separate orchestration from domain logic: a controller coordinates, the domain
  decides.
- Avoid nullable booleans and boolean soup. Model loading/empty/content/error as
  a sealed state.
- Use value classes for IDs and units; do not pass raw strings/floats where a
  type can carry meaning.
- Domain code does not read the clock, generate random IDs, or touch Android; it
  receives them.
- Commands own mutations and undo. UI never edits model objects directly.
- Persistence mappers are separate from repositories; no SQL in UI or domain.
- Rendering is split into a pure display-list/geometry layer and an Android
  painter adapter.

## UI and Compose

- Composable functions are stateless by default. Hoist state to a state holder or
  view model.
- Unidirectional data flow: immutable `UiState` in, events out.
- A screen has one state holder; it delegates to focused controllers/use cases.
  It does not contain rendering math, SQL, archive code, or business rules.
- Side effects live at the edges (`LaunchedEffect`, view-model scope). Do not
  launch work from a composable body.
- Use stable keys for lists, `remember` for expensive derived objects, and
  `derivedStateOf` for derived UI state.
- Split composables before 80 lines or when they mix layout and behavior.
- Provide previews for important states (empty, loading, content, error, dark
  mode, large font).
- Every tool and canvas action has a content description; touch targets ≥ 48 dp.
- No hard-coded user-facing strings; no magic dimensions in canvas math.

## Coroutines and threading

- Structured concurrency. No `GlobalScope`, no unmanaged `Thread`, no
  `runBlocking` in production.
- Inject dispatchers. UI state updates on the main dispatcher; database and
  archive I/O on IO; rendering/encoding on a dedicated dispatcher.
- Cancellation is cooperative. Close codecs, streams, and bitmaps in `finally`
  or with `use`.
- One serialized command queue for the active document/page. Page switches,
  saves, and undos cannot interleave into a corrupted document.
- A completion for a page that is no longer displayed cannot mutate the current
  page's UI or history.
- Use `supervisorScope` only where partial failure is intentionally isolated;
  otherwise let failure cancel the unit of work and surface it.
- Test cancellation, timeouts, and process death, not just the happy path.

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
- Rendering math is pure and testable; Android `Canvas` calls live in the
  renderer adapter.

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
- One item kind = one focused renderer; no monolithic page painter.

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
it does not silently degrade the pen loop. Performance work starts with a
benchmark, not a guess.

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
- No silent data loss. If a save fails, the UI says so and preserves the
  in-memory document.

## Errors and logging

- Expected failures use typed results/errors, not exceptions for control flow.
- Programmer errors fail fast with a clear message; do not swallow exceptions.
- User-facing failures are actionable: what happened, what was kept, what to do.
- Logging is local and minimal; no analytics or telemetry.
- Debug logs are tagged and can be disabled in release.
- Never log document content, file paths, or other user data at info level.
- Crash recovery is tested (process death during a stroke, export, or archive
  import).

## Offline, privacy, and security

- No network permission is required for core features.
- No accounts, cloud sync, analytics, or telemetry.
- File access through the Storage Access Framework; no broad filesystem
  browsing.
- Release signing material is never committed.
- Dependencies are licence-checked; no proprietary code in the core build.
- Archive files are untrusted input.
- Security-sensitive parsing (archive, CBOR, fonts) has explicit bounds and
  fuzz coverage.

## Code style and static analysis

- Kotlin official style, ktlint via Spotless.
- Detekt with the project config. Thresholds enforce the size/complexity
  budgets above.
- Android Lint with `abortOnError`; `MissingTranslation` is an error.
- Konsist architecture tests: dependency direction, pure-Kotlin boundaries,
  naming, forbidden APIs.
- A CI check enforces production file length and forbids `GlobalScope`,
  `runBlocking` in production, and direct clock/UUID access in domain modules.
- Kover coverage thresholds per module.
- New compiler warnings should not be introduced; release builds treat warnings
  as errors where practical.
- Suppression policy: `@Suppress` requires a comment with the reason and a linked
  issue. No file-level suppression in production except generated code or a
  documented legacy migration.
- Fix warnings rather than broadening suppressions.

## Code review checklist

Every PR is reviewed against:

- Tests were written first or with the change; they fail without the production
  change.
- Acceptance criteria and error paths are covered.
- Size/complexity budgets are met; no new god class.
- Module boundaries and dependency direction are respected.
- Public API is minimal; `internal` used where possible.
- State is immutable/UDF; no hidden mutable singleton.
- Coroutines are structured; dispatchers injected; cancellation tested.
- Persistence and migrations are transactional and tested.
- Rendering uses the shared painter and has golden/parity coverage.
- Export excludes guides/selection and respects layer export flags.
- Performance budget considered and measured where relevant.
- Accessibility and localization covered.
- Docs/ADRs/changelog updated for decisions or contracts.
- No dead code, commented-out code, debug logging, or TODOs without an issue.
- Naming and units are clear; no `Manager`/`Helper`/`Utils` catch-alls.
- No new dependency without a licence/size/maintenance justification.

## Refactoring and maintenance

- Leave touched code better than you found it, but keep refactors separate from
  behaviour changes unless the refactor is small and necessary.
- Extract a collaborator before adding another responsibility to a class at its
  target size.
- Delete dead code; do not comment it out.
- Deprecate APIs with a migration path and a removal version.
- Re-run the test list when splitting a class; behaviour must not change.
- Structural changes to modules, storage, rendering, or performance budgets
  require an ADR.
- Keep the build fast; split modules when compile times or ownership demand it,
  not pre-emptively.
- Review dependencies quarterly; remove unused libraries and fonts.
- Keep the changelog current for user-visible changes and migrations.

## Documentation

- Product decisions live in `PLAN.md`; technical decisions live in ADRs.
- A change that alters the domain model, rendering contract, storage format, or
  performance budget updates the relevant document in the same commit.
- Every ADR has status, context, decision, consequences, and alternatives.
- Public APIs and non-obvious algorithms have KDoc.
- Comments explain why, not what; no commented-out code.
- TODOs use `TODO(owner, issue): reason` and are resolved or tracked.
- The README, architecture, glossary, and changelog stay accurate.

## Localization and accessibility

- All UI strings in resources; no hard-coded user-facing text.
- English default; Greek before 1.0. Fonts must cover Greek.
- Dates, numbers, and measurements use the active locale.
- Content descriptions for tools and canvas actions; 48 dp minimum touch targets.
- Layer state is conveyed by icon/text as well as colour.
- Support system font scaling in dialogs/settings; canvas lettering is content.
- Screenshot/semantics tests cover large font and dark mode.

## Dependencies and build

- All dependencies come from the version catalog; no dynamic versions.
- New libraries require a licence check, size check, maintenance check, and a
  short justification in the PR. Prefer AndroidX/platform APIs.
- No proprietary dependency in the core build.
- Keep the release build reproducible; pin toolchain and dependency versions.
- CI runs unit, property, contract, architecture, lint, detekt, ktlint, coverage,
  and size checks on every push.

## Releases

- Semantic versioning from immutable git tags. Patch releases are fixes; minor
  releases add features. The first release is `v0.1.0`.
- Only tag builds are published. Tag pushes run the release workflow; never
  publish a local dirty build.
- A release requires: green CI, unit/instrumented/golden tests, archive
  round-trip, performance check, and a device smoke test.
- Release artifacts are signed APK/AAB plus `SHA256SUMS`; pre-release tags are
  marked as GitHub pre-releases.
- Release notes list user-visible changes, migrations, and known issues.
- Licence and third-party notices are updated when dependencies/fonts change.
- Version names/codes and the release procedure are in
  [releasing.md](releasing.md); cut a release with `scripts/release.sh X.Y.Z`.

## Definition of done

A feature is done when:

- a test list exists and every acceptance criterion is covered,
- TDD evidence is present; tests fail without the change,
- its domain model and persistence are defined and tested,
- undo/redo is covered,
- error, cancellation, and edge cases are covered,
- the shared renderer draws it on screen and at least one export path,
- guides/selection are excluded from export,
- performance is measured if it is on the drawing/export path,
- accessibility labels exist,
- size/complexity budgets are met and static analysis passes,
- docs/ADRs/changelog are updated,
- the target tablet smoke test passes.


## Coverage and architecture gates

- Kover aggregate line coverage must stay at or above 40% (`koverVerify`).
- Konsist rules keep core model/data platform-independent, keep the app layer
  out of render/data/scaffold, and forbid test frameworks in production code.
- Kotlin production files are capped at 800 lines and test files at 1,200 by
  `scripts/check_size.py`; Detekt enforces class and method budgets.
- CI runs instrumentation on API 29 and API 35 emulators.

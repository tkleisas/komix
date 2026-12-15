# Testing strategy

Komix is a drawing app, so correctness is both geometric and perceptual. The test
strategy combines fast unit tests for math and transforms, property-based tests
for invariants, golden images for rendering, instrumented tests for gestures, and
real-device performance checks.

## Test-driven development is the default

Every production behaviour starts with a failing test. The loop is:

1. **Red** — write the smallest test that describes the next behaviour.
2. **Verify red** — run it and confirm it fails for the expected reason, not
   because of a compile error or a broken fixture.
3. **Green** — write the simplest implementation that passes.
4. **Refactor** — improve names, structure, and duplication with the suite green.
5. **Commit** — production code and its tests land together.

A feature is not "done" with tests to follow. Tests are part of the change.

### What test-first means in practice

- **Domain model and commands:** write the invariant, transform, apply/inverse,
  or serialization test first, then the model code.
- **State holders and view models:** write the state-transition and event tests
  first; the composable is added after the state contract exists.
- **Rendering:** write display-list/geometry tests first. Golden images are
  regression tests added with the renderer; a golden that only records the
  current output is not a substitute for asserting geometry and state.
- **Persistence:** write the repository contract test first, run it against an
  in-memory database, then against SQLDelight.
- **Archive/import:** write round-trip, bounds, malformed-input, and
  cancellation tests before the codec.
- **Performance:** write the benchmark harness and baseline first, then measure
  and optimize.
- **Bug fixes:** write a regression test that fails on the current code before
  fixing the bug.
- **UI flows:** test the state holder first, then the Compose semantics and
  gesture test; use screenshots/goldens for visual layout.

### Exceptions

TDD applies to every change except:

- generated code,
- pure theme/resources/typography with no logic (still covered by screenshot or
  semantics tests where practical),
- throwaway spikes on a branch that are not merged.

Exploratory spikes must be time-boxed. If any spike code is kept, it is rewritten
test-first before merge. "I'll add tests later" is not an accepted exception.

### Test list

Before implementation, write a short test list from the acceptance criteria:

```text
panel move:
- moves frame and scene content on the page
- does not change scene coordinates
- is one undoable command
- clamps to page bounds if requested
```

The list becomes test names. If a behaviour cannot be expressed as a test,
clarify the requirement before coding.

## Test organization and naming

- Test packages mirror production packages.
- JVM unit tests live in `src/test`; Android/instrumented tests in
  `src/androidTest`; shared fakes/fixtures in `src/testFixtures` where possible.
- Class under test: `PanelTransformTest`, `BubbleLayoutTest`,
  `ArchiveImportTest`.
- Test names describe behaviour:
  - `moving a panel keeps its scene content aligned`
  - `resizing a frame reveals content without stretching`
  - `undo after a bucket fill restores the previous mask`
- Use backticked names for readability; avoid `test1`, `works`, or names that
  repeat the method name.
- One behaviour per test. Multiple assertions are fine when they verify the same
  behaviour.
- Arrange–Act–Assert with blank lines; use named fixture builders rather than
  long setup blocks.
- Keep tests independent and order-free. No shared mutable state between tests.
- Test edge cases explicitly: empty, zero, negative, max, NaN/infinity, missing,
  duplicate, stale, cancelled, concurrent.

## Determinism, fakes, and fixtures

- Inject `Clock`, `IdGenerator`, and coroutine dispatchers. Never call
  `System.currentTimeMillis()` or `UUID.randomUUID()` directly in production
  code that is tested.
- No `Thread.sleep` or arbitrary delays. Use virtual time (`runTest`) and
  deterministic schedulers.
- Random tests use an explicit seed and report it on failure.
- No real network, real file system, or real device clock in unit tests.
- Prefer hand-written **fakes** over mocking frameworks:
  - `FakeProjectRepository`
  - `InMemoryPageStore`
  - `FakeAssetStore`
  - `FakeInkDecoder`
  - `FixedClock`, `SequentialIdGenerator`
- Use mocks only for interaction verification at a boundary where the
  interaction itself is the behaviour.
- Golden images are fixtures: pinned size, density, font set, and renderer
  version.
- Archive fixtures are checked in for every released schema version.
- Do not commit large user artwork; synthesise fixtures.

## Test layers

### 1. Pure unit tests (`:core:model`, `:scaffold`, `:color`, camera math)

- `PageViewport` / panel scene transform round-trips:
  screen → page → scene → page → screen.
- Panel frame resize does not change scene coordinates.
- Ink stroke transforms (translate, rotate, scale, flip) preserve point count and
  metadata.
- `StrokeInputBatch` encode/decode round-trip.
- Geometry and bounds validation, including zero/negative/NaN.
- Scaffold:
  - vector/matrix/quaternion identities,
  - forward kinematics for a known pose,
  - projection of known 3D points,
  - depth ordering,
  - proportion presets,
  - template parameter evaluation,
  - display-list determinism.
- Colour/tone:
  - dot/line screen geometry,
  - coverage-to-radius math,
  - page-space to output-pixel mapping,
  - gradient tone interpolation,
  - mask bounds and DPI mapping.
- Lettering:
  - bubble path generation,
  - tail base placement,
  - auto-fit measurement,
  - scope conversion,
  - missing-font fallback.
- Camera:
  - keyframe interpolation and easing,
  - aspect fit,
  - auto-tour timing,
  - invalid/negative durations.
- Commands:
  - apply/inverse round-trips,
  - composite undo,
  - project-level history with nested page edits,
  - failed command leaves state unchanged.
- Serialization:
  - CBOR payload round-trips,
  - unknown/missing fields,
  - schema migrations,
  - invalid IDs/bounds/quaternions.

### 2. Property-based tests

Use property tests for invariants that should hold for all inputs:

- screen ↔ page ↔ scene transform round-trips for finite values,
- rotation composition and inverse,
- stroke transform preserves point count and metadata,
- command apply + inverse is identity,
- encode/decode is identity for valid payloads,
- archive import/export round-trip,
- halftone coverage remains within bounds,
- camera interpolation stays inside the keyframe rectangle hull (for linear
  easing).

Property tests complement examples; they do not replace a concrete regression
test for a reported bug.

### 3. Fuzz and hostile-input tests

- Archive import: truncated ZIPs, oversized entries, zip bombs, path traversal,
  duplicate IDs, missing assets, invalid JSON/CBOR, extreme z-order.
- Payload decode: random byte arrays must fail safely, never crash or hang.
- Font/shape parameters: extreme/negative values are rejected or clamped
  explicitly.
- Camera tour: NaN/zero durations, duplicate keyframes, inverted rectangles.
- Fuzz targets run in CI with a fixed time budget and seed reporting.

### 4. Contract tests

- Repository and asset-store interfaces have a shared contract suite.
- The suite runs against:
  - in-memory fakes,
  - SQLDelight with an in-memory SQLite driver,
  - the real filesystem asset store in an instrumented test.
- Contract tests cover create/read/update/delete, ordering, transactions,
  rollback, asset deduplication, and orphan cleanup.

### 5. Golden-image tests (Android instrumentation)

Render a fixture page to a bitmap and compare it with a checked-in golden image.
Keep a small tolerance for antialiasing/font differences where appropriate.

Coverage:

- page background and paper texture,
- one panel, multiple panels, overlapping panels, panel borders,
- panel scene viewport pan/zoom,
- ink at several brush sizes/colours,
- image blocks with rotation/opacity,
- 2D scaffold templates,
- 3D mannequin front/¾/profile, solid/x-ray,
- flat colour under ink,
- dot/line/crosshatch/gradient halftone,
- bubbles of each shape and tail style,
- page-level caption crossing a gutter,
- guide/sketch exclusion on export,
- PNG/PDF/video frame parity.

Golden filenames include the device density-independent size and renderer
version. A renderer change that intentionally alters output updates the goldens
in the same commit with a note. Golden tests are regression tests, not a licence
to skip asserting the underlying display list or geometry.

### 6. Instrumented UI tests

- Draw a stroke in a panel; verify it persists in scene coordinates and appears
  after reopen.
- Switch panels and verify the ink does not leak into the other scene.
- Move a panel and verify its scene content moves with the frame; resize it and
  verify content is revealed/cropped, not stretched.
- Lasso, move, rotate, delete ink; undo/redo.
- Place a scaffold, lock it, trace over it, hide it, export without it.
- Select a scaffold joint and pose it; one drag is one undo.
- Bucket-fill a region; undo/redo; edit the colour.
- Place a bubble, drag its tail, edit text, switch scope.
- Create a camera tour, edit keyframes, preview, export a short clip.
- Page navigation and autosave/reopen.
- Cancellation and process-death recovery.
- Accessibility semantics for tools, layers, and canvas actions.

Use Compose test tags for stable selectors. Avoid pixel-coordinate taps where a
semantic selector is available; use pixel taps for canvas gestures with a
helper that maps page/scene coordinates.

### 7. Export parity

For a mixed fixture page:

1. Render the page on screen at 2×.
2. Export PNG at the same pixel size.
3. Export PDF and rasterise it at the same size.
4. Render a video frame at the same size.
5. Compare using a small per-pixel tolerance and a structural similarity check.

Guides, selection, and UI must be absent from every export. Halftone patterns
may differ by antialiasing; compare with a tolerance that still catches wrong
angles, frequencies, and clipping.

### 8. Concurrency and lifecycle tests

- Page switch while a stroke is saving: the completion belongs to the old page
  and cannot mutate the current page's UI or history.
- Cancelled export leaves no partial file and releases encoder resources.
- Autosave during a pose drag does not observe half-applied state.
- Archive import cancelled mid-stream rolls back.
- App background/foreground during drawing, export, and import.
- Process death after a command: the last committed document is recoverable.
- Coroutine failure in a child cancels the right scope and surfaces an error.

### 9. Performance and memory

Measure on the Lenovo Tab Plus 12.1 with the Lenovo Tab Pen Plus:

- pen-to-display latency at 90 Hz, wet and dry,
- page open with 1,000 strokes,
- panel switch with several scenes,
- scaffold redraw p95,
- bucket fill at 300 dpi,
- 1080p30 video export real-time factor,
- long-session memory after 30 minutes of drawing,
- project archive import/export of a 100-page project.

Write the benchmark harness before optimizing. Budgets are in
[engineering-baselines.md](engineering-baselines.md). A regression above budget
blocks a release unless documented and accepted.

### 10. Architecture tests

- `:core:model`, scaffold math, and colour model have no Android imports.
- Features do not depend on other features.
- `:render` is the only module that paints all item kinds.
- Naming and package conventions for adapters and stores.
- No production file/class over the size budgets (a Gradle/CI check).
- No direct `System.currentTimeMillis`, `UUID.randomUUID`, or `GlobalScope` in
  production code (static analysis rule).

### 11. Manual device checks

- pressure and tilt response,
- palm rejection while drawing near panel edges,
- stylus hover and eraser button (if exposed),
- multi-touch pan/zoom while a pen stroke is active,
- rotation/orientation changes,
- share/open PDF and MP4 in external apps,
- low-storage and cancelled-export behaviour,
- dark mode UI over a white page,
- Greek text rendering and UI localization.

## Coverage and quality gates

Coverage is a floor, not a target. Do not write trivial tests to raise a number,
and do not skip a meaningful edge case because a line is already covered.

| Scope | Requirement |
|---|---|
| `:core:model` | ≥ 90% line and branch coverage |
| `:scaffold` math/display list | ≥ 90% line and branch coverage |
| `:color` model/halftone math | ≥ 90% line and branch coverage |
| `:core:data` | ≥ 80% line coverage, contract tests |
| `:render` | Golden/parity coverage for every item kind plus unit tests for geometry |
| Features | Critical flows and state transitions covered; new/changed code ≥ 90% |
| Overall | ≥ 80% line coverage; no falling trend |

Additional gates:

- New/changed production lines should be covered by tests in the same change;
  justified exceptions are called out in the PR.
- All tests must fail for the right reason when the production change is
  reverted (the "test the test" check for critical fixes).
- Mutation testing is optional for pure modules when practical tooling exists;
  property tests and review are required in the meantime.
- Coverage reports are published by CI (Kover) per module.

## CI

- `./gradlew check` on every push: unit tests, detekt, ktlint/spotless, lint.
- Architecture tests (dependency direction, pure-Kotlin boundaries, naming).
- File/class size check.
- Kover coverage thresholds.
- Instrumented tests on an emulator for PRs where feasible; golden tests may be
  device-specific and run on a dedicated emulator profile.
- A release build and APK artifact on tags.
- Archive round-trip and fuzz tests against checked-in fixtures.
- Licence/dependency check (no proprietary core dependency).

Golden tests are skipped if the emulator's renderer/font set is not the pinned
one; they must run in the release verification job.

## Release verification

- A `v*` tag triggers the release workflow, which re-runs documentation and
  versioning checks and then the Android build/check suite once the Gradle
  project exists.
- The release must contain the signed APK, AAB, and `SHA256SUMS`.
- Install the APK from the GitHub Release on the target tablet and run the smoke
  checks before announcing the release.
- Never publish an artifact from a local dirty build; releases come from the
  tagged commit through CI.

Target suite times:

- JVM unit + property tests: under 60 seconds.
- Full `check` without device tests: under 10 minutes.
- Instrumented/golden suite: under 20 minutes on the release machine.

## Test data and fixtures

- A small fixture project with:
  - a two-panel A4 page,
  - a three-panel 16:10 page,
  - a splash page,
  - one panel with a 3D mannequin,
  - one page with colour and halftone,
  - one page with lettering, including a page-level caption.
- Archive fixtures for every released format version.
- A stroke corpus with pressure/tilt variation.
- Font fixtures covering Latin and Greek.
- A long project fixture (100 pages) for archive and memory tests.
- Malformed archive/payload fixtures for fuzz and error-path tests.

Fixtures live in `app/src/androidTest/assets` or a test-only module. Do not
commit large user artwork.

## Accessibility and localization

- Content descriptions for every tool, layer, and canvas action.
- Minimum touch target 48 dp for UI controls; canvas gestures are pen-first.
- Text scaling for dialogs and panels; canvas lettering is content, not UI.
- Colour is not the only indicator of layer state (visible/locked/exportable).
- All UI strings in resources; English default, Greek before 1.0.
- Test Greek text in bubbles, PDF, and rendering.
- A future alt-text field per panel/page can be extracted for screen readers.

## Definition of done for a feature

- A test list exists and every acceptance criterion is covered.
- Tests were written before or with the implementation; no "tests later".
- Unit/property tests for new math, transforms, commands, and payloads.
- Contract tests if a repository/asset interface changed.
- At least one golden image and one export parity case for new rendering.
- Instrumented coverage for the primary gesture(s).
- Undo/redo covered.
- Archive round-trip covered if persisted.
- Error, cancellation, and edge cases covered.
- Performance measured if it touches ink, page loading, export, or video.
- Accessibility labels for new controls.
- Coverage gates pass; no suppression without a reason and a linked issue.
- ADR updated if a decision changed.


## Export sharing and golden frames

- Share tests verify PNG/PDF cache files, FileProvider content URIs, MIME types,
  and read-permission flags.
- A camera-tour golden-frame test encodes a short MP4, extracts the first frame,
  renders the same tour time directly, and compares sampled channel averages
  within H.264 tolerance.


## Selection transform tests

On-device tests rotate selected ink and move it into another panel, asserting
that the rotated bounds swap axes and that the moved stroke keeps its page
centre. The move test also verifies the target panel becomes active and that
undo restores the source panel. Together with the existing editor suite this is
100 connected tests on the Lenovo tablet, a local API 29 emulator pass, and a
green API 29/API 35 CI instrumentation matrix.

## Undo, palette, fill recolour, and detail-control tests

Core tests cover polygon/bounds hit testing and the 200-step project history
with last-undone/last-redone edits. Editor tests verify that multiple finished
strokes become separate undo steps, undo reveals the affected page and panel,
tapping an existing fill captures its colour, recolouring is undoable, and
recent colours track ink, fill, and picked colours. Connected UI tests add
strokes and undo/redo one at a time from the toolbar, switch colour presets and
apply a custom hex colour, recolour an existing fill from the tap dialog, open
the fill dialog from the compact fill colour dot, adjust brush size and zoom
from the detail controls, verify that undoing a fill keeps the scene canvas
visible with its zoom preserved, and confirm that selecting the Pen tool
replaces a previously active Lasso Fill input surface. Scaffold tests verify
that left/right hand and foot meshes mirror while preserving bounds, the codec
round-trips the side field, and connected UI tests add hand/foot sides and
switch an existing foot side in Edit construction. Bucket-fill tests verify the
expanded mask reaches the blocked ink boundary without crossing it. A
rendered-pixel export test verifies that bubble and caption text is horizontally
centred inside its shape rather than shifted left by half a line.


## Construction transform tests

Annotation-free tests exercise move, resize, and rotate for every scaffold kind:
Loomis head, face grid, body proportions, hand, foot, mannequin, and planar head.
Gesture tests verify that multi-event drags apply incremental deltas rather than
compounding the cumulative pointer total, and that rotated scaffold selection
bounds swap to match the transformed geometry. UI tests open the figure dialog,
confirm the preview stays visible while the settings scroll, add a Loomis head,
and confirm the Edit construction preview remains fixed while scrolling and
orbiting an existing 3D head.

## 3D scaffold models

Scaffold tests verify that the MakeHuman-derived head, hand, foot, and planar
head meshes carry detailed face counts, produce faceted geometry, respond to
orbit changes, include closed facial/ear outlines and surface-following Loomis
guidelines, and round-trip through the project codec. Unit tests verify
undoable guide opacity and quick-dim state; connected UI tests apply view
presets and opacity in Edit construction, toggle **Dim guide** from the
palette, and add a planar head from a view preset while keeping the preview
visible. Construction gesture tests include all 3D variants.

## Scaffold render cache

A render-module test asserts that unchanged scaffold geometry returns the same
cached display-list instance, while a pose or transform change yields a fresh
one. The cache is bounded to 64 entries and cleared by tests.


## Crash-recovery matrix

On-device tests cover a clean save/load round-trip, a corrupt main file that is
preserved as `.corrupt-*`, a valid temporary file recovered after an interrupted
save, a corrupt main file falling back to a valid temporary file, and an invalid
temporary file being ignored. Backup rotation is tested as a pure retention
policy shared by local and SAF storage.


## PDF print geometry

An on-device test verifies that the PDF page expands by twice the sum of
margin and bleed. A Compose test opens the export menu and verifies the print
settings dialog exposes export, crop-mark, and construction-toggle controls.


## Page-scene cache and latency budgets

The renderer cache records page content at a quantised zoom bucket and replays
it as a bitmap through the live viewport transform. On-device tests assert cache
hits/invalidations and cached/direct pixel parity. The tablet benchmark reports
a 1,000-stroke page render around 1.3 s, committed-stroke redraw around 142 ms
average, and cached replay around 50 ms average.

PNG export is compared pixel-for-pixel with the shared renderer; PDF output is
rasterised with `PdfRenderer` and compared within a print-raster tolerance. The
video first-frame golden remains in place.

## Coverage, architecture, and size gates

`./gradlew check` includes aggregate Kover verification with a 40% line floor
and five Konsist architecture rules. CI also runs `scripts/check_size.py`
(800-line production files, 1,200-line test files); Detekt enforces class and
method budgets. CI instrumentation runs on API 29 and API 35 emulators.


## SQLDelight store tests

On-device tests save/load a project, overwrite it with a renamed project,
reopen the database, and verify that a missing document returns null. Codec and
archive fuzz tests continue to cover the portable format; the database stores
that versioned payload rather than a second schema.

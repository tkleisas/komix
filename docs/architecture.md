# Architecture

## Shape

Komix is a single Android application with a pure-Kotlin domain core and an
Android rendering layer. Everything runs on the tablet. There is no server, no
account, and no network dependency. Terms are defined in
[glossary.md](glossary.md); interaction flows are in [ux-flows.md](ux-flows.md).

```text
Tablet (Android 16, stylus)
┌──────────────────────────────────────────────────────────┐
│ Compose UI: library, page layout, panel editor, export   │
│  ├─ Ink: wet strokes + vector dry strokes                │
│  ├─ Panel scene compositor + page compositor             │
│  ├─ Construction scaffolding (2D templates + 3D rig)     │
│  ├─ Colour/tone fills and procedural halftone            │
│  ├─ Lettering (bubbles, captions, SFX)                   │
│  ├─ Camera tour + video encoder                          │
│  └─ Shared Canvas renderer                               │
│      SQLite (SQLDelight) + content-addressed assets      │
│      PNG / PDF / MP4 exporters                           │
└──────────────────────────────────────────────────────────┘
```

The key architectural boundary is the **shared page renderer**. The interactive
editor, thumbnails, PNG, PDF, and video frames all render the same document
through one painter. The renderer takes output options; it does not know which
surface it is drawing into.

## Modules

Target module map; modules are introduced only when their feature starts, not as
empty scaffolding.

| Module | Responsibility |
|---|---|
| `:app` | Android application, navigation, dependency wiring, theme |
| `:core:model` | Pure Kotlin domain: projects, pages, panels, scenes, layers, items, commands, undo, repository interfaces |
| `:core:data` | SQLDelight schema, repositories, asset store, project archive, import/export |
| `:ink` | AndroidX Ink integration: brush construction, wet/dry handoff, stroke encoding, ink cache |
| `:render` | Android Canvas page compositor shared by editor and exporters |
| `:scaffold` | Pure-Kotlin 2D templates, 3D rig/projection, scaffold display list |
| `:color` | Colour/tone model, palette, halftone specification; no Android types |
| `:lettering` | Bubble shapes, text layout, font resolution; Android text adapter |
| `:video` | Camera tour model, frame scheduling, MediaCodec/MediaMuxer export |
| `:feature:library` | Project library and project creation |
| `:feature:editor` | Page layout, panel editor, tools, palettes, dialogs |
| `:feature:export` | PNG/PDF/video export screens and share flow |

Dependency rules:

- `:core:model`, `:scaffold`, and the model parts of `:color` have no Android
  dependency.
- Features depend on core/domain modules, never on other features.
- `:app` wires features together.
- `:render` is the only module that knows how every object kind is painted.
- `:core:data` is the only module that knows SQLite and the archive format.

An architecture test checks the dependency direction, pure-Kotlin boundaries, and
that no feature imports another feature.

## Coordinate spaces

There are four spaces. One transform type and one pointer-mapping helper handle
all conversions; no feature re-implements them.

1. **Page points (pt).** Physical page coordinates. A4 is 595 × 842 pt. Page
   spec, margins, panel frames, page-level items, PDF, and print use this space.
2. **Scene points (sp).** A panel scene's own coordinate space. One scene point
   is one page point at 100% scene view. Ink, colour, scaffolds, and lettering
   inside a panel live here.
3. **Page-space pixels.** The page rendered at a chosen scale for the screen,
   PNG, PDF, or video. This is an output transform, never stored in the document.
4. **Screen pixels.** The Compose canvas. The editor viewport maps screen to page
   points; the panel frame maps page points to scene points.

The mapping is:

```text
screen → (editor viewport inverse) → page pt
page pt → (panel frame + scene view inverse) → scene pt
```

Panel frame and scene view:

```text
pagePoint = panelFrame.topLeft + (scenePoint - sceneView.origin) * sceneView.scale
scenePoint = sceneView.origin + (pagePoint - panelFrame.topLeft) / sceneView.scale
```

The default scene view is identity: origin `(0, 0)`, scale `1`. A panel created
at a frame position shows scene coordinates starting at `(0, 0)`; drawing
inside the panel addresses scene points directly. Moving the panel changes
`panelFrame`, so the scene moves with it. Resizing the frame changes the visible
window but not scene coordinates, so content is never stretched. The scene view
is the per-panel camera for reframing.

Page-level items skip the panel transform and use page points directly.

All coordinates are floats in points. Bounds checks use a small epsilon; no
feature clamps content to a panel unless it explicitly wants to.

## Rendering pipeline

`PageRenderer.draw(canvas, page, output, options)` is the single entry point.

```text
1. Draw page paper/background.
2. For each panel in page z-order:
   a. Save and clip to the panel frame (rectangle in v1).
   b. Fill the panel scene background (usually white).
   c. Apply the scene view transform.
   d. Draw scene layers from bottom to top.
   e. Restore the clip.
   f. Draw the panel border (derived from the panel style).
3. Draw page-level layers (captions, SFX, textures, page lettering).
4. In the editor only: draw guides, scaffold overlays, selection UI, cursors.
```

Output options:

```kotlin
data class RenderOptions(
    val includeGuides: Boolean = false,
    val includeSketches: Boolean = true,
    val includeLettering: Boolean = true,
    val background: RenderBackground = RenderBackground.PAGE,
    val selection: SelectionState? = null,
    val forExport: Boolean = false
)
```

Rules:

- Guides and non-exporting layers are skipped when `forExport = true`, unless
  the user explicitly requests construction in a process/tutorial export.
- The editor draws wet ink above the cached page content; exports draw only
  committed strokes.
- The editor never draws panel content through a separate code path. It edits
  the document, and the shared renderer draws it.
- Golden-image tests compare the editor renderer, PNG, PDF raster, and video
  frame at the same scale.

## Panel scenes and layers

A page is a layout of panels plus page-level overlays. A panel is a frame and a
scene. The scene is the mini-canvas the artist draws in. This is the core
structural decision; see [ADR 0002](adr/0002-panels-scenes-and-layers.md).

### Panel

- `frame`: page-space rectangle.
- `z`: stacking order on the page.
- `readingOrder`: order for the auto camera tour.
- `border`: style, weight, color, inner offset.
- `scene`: content, view, and layers.
- Optional `title`/`notes` for the creator.

Panels do not overlap by default; overlap is allowed for collage and effect
panels, with z-order and reading order independent.

### Scene

- `background`: white, paper color, or an image.
- `view`: origin and scale (the per-panel camera).
- `layers`: ordered scene layers.

### Scene layers

Default bottom-to-top order:

1. **Guides** — scaffolding, perspective grids, construction templates.
   Non-exporting by default.
2. **Sketch** — non-photo-blue or pencil construction ink. Non-exporting by
   default; can be marked exportable.
3. **Colour** — flat fills.
4. **Tone** — halftone/screentone fills.
5. **Ink** — final black line art.
6. **Lettering** — dialogue and captions that belong to the panel.

Users can reorder, rename, duplicate, hide, lock, and set opacity. A layer has
`exportable`, `visible`, `locked`, `opacity`, and `blendMode`. Layer kinds are
presets, not hard constraints; a user can create a second ink or colour layer.

The guide and sketch defaults implement the traditional comic workflow: construct
in blue, ink in black, colour underneath, letter on top.

### Publication structure

```text
Project
└── Book / issue (optional cover page)
    └── Story
        └── Comic page
            └── Panel
                └── Panel scene
```

Pages remain a flat ordered list for the editor and renderer; `Book.stories`
store page IDs. Projects created before the hierarchy normalize to one book and
one story containing every page. Page-level layers sit above all panels and are
clipped to the page trim.

## Page layers

Page layers sit above all panel content:

- page lettering (captions and SFX crossing gutters)
- page textures/overlays
- optional page stamps

Panel borders are drawn by the panel renderer, below page lettering but above
panel content.

## Ink

The ink path is ported from mnote and adapted to panel scenes.

- **Wet ink:** `InProgressStrokes` from `androidx.ink`, with a pointer transform
  that maps screen points all the way to scene points. The wet stroke is
  authored in scene coordinates.
- **Dry ink:** `CanvasStrokeRenderer` draws committed strokes. The scene
  transform is applied to the canvas and passed to the renderer, so wet and dry
  geometry match.
- **Storage:** `StrokeInputBatch` bytes plus brush metadata (`colorArgb`,
  `sizePt`, `epsilon`, `family`). Strokes are never stored as bitmaps.
- **Cache:** one bitmap per visible scene/page at the current scale, with
  incremental appends for newly committed strokes. The cache is invalidated by
  content signature, zoom, and history revision. Drag previews and wet ink sit
  above the cache.
- **Eraser and lasso:** delete and transform encoded strokes in one undoable
  edit. Lasso geometry supports ink, images, bubbles, and scaffolds as separate
  selection kinds; a mixed selection becomes one composite undo.

Performance target: pen-to-display latency must stay within the tablet's wet-ink
capability; the page cache must not rebuild during a stroke. Panel clips are
applied to cached scene bitmaps; moving or resizing a panel invalidates only that
panel's cache.

## Construction scaffolding

Scaffolding is a guide layer with its own object kind. It is not ink, not a
bitmap, and not exported by default. See
[scaffolding.md](scaffolding.md) and
[ADR 0003](adr/0003-scaffolding.md).

- **2D templates:** Loomis head, face proportion grid, body landmark chart,
  hand/foot construction, perspective grid. Parametric vector primitives with
  transform handles.
- **3D mannequin:** a joint rig of primitives (head sphere + jaw, ribcage/pelvis
  volumes, limb capsules, joint spheres). A camera orbits the rig; the output is
  a depth-sorted 2D display list in scene points.
- **Render path:** `:scaffold` computes the display list with pure Kotlin;
  `:render` draws it with Android Canvas. The same display list feeds PDF/PNG
  export if construction is explicitly enabled.
- **Caching:** scaffolds are rendered into a separate cache keyed by pose,
  camera, transform, and style. Posing never rebuilds the page content cache.
- **Interaction:** scaffolds are locked by default. A construction tool enters
  edit mode; exiting returns the scaffold beneath the ink. Trace mode dims the
  UI and art and boosts the scaffold.

The architecture keeps the 3D path optional: 2D templates ship first, and the
mannequin can be introduced behind the same `ScaffoldBlock` model.

## Colour and halftone

Line art stays vector; colour and tone are fills under it. See
[color-and-halftone.md](color-and-halftone.md) and
[ADR 0004](adr/0004-color-and-halftone.md).

- **Fill source:** bucket fill from a rasterised ink mask at a configured colour
  DPI (300 default, 600 maximum), lasso/panel fill, or imported mask. The mask
  is stored as a content-addressed alpha PNG.
- **Flat colour:** ARGB, opacity, blend mode, expand/feather. Tapping a closed
  region fills it; the line art is not rasterised into the document.
- **Tone:** procedural dot, line, crosshatch, or noise screen. Parameters
  include foreground/background, frequency (LPI), angle, dot shape, dot gain,
  and optional gradient.
- **Pattern space:** halftone frequency is defined in page space (print space),
  not scene pixels, so dots stay consistent across panels and when the page is
  scaled. At export, the screen is generated at the output DPI. In video, the
  same pattern is rendered at output resolution with supersampling for temporal
  stability.
- **Layer order:** colour and tone below ink. A coloured line-art workflow can
  use multiply blending, but the default is black ink over opaque fills.
- **Export:** PDF keeps line art vector and rasterises masks/tones at the export
  DPI. PNG and video render the composited result. CMYK/ICC separation is a 0.7
  decision.

## Lettering

Lettering is a first-class object, not flattened text. See
[lettering.md](lettering.md) and [ADR 0005](adr/0005-lettering.md).

- `BubbleBlock` stores shape, tail, text runs, font, size, padding, alignment,
  auto-fit, and style. Text is the source of truth; outlines can be generated
  for export.
- Bubbles can live on a panel lettering layer (clipped to the panel) or on a
  page layer (crosses gutters).
- Shapes: ellipse/oval, rounded rectangle, thought cloud, burst, whisper,
  caption box. Tails are an anchor point with base width and a curve.
- Hand lettering is supported by leaving a bubble empty and drawing inside it.
- Fonts are bundled with OFL-compatible licences and resolved through a font
  registry. Greek coverage is required before 1.0.
- PDF export uses embedded fonts or glyph outlines; the stored source remains
  editable text.

## Camera video

The video is a page-level camera tour, not screen recording. See
[camera-video.md](camera-video.md) and [ADR 0006](adr/0006-camera-video.md).

- A `CameraTour` contains shots. A shot targets a page and animates a page-space
  camera rectangle through keyframes with hold and easing.
- The auto-tour derives one shot per panel in reading order, with a slow push-in
  or hold.
- Preview uses the same renderer as export. Export renders each frame at the
  output resolution and feeds `MediaCodec`; `MediaMuxer` writes an MP4.
- v1 is silent, 1080p/1440p, 30/60 fps, H.264. Character animation, audio,
  subtitles, and transitions are out of scope.
- Guides, selection UI, and non-exporting layers are excluded.

## Persistence

SQLDelight is the source of truth for the working document; see
[ADR 0007](adr/0007-local-data-and-format.md) and
[ADR 0010](adr/0010-sqldelight-document-store.md). `SqlDelightProjectStore`
stores one versioned project payload in `project_document` inside a transaction.
Legacy atomic JSON files are migrated on first launch and mirrored after each
successful save as a recoverable fallback. The database is an implementation
detail; the portable format is a `.komix` ZIP.

The `core:data` codec remains the schema authority: it has round-trip,
unknown-type, corrupt-file, and fuzz tests, and the database stores its versioned
payload rather than duplicating field mappings.

- Current table: `project_document` (id, schema version, payload, timestamp).
  Normalised `page`, `panel`, `layer`, `item`, asset, tour, and pose tables
  remain a future optimization behind the store contract.
- Project data (palette, fonts, custom poses, default page setup) lives in the
  project database and archive. App preferences (last tool, guide visibility,
  chrome) live in DataStore and are not document data.
- Items are ordered by `z` within a layer; layers are ordered by `z` within a
  scene or page. Payloads are versioned CBOR. Bounds are validated caches.
- Rotating local backups remain the fallback; a user-selected SAF tree receives
  a second rotating backup set when persistable read/write permission is
  granted. SAF retention keeps the newest five `.komix` documents.
- Images, colour masks, and imported references are content-addressed files
  under `files/assets/<prefix>/<sha256>.<ext>`, referenced by hash.
- Writes happen per command in a transaction; no per-point database writes.
  WAL mode and foreign keys are enabled. Migrations are versioned and tested.
- `.komix` v1 is a ZIP with `manifest.json`, project metadata, one JSON entry
  per page, one entry per panel scene, and binary assets. Import streams and
  inserts inside one transaction, deduplicating assets by hash.
- Thumbnails are cache files keyed by page revision; they are not part of the
  portable archive.

## Commands and undo

Every mutation is a command with an inverse. The project has one undo timeline;
panel layout, scene edits, scaffold poses, colour fills, lettering, camera tours,
and page creation/deletion all participate.

- A stroke, a lasso transform, a scaffold drag, or a fill is one command.
- Page content commands are `PageEdit`s nested inside `ProjectEdit.EditPage`.
  They validate page-scoped coordinates and IDs but share the project timeline.
- Composite commands group related changes (for example, a panel move plus its
  scene content, or a multi-item transform).
- The undo stack is bounded (initially 50 steps) and persisted only for the
  session; the document is autosaved after every command.
- A completion for a page that is no longer displayed cannot mutate the current
  page's UI or history.
- Page selection and painting are serialized through a document command queue,
  following the mnote pattern.

## Editor chrome and app preferences

The editor uses a floating, draggable, collapsible tool palette rather than a
fixed sidebar. Its position and collapsed state are app preferences in
DataStore, not project document data. The page/panel mode, active panel, tool,
and history are session state; guide visibility is an app preference.

The settings dialog exposes an orientation lock (auto, portrait, landscape).
On Android 16 (targetSdk 36), large-screen orientation restrictions are ignored
by default; the app temporarily declares
`android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY` so the setting
works on the target tablet/phone. This opt-out does not apply at targetSdk 37:
the adaptive-layout migration must replace it before that upgrade.

The panel focus flow is:

1. work full-screen on the panel's scene canvas;
2. use **Frame** to drag a rectangle on the scene and map it to the panel
   viewport;
3. return to page layout to arrange and size panels;
4. clone a panel/canvas with independent IDs when a variant is needed.

## Export and output parity

- **PNG:** current page or selected panels at a requested pixel width/DPI.
- **PDF:** one page per comic page, physical size from `PageSpec`, vector line
  art/scaffolds (if included) and raster colour/tone at the export DPI.
- **MP4:** page camera tour at 1080p/1440p, silent, H.264.
- **Project archive:** `.komix`.

A parity test renders a mixed page (ink, colour, tone, lettering, border) through
the screen painter, PNG, PDF raster, and video frame and compares the resulting
images with a small tolerance. Guides and selection UI must never appear in
exported output.

## Performance and caching

- Wet ink is never rasterised or persisted.
- Each visible panel scene has a bitmap cache at the current scale; the page
  compositor draws cached scene bitmaps into panel frames. Background and
  page-level overlays are cached separately.
- During pinch/zoom the cache can be scaled; at gesture end it is re-rendered at
  the new scale.
- Scaffolds and colour tone masks have separate caches; they do not invalidate
  the ink cache.
- Large assets, masks, and thumbnails are lazy and evictable. Export streams
  page by page; video reuses one frame bitmap.
- Budgets are measured on the target tablet: 90 Hz wet ink, panel switch under
  100 ms for typical pages, page open under 1 s for 1,000 strokes, scaffold
  redraw under 8 ms p95, 1080p30 video above real time.

## Security and privacy

- No accounts, analytics, telemetry, or cloud calls.
- No network permission is required for the core app.
- File access goes through the Android Storage Access Framework; the app does
  not browse the whole filesystem.
- Project archives are untrusted input: bound entry counts, sizes, decompression
  ratios, and asset counts before extraction.
- No secrets in the repository. Release signing material stays outside version
  control.
- Dependencies are licence-checked; no proprietary code in the core build.

## Licensing and reuse

Komix is GPL-3.0-or-later. The ink storage, wet/dry rendering, page cache,
viewport, and export patterns are adapted from mnote (also GPL-3.0-or-later).
The port is a copy-and-adapt, not a dependency on mnote modules, because the
document model is different. Attribution is kept in `THIRD_PARTY_NOTICES.md` and
in source headers where code is substantially adapted.

## Testing

See [testing.md](testing.md). The baseline is:

- unit tests for pure math, transforms, scaffold projection, camera
  interpolation, and serialization;
- golden-image tests for page rendering, panel clipping, scaffolding, halftone,
  lettering, and export parity;
- Compose instrumentation tests for ink gestures, panel editing, scaffold
  editing, fill, and bubble editing;
- performance benchmarks on the target tablet;
- archive/migration round-trip tests.

TDD is the default workflow, and size/complexity budgets are merge gates; see
[engineering-baselines.md](engineering-baselines.md) and
[ADR 0008](adr/0008-tdd-and-maintainability.md).

## ADR index

| ADR | Decision |
|---|---|
| [0001](adr/0001-tech-stack-and-mnote-reuse.md) | Tech stack and code reuse from mnote |
| [0002](adr/0002-panels-scenes-and-layers.md) | Panels as independent scenes; page layers |
| [0003](adr/0003-scaffolding.md) | Construction scaffolding model |
| [0004](adr/0004-color-and-halftone.md) | Colour and halftone model |
| [0005](adr/0005-lettering.md) | Lettering as structured bubbles |
| [0006](adr/0006-camera-video.md) | Camera tour and MP4 export |
| [0007](adr/0007-local-data-and-format.md) | SQLite, assets, and `.komix` archive |
| [0008](adr/0008-tdd-and-maintainability.md) | TDD, coverage floors, and size/decomposition budgets |
| [0009](adr/0009-document-history-and-project-ownership.md) | Project-level history; project data vs app preferences |
| [0010](adr/0010-sqldelight-document-store.md) | SQLDelight document store and legacy migration |


## Page-scene cache

`PageSceneCache` rasterises the page at a zoom bucket and replays the bitmap
through the current viewport transform. The page object identity, guide/trace
flags, active panel, and zoom bucket form the cache key. Panel drag previews
bypass the cache; exports use the direct renderer so output parity is exact.


## Blender-generated construction meshes

Loomis head, hand, and foot guides are low-poly meshes generated by a committed
Blender script and embedded as Kotlin vertex/face data. `Mesh3DScaffold`
projects facets with the shared orbit camera and emits depth-sorted
`GuidePrimitive.Face` polygons for the existing guide painter. The generated
file is excluded from coverage and file-size budgets; no Blender install is
required to build the app.

# Domain model

This document defines the objects Komix edits. It is intentionally more precise
than the architecture overview; the implementation should be able to compile
against these names.

The model is pure Kotlin. Android types, SQL rows, and archive JSON are adapters
around it. All coordinates are floats in points (pt). A point is one physical
PDF point (1/72 inch) unless a scene view says otherwise.

**Implementation status.** The current model implements `ComicProject`, `Book`,
`Story`, `ProjectSettings`, `ComicPage`, `Panel`, `PanelScene`, `SceneLayer`,
`InkStroke`, `ScaffoldBlock`, `ReferenceImageBlock`, and the colour/tone/lettering/camera-tour types,
with project-level undo. Fields and types marked *planned* below are the target
model for later milestones; they are not in the current schema until the
corresponding feature lands.

## Identity

Typed IDs prevent mixing pages, panels, layers, items, and assets:

```kotlin
@JvmInline value class ProjectId(val value: String)
@JvmInline value class BookId(val value: String)
@JvmInline value class StoryId(val value: String)
@JvmInline value class PageId(val value: String)
@JvmInline value class PanelId(val value: String)
@JvmInline value class LayerId(val value: String)
@JvmInline value class ItemId(val value: String)
@JvmInline value class AssetId(val value: String) // SHA-256 hex
@JvmInline value class TourId(val value: String)
@JvmInline value class PosePresetId(val value: String)
```

IDs are generated once and never reused. Archive import remaps IDs to local
IDs.

## Project

```kotlin
data class ProjectSettings(
    val defaultPageSpec: PageSpec = PageSpec.A4Portrait,
    val paletteArgb: List<Int> = emptyList(),
    val fontIds: List<String> = emptyList(),
    val customPoseIds: List<String> = emptyList(),
    val customPoses: List<CustomPose> = emptyList(),
    val cameraTour: CameraTour? = null
)

data class ComicProject(
    val id: ProjectId,
    val title: String,
    val pages: List<ComicPage>,
    val settings: ProjectSettings = ProjectSettings(),
    val books: List<Book> = emptyList()
)
```

A project owns pages in order and organizes them into one or more books. A
project with no explicit books normalizes to one default book with one story
containing every page; this keeps older project files opening cleanly. **Project data** — page setup defaults, palette,
imported fonts, shared pose presets, and anything needed to reproduce the comic
on another device — lives in the project database and `.komix` archive.

**App preferences** — last-used tool, guide visibility, editor chrome, and
default settings for new projects — live in DataStore and are not document
data. The last-used tool must not be serialized into a project.

Created/updated timestamps are database/archive metadata; they are not undoable
document fields.

## Book, story, and cover

```kotlin
data class Book(
    val id: BookId,
    val title: String,
    val coverPageId: PageId? = null,
    val stories: List<Story> = emptyList()
)

data class Story(
    val id: StoryId,
    val title: String,
    val pageIds: List<PageId> = emptyList()
)
```

A **book** (or issue) is the top-level publication object. It may designate one
page as its cover and contains one or more stories. A **story** is an ordered
subset of the project pages. Story page assignments are unique: a page belongs
to at most one story. The cover page must reference an existing page; it may be
outside the story page lists, which matches a cover being part of the
publication but not the narrative.

The book library creates books and supports renaming, duplication, reordering,
deletion, story/page editing, page-to-story moves, cover assignment, and
active-book archive export. A thumbnail navigator creates, duplicates, reorders,
and opens pages in the active story. Every structural mutation is one undoable
project command. Page-level panels remain independent scenes, so the hierarchy is
`Book → Story → Page → Panel → Scene`. Book duplication clones cover-only pages
too, and deleting a book removes only pages not retained by another book.

## Reference images

```kotlin
data class ReferenceImageBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val encodedImage: String,
    val mimeType: String,
    val opacity: Float = 0.35f,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
) : SceneItem
```

A reference image is immutable Base64-encoded source data in the portable project
codec. Android import is limited to 8 MiB and 40 megapixels; the renderer uses a
downsampled cache. Images live on non-exporting guide layers and have independent
opacity, bounds, rotation, and flip state. Move, uniform-resize, and rotate edits
share one undoable gesture path with scaffolds.

## Page

```kotlin
data class ComicPage(
    val id: PageId,
    val projectId: ProjectId,
    val position: Int,
    val spec: PageSpec,
    val background: PageBackground = PageBackground.Paper(),
    val panels: List<Panel> = emptyList(),
    val pageLayers: List<SceneLayer> = emptyList(),
    val notes: String = ""
    // planned: margins and bleedPt
)
```

```kotlin
data class PageSpec(val widthPt: Float, val heightPt: Float)

enum class PaperTexture { NONE, GRAIN, FIBER, CANVAS }

sealed interface PageBackground {
    data class Paper(
        val colorArgb: Int = 0xFFFFFFFF.toInt(),
        val texture: PaperTexture = PaperTexture.NONE,
        val grainStrength: Float = 0f
    ) : PageBackground
    data object Transparent : PageBackground
}
```

Presets: A4 portrait (595 × 842 pt), A4 landscape (842 × 595 pt), US Letter
(612 × 792 pt), **US comic trim** (477 × 733 pt, approximately 6.625 × 10.187
in), 16:10, 16:9, and custom. US Letter is not a comic trim size; the preset
name says what it is.

The document stores the trim page size. PDF export adds configurable page
margin and bleed around that trim box, with optional crop marks; screen/PNG
output uses the trim size.

Page invariants:

- `widthPt > 0`, `heightPt > 0`.
- Panel ids, z-indices, and reading-order values are unique within a page.
- Panels are inside the page plus bleed; content may extend beyond the trim but
  is clipped on export.
- Page layer ordering is stable; z values are unique within the page layer
  stack, and page items use page points.
- Zero panels is allowed (a text/illustration page).

## Panel

```kotlin
data class Panel(
    val id: PanelId,
    val frame: RectPt,                // page points
    val z: Int,
    val readingOrder: Int,
    val border: PanelBorder,
    val scene: PanelScene,
    val locked: Boolean = false
    // planned: title, clip shape, and panel timing metadata
)
```

```kotlin
data class RectPt(val x: Float, val y: Float, val width: Float, val height: Float)
```

`RectPt` invariants: all values finite, `width > 0`, `height > 0`. A zero-size
rect is not a valid document object; drafts may use a separate draft type.

`frame` is a rectangle in page points; v1 does not support rotated or
non-rectangular panel frames. The frame is the viewport. Content is clipped to
the frame, then the border is drawn around it.

Panel invariants:

- `z >= 0`; `readingOrder >= 0`.
- The frame lies inside the page plus bleed.
- A panel id is unique within the page.

```kotlin
data class PanelBorder(
    val style: BorderStyle = BorderStyle.LINE,
    val widthPt: Float = 2.5f,
    val colorArgb: Int = 0xFF111111.toInt(),
    val insetPt: Float = 0f
)

enum class BorderStyle { NONE, LINE, DOUBLE }
```

`ROUGH` and a hand-inked border are planned; they are not in the current schema.

Border invariants:

- `widthPt > 0` when style is not `NONE`.
- `insetPt >= 0`; inset shrinks the content clip and moves the border inward.
- Border is rendered above scene content and below page lettering.

Panel z and reading order are independent: a splash panel may sit behind a
foreground inset while still being read first.

## Panel scene

```kotlin
data class PanelScene(
    val background: SceneBackground,
    val view: SceneView,
    val layers: List<SceneLayer>
)

sealed interface SceneBackground {
    data object White : SceneBackground
    data class Solid(val colorArgb: Int) : SceneBackground
    data object Transparent : SceneBackground
    // planned: image/paper texture backgrounds
}

data class SceneView(
    val originXpt: Float = 0f,
    val originYpt: Float = 0f,
    val scale: Float = 1f
)
```

The scene is an independent mini-canvas. Scene content is stored in scene
points. The panel frame is the visible window:

```text
pagePoint = frame.topLeft + (scenePoint - view.origin) * view.scale
```

Scene invariants: all view values are finite and `view.scale > 0`; scene layer
z values are unique and contiguous after normalisation.

`view.scale > 0`. Moving a panel changes `frame` and moves the whole scene.
Resizing a panel changes `frame` and therefore the visible window; scene content
is not stretched. The scene view can be panned and zoomed to reframe content
inside a panel without moving the panel on the page. This is the per-panel
camera.

Scene background is drawn before layers. `White` is the default so each panel is
an opaque scene even when the page paper has a texture.

## Layers

```kotlin
data class SceneLayer(
    val id: LayerId,
    val name: String,
    val kind: LayerKind,
    val z: Int,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val exportable: Boolean = true,
    val items: List<SceneItem>
)

// planned: page-level layers for cross-panel lettering, textures, and stamps
data class PageLayer(
    val id: LayerId,
    val name: String,
    val z: Int,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val exportable: Boolean = true,
    val items: List<PageItem>
)

enum class LayerKind {
    GUIDES,
    SKETCH,
    COLOUR,
    TONE,
    INK,
    LETTERING
}

enum class LayerBlendMode { NORMAL, MULTIPLY, SCREEN }
```

Default scene layer stack, bottom to top:

1. `GUIDES` — scaffolds, construction templates; `exportable = false`.
2. `SKETCH` — blue-pencil/construction ink; `exportable = false` by default.
3. `COLOUR` — flat fills.
4. `TONE` — halftone/screentone fills.
5. `INK` — final line art.
6. `LETTERING` — panel dialogue and captions.

Planned page layer stack (0.1.x):

1. `OVERLAY` — page textures and stamps.
2. `LETTERING` — captions and SFX that cross panel borders.

Layer invariants:

- `z` is unique and contiguous within its scene or page after normalisation.
- `0 <= opacity <= 1`.
- A locked layer rejects item mutations but can still be selected and inspected.
- `exportable = false` excludes the layer from PDF/PNG/video unless an explicit
  `includeNonExportingLayers` option is set for a tutorial/process export.
- `GUIDES` layers are editor-only by default and are not part of the artwork.

## Items

Items are the smallest editable objects. Scene items live in a `SceneLayer`;
page items live in a `PageLayer`. Both carry an id, z within the layer, and
bounds for hit testing and thumbnails.

```kotlin
sealed interface SceneItem {
    val id: ItemId
    val z: Int
    val bounds: RectPt          // scene points
    val locked: Boolean
}

// planned for page-level lettering/overlays
sealed interface PageItem {
    val id: ItemId
    val z: Int
    val bounds: RectPt          // page points
    val locked: Boolean
}
```

**Ordering is authoritative; bounds are a validated cache.** A layer's items
are stored in explicit `z` order; the list order is not a second source of
truth. `bounds` is derived from the item's payload (stroke points + brush
radius, scaffold display list) when the item is created and after transforms.
Hit tests may use the cached bounds, but export and hit-test correctness must
not depend on a stale cache.

**Stroke payloads are immutable.** `StrokePayload` defensively copies the
`StrokeInputBatch` bytes, compares/hashes by content, and returns copies. An
immutable model must not contain a mutable `ByteArray`.

### Ink stroke

```kotlin
data class InkStroke(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val input: StrokePayload,   // immutable androidx.ink StrokeInputBatch bytes
    val brush: BrushSpec,
    val createdAt: Instant
) : SceneItem

data class BrushSpec(
    val colorArgb: Int = 0xFF1A1A1A.toInt(),
    val sizePt: Float = 2.5f,
    val epsilonPt: Float = 0.1f,
    val family: BrushFamilyId = BrushFamilyId.PRESSURE_PEN
)
```

```kotlin
class StrokePayload private constructor(private val bytes: ByteArray) {
    val size: Int
    fun toByteArray(): ByteArray = bytes.copyOf()
    override fun equals(other: Any?): Boolean
    override fun hashCode(): Int
    companion object { fun of(bytes: ByteArray): StrokePayload }
}
```

Ink is renderer-agnostic: the model does not interpret the stroke input. The
Android ink adapter decodes it into `androidx.ink.strokes.Stroke`. Scene ink is
in scene points; page ink is planned for page-level layers.

Ink invariants:

- `input` is non-empty and encodes at least one point.
- `sizePt > 0`, `0 < epsilonPt <= sizePt`.
- `bounds` encloses the stroke with the brush radius plus a small epsilon.
- Transforming a stroke rewrites its input points, not a wrapper transform, so
  export and hit testing stay simple.

### Image

```kotlin
data class ImageBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val assetId: AssetId,
    val xPt: Float,
    val yPt: Float,
    val widthPt: Float,
    val heightPt: Float,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1f,
    val isReference: Boolean = false
) : SceneItem, PageItem
```

Images cover imported artwork, reference photos, textures, and page
backgrounds. `isReference = true` marks a non-exporting reference image by
default. Content is content-addressed and decoded lazily.

### Scaffold

```kotlin
data class ScaffoldBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    val kind: ScaffoldKind,
    val transform: SceneTransform,
    val spec: ScaffoldSpec,
    val style: ScaffoldStyle,
    val locked: Boolean = true
) : SceneItem

enum class ScaffoldKind {
    HEAD_2D,
    FACE_GRID,
    BODY_PROPORTIONS,
    HAND_2D,
    FOOT_2D,
    MANNEQUIN_3D,
    PLANAR_HEAD_3D,
    PERSPECTIVE_GRID,
    CUSTOM_TEMPLATE
}

data class SceneTransform(
    val xPt: Float,
    val yPt: Float,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
    val flipY: Boolean = false
)

data class ScaffoldStyle(
    val colorArgb: Int = 0xFF4A78C2.toInt(),
    val opacity: Float = 0.55f,
    val lineWidthPt: Float = 1.2f,
    val showLabels: Boolean = false,
    val fillVolumes: Boolean = true,
    val xray: Boolean = false,
    val showCrossContours: Boolean = true,
    val showGroundGrid: Boolean = true
)
```

`ScaffoldSpec` is a versioned sealed interface; see
[scaffolding.md](scaffolding.md).

Scaffold invariants:

- Scaffolds live on a `GUIDES` layer by default.
- They are locked by default; only the construction tool can unlock and edit
  them.
- They participate in undo but never in ink lasso/eraser operations.
- They are excluded from export by default, independent of layer visibility.

### Colour fill and tone fill

```kotlin
data class ColorFill(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,     // mask rect in scene points
    override val locked: Boolean = false,
    val maskAssetId: AssetId,        // alpha mask at maskDpi
    val maskDpi: Int = 300,
    val colorArgb: Int,
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL,
    val expandPx: Float = 0f,
    val featherPx: Float = 0f
) : SceneItem

data class ToneFill(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,     // mask rect in scene points
    override val locked: Boolean = false,
    val maskAssetId: AssetId,
    val maskDpi: Int = 300,
    val tone: ToneSpec,
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL
) : SceneItem

data class ToneSpec(
    val kind: ToneKind,
    val foregroundArgb: Int,
    val backgroundArgb: Int? = null,
    val frequencyLpi: Float,       // lines per inch in page space
    val angleDegrees: Float,
    val dotGain: Float = 0f,       // -1..1; -1 small dots, +1 heavy dots
    val softness: Float = 0f,
    val minDotRatio: Float = 0.02f,
    val maxDotRatio: Float = 0.98f,
    val channel: ToneChannel = ToneChannel.KEY,
    val gradient: ToneGradient? = null
)

enum class ToneKind { DOTS, LINES, CROSSHATCH, NOISE, SOLID }

/** Print-channel metadata for a later CMYK separation pass. */
enum class ToneChannel { KEY, CYAN, MAGENTA, YELLOW, COMPOSITE }

data class ToneGradient(
    val start: Float,
    val end: Float,
    val angleDegrees: Float,
    val radial: Boolean = false
)

enum class FillBlendMode { NORMAL, MULTIPLY, SCREEN }
```

Colour and tone fills are stored as mask assets plus parameters, not baked
pixels. The mask is generated at a working colour DPI (default 300) and is
referenced by hash. Tone patterns are generated at render/export time in page
space; see [color-and-halftone.md](color-and-halftone.md).

### Bubble

```kotlin
data class BubbleBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val shape: BubbleShape,
    val tail: BubbleTail?,
    val text: BubbleText,
    val style: BubbleStyle,
    val scope: BubbleScope,
    val rotationDegrees: Float = 0f
) : SceneItem, PageItem

// planned; lettering is implemented in 0.4.0
enum class BubbleScope { PANEL, PAGE }

sealed interface BubbleShape {
    data class Ellipse(val insetPt: Float = 8f) : BubbleShape
    data class RoundedRect(val cornerRadiusPt: Float, val insetPt: Float = 8f) : BubbleShape
    data class Cloud(val lobes: Int, val insetPt: Float) : BubbleShape
    data class Burst(val points: Int, val innerRadiusRatio: Float, val insetPt: Float) : BubbleShape
    data class Caption(val insetPt: Float) : BubbleShape
    data class Whisper(val insetPt: Float) : BubbleShape
}

data class BubbleTail(
    val anchorXpt: Float,          // scene or page points
    val anchorYpt: Float,
    val baseWidthPt: Float,
    val curve: Float = 0f,          // 0 = straight; positive/negative bends
    val style: TailStyle = TailStyle.TRIANGLE
)

enum class TailStyle { TRIANGLE, CURVED, CLOUD_CHAIN }

data class BubbleText(
    val runs: List<TextRun>,
    val fontId: String,
    val sizePt: Float,
    val lineHeight: Float = 1.15f,
    val alignment: TextAlignment = TextAlignment.CENTER,
    val autoFit: Boolean = true,
    val uppercase: Boolean = false,
    val letterSpacing: Float = 0f
)

data class TextRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val colorArgb: Int? = null
)

enum class TextAlignment { LEFT, CENTER, RIGHT }

data class BubbleStyle(
    val fillArgb: Int = 0xFFFFFFFF.toInt(),
    val outlineArgb: Int = 0xFF111111.toInt(),
    val outlineWidthPt: Float = 2f,
    val textColorArgb: Int = 0xFF111111.toInt(),
    val shadow: BubbleShadow? = null,
    val dashedOutline: Boolean = false
)

data class BubbleShadow(
    val offsetXpt: Float,
    val offsetYpt: Float,
    val blurPt: Float,
    val colorArgb: Int
)
```

A `BubbleScope.PANEL` bubble is clipped to its panel and lives on a panel
lettering layer. A `BubbleScope.PAGE` bubble lives on a page layer and may cross
gutters. The stored text is the source of truth; export may generate outlines.

### Page-level items

A page layer can hold `InkStroke`, `ImageBlock`, or `BubbleBlock` with
`BubbleScope.PAGE`. It can also hold a `PageTextBlock` for free captions/SFX:

```kotlin
data class PageTextBlock(
    override val id: ItemId,
    override val z: Int,
    override val bounds: RectPt,
    override val locked: Boolean = false,
    val text: BubbleText,
    val style: BubbleStyle,
    val rotationDegrees: Float = 0f
) : PageItem
```

Free page text is a convenience for SFX and titles. If it becomes complex, it
can be promoted to a bubble object.

## Camera tour

```kotlin
data class CameraTour(
    val id: TourId,
    val projectId: ProjectId,
    val name: String,
    val shots: List<CameraShot>,
    val output: VideoOutput = VideoOutput()
)

data class VideoOutput(
    val widthPx: Int = 1920,
    val heightPx: Int = 1080,
    val fps: Int = 30,
    val bitrateKbps: Int = 10_000,
    val backgroundArgb: Int = 0xFFFFFFFF.toInt()
)

data class CameraShot(
    val pageId: PageId,
    val durationMs: Long,
    val keyframes: List<CameraKeyframe>,
    val easing: Easing = Easing.EASE_IN_OUT
)

data class CameraKeyframe(
    val atFraction: Float,          // 0..1 within the shot
    val rect: RectPt,               // page-space camera rectangle
    val easing: Easing = Easing.EASE_IN_OUT
)

enum class Easing { LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT, HOLD }
```

A shot targets one page. The camera rectangle is the part of the page shown in
the video frame. The output aspect ratio (16:9, 9:16, 1:1) maps the camera
rectangle to the frame with optional letterboxing. Cuts between shots are
immediate in v1. `HOLD` keeps the previous rectangle and is useful for beats.

Auto-tour: one shot per panel in page order, using the panel frame expanded by a
small margin, with a short hold and a slow push-in. The user can edit or replace
the generated tour.

## Commands and history

```kotlin
sealed interface PageEdit {
    val pageId: PageId
    fun apply(page: ComicPage): ComicPage
    fun inverse(): PageEdit
}

sealed interface ProjectEdit {
    val projectId: ProjectId
    fun apply(project: ComicProject): ComicProject
    fun inverse(): ProjectEdit
}

data class EditPage(
    override val projectId: ProjectId,
    val pageId: PageId,
    val edit: PageEdit
) : ProjectEdit

data class AddPage(
    override val projectId: ProjectId,
    val page: ComicPage,
    val index: Int
) : ProjectEdit

data class RemovePage(
    override val projectId: ProjectId,
    val page: ComicPage,
    val index: Int
) : ProjectEdit
```

Command rules:

- Every document mutation is a project-level `ProjectEdit`.
- Page content commands are `PageEdit`s nested inside `EditPage`; they remain
  page-scoped in their coordinates and validation, but share the project
  timeline.
- A gesture produces one command (or a composite) on pointer release.
- Composite operations use one undo entry.
- History is project-wide, bounded at 50 edits in the walking skeleton, and not
  persisted across app restarts.
- Selection, viewport, panel focus, tool, guide visibility, and other app
  preferences are UI state, not commands.
- Commands validate IDs and bounds; invalid commands fail before mutating. The
  page is immutable, so a failed command leaves the history untouched.
- The inverse captures everything needed to restore state (for example,
  `RemovePage` carries the removed page and its index).

## Persistence mapping

### Walking skeleton (current)

A versioned JSON store in `core:data` persists the whole project to
`filesDir/komix-project.json` through an atomic temp-write/rename. Ink bytes are
base64-encoded only in this JSON transport; the domain remains immutable and the
codec is tested with round-trip, schema, unknown-type, and corrupt-file cases.
This is a stepping stone, not the final storage architecture.

### Target storage (0.1.1+)

SQLite through SQLDelight is the source of truth. It stores normalised order and
searchable metadata, with CBOR payloads for kind-specific data:

- `project`, `project_settings`, `page`, `panel`, `layer`, `item`, `asset`,
  `camera_tour`, `camera_shot`, `pose_preset`, `page_thumbnail`.
- `panel` stores `frame`, `z`, `reading_order`, `border` payload, and
  `scene_view`.
- `layer` stores `scope` (scene/page), `owner_id` (panel/page), `kind`, `z`,
  and flags.
- `item` stores `kind`, `layer_id`, `z`, `bounds`, optional `asset_id`, and a
  versioned CBOR payload.
- Ink payloads are byte arrays, never base64 in the database.

The portable `.komix` archive writes JSON metadata and binary assets. Payloads
inside JSON are base64-encoded CBOR with a schema version. Import validates all
IDs, bounds, z-order, and asset references before committing one transaction.
Rotating local backups are a core feature: autosave protects against crashes;
backups protect against corruption, deletion, and device loss. A user-selected
SAF folder mirrors the same five-backup rotation. The editor reports save state
as saved, unsaved, saving, or failed.

SAF documents are named `komix-<timestamp>.komix.zip` because document providers
may append a MIME-derived `.zip`; rotation and restore accept both `.komix` and
`.komix.zip`.

`ProjectFileStore` writes through a synced temporary file and atomically renames
it. On load, a valid temporary file is promoted when the main file is missing or
corrupt; the corrupt main file is preserved with a `.corrupt-*` suffix. An
invalid temporary file is ignored.

## Serialization versions

Every persisted payload has a version:

```kotlin
@Serializable
data class ScaffoldPayloadV1(
    val version: Int = 1,
    val kind: ScaffoldKind,
    val transform: SceneTransform,
    val spec: ScaffoldSpec
)
```

Rules:

- Additive changes bump the minor payload version and keep old readers working.
- Breaking changes introduce a new payload type and a migration.
- The archive manifest records the document schema version.
- Migrations are tested with archived fixtures from every released version.

## Open model questions

- Non-rectangular panel frames: keep rectangles through 1.0, then evaluate
  polygon or mask frames.
- Scene view limits: should a panel camera be able to zoom outside the scene
  bounds, or is the scene unbounded? Current design treats the scene as
  unbounded.
- Page spreads: the model stores single pages; a spread view is a UI concern
  until print imposition needs a first-class spread.
- Reference layers: images have `isReference`, but a dedicated reference layer
  kind may be clearer once the UI exists.
- Font references: `fontId` points to a project font registry; embedding and
  missing-font substitution need a stable fallback policy.


## Page layout presets

`PageLayoutPreset` is a pure geometry helper over `PageSpec`:
`GRID_2X2`, `GRID_3X2`, `SPLASH`, and `TOP_SPLASH`, with configurable margin
and gutter in page points. Applying a preset replaces the page's panel list
through `ReplacePagePanels`, preserving undo and page-layer content.


## Selection transforms

Rotation is applied to the encoded AndroidX Ink input points about the
selection bounding-box centre, then the stroke bounds are recomputed from the
transformed points. A cross-panel move maps each point through
`source.sceneToPage` and `target.pageToScene`, so the ink keeps its page
position while the target panel's camera remaps its scene coordinates.


## Panel order and borders

`ComicPage` requires unique panel ids, z-indices, and reading orders. Reading
order controls swap the two adjacent values through `ReplacePagePanels`, which
keeps the whole page valid and undoable. Scene layers are appended with the
next z-index; their ids are generated independently of panel ids.


## Hand and foot scaffolds

`ScaffoldSpec.Hand` and `ScaffoldSpec.Foot` add canonical construction
variants with view enums and optional detail flags. They are persisted through
`ScaffoldDto` alongside the existing head, body, and mannequin variants.

`ScaffoldRenderCache` stores resolved display lists in a bounded LRU keyed by
`ScaffoldSpec` and `ScaffoldTransform`. A pose or transform change creates a new
key; unchanged guides reuse their geometry. `ScaffoldBlock.locked` gates both
joint handles and pose drags.


## SQLDelight document store

`SqlDelightProjectStore` owns the working document in a single
`project_document` row. The payload is the versioned `ProjectCodec` JSON,
written in one SQLite transaction. On startup the app reads SQLDelight first,
migrates a legacy JSON file when needed, and mirrors successful saves to the
legacy file for recovery. Backups, SAF copies, and `.komix` archives continue to
use the domain model and portable codec.

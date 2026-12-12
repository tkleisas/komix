# Lettering

Lettering is where a comic becomes readable. Komix treats bubbles, captions, and
sound effects as structured objects: editable text, an editable shape, and a
tail that can be dragged independently. The artist can also leave a bubble empty
and hand-letter it with ink.

## Goals

- Speech, thought, whisper, burst, and caption bubbles.
- Editable text with rich runs (bold/italic) and a font per bubble.
- Draggable tail with a base width and curve.
- Auto-fit text inside the bubble without clipping.
- Panel-scoped bubbles clipped to the panel, and page-scoped bubbles that can
  cross gutters.
- Export text with high fidelity in PNG/PDF/video.
- Work with bundled fonts and hand lettering.
- Keep lettering editable; never flatten it into ink unless the user asks.

## Non-goals

- A full desktop publishing engine.
- Arbitrary text-on-path, perspective text, or 3D type in v1.
- Automatic dialogue writing or translation.
- Speech balloons that dynamically reflow around artwork.
- Animated text in video (v1 is a static page camera).

## Object model

```kotlin
data class BubbleBlock(
    val id: ItemId,
    val layerId: LayerId,
    val z: Int,
    val bounds: RectPt,
    val locked: Boolean = false,
    val shape: BubbleShape,
    val tail: BubbleTail?,
    val text: BubbleText,
    val style: BubbleStyle,
    val scope: BubbleScope,
    val rotationDegrees: Float = 0f
) : SceneItem, PageItem

enum class BubbleScope { PANEL, PAGE }
```

A `PANEL` bubble lives on a panel lettering layer. Its coordinate space is the
panel scene, and it is clipped by the panel frame. A `PAGE` bubble lives on a
page layer and uses page points; it can cross gutters and overlap panel borders.
The same object kind is used for both; only the owner and coordinate space
differ.

### Shapes

```kotlin
sealed interface BubbleShape {
    data class Ellipse(val insetPt: Float = 8f) : BubbleShape
    data class RoundedRect(val cornerRadiusPt: Float = 12f, val insetPt: Float = 8f) : BubbleShape
    data class Cloud(val lobes: Int = 10, val insetPt: Float = 10f) : BubbleShape
    data class Burst(val points: Int = 14, val innerRadiusRatio: Float = 0.68f, val insetPt: Float = 10f) : BubbleShape
    data class Caption(val insetPt: Float = 8f) : BubbleShape
    data class Whisper(val insetPt: Float = 8f) : BubbleShape
}
```

- **Speech** — ellipse or rounded rectangle; the default.
- **Thought** — cloud outline with a chain of small circles for the tail.
- **Whisper** — dashed outline, lighter weight.
- **Shout/burst** — spiky outline; `points` and inner radius control the spike
  pattern.
- **Caption** — rectangular box, often page-level, with a solid or tinted fill.
- **Sound effect** — free text with a thick outline, optionally rotated. In v1
  this can be a caption/burst with no tail or a `PageTextBlock` with an outline
  style.

Shapes are generated as vector paths from parameters. The text layout uses an
inset derived from the shape so text does not touch the outline.

### Tail

```kotlin
data class BubbleTail(
    val anchorXpt: Float,          // scene or page points
    val anchorYpt: Float,
    val baseWidthPt: Float = 18f,
    val curve: Float = 0f,          // perpendicular bend at the midpoint
    val style: TailStyle = TailStyle.TRIANGLE
)

enum class TailStyle { TRIANGLE, CURVED, CLOUD_CHAIN }
```

- The tail base sits on the bubble outline, oriented toward the anchor.
- Dragging the anchor moves the tail tip; the base follows the closest point on
  the shape or the user can pin a base position.
- A single speech bubble has one tail. Multi-tail bubbles are a later feature.
- Thought bubbles use a chain of small circles instead of a triangle.

### Text

```kotlin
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
```

- Runs support bold, italic, and per-run colour. Underline/strikethrough are not
  needed for comics.
- Paragraph breaks are explicit newlines.
- Auto-fit reduces font size and line spacing until the text fits the shape
  inset, within a minimum readable size. If it still does not fit, the bubble
  grows (up to its bounds) rather than clipping.
- Manual size overrides auto-fit; a warning icon shows when text overflows.
- All-caps is a common comic convention; it is a style toggle, not a text
  rewrite. The stored text preserves the author's casing.

### Style

```kotlin
data class BubbleStyle(
    val fillArgb: Int = 0xFFFFFFFF.toInt(),
    val outlineArgb: Int = 0xFF111111.toInt(),
    val outlineWidthPt: Float = 2f,
    val textColorArgb: Int = 0xFF111111.toInt(),
    val shadow: BubbleShadow? = null,
    val dashedOutline: Boolean = false
)
```

## Scope and layering

Default placement:

- Dialogue inside a panel → `PANEL` scope on the panel's `LETTERING` layer.
- Caption or SFX that crosses a gutter → `PAGE` scope on a page lettering layer.

The UI shows the scope in the properties bar and allows switching, which
reparents the item and converts its bounds/coordinates. The conversion is a
command and is undoable.

Page-scoped lettering is drawn above panel borders. Panel-scoped lettering is
clipped by the panel frame and drawn above panel ink.

## Text layout and fonts

### Layout pipeline

1. Build a text layout with the chosen font, size, alignment, and width.
2. Compute the available inset polygon for the bubble shape.
3. Lay out lines; for ellipse/cloud/burst, measure each line against the shape
   width at that vertical position, not a single rectangle.
4. Auto-fit: binary-search font size until the text block fits the inset with a
   minimum margin.
5. Draw the shape, then the text, then the tail behind/over the shape as
   appropriate.
6. For export, optionally convert glyphs to paths.

Compose's text measurement can be used in the editor; Android `StaticLayout` or
a shared text measurer is used by the export path. Both must use the same font,
size, and line-breaking rules. A golden test compares editor and export
lettering.

### Fonts

- Bundled fonts must have OFL or GPL-compatible licences.
- Fonts must cover Latin and Greek before 1.0. A comic lettering font with Greek
  coverage is preferred; otherwise pair a Latin display font with a Greek-capable
  body font.
- The font registry stores a stable `fontId`, display name, file hash, and
  licence notice.
- Missing font fallback: use the project's default font and show a warning; do
  not silently substitute a different width.
- User font import is a later feature; imported fonts are stored as project
  assets and included in the archive.
- Hand lettering does not need a font; an empty bubble is the container.

### Text as source vs paths

- The document stores text and style, never only outlines.
- PDF export embeds the font subset when possible; if the font cannot be
  embedded, the exporter converts glyphs to paths for fidelity.
- PNG/video always render text.
- Search, spell-check, and accessibility can use the stored text.

## Hand lettering

- Create an empty bubble (text runs empty).
- Draw with ink on the lettering or ink layer inside the bubble.
- The bubble shape and tail remain editable; the hand-lettered ink is separate.
- A "keep bubble, clear text" action is available.
- A future "convert text to ink" action would flatten outlines into an ink
  layer; it is not needed for v1.

## Rendering

- Draw order within a lettering layer is `z`: tails below shapes, shapes, text.
- A bubble is clipped to its panel frame when panel-scoped.
- Page-scoped bubbles are clipped to the page trim/bleed, not to panels.
- Selection shows the bubble bounds, tail anchor, and a rotation handle.
- Text editing uses a Compose text field in a dialog or inline editor; the
  canvas shows the live layout.
- A bubble can be rotated; text rotates with it.

## UX

### Bubble tool

- Tap to place a default speech bubble, or drag to set its initial size.
- A compact style bar: shape, tail, font, size, alignment, fill, outline.
- Drag the bubble to move; drag handles to resize; drag the tail anchor to
  point it at a speaker.
- Double-tap to edit text.
- Long-press for duplicate, scope conversion, layer move, delete.

### Text editing

- Full-screen or floating editor with the live bubble preview.
- Rich-run controls for bold/italic/colour.
- Auto-fit on by default; a size lock for precise lettering.
- Keyboard-aware layout in landscape and portrait; no Android keyboard overlap
  with the bubble.
- Undo is per text-edit session, not per keystroke.

### Lettering presets

- Speech, thought, whisper, burst, caption, SFX.
- Presets set shape, tail style, font, size, line height, and fill/outline.
- A project can save custom presets later.

## Data and archive

- Bubble payloads are versioned CBOR, like other items.
- Text is stored as runs; shape and tail parameters are stored, not paths.
- Fonts referenced by `fontId`; project archives include imported fonts, while
  bundled fonts are resolved by id and version.
- Archive import validates tail anchors, shape parameters, font ids, and text
  run lengths. Unknown fonts fall back with a warning.
- Deleting a bubble is undoable; its text is not flattened.

## Testing

Unit tests:

- bubble path generation for every shape and parameter range,
- tail base placement and anchor clamping,
- text measurement and auto-fit for typical dialogue,
- scope conversion and coordinate mapping,
- payload serialization and font fallback.

Golden images:

- each shape with short and long text,
- two-line and three-line dialogue,
- tail touching a character position,
- page-scoped caption crossing a gutter,
- burst/shout with outline,
- Greek and mixed Latin/Greek text,
- PDF/PNG/video parity.

Instrumented tests:

- place, resize, rotate, and move a bubble,
- drag the tail anchor,
- edit text and toggle bold/italic,
- switch panel/page scope,
- empty bubble + hand-lettered ink,
- undo/redo of text, shape, and scope changes.

## Phasing

### 0.4.0

- Speech (ellipse/rounded rect), thought (cloud), caption, burst, whisper.
- Tails: triangle and curved; thought chain.
- Rich text, auto-fit, bundled Latin font; Greek coverage before 1.0.
- Panel and page scopes.
- PDF/PNG/video parity.
- Empty bubbles for hand lettering.

### 0.6.0 / 1.x

- More fonts, user font import, font subsetting/outlines in PDF.
- Multi-tail bubbles, perspective text, text-on-path.
- Lettering presets per project.
- Conversion of text to ink outlines.
- Accessibility text extraction and alt text for panels.

## Open questions

- Which bundled fonts? A Latin comic font with Greek coverage is preferred; if
  none is suitable, pair two fonts and document the pairing.
- Should a bubble tail be able to attach to a specific ink item or character
  position that follows transforms? v1 uses a fixed anchor point, which is
  simpler and sufficient.
- Do page-scoped bubbles need automatic clipping to the trim/bleed? Yes; the
  export renderer clips to trim, the editor shows bleed.
- Is inline text editing on the canvas required, or is a dialog acceptable? v1
  can use a live-preview dialog; inline editing is a later polish item.

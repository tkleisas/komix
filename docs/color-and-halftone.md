# Colour and halftone

Komix should look like a comic, not like a paint program with a halftone filter.
That means flat colour under black line art, deliberate limited palettes, and
halftone/screentone that behaves like print: consistent dot frequency and angle
across the page, not a texture that swims with zoom.

## Goals

- Flat colour fills that sit under the line art and stay editable.
- Halftone/screentone fills for shading, tone, and texture.
- A limited palette workflow: swatches, reuse, eyedropper.
- Print-oriented output at 300 dpi default and 600 dpi optional.
- Line art remains vector; only colour/tone masks are raster.
- Stable halftone in PNG, PDF, and video output.
- No effect on wet-ink latency.

## Non-goals

- Painterly, textured, or watercolour rendering.
- Automatic colouring or AI flatting.
- Full CMYK prepress and ICC proofing in the first release.
- A node-based compositor.
- 3D lighting baked into artwork.

## Layer model

Colour and tone live on layered, ordered fills:

```text
scene layers (bottom → top)
  guides      (non-exporting)
  sketch      (non-exporting by default)
  colour      flat fills
  tone        halftone/screentone fills
  ink         final line art
  lettering   dialogue/captions
```

Users can add multiple colour or tone layers, reorder them, set opacity and
blend mode (`NORMAL`, `MULTIPLY`, `SCREEN`), lock them, and hide them. The
default order puts black ink over colour. A coloured-line-art workflow can set
the ink layer to multiply or place it below a colour layer manually.

Each panel scene has its own layer stack. Page-level layers are for lettering,
textures, and page furniture, not for panel flats. A page background (paper
colour/texture) is drawn below everything.

## Fills and masks

A fill is a mask plus parameters. The mask defines **where**; the parameters
define **what**.

### Mask sources

1. **Bucket fill** — tap a closed area of the active ink layer. The ink layer
   (and optionally other ink layers) is rasterised at a working colour DPI, then
   flood-filled from the tap point with a tolerance. Holes and gaps are closed
   with a configurable radius. The result is a binary/alpha mask.
2. **Lasso fill** — draw a closed lasso in scene coordinates; the mask is
   rasterised from the vector path at the same working DPI. Useful for manual
   flats and areas the bucket cannot resolve.
3. **Panel fill** — fill the whole panel rect, clipped by the panel.
4. **Imported mask** — an alpha PNG from a future import workflow.

The ink itself is never rasterised into the document. The rasterisation is a
temporary working step that produces a mask asset.

### Working resolution

- Default: 300 dpi relative to the page.
- Optional: 600 dpi for print.
- A4 at 300 dpi is 2480 × 3508 px (8.7 MP); at 600 dpi it is 4960 × 7016 px
  (34.8 MP).
- Masks are stored as compressed 8-bit alpha PNGs, content-addressed by SHA-256.
- A panel-scoped mask covers the panel's visible scene region by default; the
  mask record stores its bounds, resolution, and DPI so it can be mapped back
  exactly.
- Masks are lazy-loaded and evictable. Export streams one page/panel at a
  time.

A mask is resolution-dependent. For 600 dpi output, a 300 dpi mask is upscaled
with a smooth edge; the app warns when a mask is below the export DPI if the
user demands exact pixel quality. Most flats tolerate this; halftone edges are
regenerated at export resolution.

### Fill record

```kotlin
data class ColorFill(
    val id: ItemId,
    val layerId: LayerId,
    val z: Int,
    val bounds: RectPt,             // mask rect in scene points
    val maskAssetId: AssetId,
    val maskDpi: Int = 300,
    val colorArgb: Int,
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL,
    val expandPx: Float = 0f,
    val featherPx: Float = 0f
)

data class ToneFill(
    val id: ItemId,
    val layerId: LayerId,
    val z: Int,
    val bounds: RectPt,             // mask rect in scene points
    val maskAssetId: AssetId,
    val maskDpi: Int = 300,
    val tone: ToneSpec,
    val opacity: Float = 1f,
    val blendMode: FillBlendMode = FillBlendMode.NORMAL
)
```

## Flat colour

- ARGB colour with opacity.
- Palette: project palette + recent colours + optional standard comic palette.
- Eyedropper samples the composited page or the active layer.
- Expand/contract and feather the mask edge to avoid white halos against ink.
- Replace colour on all fills using a swatch (palette link) in a later version.
- Colour is clipped to the panel scene and to the panel frame.

The default line art is black, so normal compositing is enough. If line art is
coloured, the ink layer can use `MULTIPLY`.

## Halftone and screentone

Halftone is a procedural tone applied through a mask, not a bitmap texture.

### Tone kinds

- **DOTS** — classic AM dot screen; variable dot size for coverage.
- **LINES** — parallel line screen; line width for coverage.
- **CROSSHATCH** — two line screens at different angles.
- **NOISE** — stochastic/FM grain for texture; lower priority.
- **SOLID** — flat tone with optional grain (useful for manga blacks).

### Tone parameters

```kotlin
data class ToneSpec(
    val kind: ToneKind,
    val foregroundArgb: Int,
    val backgroundArgb: Int? = null,
    val frequencyLpi: Float = 60f,
    val angleDegrees: Float = 45f,
    val dotGain: Float = 0f,
    val softness: Float = 0f,
    val minDotRatio: Float = 0.02f,
    val maxDotRatio: Float = 0.98f,
    val gradient: ToneGradient? = null
)
```

- `frequencyLpi` is lines per inch in **page space**.
- `angleDegrees` is the screen angle in page space.
- `dotGain` shifts the dot radius for a heavier/lighter print feel.
- `softness` antialiases the dot edge; 0 is a hard print dot.
- `gradient` varies coverage along a linear or radial axis, producing a
  gradient tone without a separate gradient fill.
- Background is transparent by default so colour underneath shows through.

### Pattern mathematics

For an AM dot screen:

1. Rotate page-space coordinates by `-angle`.
2. Scale by `frequencyLpi / 72` to convert page points to screen cells.
3. Compute the cell-local position and the spot function.
4. Convert coverage (0..1) to dot radius using the round-dot area relation
   `r = cellHalf * sqrt(4 * coverage / pi)`, clamped by min/max dot ratio and
   adjusted by dot gain. Spot functions (square, elliptical) use their own
   coverage-to-shape mapping.
5. Fill the dot, with an optional small antialias band.

For line screens, the coverage controls line width; for crosshatch, combine two
rotated line screens. A threshold/spot function can be swapped later for
round/square/elliptical dots, but round dots are the default.

Coverage source:

- flat tone value (black/white/grey or a colour),
- gradient across the fill,
- optionally luminance of an imported image (future).

### Print angle conventions

Classic CMYK screen angles are useful even in RGB:

- black/key: 45° (or 75° for some workflows)
- cyan: 15°
- magenta: 75°
- yellow: 0°

Komix v1 exposes one tone colour and one angle. The data model includes channel
metadata so a later CMYK export can assign per-channel angles without changing
the document. Presets: black 45°, black 75°, colour 15°/75°/0°.

### Pattern space and stability

Tone patterns are defined in page space, not scene pixels:

- Across panels, dots have the same physical size and angle.
- When the page zooms, dots stay pinned to the page, not the screen.
- In video, the pattern is generated at the output resolution; a temporal
  supersample and a minimum dot size prevent shimmering.
- When a panel scene is scaled, the tone does not scale with the artwork; it is
  a print screen applied to the final page. This is intentional for print
  authenticity.

If a user wants the tone to scale with the art (for a stylized digital look),
that is a separate "texture" fill mode, not the default halftone.

### Masks and edges

- Tone fills use the same mask assets as colour fills.
- Edges can expand/contract and feather just like colour.
- For ink-adjacent halftone, a small choke (negative expand) prevents the tone
  from peeking past a black line.
- A "screen under black" option multiplies the tone by the ink mask, ensuring
  the dots never lighten the line art.

## Print and screen output

### v1: RGB, print-oriented

- PDF pages use the physical `PageSpec` size in points.
- Line art and lettering stay vector.
- Colour and tone are rasterised at the export DPI: 300 default, 600 optional.
- Page margin, bleed, and crop marks are configurable in the PDF print dialog.
- PDFs are RGB. Print shops generally accept high-resolution RGB with a clear
  profile; the app documents the working space (sRGB).
- PNG export uses the same composited raster at the requested pixel size.

### CMYK/ICC

**Decision (0.7.0):** Komix ships RGB, print-oriented PDF/PNG at 300 dpi default
and 600 dpi on request, with the sRGB working space documented for print shops.
True CMYK separation is deferred until after 1.0 because Android `PdfDocument`
is RGB-oriented and no GPL-compatible CMYK PDF stack is bundled yet. The tone
channel metadata remains in the model so a later separation pass does not
change documents.

- True CMYK separation requires a PDF library or a custom PDF writer with ICC
  colour management. Android's `PdfDocument` is RGB-oriented.
- The data model carries tone channel metadata and a working profile id so a
  later exporter can separate without changing documents.
- The 0.7 milestone decides between:
  1. implementing CMYK PDF from scratch/with a GPL-compatible library,
  2. exporting per-channel TIFF/PNG plus a print guide,
  3. documenting RGB print with a trusted print shop.
- Until that decision, the product does not claim PDF/X or CMYK compliance.

### Video

- Tone is rendered at the output resolution; no visible dot crawl.
- Halftone frequency is converted from page LPI to output pixels using the
  camera scale; dots remain page-anchored.
- Video uses the same compositor, with `forExport = true` and no guides.

## Rendering and caching

- `:color` owns the model, palette, and tone specification (pure Kotlin).
- `:render` implements mask rendering and pattern generation with Android
  Canvas/Shader/Bitmap.
- A colour fill is drawn as an alpha-masked solid rect/path.
- A tone fill draws a generated tile or procedural shader clipped by the mask.
- Caches:
  - mask bitmap cache keyed by asset id and decode size,
  - tone pattern cache keyed by `ToneSpec` and render scale,
  - composited panel cache keyed by layer/content signature.
- During a colour pick or slider drag, only the affected panel cache is
  invalidated. Wet ink stays above the cache and is never part of it.
- Export bypasses screen caches and renders at target resolution, panel by
  panel.

### Performance budgets

- Bucket fill on an A4 panel at 300 dpi: under 300 ms on the target tablet.
- Tone pattern generation for an A4 page at 300 dpi: under 500 ms.
- Memory: masks and patterns are evictable; a page export holds at most one
  page-sized composite plus one mask at a time.
- Editing a fill must not rebuild the wet-ink surface or block the pen.

## UX

### Fill tool

- Tap a region with the fill tool; it fills the active colour layer.
- Tolerance, gap-close radius, expand/contract, and feather in a compact bar.
- "Fill all panels" option for repeated colours.
- Tap an existing fill to edit its colour, tone, or mask.
- Long-press a swatch to replace a colour across the page (later).

### Tone tool

- Same mask workflow as fill; choose DOTS/LINES/CROSSHATCH/SOLID.
- Preset gallery: manga dots, newsprint, comic shadow, line tone.
- Frequency/angle/dot gain sliders with a live preview.
- Gradient tone handle on the fill bounds.
- "Apply to selection" and "apply to panel" shortcuts.

### Palette

- Project palette with named swatches.
- Recent colours.
- Eyedropper from the page or a reference image.
- Optional limited palette warning: when a page exceeds N colours, show a
  gentle indicator, not a block.

### Layer panel

- Colour and tone layers with a thumbnail of their mask coverage.
- Visibility, lock, opacity, blend mode, reorder.
- "Solo" a layer for checking flats.
- Non-exporting sketch/guides are visibly marked.

## Data and archive

- `ColorFill` and `ToneFill` are scene items on `COLOUR`/`TONE` layers.
- Masks are content-addressed alpha PNG assets, stored once, deduplicated.
- The fill payload stores its bounds, mask DPI, and mask hash; the archive
  includes the mask asset and payload.
- Export at a different DPI references the same mask; no document mutation.
- Deleting a fill and garbage-collecting an unreferenced mask is a transactional
  asset cleanup, like image assets.

## Testing

Unit tests:

- dot/line screen geometry at several angles and frequencies,
- coverage-to-radius math and clamps,
- gradient tone interpolation,
- mask rect ↔ page/scene mapping,
- palette and payload serialization.

Golden images:

- flat fill under ink with no white halo,
- dot tone at 15°/45°/75°,
- line and crosshatch tones,
- gradient tone,
- tone at 300 vs 600 dpi,
- export with colour/tone and guides hidden,
- video frame parity for a tone-heavy page.

Instrumented tests:

- bucket fill on a closed region,
- fill-gap tolerance,
- lasso fill,
- editing a fill colour and tone,
- layer reorder/visibility affecting output,
- undo/redo of fills,
- export at 300 and 600 dpi with memory checks.

## Phasing

### 0.3.0

- Colour layers, flat fills, bucket/lasso/panel masks.
- Palette, eyedropper, expand/feather.
- Dot/line/crosshatch/solid tone with angle/frequency/dot gain, flat and
  gradient.
- 300 dpi masks, 300/600 dpi export, PNG/PDF parity.
- Layer panel and persistence.

### 0.7.0 / 1.x

- 600 dpi mask workflow and print presets.
- CMYK/ICC decision and implementation or documented RGB print.
- Reference-image tone sampling (luminance-driven halftone).
- Palette linking and page-wide colour replace.
- Paper texture and grain overlays.
- More screentone presets and custom tone brushes.

## Open questions

- Is CMYK output a 1.0 requirement, or is 300–600 dpi RGB PDF acceptable for the
  target print workflow?
- Should halftone patterns be page-space (print-authentic, current plan) or
  optionally scene-space (scales with the art)? A scene-space mode can be a
  later texture feature.
- Do users need a raster colour brush for painterly shadows, or are flat fills
  plus halftone enough? The plan assumes flat + tone.
- How many colours should a default comic palette expose? A limited palette is
  useful, but the app should not enforce it.
- Mask editing (paint into/out of a fill) is not in v1; bucket/lasso refill is
  the correction path. Decide whether mask painting is needed before 1.0.

# 0004 — Colour and halftone

- **Status:** Accepted for 0.x; CMYK decision deferred to 0.7
- **Date:** 2026-12-12

## Context

Comic colour is usually flat colour under black line art, with halftone or
screentone for shading and texture. Line art should stay vector. Halftone should
look like a print screen: consistent dot frequency and angle across the page,
not a texture that scales with the artwork.

Bucket-filling vector line art requires knowing closed regions. The ink model
stores strokes, not a planar region graph, so vector region detection is hard and
fragile. A raster mask at print resolution is a pragmatic alternative.

Print output raises CMYK and ICC questions. Android's `PdfDocument` is
RGB-oriented; true CMYK separation needs a different PDF path.

## Decision

- Colour and tone are fills on layers beneath the ink.
- A fill is a **mask asset + parameters**, not baked pixels.
- Mask sources:
  - bucket fill from a rasterised ink layer at a working colour DPI (300
    default, 600 optional),
  - lasso fill,
  - panel fill,
  - imported mask later.
- Masks are compressed alpha PNGs, content-addressed and deduplicated.
- Flat colour is ARGB with opacity, blend mode, expand, and feather.
- Halftone is procedural: dots, lines, crosshatch, solid, optionally gradient.
  Parameters include frequency (LPI), angle, dot gain, softness, and colour.
- Halftone patterns are generated in **page space** at render/export time, so
  they stay consistent across panels and outputs. A scene-space texture mode is
  a later, separate feature.
- Line art remains vector. PDF/PNG/video rasterise masks and tones at the output
  DPI; the line art is drawn through the shared vector painter.
- 0.x targets 300 dpi default, 600 dpi optional, RGB PDF/PNG with physical page
  sizes. CMYK/ICC is decided in 0.7 and is not claimed before then.
- Tone channel metadata is stored so a later CMYK exporter can assign per-channel
  angles without changing documents.

## Consequences

- Bucket fill is practical and fast, and the line art is never rasterised into
  the document.
- Masks are resolution-dependent; 600 dpi output from a 300 dpi mask may be
  soft. The app warns and allows a re-fill at higher DPI.
- Memory and storage grow with masks; lazy loading, eviction, and page-streamed
  export are required.
- Halftone is print-authentic by default; users who want texture that scales
  with art need a separate mode.
- RGB print output is simpler and widely accepted, but not a full prepress
  workflow.

## Alternatives considered

- **Vector region detection for bucket fill.** Rejected for v1: fragile with
  open strokes, intersection gaps, and hand-drawn line art, and expensive to
  make reliable.
- **Full raster paint layers.** Rejected: loses vector line art and editability.
- **Shader-only tones with no mask assets.** Rejected: masks are needed for
  arbitrary fill regions and export parity.
- **CMYK from day one.** Deferred: significant PDF/ICC work; the user confirmed
  print quality is a goal, but the first releases can target high-resolution RGB
  with a documented workflow.

## References

- [Colour and halftone](../color-and-halftone.md)
- [Domain model](../domain-model.md)
- [Architecture](../architecture.md)

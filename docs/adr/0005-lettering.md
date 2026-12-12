# 0005 — Lettering as structured bubbles

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

Comic lettering includes speech, thought, whisper, shout, captions, and sound
effects. Bubbles need tails that point at a speaker, text that fits inside a
shape, and page-level elements that cross panel gutters. Flattening text into ink
would make editing and typographic consistency impossible; treating lettering as
plain text outside shapes would lose the comic-specific geometry.

## Decision

- Lettering is a first-class `BubbleBlock` object with:
  - shape parameters (ellipse, rounded rect, cloud, burst, caption, whisper),
  - an optional tail with anchor, base width, curve, and style,
  - rich text runs, font, size, line height, alignment, auto-fit, and style.
- Bubbles have a scope:
  - `PANEL`: lives in a panel scene, clipped to the panel frame;
  - `PAGE`: lives on a page layer, uses page points, can cross gutters.
- Text is the source of truth. Export may embed fonts or convert glyphs to
  paths, but the document never stores only outlines.
- Shape and tail are generated vector paths; they are persisted as parameters,
  not baked paths.
- Fonts are bundled with OFL/GPL-compatible licences and resolved by stable
  `fontId`. Latin and Greek coverage are required before 1.0.
- Hand lettering is supported by an empty bubble; the ink is separate and the
  bubble remains editable.
- PDF/PNG/video use the same lettering renderer as the editor; a parity test
  covers text layout and tail geometry.

## Consequences

- Lettering stays editable, searchable, and consistent.
- The app needs a text layout engine that can fit text to non-rectangular shapes
  and match editor/export results.
- Font licensing, bundling, and missing-font fallback become product concerns.
- Panel/page scope adds a coordinate conversion and a UI affordance, but covers
  both dialogue and cross-gutter captions.
- Text-to-outline export is optional and lossless for rendering, but not for
  editing.

## Alternatives considered

- **Flatten lettering to ink.** Rejected: no editing, no font consistency, no
  search.
- **Plain text boxes with no tails/shapes.** Rejected: not comic lettering.
- **External lettering tool.** Rejected: the product promise is an integrated
  local studio.
- **Page-only bubbles.** Rejected: dialogue should clip to panels; captions need
  page scope.

## References

- [Lettering](../lettering.md)
- [Domain model](../domain-model.md)
- [Architecture](../architecture.md)

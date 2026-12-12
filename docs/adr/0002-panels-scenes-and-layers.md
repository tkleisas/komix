# 0002 — Panels as independent scenes

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

A comic page is not one continuous drawing. Each panel usually shows a different
scene, with its own camera, composition, and content. Some panels are close-ups;
some are wide establishing shots; some are collages or overlays. The same page
also needs captions and sound effects that may cross gutters.

The first design question was whether panel content should live in page space
and be clipped by panel frames, or in a panel-local space owned by the panel.

## Decision

A panel owns a scene:

- `Panel` = page-space frame + border + reading order + `PanelScene`.
- `PanelScene` = its own coordinate space, background, viewport (`SceneView`),
  and ordered layers.
- Scene content (ink, images, scaffolds, colour/tone, lettering) is stored in
  scene points, not page points.
- The panel frame is the viewport into the scene. Moving a panel moves its whole
  scene. Resizing a panel changes the visible window; it never stretches scene
  content. The scene view can pan/zoom to reframe the content inside the frame.
- Each scene has its own layer stack: guides, sketch, colour, tone, ink,
  lettering.
- Page-level layers hold captions, sound effects, textures, and other items that
  must cross panel borders. Page-level items use page points.
- Panel borders are derived from the panel style and drawn above scene content,
  below page lettering.

## Consequences

- Panels are genuinely independent; drawing in one cannot affect another.
- Moving/rearranging a page carries each panel's artwork with its frame.
- Resizing a frame is non-destructive: content is revealed or cropped, not
  distorted. A "fit scene" action can recenter/scale the scene view.
- The renderer must support nested transforms and clipping: screen → page →
  panel → scene.
- Lettering has two scopes (panel/page), which is slightly more complex but
  matches real comic page composition.
- Camera video can target panel frames on the page; panel scenes stay static in
  v1.
- Page thumbnails render each panel scene clipped into its frame.

## Alternatives considered

- **Page-space art clipped by frames.** Simpler renderer and natural for
  "draw first, frame later", but panels are not independent: moving a frame
  reveals different art, rearranging a layout fights the content, and each panel
  cannot have its own viewport. Rejected as the primary model.
- **Container panels without a scene viewport.** Moving/resizing the panel
  distorts or scales content; no per-panel reframing. Rejected because comic
  panels are cameras.
- **Flat page layer stack with panel-targeted items.** Closer to page-space art
  and makes global colour layers easy, but per-panel layer order and independent
  scenes become awkward. Rejected; per-scene layers are clearer.

## References

- [Architecture](../architecture.md)
- [Domain model](../domain-model.md)
- [PLAN](../../PLAN.md)

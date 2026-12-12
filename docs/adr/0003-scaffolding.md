# 0003 — Construction scaffolding

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

The artist wants geometric construction under the drawing to help place faces
and anatomy correctly. Two broad options exist:

1. construction drawn as ordinary ink, then hidden/deleted before export;
2. a separate parametric overlay that is not part of the artwork.

Ordinary ink is flexible but loses parametric control, and a hidden ink layer is
still content that can be accidentally exported or flattened. A separate overlay
can be scaled, posed, and reused, but adds a renderer and an object model.

For faces and bodies, fixed 2D templates are simple but only work at the
authored angle. A 3D mannequin works at arbitrary angles but has a much higher
UX and rendering cost.

## Decision

- Scaffolding is a first-class guide layer (`GUIDES`), not ink and not a bitmap.
- Support two construction mechanisms:
  - `ScaffoldBlock` objects: 2D templates and a 3D mannequin;
  - construction ink on a `SKETCH` layer, exportable = false by default.
- Ship 2D templates first: Loomis head, face grid, body proportion chart.
- Add a 3D primitive mannequin in 0.2 with **preset poses, orbit camera, and
  proportion controls**. Direct joint posing is deferred to 0.6.
- Render the 3D mannequin as a deterministic **2D vector display list** in scene
  points using a custom pure-Kotlin projection/occlusion renderer, not a GL/3D
  engine.
- Keep scaffold rendering in a separate cache keyed by pose/camera/style; never
  rebuild the page or wet-ink cache while posing.
- Lock scaffolds by default; the construction tool explicitly unlocks them for
  editing.
- Exclude scaffolds from PNG/PDF/video by default. Allow an explicit
  "include construction" export for process/tutorial output.
- Provide a trace mode that dims UI/art and raises scaffold contrast.
- Store the scaffold as a versioned CBOR payload with rig version, pose,
  proportions, camera, transform, and style. No derived display lists are
  persisted.

## Consequences

- The artist can keep construction visible while drawing and hide it instantly
  for export, without deleting anything.
- The 3D renderer stays testable and deterministic; the same display list feeds
  the screen and export paths.
- Presets make the mannequin useful before direct posing exists.
- The guide layer needs its own selection, transform, locking, and undo rules,
  separate from ink.
- The 3D head/body can become arbitrarily complex; the plan limits v1 to
  primitive volumes and construction lines, with a planar head later.
- Scaffold quality depends on proportion conventions; the UI must expose
  adjustment rather than pretend one ideal exists.

## Alternatives considered

- **Ink-only construction.** Rejected as the only mechanism; it remains as the
  `SKETCH` layer for the artist's hand.
- **2D templates only.** Simpler, but fails the "any angle" anatomy goal.
- **3D engine (Filament/SceneView/OpenGL).** Rejected: compositing with ink,
  deterministic export, APK size, and the desired line-art aesthetic all favor a
  custom vector display list.
- **Full skinned character rig.** Rejected for v1: scope and UX cost far exceed
  the construction use case.
- **Bitmap reference images instead of geometry.** Useful as a separate
  reference feature, but does not provide adjustable geometric scaffolding.

## References

- [Scaffolding design](../scaffolding.md)
- [Domain model](../domain-model.md)
- [Architecture](../architecture.md)

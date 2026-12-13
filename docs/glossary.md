# Glossary

Terms are grouped by concept. Where a word has two meanings, both are listed.

## Publication

**Book / issue** — the top-level publication. It owns an optional cover and one
or more stories.

**Story** — an ordered subset of the project's pages inside a book.

**Cover** — the page a book designates as its cover; it may sit outside the
story page order.

## Page and layout

**Comic page** — one physical page: page size, background, margins, bleed,
page-level layers, and a set of panels.

**Panel** — a rectangular frame on a page plus its own scene, border, and reading
order. A panel is the comic's camera: it shows a scene.

**Panel frame** — the page-space rectangle of a panel. It is the visible window
into the scene and the shape that is clipped and bordered.

**Gutter** — the space between panels.

**Page template** — a preset layout (for example 2×2, 3×2, 1+2, splash) that
creates panel frames, margins, and gutters.

**Reading order** — the order in which panels are read; used by the auto camera
tour.

**Trim / bleed / safe area** — print and video boundaries. Trim is the final page
edge; bleed extends artwork past it for cutting; safe area keeps important
content away from edges in video.

**Splash page** — a page dominated by one large panel.

## Coordinates and views

**Page points (pt)** — physical page coordinates, 1/72 inch. A4 is 595 × 842 pt.

**Scene points (sp)** — a panel scene's own coordinate space. At the default
scene view, one scene point equals one page point.

**Output pixels** — the raster size of an export (PNG/PDF raster/video frame).
This is a render transform, never stored in the document.

**Screen pixels** — the Compose canvas coordinates. The editor viewport maps
screen to page points.

**Editor viewport** — the zoom/pan of the whole page in the editor. Not a panel
property.

**Scene view** — a panel's own pan/zoom into its scene. This is the per-panel
camera and is stored with the panel.

**Viewport** — in this project, usually the panel frame as a window into its
scene. "Editor viewport" is always qualified when the page zoom is meant.

## Layers and content

**Scene layer** — an ordered layer inside a panel scene: guides, sketch, colour,
tone, ink, lettering.

**Page layer** — an ordered layer on the page above panels, for captions, sound
effects, textures, and page furniture.

**Guides layer** — a non-exporting scene layer holding construction scaffolds.

**Sketch layer** — a non-exporting-by-default ink layer for blue-pencil and
construction drawing.

**Item** — the smallest editable object: ink stroke, image, scaffold, fill,
bubble, or page text.

**Ink** — vector strokes encoded as `StrokeInputBatch` plus brush metadata.

**Wet ink** — the stroke currently under the pen, rendered by the ink engine and
not yet persisted.

**Dry ink** — committed vector strokes rendered by the stroke renderer.

**Page cache** — a bitmap cache of committed page/scene content at the current
scale. Wet ink is always above it.

**Command** — a mutation with an inverse, used for undo/redo. Project commands
are top-level; page content commands are nested `EditPage` operations.

**Project history** — one document-wide undo timeline covering page content,
page layout, tours, and project settings. Not persisted across restarts.

**Project data** — palette, fonts, custom poses, page setup, and all content
needed to reproduce a comic on another device; stored in the project database
and `.komix` archive.

**App preferences** — last-used tool, guide visibility, editor chrome, and
defaults for new projects; stored in DataStore, not in the project archive.

**Backup** — a rotating local `.komix` copy in a user-chosen SAF directory,
separate from autosave; protects against corruption, deletion, and device loss.

**Trace mode** — an editor mode that dims chrome/art and raises scaffold contrast
while the artist inks over construction.

## Construction

**Scaffolding** — adjustable geometric construction under the artwork. Not ink,
not exported by default.

**Scaffold object** — a parametric guide: 2D template or 3D mannequin. Lives on a
guides layer.

**Construction ink** — the artist's own blue-pencil/gesture lines on a sketch
layer. Real ink with an export flag.

**2D template** — a data-driven vector construction drawing (Loomis head, face
grid, hand, body chart).

**Loomis head** — a classic head construction: cranium sphere, jaw wedge, and
landmark lines for brow, eyes, nose, mouth, and ears.

**Planar head** — a low-poly head whose planes (forehead, cheek, nose, jaw) are
shown as edges, inspired by the Asaro-style plane head tradition. The mesh must
be original to Komix.

**Mannequin** — a poseable 3D primitive figure used as a construction reference.

**Rig** — the joint/bone hierarchy of the mannequin.

**Pose** — local joint rotations relative to the rest pose.

**Bone** — a rigid segment between joints.

**Head unit** — a proportion measure equal to the height of the head; a heroic
figure is about 8 head units tall.

**Cross-contour** — an ellipse drawn around a volume (limb, torso) to show how it
turns in space.

**X-ray mode** — a scaffold render mode that skips opaque fills so hidden
construction lines remain visible.

**Ground grid** — a perspective grid at the mannequin's feet for grounding and
camera checking.

## Colour and tone

**Flat fill** — a solid colour region under the ink.

**Mask** — an alpha image defining where a fill applies. Stored as a
content-addressed asset.

**Halftone / screentone** — a pattern of dots or lines simulating tonal shading.

**AM screen** — amplitude-modulated halftone; dot size varies with tone. The
default.

**LPI** — lines per inch; the halftone frequency in page space.

**Screen angle** — the rotation of a halftone pattern. Classic CMYK angles are
black 45°, cyan 15°, magenta 75°, yellow 0°.

**Dot gain** — a print effect that makes dots heavier; exposed as a tone
parameter.

**Choke** — shrinking a fill slightly so it does not peek past black line art.

**CMYK/ICC** — print colour separation and colour management. Deferred to a 0.7
decision; 0.x targets high-resolution RGB PDF.

## Lettering

**Bubble** — a structured lettering object with a shape, optional tail, and rich
text.

**Tail** — the pointer from a bubble to its speaker; anchor, base width, curve.

**Panel scope** — a bubble inside a panel scene, clipped to the panel.

**Page scope** — a bubble on a page layer, able to cross gutters.

**Auto-fit** — reducing text size/spacing until it fits the bubble inset.

**Hand lettering** — ink drawn inside an empty bubble; the bubble stays editable.

## Video

**Camera tour** — a sequence of shots that moves a camera over pages.

**Shot** — a timed camera move on one page.

**Keyframe** — a camera rectangle at a fractional time within a shot.

**Camera rectangle** — the page-space region shown in the output frame.

**Hold** — a keyframe/easing mode that keeps the camera still.

**Cut** — an immediate change between shots/pages.

## Data

**`.komix` archive** — the portable ZIP format: manifest, page/scene JSON, and
content-addressed assets.

**Content-addressed asset** — a file named by the SHA-256 of its bytes, stored
once and referenced by hash.

**CBOR payload** — the versioned binary encoding for kind-specific item data.

**Golden test** — a rendering test compared against a checked-in reference image.

**Export parity** — the requirement that screen, PNG, PDF, and video render the
same document consistently.

**DCO** — Developer Certificate of Origin; the contribution sign-off used by the
project.

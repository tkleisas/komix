# Figure and face scaffolding

Scaffolding is the feature that makes Komix more than a drawing app. It gives
the artist adjustable geometric construction under the line art: Loomis heads,
face proportion grids, body landmarks, and a poseable mannequin. The scaffold is
a guide, not the artwork. It is locked while drawing, hidden on export by
default, and never flattened into the page.

This document is the design baseline. It deliberately separates the simple
2D templates that ship first from the 3D mannequin that makes arbitrary angles
possible.

## Goals

- Help the artist place facial features and body landmarks correctly before
  committing line art.
- Make construction adjustable, not a fixed stencil. Scale, rotate, flip, pose,
  and change proportions.
- Work at any camera angle for the 3D mannequin, so ¾ views and foreshortening
  are not guesswork.
- Stay beneath the ink and out of the export unless explicitly requested.
- Keep the scaffold vector and deterministic: the same pose and camera always
  produce the same drawing.
- Do not compromise ink latency.

## Non-goals

- Automatic drawing, style transfer, or turning a photo into line art.
- A medical or anatomical atlas. The mannequin is a construction aid, not a
  claim of anatomical truth.
- A full character rig with skinning, facial expressions, or animation.
- A smooth shaded 3D renderer. Komix wants construction lines, not a 3D game.
- Automatic pose extraction from an existing sketch. That is a possible future
  research feature, not a 1.0 promise.

## Two construction mechanisms

Komix supports both because artists use both.

### 1. Scaffold objects

Parametric vector guides on a `GUIDES` layer:

- 2D Loomis head, face grid, body proportion chart, hand/foot construction.
- 3D mannequin and planar head.
- Perspective grids.

Scaffold objects have their own model, interaction, and renderer. They are not
ink and do not participate in ink lasso/eraser operations.

### 2. Construction ink

A real ink layer marked `LayerKind.SKETCH` and `exportable = false` by default.
The artist draws gesture lines, underdrawing, and corrections in a non-photo-blue
or pencil colour. This is ordinary vector ink with an export flag; it uses the
same pen engine as final line art.

Both are hidden by the global construction toggle. The guide layer is for
geometric structure; the sketch layer is for the artist's hand.

## Scaffold types and scope

| Type | What it provides | Phase |
|---|---|---|
| `HEAD_2D` | Loomis head construction, front / ¾ / profile variants | 0.1 |
| `FACE_GRID` | Eye line, brow, nose base, mouth, ear line, five-eye widths, centerline | 0.1 |
| `BODY_PROPORTIONS` | Head-unit chart, shoulder/nipple/navel/crotch/knee landmarks | 0.1 |
| `HAND_2D` / `FOOT_2D` | Palm box, finger cylinders, knuckle arc, foot wedge | 0.2 |
| `MANNEQUIN_3D` | Poseable primitive figure with orbit camera and preset poses | 0.2 |
| `PLANAR_HEAD_3D` | Low-poly plane head for plane changes and lighting | 0.6 |
| `PERSPECTIVE_GRID` | 1/2/3-point horizon and floor grids | 0.2, improved in 0.6 |
| `CUSTOM_TEMPLATE` | User-authored or future downloadable 2D construction set | later |

All scaffold objects live in a panel scene by default. A perspective grid or a
page-level construction overlay may later be allowed on a page layer; v1 keeps
scaffolds scene-scoped to keep transforms and export rules simple.

## Placement and transforms

A scaffold has a `SceneTransform` in panel-scene coordinates:

```text
scenePoint = transform.position + rotate(scale * flip(scaffoldPoint))
```

- Placed scaffolds are centered in the current panel and scaled to a useful
  default height (for example, a figure at 55–70% of the panel height).
- The transform is independent of the 3D pose and camera. Moving the whole
  construction does not change the pose.
- The scaffold is clipped by the panel frame like any scene content.
- Moving the panel moves the scaffold with its scene. Resizing the panel changes
  the visible window, not the scaffold's scene coordinates.

## 2D template system

The 2D templates are data-driven vector drawings, not Android views.

### Primitives

```kotlin
sealed interface TemplatePrimitive {
    data class Line(val a: Pt, val b: Pt, val role: GuideRole) : TemplatePrimitive
    data class Polyline(val points: List<Pt>, val closed: Boolean, val role: GuideRole) : TemplatePrimitive
    data class Ellipse(val center: Pt, val radiusX: Float, val radiusY: Float, val rotationDegrees: Float, val role: GuideRole) : TemplatePrimitive
    data class Arc(val center: Pt, val radius: Float, val startDegrees: Float, val sweepDegrees: Float, val role: GuideRole) : TemplatePrimitive
    data class Cubic(val points: List<Pt>, val role: GuideRole) : TemplatePrimitive
    data class Crosshair(val center: Pt, val size: Float, val role: GuideRole) : TemplatePrimitive
    data class Label(val anchor: Pt, val text: String) : TemplatePrimitive
}

enum class GuideRole {
    SILHOUETTE,
    CONSTRUCTION,
    LANDMARK,
    MEASUREMENT
}
```

`GuideRole` selects line weight, dash pattern, and opacity in the renderer. A
template is authored in a canonical coordinate box (for example, 8 head units
tall) and normalized before placement.

```kotlin
data class Template2D(
    val id: String,
    val name: String,
    val category: TemplateCategory,
    val canonicalHeight: Float,
    val primitives: List<TemplatePrimitive>,
    val parameters: List<TemplateParameter>
)
```

Parameters can be continuous (jaw width, eye spacing, head height) or discrete
(view: front / ¾ / profile). Parameters change the generated primitives; the
user's transform stays fixed.

### Face grid

The face grid is a 2D overlay with:

- vertical centerline
- eye line at half the head height
- brow line
- nose base line
- mouth line
- ear top/bottom lines
- five eye-width columns
- jaw/chin outline
- optional hairline thirds

It is intended to sit over a drawn head, not only over a Loomis template. The
user can place it independently and adjust its height and tilt.

### Body proportion chart

A vertical chart in head units with horizontal landmark lines:

- crown, chin, shoulder line, nipple line, navel, crotch, mid-thigh, knee,
  ankle, sole
- shoulder width, hip width, arm span
- arm and leg joint markers
- optional side view and ¾ view

This is a reference chart, not a poseable figure. It is useful for checking a
drawing and for planning a page.

### Hands and feet

Hands and feet are the hardest small forms. The 2D templates provide:

- palm box with wrist and knuckle arcs
- thumb wedge
- finger cylinders/segments at rest, fist, pointing, and open poses
- foot wedge, ankle circle, heel, toe box, and arch line

These are authored as separate templates with a small pose set. A 3D hand is
out of scope for the first mannequin; hands remain 2D templates with reference
variants.

## 3D mannequin

The 3D mannequin is the answer to arbitrary angles. It is a rigid-segment figure
made of simple volumes, not a skinned character.

### Why a custom vector renderer

A real 3D engine (Filament, SceneView, OpenGL) would give smooth meshes, but it
would:

- complicate compositing with the ink surface,
- make deterministic PDF/PNG/video export harder,
- add APK size and GPU state,
- produce shaded 3D models instead of crisp construction lines.

Instead, `:scaffold` evaluates the rig and emits a **2D display list** in scene
points. `:render` draws that list with Android Canvas. The same list can be
rasterised into a PDF or a video frame. No GPU, no z-buffer, no scene graph
library.

```text
PoseSpec + Proportions + CameraSpec
              │
              ▼
       forward kinematics
              │
              ▼
    3D primitives + guide curves
              │
              ▼
    project / depth sort / silhouette
              │
              ▼
   2D display list (scene points)
              │
       ┌──────┴──────┐
       ▼             ▼
  Compose Canvas   export renderer
```

### Rig

A minimal humanoid rig with rigid segments:

```text
pelvis (root)
├── spineLower → spineUpper → chest
│   ├── neck → head
│   ├── clavicleL → shoulderL → elbowL → wristL → handL
│   └── clavicleR → shoulderR → elbowR → wristR → handR
├── hipL → kneeL → ankleL → footL
└── hipR → kneeR → ankleR → footR
```

Each bone has:

- a parent,
- a rest length or segment range,
- a local rotation (quaternion internally),
- a volume description (capsule, box, ellipsoid).

Pose state stores local joint rotations relative to the rest pose. Root motion
is the scaffold transform, not a bone, so the whole figure can be moved without
changing the pose.

Bone constraints:

- shoulders and hips: ball joints with a soft range,
- elbows and knees: hinge joints,
- spine: limited pitch/roll/yaw per segment,
- neck/head: ball joint.

Preset poses are validated against the same constraints; direct posing cannot
produce a broken rig.

### Volumes

| Body part | Primitive | Notes |
|---|---|---|
| Head | sphere/ellipsoid + jaw wedge | Face landmarks are curves on the head |
| Neck | tapered capsule | |
| Ribcage | rounded box/ellipsoid | Wider than deep; adjustable |
| Pelvis | trapezoid box | Hip width and tilt adjustable |
| Upper arm/forearm | tapered capsules | Joint spheres at shoulder/elbow/wrist |
| Thigh/shin | tapered capsules | Joint spheres at hip/knee/ankle |
| Hands | palm box + simplified fingers | v1 block/mitten; articulated fingers later |
| Feet | wedge box | Ankle and toe landmarks |
| Chest/hips | optional volume hints | Body-type presets, not explicit anatomy |

The mannequin is deliberately abstract. It should read as a wooden drawing
figure with construction rings, not as a nude model.

### Proportions

```kotlin
data class MannequinProportions(
    val heightHeadUnits: Float = 8f,       // 7.5 realistic, 8 heroic, 6 stylized
    val shoulderWidthRatio: Float = 0.26f, // fraction of total height
    val hipWidthRatio: Float = 0.20f,
    val waistWidthRatio: Float = 0.16f,
    val headSizeRatio: Float = 0.125f,     // head height / total height
    val torsoLengthRatio: Float = 0.30f,
    val armLengthRatio: Float = 0.44f,
    val legLengthRatio: Float = 0.52f,
    val limbThickness: Float = 1f,
    val chestVolume: Float = 1f,
    val bodyType: BodyTypePreset = BodyTypePreset.NEUTRAL
)
```

Presets:

- **Heroic 8-head** — comics, superhero staging, long legs.
- **Realistic 7.5-head** — general figure drawing.
- **Stylized 6-head** — animation, younger characters, big head.
- **Child / chibi** — separate presets with different head-to-body ratios.

Proportions are conventions, not universal truth. The sliders exist because
comics exaggerate deliberately. The mannequin should make the convention
visible, not enforce it.

### Camera

```kotlin
data class MannequinCamera(
    val yawDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val distanceScale: Float = 3.2f,  // distance / figure height
    val fovDegrees: Float = 35f,
    val orthographic: Boolean = false,
    val targetHeightRatio: Float = 0.52f,
    val showGroundGrid: Boolean = true
)
```

- Orbit yaw/pitch, roll for a Dutch tilt, distance/focal length, orthographic
  toggle.
- Presets: eye level, low angle, high angle, three-quarter, profile, bird's-eye.
- The camera target is a fraction of figure height (mid-torso by default).
- Perspective projection uses a focal length derived from FOV; the output is
  scaled to the scaffold's height in scene points.
- Ground grid is a plane at the feet; it is optional and fades with distance.
- A later "match perspective" tool aligns yaw/pitch and horizon to a panel's
  vanishing points.

### Rendering

The renderer emits display-list primitives with depth:

1. Evaluate forward kinematics to world-space joints.
2. Build 3D primitives for each body part and guide curves.
3. Project joints and primitive extents to 2D scene points.
4. Depth-sort primitives far to near.
5. Emit:
   - filled silhouettes (paper-coloured or translucent) for occlusion,
   - silhouette outlines,
   - cross-contour ellipses,
   - joint circles,
   - face/landmark curves,
   - optional labels.
6. The Android renderer draws the list; tests can inspect it without pixels.

Occlusion uses painter's algorithm, not a z-buffer. Each volume is filled with a
paper colour (or a translucent tint) before its outline, so nearer volumes hide
the lines of farther ones. This is fast and produces a clean construction look.
`xray = true` skips the fills and draws all edges faintly, which is useful for
checking a pose.

Capsule silhouettes are computed in 2D from the projected joint centers and
depth-scaled radii. Spheres become circles; boxes become convex hulls of their
projected corners. Cross-contours are ellipses perpendicular to the bone axis at
fixed fractions. This avoids a mesh and keeps the display list small.

Line roles map to style:

- silhouette: solid, strongest,
- construction: solid/thin,
- landmark: dashed or crosshair,
- measurement: dotted with optional label.

Back-facing or occluded construction lines are drawn lighter/dashed in solid
mode; x-ray draws everything at low contrast.

### Pose model

```kotlin
data class MannequinPose(
    val rotations: Map<BoneId, Quaternion>,
    val rootTilt: Quaternion = Quaternion.Identity
)

data class MannequinSpec(
    val rigVersion: Int,
    val proportions: MannequinProportions,
    val pose: MannequinPose,
    val camera: MannequinCamera,
    val renderMode: MannequinRenderMode // SOLID, XRAY, SILHOUETTE
)
```

Built-in presets (0.2):

- standing neutral / A-pose
- contrapposto
- walk
- run
- sitting
- crouch
- kneeling
- reaching
- punch
- lying down

Pose presets are data files with a version. A preset stores bone rotations and
proportion overrides; the camera is separate so the user can orbit any pose.

Direct joint posing (0.6):

- Tap a joint handle in the editor.
- Drag; the child chain aims toward the pointer with a screen-space rotation.
- Hinges (elbow/knee) rotate on one axis; ball joints get two degrees of freedom
  from the drag plane.
- IK is optional: for limbs, a simple two-bone solver can place the wrist/ankle
  at the pointer while preserving elbow/knee bend direction.
- One drag is one undoable command.
- A "pin" mode keeps the root and planted foot fixed while the body moves.

The pose editor should feel like posing a wooden mannequin, not editing a
transform hierarchy. Presets and whole-figure orbit come first because they
cover most staging needs with far less UI risk.

## Face construction

### Loomis-derived landmarks

The face is built from a sphere (cranium), a jaw wedge, and landmark curves.
Canonical proportions, measured from the top of the head to the chin:

- eye line at 50% of head height,
- brow line just above the eye line,
- nose base halfway between the eye line and the chin,
- mouth line about one-third from the nose base to the chin,
- ear top at the brow line, ear bottom at the nose base,
- head width about five eye widths; eye separation about one eye width,
- hairline to brow, brow to nose base, and nose base to chin form the facial
  thirds.

These are starting points. The head rig exposes head width, jaw width, chin
length, eye spacing, nose length, and ear size so the artist can stylize.

### 3D head rig

- Cranium: sphere/ellipsoid.
- Face plane: a flattened frontal volume that carries the eye/brow/nose/mouth
  landmarks.
- Jaw: a wedge from the side of the cranium to the chin, with adjustable width
  and angle.
- Centerline: a vertical great circle from crown to chin.
- Feature rings: horizontal arcs for brow, eye line, nose base, and mouth,
  wrapping around the head.
- Ears: simple C-shaped guides on the side plane between brow and nose-base
  lines.
- Nose: a small wedge/prism from the brow to the nose base.
- Eyes: almond guides on the eye line; optional sphere-in-socket hint.

Because the landmarks are 3D curves, they stay correctly placed as the camera
orbits. The same head works for front, ¾, profile, low angle, and high angle.

### 2D head templates

The 0.1 templates are the fast path:

- front, ¾, and profile Loomis heads,
- face grid overlay,
- jaw/chin variants,
- hairline and ear lines.

They are data-driven and cheap. The 3D head arrives in 0.2 and becomes the
arbitrary-angle path. Both use the same proportion vocabulary so the user can
switch between them without relearning the controls.

### Planar head (0.6)

A low-poly planar head, inspired by the classic plane-head tradition (Asaro and
similar), shows the major planes of the face:

- forehead plane, temple planes, eye socket planes,
- nose bridge/side/under planes,
- cheek planes, muzzle/upper-lip plane, chin/jaw planes.

It is rendered as a wireframe/edge model with optional faint plane fills and a
light-direction arrow. It is not a portrait renderer; it is a study aid for
plane changes and form shadows.

The mesh must be authored originally for Komix. Do not copy a copyrighted
commercial plane-head model.

## Anatomy construction

### Head-unit landmarks

Default 8-head figure, measured from crown (0) to sole (8):

| Landmark | Head units |
|---|---|
| Crown | 0.0 |
| Chin | 1.0 |
| Shoulder line | ~1.4 |
| Nipple line | 2.0 |
| Navel | 3.0 |
| Crotch | 4.0 |
| Mid-thigh | 5.0 |
| Knee | 6.0 |
| Calf | 7.0 |
| Sole | 8.0 |

Arm landmarks: shoulder at ~1.4, elbow at ~3.0 (waist), wrist at ~4.2 (crotch),
fingertips at ~5.0. Arm span approximates height. Shoulder width is roughly
2.5–3 head widths; hip width roughly 2 head widths.

The 7.5-head and 6-head presets shift these values. The mannequin stores ratios,
not hard-coded measurements.

### Cross-contours

Rings are drawn perpendicular to the body axis at:

- chest, ribcage bottom, waist, hips,
- upper arm, elbow, forearm, wrist,
- thigh, knee, calf, ankle.

These ellipses are the geometric key to drawing form: they show how a cylinder
turns in space. They are drawn dashed and lighter than silhouettes, and can be
toggled off.

### Landmarks and form hints

- acromion / shoulder point
- clavicle line
- sternum notch
- ribcage bottom
- iliac crest
- pubic bone
- elbow olecranon
- wrist styloids
- patella
- tibial crest
- malleoli

Optional muscle-group overlays (0.6): pectorals, deltoids, abdominals, lats,
quadriceps, calves. These are simplified plane/volume hints for shading, not a
muscle atlas.

### Light direction

A small light arrow and an optional form-shadow guide can show which side of the
volumes is in shadow. This is useful when planning hatching or halftone. It does
not render shading into the artwork.

## Interaction and UX

### Placing

- The construction tool opens a library sheet: Faces, Figures, Hands & Feet,
  Perspective.
- Tapping a preset places it in the focused panel, centered and scaled.
- A figure defaults to about 60% of panel height; a head defaults to about 30%.
- The placed scaffold is selected and its edit bar appears.

### Locked by default

- A scaffold is locked after placement. The pen draws on the active art layer
  and cannot accidentally move it.
- Selecting the scaffold with the construction tool reveals transform handles.
- "Edit pose" raises the scaffold into a pose-editing state.
- Leaving the construction tool returns the scaffold beneath the ink and locks
  it again.

### Trace mode

- Dims the editor chrome and non-active layers.
- Raises scaffold contrast and optionally lowers ink opacity.
- Keeps the active ink layer editable.
- One tap exits and restores the previous view.

### Visibility

- A global construction eye toggles all `GUIDES` and `SKETCH` layers.
- Long-press opens opacity and per-layer visibility.
- Per-scaffold hide is available in the object menu.
- Scaffolds can be duplicated into another panel; the pose and transform are
  copied.

### Properties

- Preset/category
- Pose (3D) or view/parameters (2D)
- Camera yaw/pitch/roll/distance/FOV/orthographic (3D)
- Proportions and body type (3D)
- Scale, rotation, flip
- Colour, opacity, line weight
- Solid/x-ray/silhouette, cross-contours, labels, ground grid
- Lock/unlock, duplicate, delete, reset

### Undo

- Placement, transform, pose drag, proportion change, and style change are
  undoable page commands.
- A continuous drag coalesces into one command on release.
- Hiding/showing guides and changing the global toggle are UI state, not
  commands.

## Data and persistence

Scaffold objects are stored like other scene items, with a versioned payload:

```kotlin
@Serializable
data class ScaffoldPayloadV1(
    val version: Int = 1,
    val kind: ScaffoldKind,
    val transform: SceneTransform,
    val spec: ScaffoldSpec,
    val style: ScaffoldStyle
)
```

`ScaffoldSpec` is a sealed hierarchy:

- `Head2DSpec(templateId, parameters)`
- `FaceGridSpec(parameters)`
- `BodyProportionsSpec(templateId, parameters)`
- `Hand2DSpec(templateId, pose, parameters)`
- `Foot2DSpec(templateId, parameters)`
- `MannequinSpec(rigVersion, proportions, pose, camera, renderMode)`
- `PlanarHeadSpec(rigVersion, headShape, pose, camera, lightDirection)`
- `PerspectiveGridSpec(mode, horizonY, vanishingPoints, spacing, opacity)`

Persistence rules:

- `rigVersion` identifies the bone layout and proportions schema.
- Pose rotations are stored as normalized quaternions or Euler triples with an
  explicit convention; never as a matrix.
- A scaffold payload never contains Android objects, bitmaps, or display lists;
  those are derived.
- Custom pose presets are project-level assets and can be reused across panels.
- Archive import validates joint IDs, quaternion finiteness, proportions
  ranges, and template IDs. Unknown template IDs fail safely with a placeholder.

## Rendering integration

- `:scaffold` is pure Kotlin and produces a `ScaffoldDisplayList`.
- `:render` draws the display list in scene coordinates, beneath ink.
- The scaffold is excluded from the page content cache; it has its own cache
  keyed by:
  `payload hash + transform + scene view + style + render scale`.
- During a pose edit, the scaffold redraws into its cache; the page cache and
  wet-ink surface are untouched.
- The display list uses only:
  - filled path,
  - stroked path with dash/cap/join,
  - line,
  - ellipse/arc,
  - text label.
- PDF/PNG export can include scaffolds by drawing the same display list when
  `RenderOptions.includeGuides = true`; otherwise it is skipped.

## Export behaviour

- Scaffolds live on `GUIDES` layers with `exportable = false`.
- `forExport` render options skip all non-exporting layers, including
  scaffolding and sketch ink.
- A process/tutorial export can set `includeGuides = true` and/or
  `includeNonExportingLayers = true`. This is explicit in the export dialog.
- Video export never includes scaffolding or selection UI.
- A page thumbnail shows the artwork, not the construction, by default.

## Phasing

### 0.1 — simple construction

- `GUIDES` and `SKETCH` layers.
- 2D Loomis head, face grid, body proportion chart.
- Placement, scale, rotate, flip, opacity, lock.
- Global hide and export exclusion.
- Golden tests for the 2D templates and export exclusion.

### 0.2 — the mannequin

- Rig, volumes, forward kinematics, camera, projection.
- Preset poses and orbit.
- Proportions/body-type presets and sliders.
- Vector display list, occlusion, x-ray, cross-contours.
- Separate cache and trace mode.
- Pose library (built-in; saving custom poses can slip to 0.6).

### 0.6 — depth

- Direct joint posing, IK option, pins.
- Planar head and lighting plane study.
- Perspective matching to a panel horizon.
- Anatomy overlays, gesture/pose library expansion.
- Save/rename/delete custom poses.

## Testing and performance

Unit tests:

- vector/matrix/quaternion identities and round-trips,
- forward kinematics against known joint positions,
- perspective/orthographic projection of known points,
- depth sort order for a canonical pose,
- proportion presets and bounds,
- CBOR serialization round-trips and schema validation,
- template parameter evaluation.

Golden images:

- 2D templates at multiple scales and rotations,
- head front / ¾ / profile / low / high,
- mannequin standing / contrapposto / punch / sitting,
- solid vs x-ray vs silhouette,
- export with and without guides,
- PNG/PDF/video parity for a page containing a scaffold.

Instrumented tests:

- place/select/move/scale/rotate/flip a scaffold,
- locks prevent pen gestures from moving the scaffold,
- entering and leaving pose mode,
- a pose drag creates one undo entry,
- global toggle hides guides but does not delete them.

Performance budgets on the Lenovo Tab Plus:

- scaffold redraw p95 < 8 ms at 2× page scale for one mannequin,
- no page-cache rebuild during pose editing,
- pose drag preview ≥ 30 fps,
- memory per scaffold display list < 2 MB,
- ink latency unchanged with a scaffold visible.

## Open questions

- Should 2D head templates be authored data or generated from the 3D head at
  canonical angles? Authored data is simpler; generated templates guarantee
  consistency. The current plan authors the 2D templates and keeps the 3D rig
  separate.
- How much direct posing belongs in 0.2? The plan keeps presets/orbit in 0.2 and
  direct joints in 0.6.
- How inclusive should body-type presets be? At minimum neutral, masculine,
  feminine, and child proportions, with sliders rather than fixed ideals.
- Perspective matching needs a concrete UX. The first version can align the
  camera to a horizon line and one/two vanishing points; full panel perspective
  solving is later.
- The planar head mesh must be original. Decide whether to generate it
  procedurally or author a low-poly asset.
- Should a perspective grid be page-level so it can span panels? Scene-level is
  simpler for v1; page-level is a plausible 0.6 addition.


## 1.6 construction additions

- **Ten preset poses** including kneeling and lying; the lying pose orients the
  whole rig around the pelvis and places it on the ground plane.
- **Anatomy overlay** draws muscle-group ellipses over the primitive volumes.
- **Hinge limits** clamp final joint angles: elbows and knees 0–160°, torso
  lean ±45°, torso twist ±60°, hips ±120°, arms ±180°.
- **Perspective aid** draws a horizon, centreline, and converging ground rays
  from the same orbit camera used for the mannequin.
- **Screen joint handles** expose chest, wrist, elbow, and knee adjustments.
  Dragging runs a bounded numeric IK solve over the relevant arm, knee, elbow,
  or torso chain and remains a single undo step.
- **Staging presets** include leaning, kick, and falling in addition to the
  earlier standing, walk, run, sit, crouch, reach, punch, kneeling, and lying
  presets.


## Blender-generated 3D models

Loomis heads, planar heads, hands, and feet use low-poly meshes derived from a
neutral MakeHuman body through the MPFB2 Blender extension. The MakeHuman
system assets are CC0; the generator runs online-side in Blender and bundles
only the decimated vertex/face data and surface-following guide lines. The
procedural mannequin rig remains separate so preset poses, joint sliders, and
numeric IK stay interactive.

The scaffold renderer projects each face with the shared orbit camera, culls
back faces, shades by a fixed light direction, and emits depth-sorted faceted
polygons. `ScaffoldPainter` batches consecutive faces into cached brightness
buckets and reuses flat polyline paths so the detailed meshes do not spawn
thousands of Android `Path` objects per frame. The Loomis head overlays Loomis guidelines (centerline, brow, eye,
nose, mouth, and jaw lines), eye/iris outlines, nose contours, and outer/inner
ear outlines generated by casting rays onto the actual head surface, so they
orbit with the faceted skull. The hand keeps individual fingers and thumb, the
foot keeps its toes and ankle form, and both support explicit left and right
anatomical versions by mirroring the generated mesh with corrected winding.
The planar head uses a stronger triangulated decimation for plane-change
study.

Head, hand, foot, planar-head, and mannequin modes expose view presets (front,
3/4, profile) plus orbit and tilt sliders; the live preview above the
scrollable settings updates with every change. Edit construction also offers
these presets, a guide-opacity slider, and the contextual palette dim toggle;
the dimming choice is undoable with the rest of the guide edits.

Regenerate the models with Blender 5.2 LTS, the MPFB2 extension, and the
MakeHuman system asset pack:

```bash
blender -b --python scripts/blender/generate_scaffold_models.py -- \
  scaffold/src/main/kotlin/dev/komix/scaffold/GeneratedScaffoldModels.kt
```

Tested with Blender 5.2.2 LTS and MPFB 2.0.17. The generator prints the
generated face/feature counts. Generated data is excluded from coverage and
source-size budgets; the generator and mesh data are committed so Android
builds do not require Blender or MPFB.

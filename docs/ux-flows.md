# UX flows

The domain model is settled enough to draw. The remaining risk is interaction:
how the artist moves between page layout, panel drawing, construction, and
lettering without fighting the stylus. These flows are the baseline for the
editor UI; they will be validated on the tablet before expanding the feature
set.

## Modes

Komix has two editing modes, with a fast toggle:

1. **Page layout** — arrange page panels, borders, gutters, margins, and reading
   order. Panel contents are visible but not editable.
2. **Panel focus** — draw in one panel scene. Other panels dim; the active panel
   fills most of the screen and can be zoomed/panned for comfort.

A small floating mode switch (or a two-finger tap) moves between them. The
active panel is remembered. The photo/export/lettering tools work in both modes
but target the current selection.

```text
Page layout                              Panel focus
┌──────────────────────────────┐         ┌──────────────────────────────┐
│  [ Page 1 / 2 ]    Guides ○  │         │  [ Panel 2 ]      Guides ●  │
│                              │         │                              │
│  ┌──────────┐  ┌──────────┐  │         │  ┌────────────────────────┐  │
│  │ scene A  │  │ scene B  │  │  toggle │  │                        │  │
│  └──────────┘  └──────────┘  │ ──────► │  │      active scene      │  │
│  ┌────────────────────────┐  │         │  │                        │  │
│  │ scene C                │  │         │  └────────────────────────┘  │
│  └────────────────────────┘  │         │  [Pen] [Eraser]  [Export]    │
└──────────────────────────────┘         └──────────────────────────────┘
```

## Gesture arbitration

The pen is for drawing; fingers are for navigation; the hardware eraser is for
erasing.

| Input | Page layout | Panel focus | Construction edit |
|---|---|---|---|
| Pen / single finger | Pan page (hand tool) | Draw on active layer | Move/select scaffold only |
| Two-finger drag | Pan page | Pan page | Pan page |
| Pinch | Zoom page | Zoom page | Zoom page |
| Two-finger tap | Toggle panel focus | Toggle page layout | Exit construction edit |
| Hardware eraser | Erase panel content under tip | Erase active scene content | Erase scaffold? no; pen only |
| Long-press pen | Context menu / tool flyout | Context menu / layer flyout | Pose/property menu |

Rules:

- The wet-ink surface receives a single-pointer stream only when the active tool
  is Pen/Eraser and the pointer is not already consumed by a navigation gesture.
- Two-finger gestures are observed at `PointerEventPass.Initial`; they consume
  only when the second pointer is down, so a single pen stroke is never stolen.
- Page pan/zoom and panel scene pan/zoom are separate. In panel focus, two-finger
  navigation transforms the **editor page viewport** by default; a "Reframe
  scene" tool explicitly edits the panel's stored `SceneView`.
- While the pen is down, a second finger does not interrupt the stroke; it is
  reserved for the next gesture.

Open question: should two-finger tap be the mode toggle, or should it be a
dedicated floating control? The current prototype uses explicit chips; the
gesture is a candidate shortcut.

## Flow 1 — compose a page

1. Open the page in Page layout. The page grid and margins are visible.
2. Add a panel by dragging a rectangle, or choose a grid preset.
3. Snap to margins, gutters, and neighbouring panels. Equal-gutter hints appear.
4. Reorder reading order with numbered badges or a list.
5. Tap a panel to enter Panel focus and draw. The page layout is remembered.
6. Move a panel: its scene moves with it. Resize: the scene is revealed/cropped,
   never stretched. A "Reframe scene" action adjusts the stored scene camera.
7. Add page-level captions/SFX later on a page layer; they can cross gutters.

```text
Page layout
┌─────────────── page ───────────────┐
│  margin                            │
│  ┌─────────┐  gutter  ┌─────────┐  │
│  │ panel 1 │          │ panel 2 │  │
│  └─────────┘          └─────────┘  │
│  ┌──────────────────────────────┐  │
│  │ panel 3                      │  │
│  └──────────────────────────────┘  │
└────────────────────────────────────┘
```

## Flow 2 — construction and tracing

1. Enter Panel focus on a panel.
2. Open the Construction library: Face, Figure, Hand/Foot, Perspective.
3. Place a Loomis head or proportion template. It is centered and scaled to a
   useful size.
4. The scaffold is locked by default. Use the Construction tool to move, scale,
   rotate, flip, or change view/proportions.
5. Lower its opacity and enter Trace mode: chrome dims, art dims, scaffold
   contrast rises. The active ink layer remains editable.
6. Ink the drawing over the scaffold. The scaffold is below the ink and cannot
   be grabbed by the pen while locked.
7. Hide guides (global eye or per-object). The construction disappears from
   screen and export; nothing is deleted.
8. Re-show guides at any time to check alignment.

```text
Panel focus + Trace mode
┌────────────────────────────────────┐
│  active panel                      │
│        ╭──────╮                     │
│       │ head  │  blue construction  │
│        ╰──────╯                     │
│       black line art over it        │
│                                     │
│  [Guides ●] [Trace] [Exit]          │
└────────────────────────────────────┘
```

## Flow 3 — lettering and export

1. Add a bubble in Panel focus (dialogue) or Page layout (captions/SFX).
2. Type text; auto-fit adjusts size. Drag the tail anchor to the speaker.
3. Hand-letter by leaving the bubble empty and inking inside it.
4. Hide construction; check the page at fit scale.
5. Export PNG or PDF. The export dialog shows page size, DPI, and whether
   construction/guides are included (off by default).
6. For video, switch to the tour editor and use the panel reading order as the
   starting shot list.

## Toolbar hierarchy

Keep the drawing area full-bleed. Prefer floating chrome:

- **Primary:** Pen, Eraser, Lasso/Select, Construction, Lettering.
- **Secondary:** Layer panel, guide visibility, undo/redo, page/panel selector.
- **Contextual:** brush size/color, scaffold pose/proportions, bubble style,
  export options.
- **Mode:** Page layout / Panel focus, fit page, reframe scene.

No permanent sidebar on a tablet; panels/sheets collapse after use.

## Validation plan

Before adding colour and lettering complexity:

- test single-pen drawing while two fingers pan/zoom;
- test palm rejection near panel edges;
- test drawing beyond a panel frame in Panel focus and toggling clipping;
- test moving/resizing a panel after drawing;
- test closing and reopening mid-scene, then continuing the same stroke sequence;
- measure whether Trace mode actually helps rather than distracting.

The UX flow is considered validated when an artist can complete the three flows
above on the target tablet without a tutorial.


## Full-screen focus mode

The **Focus** action removes the top app bar, panel selector, and floating
palette, hides the Android system bars, and expands the drawing canvas to the
whole display. A single **Exit focus** button remains in the top-right corner.
The mode is editor UI state, not document data, and leaving the editor restores
the system bars. This supports uninterrupted stylus drawing on tablets.


## Compact icon palette

The floating palette has two icon groups: drawing tools first, then page/panel
modes and document actions. Icons wrap into additional rows instead of scrolling
horizontally, and the expanded palette grows up to 720 dp when the display has
space, so tablets show every tool and action at once. The header shows the
active tool name, drag handle, and collapse control. Every icon has a content
description and test tag; selecting a tool highlights its icon. The palette is
height-bounded and vertically scrollable at large font scales.


## Page layout presets

The palette **Layout** action opens page templates: 2×2, 3×2, splash, and top
splash. Margin and gutter sliders apply to the generated frames. Applying a
template replaces the current panel frames/scenes as one undoable edit. Layer
up/down controls in the Layers dialog reorder adjacent scene layers and are
also undoable.


## Selection transforms

With the lasso tool, select ink and open **Transform selection** from the
contextual palette row. A slider rotates the selection about its bounding-box
centre; ±90° buttons provide quick quarter turns. The dialog also lists the
other panels: **Panel N** moves the selected strokes into that panel's ink
layer, preserving their page position while remapping scene coordinates. The
rotation and move are undoable.


## Layer creation and panel settings

The Layers dialog adds scene layers from a labelled menu covering construction,
sketch, colour, tone, ink, and lettering. New layers are appended above the
existing stack, become undoable immediately, and then support the existing
reorder, visibility, and lock controls.

The palette **Panels** action opens panel settings. It switches the active
panel border between none, line, and double, and lists panels in reading order
with earlier/later controls. Both changes are undoable and the panel selector
reflects the new order.


## Construction template picker

The figure dialog keeps a fixed live scaffold preview at the top and scrolls the
controls beneath it, so the effect of a pose, camera, or proportion change is
always visible. It offers mannequin, Loomis head, planar head, body proportions,
hand, and foot modes as wrapping chips instead of a clipped horizontal row.
3D modes include one-tap **Front**, **3/4**, and **Profile** view presets beside
orbit and tilt sliders. Hand and foot guides offer **Left** and **Right** side
chips for mirrored anatomical models. Hand guides also select palm, back, or
side views with optional finger detail; foot guides select front, side, or
three-quarter views with optional toes; the body chart selects four to ten head
units.

Selecting any construction guide exposes move, corner-resize, and rotation
handles, plus **Edit construction**, **Dim guide**, and **Delete guide** in the
palette. Edit construction offers scale, rotation, flips, lock, 3D view presets,
orbit/tilt, guide opacity, left/right side switching for hand and foot guides,
deletion, and a live transformed preview. Move, resize, and rotate work for
Loomis heads, face grids, body proportions, hands, feet, mannequins, and planar
heads. Locked guides hide transform handles and ignore pose drags until unlocked.


## Backup folder and save state

The editor top bar shows **Saved**, **Unsaved changes**, **Saving…**, or
**Save failed**. Autosave writes the local project and rotating local backup,
then mirrors a rotating backup into the selected SAF folder when configured.

Settings offers **Choose folder** through the system directory picker. The app
keeps persistable read/write permission, writes an immediate backup, and can
clear the folder to return to app-private storage. **Restore latest backup**
prefers the SAF copy and falls back to local storage.


## PDF print settings

The export menu opens a PDF dialog before the save picker. Page margin adds a
blank border around the print box; bleed extends the artwork beyond the trim.
Crop marks stay aligned to the trim edges and are disabled unless bleed is at
least 8 pt. Construction guides can be included for process/tutorial output.
The resulting PDF page expands by both margin and bleed.


## Ink & layers dialog

The palette **Ink & layers** action (and the ink colour dot in the collapsed
palette) opens one dialog for ink and layer work. Colour selection uses wrapping
swatch groups — Basics, Skin tones, Ink & greys, Vivid, Earth & muted, Pastels,
and session Recent colours — plus a custom RGB/hex picker. A brush-size slider
with a live thickness preview sits above contextual selected-ink actions
(delete, transform, clear). Scene layers below support creation, visibility,
locking, and reordering; boundary move controls are disabled.

The collapsed palette also shows a fill colour dot. Tapping it opens the Fill
dialog with the current fill colour remembered. The Bucket tool fills empty
areas and, when tapped on an existing fill, opens a colour editor to recolour
that fill; recolouring is undoable. Lasso fill creates polygon fills from the
same palette.

## Undo, redo, and detail controls

Undo/redo keeps up to 200 actions. Each finished pen stroke is an individual
history entry, as are erase/lasso gestures, fills, recolours, guide transforms,
and layer edits. Undo and redo navigate to the page and panel that contains the
changed item so the result is immediately visible.

A compact detail bar at the bottom-right of the canvas provides brush-size
`−`/`+` buttons and zoom out, reset (percentage), and zoom in buttons. Pinch
zoom and pan remain available, and the bar stays accessible in focus mode for
detailed line work.


## Editing and deleting a construction guide

With the Select tool, tap a guide to select it. The exposed **Edit
construction** action opens scale, rotation, flip, lock, guide opacity, 3D view
presets/orbit/tilt (for Loomis, planar, hand, foot, and mannequin guides),
left/right side switching for hand and foot guides, and delete controls. A contextual **Dim guide** icon toggles between normal and
subtle opacity for the selected guide, and **Delete guide** removes it
immediately; both are undoable.


## Construction edit preview

Edit construction keeps a live transformed scaffold preview fixed at the top of
the dialog. All controls scroll beneath it; scale, rotation, flips, and 3D
orbit/tilt update the preview immediately, so the dialog never hides the visual
feedback.


## Layer opacity

Each scene layer in **Ink & layers** has an opacity slider from 0–100%, so the
construction guide layer can be dimmed for tracing or a traced layer can be
strengthened. Changes are undoable.


## Palette orientation and compact toolbar

The expanded palette header has an orientation toggle: horizontal wraps icons
across the available width, while vertical stacks icons in a narrow column.
On narrow/portrait screens the top toolbar uses a title row plus a single row of
icon actions so labels never wrap and create a large gap.

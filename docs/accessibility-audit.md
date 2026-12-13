# Accessibility audit

## Scope and environment

- Device: Lenovo TB361FU, Android 16, TalkBack from
  `com.google.android.marvin.talkback`.
- Date: 2026-12-13.
- The app is a visual drawing studio; TalkBack is useful for shell navigation,
  dialogs, layer controls, and settings, not for composing ink strokes by ear.
  The audit therefore covers navigation and control labelling rather than
  drawing itself.

## Hardware TalkBack traversal

1. Enabled TalkBack on the tablet and completed its initial seven-page setup.
2. Traversed the editor shell with keyboard focus while TalkBack was active.
3. Verified focus moved through the visible top-bar actions, palette drag
   handle, tool chips, page/panel mode chips, and the panel selector.
4. Found the palette collapse control was announced without a label because its
   content description had been lost during the layout rewrite.
5. Fixed the collapse control with the `palette_collapse` content description;
   expand, drag handle, ink colour, canvases, tour preview, fill swatches, and
   layer switches already expose labels.
6. After the audit, TalkBack and touch exploration were disabled again because
   the app's primary drawing workflow depends on visual feedback.
7. The drawing palette was reworked into two horizontally scrollable icon rows
   with labelled icon controls, an active-tool label, and no wrapping header
   actions. This keeps the palette compact in Greek and at larger font scales.

## Dynamic type

- A 2x font-scale Compose test verifies the undo action, panel selector, and
  tool palette remain visible.
- The expanded palette is vertically scrollable and height-bounded; the compact
  palette uses a minimum height instead of a fixed clipped height.

## Automated coverage

- Semantic labels for canvases, tour preview, ink colour, fill swatches, layer
  controls, and palette controls.
- Greek resource and locale checks.
- Large-font visibility test.
- Focus-mode entry/exit test.

This is an accessibility pass for the editor shell and controls. A full spoken
review of every creative dialog is not a substitute for visual drawing and is
tracked as a lower-priority follow-up.

# 0006 — Camera tour video

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

The requested video is a camera panning over comic pages, not character
animation or screen recording. The page renderer already exists and is
deterministic. The tablet must encode without a desktop pipeline.

Two approaches were considered: record the editor screen while the user pans, or
define an explicit camera tour and render it from the document. Screen recording
is easy but includes UI, cannot be re-rendered at another resolution, and is
hard to edit. A document-driven tour is deterministic and reusable.

## Decision

- A `CameraTour` is a first-class project object made of shots.
- A shot targets one page and animates a page-space camera rectangle through
  keyframes with duration, hold, and easing.
- The camera is page-level in v1; moving inside a panel scene is out of scope.
- Preview and export use the same page renderer.
- Export is silent H.264 MP4 via `MediaCodec`/`MediaMuxer`:
  - default 1920×1080, 30 fps, ~10 Mbps;
  - optional 2560×1440, 30 fps; 1080p60;
  - keyframe interval 2 s.
- The camera rectangle maps to the output frame aspect with a selected
  background fill; pages are not distorted.
- Auto-tour creates one shot per panel in reading order, with holds based on
  lettering length and optional push-ins.
- Guides, selection UI, and non-exporting layers are excluded.
- v1 is silent; audio, subtitles, transitions other than cuts, and character
  animation are out of scope.
- Export runs in the app with progress and cancellation. Background export via a
  foreground service is a later decision.

## Consequences

- Video can be re-rendered at any resolution and is independent of the tablet's
  screen size.
- The tour is editable, persistable, and testable.
- The encoder path adds device-specific testing and thermal risk.
- Page-level camera only; panel-scene camera moves need a later model extension.
- Silent output may be enough for social/motion-comic use, but audio is a likely
  follow-up.

## Alternatives considered

- **Screen recording.** Rejected: UI in frame, resolution locked, not editable,
  not deterministic.
- **Animated GIF/WebP only.** Rejected as the primary format; MP4 is smaller and
  expected.
- **Server/cloud rendering.** Rejected: local-first, no network dependency.
- **Character animation.** Rejected for v1; much larger scope.

## References

- [Camera video](../camera-video.md)
- [Architecture](../architecture.md)
- [Domain model](../domain-model.md)

# 0007 — Local data and `.komix` archive

- **Status:** Accepted; storage detail refined by [ADR 0010](0010-sqldelight-document-store.md)
- **Date:** 2026-12-12

## Context

Komix must be local-first, fast for pages with thousands of strokes, safe for
long drawing sessions, and interoperable without a server. The document includes
structured objects, large image/mask assets, and layered ordering. A single JSON
file would be slow and fragile; a database alone is not a portable backup.

## Decision

- SQLite through SQLDelight is the source of truth.
- Tables: `project`, `page`, `panel`, `layer`, `item`, `asset`, `camera_tour`,
  `camera_shot`, `pose_preset`, `page_thumbnail`.
- Ordering is normalised (`z` columns); kind-specific payloads are versioned
  CBOR blobs.
- Images, colour masks, imported references, and thumbnails are content-addressed
  files: `files/assets/<prefix>/<sha256>.<ext>`.
- Writes happen per command in a transaction. WAL mode and foreign keys are on.
- Migrations are versioned and tested; the database is an implementation detail.
- The portable format is `.komix`, a versioned ZIP:
  - `manifest.json` (schema version, app version, project metadata),
  - one JSON entry per page (layout, page layers, panel frames),
  - one JSON entry per panel scene (layers/items, payloads base64-encoded CBOR),
  - binary `assets/<sha256>.<ext>` entries,
  - deduplicated assets.
- Import validates entry counts, sizes, decompression ratios, bounds, IDs, and
  asset references before writing. Import is transactional and streams
  page-by-page.
- Thumbnails and caches are not part of the archive; they are regenerated.
- Libraries/registries for fonts and scaffold templates use stable IDs and
  versions; unknown IDs fail safely with a placeholder, never silently mutate
  data.

## Consequences

- Fast page loads, atomic edits, and reliable autosave.
- The archive is portable and can be imported on another tablet.
- Two representations (database and archive) require round-trip and migration
  tests.
- Content-addressed assets need orphan cleanup and careful delete/GC ordering.
- CBOR payloads are not human-readable; debug tooling must decode them.

## Alternatives considered

- **JSON files per project.** Rejected: slow for large pages, weak transactional
  guarantees, poor binary asset handling.
- **Single-file database only.** Rejected: not a portable backup/interchange
  format and risky to move across app versions.
- **Protobuf/FlatBuffers for everything.** Viable, but CBOR is already familiar
  from mnote and sufficient; JSON metadata keeps the archive inspectable.
- **Cloud sync store.** Rejected: local-first product decision.

## References

- [Architecture](../architecture.md)
- [Domain model](../domain-model.md)
- [Engineering baselines](../engineering-baselines.md)

# 0009 — Document-level history and project ownership

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The original model used a page-scoped `PageHistory`. That works for strokes and
erasers, but not for project-scoped operations:

- creating, deleting, and reordering pages;
- editing a camera tour whose shots span pages;
- changing a project palette, font list, or shared pose presets;
- restoring a page deletion.

A page-scoped timeline also makes the undo button ambiguous when the user is in
page-layout mode rather than panel-drawing mode.

Separately, project data and app preferences were mixed in the documentation.
Moving a project to another tablet must preserve its palette, fonts, custom
poses, and page setup. The last-used tool and editor chrome are *not* document
data and must not travel in the archive.

## Decision

- The editor has one **project-level document history** (`ProjectHistory`).
- Page content commands are page-scoped `PageEdit`s nested inside
  `ProjectEdit.EditPage`; they validate page IDs/coordinates but share the
  project timeline.
- Project-scoped edits (`AddPage`, `RemovePage`, future camera tours, project
  settings) use the same timeline.
- A command stores everything its inverse needs (for example, `RemovePage`
  carries the removed page and its index). The page/project itself is immutable,
  so a failed command leaves history untouched.
- The history is bounded (50 edits in the walking skeleton) and session-only.
  The document is autosaved separately; undo history is not persisted.
- **Project data** (page setup defaults, palette, fonts, custom poses, tours)
  lives in the project database and `.komix` archive.
- **App preferences** (last tool, guides visible, editor chrome, default
  settings for new projects) live in DataStore and are not commands.
- Bounds and list order are derived/validated caches; authoritative ordering is
  the explicit `z` field.

## Consequences

- Undo behaves consistently across drawing, layout, tours, and project settings.
- A page deletion can be undone without a separate history.
- Commands are slightly more nested (`ProjectEdit.EditPage(PageEdit)`), but the
  page-level code stays testable and coordinate-safe.
- The UI must decide when to show project-level undo in page-focused flows; the
  project timeline is always the source.
- Storage migration must keep project settings out of DataStore and preferences
  out of the archive.

## Alternatives considered

- **Two histories (page + project).** Rejected: the undo button becomes modal and
  ordering between page and project changes is ambiguous.
- **Page-only history with project operations unundoable.** Rejected: deleting a
  page or editing a tour would be irreversible.
- **Persist undo history.** Rejected for 0.1: it complicates migrations and
  conflicts with autosave; commands are session state.
- **Store preferences in the project.** Rejected: last-used tool/chrome should
  not travel with a comic.

## References

- [Architecture](../architecture.md)
- [Domain model](../domain-model.md)
- [PLAN](../../PLAN.md)

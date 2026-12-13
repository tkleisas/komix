# 0010 — SQLDelight document store

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

ADR 0007 selected SQLite through SQLDelight as the source of truth and sketched
normalised tables. The app previously persisted the whole project as a JSON file
with atomic temporary-file replacement. The remaining reliability upgrade is to
move durable working state into SQLDelight without rewriting the portable
archive, command model, or every renderer in the same change.

## Decision

- SQLDelight (`KomixDatabase`) owns the working project document.
- The first schema stores one versioned project payload in `project_document`,
  written inside a transaction with WAL enabled by the Android driver.
- The payload is the existing versioned project JSON (`ProjectCodec`), so the
  portable `.komix` archive remains unchanged.
- On startup the app reads SQLDelight first, migrates a legacy JSON file when
  the database is empty, and mirrors successful autosaves to the legacy JSON
  file as a recoverable fallback.
- Backups, SAF copies, archives, and save-state indication continue to use the
  `ComicProject` model, not database rows.
- Normalised tables for pages, panels, layers, and items remain a future
  performance/migration option; the store contract is deliberately narrow so
  that migration can happen behind it.

## Consequences

- The database is authoritative for the working document, while the archive
  format stays stable.
- Legacy installations migrate without user action.
- A versioned document payload gives transactional durability now; per-entity
  queries and partial loads are deferred until a concrete performance need
  appears.
- The SQLDelight schema and payload schema version independently and are both
  checked on load.

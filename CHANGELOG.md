# Changelog

All notable changes to Komix are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
semantic versioning.

## [Unreleased]

### Added

- Initial design baseline:
  - product plan and phased roadmap,
  - architecture and module map,
  - domain model for pages, panels, scenes, layers, items, scaffolding,
    colour/tone, lettering, and camera tours,
  - figure/face scaffolding design (2D templates, 3D mannequin, planar head
    later),
  - colour and halftone design,
  - lettering design,
  - camera video design,
  - testing strategy and engineering baselines,
  - ADRs 0001–0008.
- GPL-3.0-or-later licence and third-party notices, including mnote reuse.
- Engineering policy:
  - test-driven development as the default workflow,
  - extensive unit/property/contract/golden/instrumented/export-parity/fuzz tests,
  - hard file/class/function/composable/complexity budgets and a no-god-class
    rule,
  - code review, static analysis, architecture tests, and coverage gates,
  - a pull request template and contributing guide with DCO sign-off,
  - ADR 0008 recording the policy.
- CI/CD:
  - GitHub Actions CI for docs, versioning, and Android checks,
  - semantic versioning from git tags, starting at `v0.1.0`,
  - tag-triggered release workflow with signed APK/AAB artifacts and checksums,
  - `scripts/version.py`, `scripts/check_docs.py`, and `scripts/release.sh`,
  - release documentation in `docs/releasing.md`.

### Notes

- No application code yet. The Android project skeleton and ink port begin with
  the 0.1.0 foundation milestone. The first `v0.1.0` tag is intentionally not
  created until that milestone exists.

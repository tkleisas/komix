# 0008 — Test-driven development and maintainability budgets

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

Komix is a long-lived drawing application with nontrivial geometry, rendering,
persistence, and export paths. A regression in ink latency, panel transforms, or
archive handling is expensive and visible. A small team can maintain the project
only if tests and decomposition are enforced continuously rather than
retrofitted.

Without explicit rules, drawing apps tend to grow:

- a single editor view model that owns tools, layout, selection, history,
  export, and scaffolding,
- a page renderer with a 1,000-line `when`,
- tests written after the fact or omitted for "visual" features,
- broad suppressions that hide complexity,
- and files that are too large to review safely.

## Decision

- **TDD is the default.** Every production behaviour starts with a failing test;
  production code and tests land together. Bug fixes start with a regression
  test. Spikes are time-boxed and rewritten test-first before merge.
- **Extensive tests are required.** Domain invariants, commands and undo,
  serialization, transforms, error paths, cancellation, concurrency, archive
  fuzz/round-trip, rendering goldens, export parity, and performance budgets are
  all part of the test strategy.
- **Coverage floors apply per module:** ≥ 90% for core model/scaffold/colour
  math, ≥ 80% for data, critical flows and changed code covered in features,
  and golden/parity coverage for every renderer item kind. Coverage is a floor,
  not a target.
- **Hard size budgets apply:** production files ≤ 500 lines (target 300), classes
  ≤ 300 (target 200), functions ≤ 50 (target 30), composables ≤ 120 (target 80),
  cyclomatic complexity ≤ 10, nesting ≤ 3, constructor parameters ≤ 7.
- **No god classes.** Responsibilities are split into focused collaborators.
  Renderers dispatch to item renderers; view models/state holders delegate to
  controllers/use cases; repositories delegate to stores; archive codecs split
  manifest/page/scene/asset validation.
- **Static analysis and architecture tests are merge gates:** detekt, ktlint,
  Android lint, Konsist, file-size checks, forbidden APIs, Kover coverage, and
  the test suite.
- **Code review checks the policy.** A PR that exceeds a budget or suppresses a
  warning must explain why and link an issue. Exceptions are not allowed for view
  models, renderers, repositories, or archive codecs.
- **Documentation and ADRs are part of done.** Structural changes update the
  architecture, domain model, baselines, and changelog.
- **CI/CD is automated:** GitHub Actions runs tests and quality gates; semantic
  version tags (`vMAJOR.MINOR.PATCH`) trigger signed release builds and GitHub
  Releases. Versioning starts at `0.1.0`.

## Consequences

- The first implementation is slower than a test-later approach, but regressions
  and refactors are cheaper.
- Test code becomes a substantial part of the repository; it must be maintained
  with the same care as production code.
- The size budgets force early decomposition, which improves testability and
  review size.
- Some Android/Compose code is harder to unit test; instrumented, golden, and
  screenshot tests fill the gap.
- The policy needs tooling (detekt thresholds, size check, Kover, architecture
  tests) and occasional justified exceptions.
- Onboarding is easier because the architecture is explicit and tested.

## Alternatives considered

- **Tests after implementation.** Rejected: they tend to mirror the
  implementation, miss edge cases, and are skipped under schedule pressure.
- **No size limits; rely on review.** Rejected: review fatigue lets god classes
  grow; explicit budgets make the problem visible.
- **Coverage as the only metric.** Rejected: coverage can be gamed; behaviour,
  property, golden, and performance tests matter more.
- **One large module for speed.** Rejected: boundaries and architecture tests
  keep compile times and dependencies honest as the app grows.
- **Manual releases.** Rejected: tag-driven CI is repeatable, auditable, and
  produces consistent version names/codes.

## References

- [Testing strategy](../testing.md)
- [Engineering baselines](../engineering-baselines.md)
- [Releasing](../releasing.md)
- [Architecture](../architecture.md)

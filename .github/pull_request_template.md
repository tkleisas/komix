## What changed

<!-- Describe the user-visible change, the design, and any trade-offs. -->

## Tests

<!-- List the tests added/updated and the behaviours they cover. -->

- [ ] Tests were written first or with the change; they fail without the
      production change.
- [ ] Unit/property/contract tests cover new math, commands, payloads, and error
      paths.
- [ ] Golden/export-parity tests cover new rendering, if applicable.
- [ ] Instrumented tests cover the primary gesture/flow, if applicable.
- [ ] Undo/redo, persistence, migration, cancellation, and concurrency are
      covered where relevant.

## Maintainability

- [ ] No production file over 500 lines (target 300); no class over 300 (target
      200); no function over 50 (target 30); no composable over 120 (target 80).
- [ ] Cyclomatic complexity ≤ 10 and nesting ≤ 3.
- [ ] Responsibilities are split into focused collaborators; no god class.
- [ ] Module boundaries and dependency direction are respected.
- [ ] Public API is minimal; `internal` used where possible.
- [ ] No new suppression without a reason and a linked issue.

## Quality gates

- [ ] Detekt, ktlint, Android lint, architecture tests, and size checks pass.
- [ ] Coverage floors pass; new/changed code is covered.
- [ ] Performance budgets measured if on the drawing/export path.
- [ ] Accessibility labels and localization resources are present.
- [ ] Guides/selection are excluded from export; layer export flags respected.

## Documentation

- [ ] Docs/ADRs/changelog updated for behaviour, contracts, or decisions.
- [ ] No secrets, keystores, or signing material committed.
- [ ] Release notes considered (user-visible change or migration).

## Notes for reviewers

<!-- Anything risky, deferred, or intentionally out of scope. -->

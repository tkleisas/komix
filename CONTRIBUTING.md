# Contributing to Komix

Komix is GPL-3.0-or-later and uses the Developer Certificate of Origin (DCO).
Contributions are welcome, but the engineering rules are strict by design.

## Before you start

Read:

- [Product plan](PLAN.md)
- [Architecture](docs/architecture.md)
- [Domain model](docs/domain-model.md)
- [Testing strategy](docs/testing.md)
- [Engineering baselines](docs/engineering-baselines.md)
- [Versioning and releases](docs/releasing.md)

If your change alters the domain model, rendering contract, storage format, or
performance budget, open an ADR first.

## Development rules

- **Tests first.** Write a failing test, verify it fails for the right reason,
  then implement. Tests and production code land together. Bug fixes start with
  a regression test.
- **Extensive tests.** Unit, property, contract, golden, instrumented,
  export-parity, fuzz, concurrency, and migration tests as applicable.
- **No god classes.** Production files target 300 lines (hard limit 500), classes
  target 200 (hard limit 300), functions target 30 (hard limit 50), composables
  target 80 (hard limit 120).
- **Keep boundaries.** Features do not depend on features; domain modules stay
  pure Kotlin; rendering goes through the shared painter; persistence goes
  through stores.
- **Quality gates.** Detekt, ktlint, Android lint, architecture tests, size
  checks, and coverage floors must pass.
- **Small changes.** Separate refactors from behaviour changes. Public API is
  minimal and documented.
- **No secrets.** Never commit keystores, passwords, signing properties, or user
  data.

## Pull requests

1. Fork the repository and create a focused branch.
2. Write the test list and the tests first.
3. Run the checks available at the time (`python3 scripts/check_docs.py`,
   `python3 -m unittest scripts.test_version`, and `./gradlew check` once the
   Gradle project exists).
4. Fill in the pull request template, including test evidence and any budget
   exception.
5. Sign off every commit:

   ```bash
   git commit -s -m "Add panel scene transform"
   ```

   The sign-off certifies the Developer Certificate of Origin. Contributions
   without a sign-off cannot be merged.

## License

By contributing, you agree that your contribution is licensed under
GPL-3.0-or-later.

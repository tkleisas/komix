# Versioning, CI, and releases

Komix uses semantic versioning driven by git tags. A tag is the only source of
truth for a release. Merged code is not a release; a pushed `v*` tag is.

## Versioning policy

- Semantic Versioning 2.0.0 (`MAJOR.MINOR.PATCH`).
- Release tags are `vMAJOR.MINOR.PATCH`, for example `v0.1.0`.
- Pre-releases use `vMAJOR.MINOR.PATCH-alpha.N`, `-beta.N`, or `-rc.N`.
- The first release is `v0.1.0`, cut when the 0.1.0 foundation milestone is
  complete. The design baseline itself is intentionally untagged.
- `0.y.z` means the public API and file formats may still change in a minor
  release. Patch releases are fixes. `1.0.0` marks format and API stability.
- Tags are immutable. Never move, delete, or reuse a release tag; cut a new
  patch version instead.
- Stable releases come from `main`. A release workflow may be re-run for an
  existing tag from the Actions UI.
- Pre-releases are marked as GitHub pre-releases and are not "latest".

### Android version fields

`versionName` is the tag without the leading `v`:

| Tag | versionName | Pre-release |
|---|---|---|
| `v0.1.0-alpha.1` | `0.1.0-alpha.1` | yes |
| `v0.1.0-beta.2` | `0.1.0-beta.2` | yes |
| `v0.1.0-rc.1` | `0.1.0-rc.1` | yes |
| `v0.1.0` | `0.1.0` | no |
| `v0.1.1` | `0.1.1` | no |
| `v0.2.0` | `0.2.0` | no |

`versionCode` must be monotonic. It is computed from the tag:

```text
base      = major * 1_000_000 + minor * 10_000 + patch * 100
alpha.N   = base + N            (N = 1..19)
beta.N    = base + 20 + N       (N = 1..29)
rc.N      = base + 50 + N       (N = 1..48)
stable    = base + 99
```

Examples:

| Tag | versionCode |
|---|---:|
| `v0.1.0-alpha.1` | 10 001 |
| `v0.1.0-beta.1` | 10 021 |
| `v0.1.0-rc.1` | 10 051 |
| `v0.1.0` | 10 099 |
| `v0.1.1-alpha.1` | 10 101 |
| `v0.1.1` | 10 199 |
| `v0.2.0` | 20 099 |

Constraints:

- `minor` and `patch` are 0..99. Bump the next component if a limit is reached.
- Pre-release numbers must fit their slot; do not exceed the ranges above.
- Build metadata (`+...`) is not accepted in release tags.
- Only `alpha`, `beta`, and `rc` pre-release labels are accepted.
- `scripts/version.py` validates all of this before a build starts.

Untagged local builds get `0.1.0-SNAPSHOT+<sha>` (or the next patch/base version
after tags exist) and a development versionCode. Only tag builds are published.

## CI and CD

### Continuous integration

`.github/workflows/ci.yml` runs on pushes to `main`, pull requests, and manual
dispatch:

- documentation link/required-file/ADR-index check,
- Kotlin file-size budget check and versioning unit tests,
- Gradle `check`, lint, detekt, ktlint, Kover verification, Konsist architecture
  tests, unit tests, and debug/test APK builds,
- instrumentation tests in an API 29/API 35 emulator matrix, with failure
  reports.

### Release pipeline

`.github/workflows/release.yml` runs on a `v*` tag push (or manual dispatch for an
existing tag):

1. Checkout the tagged commit with full history.
2. Validate the tag with `scripts/version.py --validate-tag`.
3. Resolve `versionName`, `versionCode`, and pre-release status.
4. Require the release signing secrets and run documentation, size, versioning,
   and Gradle checks.
5. Build `:app:assembleRelease` and `:app:bundleRelease`, collect artifacts, and
   generate `SHA256SUMS`.
6. Create or update the GitHub Release with generated notes. Pre-release tags are
   marked as pre-releases.

Artifacts, once the app exists:

- `komix-<versionName>.apk`
- `komix-<versionName>.aab`
- `SHA256SUMS`

## Release procedure

1. Ensure `main` is green in CI.
2. Move the `CHANGELOG.md` entries from `Unreleased` into the new version section.
3. Confirm the version number and pre-release label:
   - `0.1.0` for the first foundation release,
   - `0.1.1` for fixes,
   - `0.2.0` for the figure scaffolding milestone,
   - `0.1.0-beta.1` for a beta.
4. From a clean `main` checkout, run:

   ```bash
   scripts/release.sh 0.1.0
   ```

   The script checks the clean tree, branch, tag format, docs, and versioning
   tests, then creates an annotated tag and pushes it.
5. The release workflow builds and publishes the GitHub Release.
6. Verify the release page, artifacts, checksums, and (once the app exists) install
   the APK on the target tablet.

Manual tag creation is not the normal path. If it is ever needed, use the same
annotated tag format and let the workflow publish it.

## Scripts

### `scripts/version.py`

```bash
python3 scripts/version.py --json                 # current/snapshot version
python3 scripts/version.py --tag v0.2.0 --json   # release version
python3 scripts/version.py --tag v0.2.0 --name   # 0.2.0
python3 scripts/version.py --tag v0.2.0 --code   # 20099
python3 scripts/version.py --validate-tag v0.2.0
```

### `scripts/test_version.py`

```bash
python3 -m unittest scripts.test_version -v
```

Covers tag parsing, versionCode mapping, ordering, and invalid tags.

### `scripts/check_docs.py`

```bash
python3 scripts/check_docs.py
```

Checks required documents, local Markdown links, and that every ADR is listed in
the architecture index.

### `scripts/release.sh`

```bash
scripts/release.sh 0.1.0
```

Requires a clean `main` checkout and a configured `origin` remote. It creates an
annotated tag and pushes it.

## Signing secrets

The release workflow expects these repository secrets once the Android app is
built:

| Secret | Meaning |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 of the release keystore (`.p12` or `.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

The workflow decodes the keystore to `$RUNNER_TEMP/komix-release.p12` and passes
Gradle properties. For a local signed build, an external properties file can be
supplied without putting signing material in the repository:

```bash
./gradlew :app:assembleRelease :app:bundleRelease \
  -Pkomix.signingProperties="$HOME/.comix/gradle.properties" \
  -Pkomix.versionName=0.1.0 \
  -Pkomix.versionCode=10099
```

The properties file contains `komix.keystoreFile`, `komix.keystorePassword`,
`komix.keyAlias`, and `komix.keyPassword`. Back up the keystore and its
credentials securely; Android requires the same signing identity for updates.

The app build script also reads the release fields directly:

```kotlin
val komixVersionName = providers.gradleProperty("komix.versionName")
    .orElse("0.1.0-SNAPSHOT")
val komixVersionCode = providers.gradleProperty("komix.versionCode")
    .orElse("1")
    .map(String::toInt)

android {
    defaultConfig {
        versionName = komixVersionName.get()
        versionCode = komixVersionCode.get()
    }

    signingConfigs {
        create("release") {
            storeFile = providers.gradleProperty("komix.keystoreFile").orNull
                ?.let(::file)
            storePassword = providers.gradleProperty("komix.keystorePassword").orNull
            keyAlias = providers.gradleProperty("komix.keyAlias").orNull
            keyPassword = providers.gradleProperty("komix.keyPassword").orNull
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }
}
```

Never commit the keystore or passwords. Release signing material stays in the
repository secrets and, for local release builds, outside version control.

## Hotfixes and rollbacks

- A hotfix is a new patch tag from a commit on `main`; do not retag.
- If a release is bad, publish a fixed patch version and mark the previous
  release as "bad" in the release notes; do not delete the tag.
- A GitHub Release can be marked as a pre-release or edited after publication,
  but the tag and artifacts must remain immutable.
- If the release workflow fails after the tag is pushed, fix the workflow or
  re-run it from Actions; the tag stays.

## Tag protection

Recommended repository settings:

- Protect `v*` tags; only maintainers can create them.
- Require CI to pass before merging to `main`.
- Require signed commits/tags if the team uses signing.
- Restrict release workflow re-runs to maintainers.

## Current status

The `v1.29.0` feature release adds per-stroke undo entries, page/panel-aware
undo and redo, 200-step history, preset colour palettes with skin tones and
recent colours, a custom colour picker, tap-to-recolour fills, and quick brush
size and zoom controls. The `v1.29.1` and `v1.29.2` patches stabilize small-screen
instrumentation coverage for the taller palette dialogs and canvas-centred pinch
zoom. The `v1.29.3` patch fixes undo clearing the active scene viewport (which
made the panel look blank until switching panels) and preserves zoom across
undo. The `v1.29.4` patch hardens tool switching so the Pen tool always replaces
the previous Lasso Fill input surface and clears stale gesture/recolour state.
The `v1.30.0` feature release adds left/right hand and foot versions and fixes
flood fill stopping short of ink lines. The `v1.30.1` patch fixes bubble and
caption text being shifted left by double horizontal centring, restoring
centred text inside the bubble and outlined PDF text paths. The full 100-test
suite passes and the API 29/API 35 CI matrix remains green. No outstanding
milestone backlog remains.

Latest release: <https://github.com/tkleisas/komix/releases/tag/v1.30.1>

The signed test key is stored outside the repository; its passwords live only in
GitHub Actions secrets and the local `~/.config/komix/release-signing.properties`
file.

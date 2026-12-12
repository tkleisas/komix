#!/usr/bin/env bash
#
# Cut a Komix release tag. The release workflow publishes the GitHub Release
# after the tag is pushed.
#
# Usage:
#   scripts/release.sh 0.1.0
#   scripts/release.sh v0.1.0 --yes
#   CI=true scripts/release.sh 0.1.0

set -euo pipefail

cd "$(dirname "$0")/.."

raw_version="${1:-}"
auto_yes="${2:-}"

if [[ -z "$raw_version" ]]; then
  echo "usage: scripts/release.sh X.Y.Z [--yes]" >&2
  exit 2
fi

version="${raw_version#v}"
tag="v${version}"

python3 scripts/version.py --validate-tag "$tag"

if [[ -n "$(git status --porcelain)" ]]; then
  echo "error: working tree is not clean; commit or stash changes first" >&2
  git status --short
  exit 1
fi

branch="$(git branch --show-current)"
if [[ "$branch" != "main" ]]; then
  echo "error: releases are cut from main (currently on '$branch')" >&2
  exit 1
fi

if ! git remote get-url origin >/dev/null 2>&1; then
  echo "error: no 'origin' remote configured" >&2
  exit 1
fi

if git rev-parse --verify --quiet "refs/tags/$tag" >/dev/null; then
  echo "error: tag $tag already exists locally; tags are immutable" >&2
  exit 1
fi

if git ls-remote --tags origin "refs/tags/$tag" | grep -q .; then
  echo "error: tag $tag already exists on origin; tags are immutable" >&2
  exit 1
fi

if git rev-parse --verify --quiet origin/main >/dev/null; then
  if [[ "$(git rev-parse HEAD)" != "$(git rev-parse origin/main)" ]]; then
    echo "error: HEAD is not in sync with origin/main; push main first" >&2
    exit 1
  fi
fi

echo "Running documentation and versioning checks..."
python3 scripts/check_docs.py
python3 -m unittest scripts.test_version

if [[ -x ./gradlew ]]; then
  echo "Running Gradle check..."
  ./gradlew check --no-daemon
else
  echo "No Gradle wrapper yet; docs-only release checks passed."
fi

if [[ "$auto_yes" != "--yes" && "${CI:-}" != "true" ]]; then
  read -r -p "Create and push $tag? [y/N] " answer
  if [[ "$answer" != "y" && "$answer" != "Y" ]]; then
    echo "aborted"
    exit 1
  fi
fi

git tag -a "$tag" -m "Komix $version"
git push origin "$tag"

echo "Pushed $tag."
echo "The release workflow will publish the GitHub Release."

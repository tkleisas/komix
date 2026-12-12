#!/usr/bin/env python3
"""Komix versioning.

Release tags are ``vMAJOR.MINOR.PATCH`` with optional
``-alpha.N``, ``-beta.N``, or ``-rc.N`` pre-release suffixes. The git tag is the
source of truth for a release. Untagged builds get a deterministic snapshot
name and a development versionCode.

Android versionCode mapping (minor and patch are limited to 0..99):

    base          = major * 1_000_000 + minor * 10_000 + patch * 100
    alpha.N       = base + N                 (N = 1..19)
    beta.N        = base + 20 + N            (N = 1..29)
    rc.N          = base + 50 + N            (N = 1..48)
    stable        = base + 99

This is monotonic for normal version progression: 0.1.0-alpha.1 <
0.1.0-beta.1 < 0.1.0-rc.1 < 0.1.0 < 0.1.1-alpha.1 < 0.1.1.
"""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
from dataclasses import dataclass
from typing import Optional

SEMVER_RE = re.compile(
    r"^(?P<major>0|[1-9]\d*)\.(?P<minor>0|[1-9]\d*)\.(?P<patch>0|[1-9]\d*)"
    r"(?:-(?P<pre>alpha|beta|rc)\.(?P<pre_n>0|[1-9]\d*))?$"
)
TAG_RE = re.compile(r"^v(?P<semver>.+)$")
MAX_MINOR_PATCH = 99
MAX_VERSION_CODE = 2_100_000_000
PRE_RELEASES = {
    "alpha": (1, 19, 0),
    "beta": (1, 29, 20),
    "rc": (1, 48, 50),
}
PRE_RANK = {"alpha": 0, "beta": 1, "rc": 2}
STABLE_SUFFIX = 99
DEFAULT_START = (0, 1, 0)


@dataclass(frozen=True)
class Version:
    major: int
    minor: int
    patch: int
    pre: Optional[str] = None
    pre_n: Optional[int] = None

    @property
    def base(self) -> str:
        return f"{self.major}.{self.minor}.{self.patch}"

    @property
    def name(self) -> str:
        if self.pre is None:
            return self.base
        return f"{self.base}-{self.pre}.{self.pre_n}"

    @property
    def is_prerelease(self) -> bool:
        return self.pre is not None

    @property
    def base_code(self) -> int:
        if self.minor > MAX_MINOR_PATCH or self.patch > MAX_MINOR_PATCH:
            raise ValueError("minor and patch must be between 0 and 99")
        code = self.major * 1_000_000 + self.minor * 10_000 + self.patch * 100
        if code > MAX_VERSION_CODE:
            raise ValueError("versionCode would exceed the Android maximum")
        return code

    @property
    def version_code(self) -> int:
        base = self.base_code
        if self.pre is None:
            code = base + STABLE_SUFFIX
        else:
            low, high, offset = PRE_RELEASES[self.pre]
            number = self.pre_n if self.pre_n is not None else low
            if not low <= number <= high:
                raise ValueError(f"{self.pre} number must be between {low} and {high}")
            code = base + offset + number
        if code > MAX_VERSION_CODE:
            raise ValueError("versionCode would exceed the Android maximum")
        return code


def parse_tag(tag: str) -> Version:
    """Parse a release tag such as ``v0.1.0`` or ``v0.2.0-rc.1``."""
    match = TAG_RE.match(tag)
    if not match:
        raise ValueError(f"release tag must start with 'v': {tag!r}")
    match = SEMVER_RE.match(match.group("semver"))
    if not match:
        raise ValueError(
            "release tag must be vMAJOR.MINOR.PATCH with an optional "
            f"-alpha.N/-beta.N/-rc.N suffix: {tag!r}"
        )
    version = Version(
        major=int(match.group("major")),
        minor=int(match.group("minor")),
        patch=int(match.group("patch")),
        pre=match.group("pre"),
        pre_n=int(match.group("pre_n")) if match.group("pre_n") is not None else None,
    )
    # Validate ranges now so a bad tag fails before a build starts.
    _ = version.version_code
    return version


def version_sort_key(version: Version) -> tuple[int, int, int, int, int, int]:
    """Stable releases sort above their pre-releases."""
    return (
        version.major,
        version.minor,
        version.patch,
        1 if version.pre is None else 0,
        PRE_RANK.get(version.pre or "", -1),
        version.pre_n or 0,
    )


def next_patch(version: Version) -> Version:
    """Next patch version, carrying minor/major at 99."""
    major, minor, patch = version.major, version.minor, version.patch + 1
    if patch > MAX_MINOR_PATCH:
        patch = 0
        minor += 1
    if minor > MAX_MINOR_PATCH:
        minor = 0
        major += 1
    return Version(major=major, minor=minor, patch=patch)


def _run_git(*args: str) -> str:
    try:
        result = subprocess.run(
            ["git", *args],
            capture_output=True,
            text=True,
            check=False,
        )
    except FileNotFoundError as exc:
        raise RuntimeError("git is not installed") from exc
    if result.returncode != 0:
        raise RuntimeError(result.stderr.strip() or "git command failed")
    return result.stdout.strip()


def _tags_pointing_at_head() -> list[tuple[str, Version]]:
    try:
        output = _run_git("tag", "--points-at", "HEAD")
    except RuntimeError:
        return []
    versions: list[tuple[str, Version]] = []
    for line in output.splitlines():
        tag = line.strip()
        if not tag:
            continue
        try:
            versions.append((tag, parse_tag(tag)))
        except ValueError:
            continue
    return versions


def _latest_semver_tag() -> Optional[tuple[str, Version]]:
    try:
        output = _run_git("tag", "--list")
    except RuntimeError:
        return None
    versions: list[tuple[str, Version]] = []
    for line in output.splitlines():
        tag = line.strip()
        if not tag:
            continue
        try:
            versions.append((tag, parse_tag(tag)))
        except ValueError:
            continue
    if not versions:
        return None
    return max(versions, key=lambda item: version_sort_key(item[1]))


def _short_sha() -> str:
    try:
        return _run_git("rev-parse", "--short=8", "HEAD")
    except RuntimeError:
        return "local"


def _snapshot() -> tuple[Version, str, int, bool, Optional[str]]:
    """Return base version, display name, code, prerelease flag, tag."""
    tagged = _tags_pointing_at_head()
    if tagged:
        tag, version = max(tagged, key=lambda item: version_sort_key(item[1]))
        return version, version.name, version.version_code, version.is_prerelease, tag

    latest = _latest_semver_tag()
    if latest is None:
        base = Version(*DEFAULT_START)
    elif latest[1].is_prerelease:
        # Stay on the same base version until it is released stable.
        base = Version(latest[1].major, latest[1].minor, latest[1].patch)
    else:
        base = next_patch(latest[1])

    sha = _short_sha()
    return (
        base,
        f"{base.name}-SNAPSHOT+{sha}",
        base.base_code,
        True,
        None,
    )


def resolve(tag: Optional[str]) -> dict[str, object]:
    if tag is not None:
        version = parse_tag(tag)
        return {
            "name": version.name,
            "baseVersion": version.base,
            "versionCode": version.version_code,
            "prerelease": version.is_prerelease,
            "tagged": True,
            "tag": tag,
        }
    base, name, code, prerelease, resolved_tag = _snapshot()
    return {
        "name": name,
        "baseVersion": base.base,
        "versionCode": code,
        "prerelease": prerelease,
        "tagged": resolved_tag is not None,
        "tag": resolved_tag,
    }


def _print_value(value: object, as_json: bool, field: Optional[str]) -> None:
    if as_json:
        print(json.dumps(value, indent=2, sort_keys=True))
        return
    if field is None:
        print(json.dumps(value, indent=2, sort_keys=True))
        return
    result = value[field]  # type: ignore[index]
    if isinstance(result, bool):
        print("true" if result else "false")
    else:
        print(result)


def main(argv: Optional[list[str]] = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--tag", help="release tag to use, e.g. v0.1.0")
    parser.add_argument(
        "--validate-tag",
        metavar="TAG",
        help="validate a release tag and exit",
    )
    parser.add_argument("--name", action="store_true", help="print versionName")
    parser.add_argument("--code", action="store_true", help="print versionCode")
    parser.add_argument(
        "--prerelease", action="store_true", help="print whether this is a pre-release"
    )
    parser.add_argument("--json", action="store_true", help="print a JSON object")
    args = parser.parse_args(argv)

    try:
        if args.validate_tag is not None:
            version = parse_tag(args.validate_tag)
            print(f"valid: {args.validate_tag} -> {version.name} ({version.version_code})")
            return 0

        resolved = resolve(args.tag)
        # Precedence: explicit JSON, then the first requested scalar field.
        if args.json:
            _print_value(resolved, as_json=True, field=None)
        elif args.name:
            _print_value(resolved, as_json=False, field="name")
        elif args.code:
            _print_value(resolved, as_json=False, field="versionCode")
        elif args.prerelease:
            _print_value(resolved, as_json=False, field="prerelease")
        else:
            _print_value(resolved, as_json=True, field=None)
        return 0
    except (ValueError, RuntimeError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())

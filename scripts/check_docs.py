#!/usr/bin/env python3
"""Check the Komix documentation tree.

- required documents exist,
- every relative Markdown link resolves,
- every ADR is listed in the architecture ADR index.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

REQUIRED = [
    "README.md",
    "PLAN.md",
    "CONTRIBUTING.md",
    "CHANGELOG.md",
    "LICENSE",
    "THIRD_PARTY_NOTICES.md",
    "docs/architecture.md",
    "docs/glossary.md",
    "docs/ux-flows.md",
    "docs/domain-model.md",
    "docs/scaffolding.md",
    "docs/color-and-halftone.md",
    "docs/lettering.md",
    "docs/camera-video.md",
    "docs/testing.md",
    "docs/engineering-baselines.md",
    "docs/releasing.md",
    "docs/adr/0001-tech-stack-and-mnote-reuse.md",
    "docs/adr/0002-panels-scenes-and-layers.md",
    "docs/adr/0003-scaffolding.md",
    "docs/adr/0004-color-and-halftone.md",
    "docs/adr/0005-lettering.md",
    "docs/adr/0006-camera-video.md",
    "docs/adr/0007-local-data-and-format.md",
    "docs/adr/0008-tdd-and-maintainability.md",
    "docs/adr/0009-document-history-and-project-ownership.md",
]

LINK_RE = re.compile(r"\]\(([^)]+)\)")


def fail(message: str, errors: list[str]) -> None:
    errors.append(message)


def check_links(errors: list[str]) -> int:
    count = 0
    for path in sorted(ROOT.rglob("*.md")):
        text = path.read_text(encoding="utf-8")
        for match in LINK_RE.finditer(text):
            target = match.group(1).strip()
            if not target or target.startswith(("http://", "https://", "mailto:", "#")):
                continue
            target = target.split("#", 1)[0]
            if not target:
                continue
            count += 1
            resolved = (path.parent / target).resolve()
            try:
                resolved.relative_to(ROOT)
            except ValueError:
                fail(f"{path.relative_to(ROOT)}: link escapes the repository: {target}", errors)
                continue
            if not resolved.exists():
                fail(f"{path.relative_to(ROOT)}: missing link target: {target}", errors)
    return count


def check_adr_index(errors: list[str]) -> int:
    index = (ROOT / "docs/architecture.md").read_text(encoding="utf-8")
    count = 0
    for path in sorted((ROOT / "docs/adr").glob("*.md")):
        count += 1
        if path.name not in index:
            fail(f"docs/architecture.md: ADR not listed in index: {path.name}", errors)
    return count


def main() -> int:
    errors: list[str] = []
    for relative in REQUIRED:
        if not (ROOT / relative).exists():
            fail(f"missing required document: {relative}", errors)

    link_count = check_links(errors)
    adr_count = check_adr_index(errors)

    if errors:
        print("Documentation check failed:", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1

    print(
        f"Documentation OK: {len(list(ROOT.rglob('*.md')))} Markdown files, "
        f"{link_count} local links, {adr_count} ADRs."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())

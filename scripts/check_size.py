#!/usr/bin/env python3
"""Reject oversized Kotlin source files. Class/method budgets are in Detekt."""

from __future__ import annotations

import sys
from pathlib import Path

MAIN_LIMIT = 800
TEST_LIMIT = 1200


def limit_for(path: Path) -> int:
    parts = set(path.parts)
    return TEST_LIMIT if parts & {"test", "androidTest"} else MAIN_LIMIT


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    failures: list[str] = []
    checked = 0
    for path in sorted(root.glob("**/src/**/*.kt")):
        if "build" in path.parts:
            continue
        checked += 1
        lines = len(path.read_text(encoding="utf-8").splitlines())
        limit = limit_for(path)
        if lines > limit:
            failures.append(f"{path.relative_to(root)}: {lines} lines (limit {limit})")
    if failures:
        for failure in failures:
            print(f"Source size violation: {failure}", file=sys.stderr)
        return 1
    print(f"Source size OK: {checked} Kotlin files within file budgets.")
    print("Class and method budgets are enforced by Detekt LargeClass/LongMethod.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

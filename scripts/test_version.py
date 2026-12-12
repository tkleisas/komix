"""Tests for the Komix versioning rules."""

from __future__ import annotations

import unittest

from scripts.version import Version, next_patch, parse_tag, version_sort_key


class ParseTagTest(unittest.TestCase):
    def test_stable(self) -> None:
        version = parse_tag("v0.1.0")
        self.assertEqual("0.1.0", version.name)
        self.assertFalse(version.is_prerelease)
        self.assertEqual(10_099, version.version_code)
        self.assertEqual((0, 1, 0, 1, -1, 0), version_sort_key(version))

    def test_alpha(self) -> None:
        version = parse_tag("v0.1.0-alpha.1")
        self.assertEqual("0.1.0-alpha.1", version.name)
        self.assertTrue(version.is_prerelease)
        self.assertEqual(10_001, version.version_code)

    def test_beta(self) -> None:
        version = parse_tag("v0.1.0-beta.2")
        self.assertEqual("0.1.0-beta.2", version.name)
        self.assertEqual(10_022, version.version_code)

    def test_rc(self) -> None:
        version = parse_tag("v0.1.0-rc.1")
        self.assertEqual("0.1.0-rc.1", version.name)
        self.assertEqual(10_051, version.version_code)

    def test_later_versions(self) -> None:
        self.assertEqual(10_199, parse_tag("v0.1.1").version_code)
        self.assertEqual(20_099, parse_tag("v0.2.0").version_code)
        self.assertEqual(1_000_099, parse_tag("v1.0.0").version_code)

    def test_prerelease_order(self) -> None:
        tags = [
            "v0.1.0",
            "v0.1.0-rc.1",
            "v0.1.0-beta.1",
            "v0.1.0-alpha.1",
        ]
        ordered = sorted((parse_tag(tag) for tag in tags), key=version_sort_key)
        self.assertEqual(
            [
                "0.1.0-alpha.1",
                "0.1.0-beta.1",
                "0.1.0-rc.1",
                "0.1.0",
            ],
            [version.name for version in ordered],
        )

    def test_version_codes_are_monotonic(self) -> None:
        names = [
            "v0.1.0-alpha.1",
            "v0.1.0-beta.1",
            "v0.1.0-rc.1",
            "v0.1.0",
            "v0.1.1-alpha.1",
            "v0.1.1",
            "v0.2.0",
        ]
        codes = [parse_tag(name).version_code for name in names]
        self.assertEqual(codes, sorted(codes))
        self.assertEqual(len(codes), len(set(codes)))


class InvalidTagTest(unittest.TestCase):
    def assert_invalid(self, tag: str) -> None:
        with self.assertRaises(ValueError):
            parse_tag(tag)

    def test_missing_v(self) -> None:
        self.assert_invalid("0.1.0")

    def test_incomplete(self) -> None:
        self.assert_invalid("v0.1")
        self.assert_invalid("v0")

    def test_leading_zero(self) -> None:
        self.assert_invalid("v01.1.0")
        self.assert_invalid("v0.01.0")
        self.assert_invalid("v0.1.00")

    def test_unknown_prerelease(self) -> None:
        self.assert_invalid("v0.1.0-preview.1")
        self.assert_invalid("v0.1.0-rc")
        self.assert_invalid("v0.1.0-rc.0")
        self.assert_invalid("v0.1.0-rc.49")

    def test_minor_patch_limit(self) -> None:
        self.assert_invalid("v0.100.0")
        self.assert_invalid("v0.1.100")

    def test_version_code_upper_bound(self) -> None:
        self.assert_invalid("v2100.0.0")
        self.assert_invalid("v2100.0.0-alpha.1")

    def test_build_metadata_not_accepted(self) -> None:
        self.assert_invalid("v0.1.0+build.1")


class NextPatchTest(unittest.TestCase):
    def test_patch(self) -> None:
        self.assertEqual("0.1.1", next_patch(Version(0, 1, 0)).name)

    def test_patch_carry(self) -> None:
        self.assertEqual("0.2.0", next_patch(Version(0, 1, 99)).name)

    def test_minor_carry(self) -> None:
        self.assertEqual("1.0.0", next_patch(Version(0, 99, 99)).name)


if __name__ == "__main__":
    unittest.main()

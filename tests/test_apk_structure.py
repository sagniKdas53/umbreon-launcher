"""Static analysis tests for the stripped Umbreon Launcher APK.

These tests verify APK structure, package inventory, and manifest contents.
No Android device or emulator required — pure static analysis.
Uses only the Python standard library (unittest).
"""

import os
import sys
import unittest
import zipfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
APK_DIR = REPO_ROOT


class TestApkIdentity(unittest.TestCase):
    """Verify the stripped APK is structurally valid."""

    def test_stripped_apk_exists(self):
        apk = APK_DIR / "Umbreon-Launcher-Stripped.apk"
        self.assertTrue(apk.exists(), f"Missing {apk}")
        self.assertGreater(apk.stat().st_size, 0)

    def test_stripped_apk_is_valid_zip(self):
        apk = APK_DIR / "Umbreon-Launcher-Stripped.apk"
        with zipfile.ZipFile(apk) as z:
            bad = z.testzip()
            self.assertIsNone(bad, f"Corrupt entry in {apk}: {bad}")

    def test_stripped_apk_has_dex_files(self):
        apk = APK_DIR / "Umbreon-Launcher-Stripped.apk"
        with zipfile.ZipFile(apk) as z:
            names = z.namelist()
            self.assertIn("classes.dex", names)
            self.assertIn("classes2.dex", names)

    def test_baseline_exists(self):
        apk = APK_DIR / "Evie-modern-unsigned.apk"
        self.assertTrue(apk.exists(), f"Missing baseline {apk}")

    def test_stripped_smaller_or_equal(self):
        baseline = (APK_DIR / "Evie-modern-unsigned.apk").stat().st_size
        stripped = (APK_DIR / "Umbreon-Launcher-Stripped.apk").stat().st_size
        self.assertLessEqual(
            stripped, baseline,
            f"Stripped APK ({stripped}) should be <= baseline ({baseline})"
        )


class TestPackageRemoval(unittest.TestCase):
    """Verify that bloat packages were actually removed from the stripped smali."""

    SMALI_DIR = APK_DIR / "apktool_output" / "smali"

    # Packages that should NOT exist in the stripped output
    REMOVED_PACKAGES = [
        "com/crashlytics",
        "com/fabric",
        "com/google/android/gms/ads",
        "com/google/android/gms/ads/lite",
        "com/linkedin",
        "com/google/android/youtube",
        "com/vtap",            # AOL One
        "com/unity3d",         # Unity ads
        "com/vungle",          # Vungle ads
        "com/voxel/launcher3/sidescreen",  # full sidescreen (alt path)
    ]

    # Packages that SHOULD still exist (core launcher)
    KEPT_PACKAGES = [
        "com/voxel/launcher3",
        "com/voxel/simplesearchlauncher",
    ]

    def _smali_dir_exists(self, path: str) -> bool:
        return (self.SMALI_DIR / path).is_dir()

    def test_removed_packages_absent(self):
        missing = []
        for pkg in self.REMOVED_PACKAGES:
            if self._smali_dir_exists(pkg):
                missing.append(pkg)
        self.assertEqual(
            missing, [],
            f"These packages should have been removed but are still present: {missing}"
        )

    def test_kept_packages_present(self):
        absent = []
        for pkg in self.KEPT_PACKAGES:
            if not self._smali_dir_exists(pkg):
                absent.append(pkg)
        self.assertEqual(
            absent, [],
            f"These core packages should be present but are missing: {absent}"
        )

    def test_sidescreen_stubs_bounded(self):
        """Residual sidescreen stub classes should be minimal (dead code)."""
        side = self.SMALI_DIR / "com/voxel/simplesearchlauncher/sidescreen"
        if side.is_dir():
            files = list(side.rglob("*.smali"))
            self.assertLessEqual(
                len(files), 5,
                f"Too many sidescreen stubs remain: {len(files)} files"
            )


class TestManifestIntegrity(unittest.TestCase):
    """Verify the manifest is intact and no forbidden components remain."""

    MANIFEST = APK_DIR / "apktool_output" / "AndroidManifest.xml"

    FORBIDDEN_PERMISSIONS = [
        "com.crashlytics",
        "com.fabric",
        "com.google.android.ads",
        "com.linkedin",
        "com.vtap",
        "com.unity3d",
        "com.vungle",
    ]

    def test_manifest_exists(self):
        self.assertTrue(self.MANIFEST.exists(), f"Missing {self.MANIFEST}")

    def test_manifest_has_core_activities(self):
        text = self.MANIFEST.read_text()
        self.assertIn("com.voxel.launcher3.Launcher", text,
                       "Main launcher activity missing")
        self.assertIn("android.intent.action.MAIN", text,
                       "Main action missing")
        self.assertIn("android.intent.category.HOME", text,
                       "Home category missing")

    def test_no_bloat_permissions(self):
        text = self.MANIFEST.read_text()
        for perm in self.FORBIDDEN_PERMISSIONS:
            self.assertNotIn(
                perm, text,
                f"Bloat permission still in manifest: {perm}"
            )


class TestDexStripping(unittest.TestCase):
    """Verify the stripped dex is smaller than the original."""

    def test_stripped_dex_smaller(self):
        orig = APK_DIR / "apk_contents" / "classes.dex"
        stripped = APK_DIR / "fresh_apk" / "classes.dex"
        self.assertTrue(orig.exists() and stripped.exists())
        self.assertLess(
            stripped.stat().st_size, orig.stat().st_size,
            f"Stripped dex ({stripped.stat().st_size}) should be smaller "
            f"than original ({orig.stat().st_size})"
        )

    def test_dex_size_reduction_reasonable(self):
        orig = (APK_DIR / "apk_contents" / "classes.dex").stat().st_size
        stripped = (APK_DIR / "fresh_apk" / "classes.dex").stat().st_size
        reduction_pct = (1 - stripped / orig) * 100
        self.assertGreater(
            reduction_pct, 5,
            f"Only {reduction_pct:.1f}% reduction — expected >5%"
        )


class TestApkSigning(unittest.TestCase):
    """Verify the APK is signed (self-signed is fine for testing)."""

    def test_apk_has_signature(self):
        apk = APK_DIR / "Umbreon-Launcher-Stripped.apk"
        with zipfile.ZipFile(apk) as z:
            names = z.namelist()
            signed = any(
                "META-INF/" in n and (".RSA" in n or ".SF" in n)
                for n in names
            )
            self.assertTrue(signed, "APK is not signed")


if __name__ == "__main__":
    unittest.main(verbosity=2)
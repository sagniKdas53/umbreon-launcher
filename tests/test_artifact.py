"""Tests that run against the built Umbreon-Launcher.apk.

Skipped with a clear message if the APK has not been built yet
(`tools/build.sh`). Everything here is static analysis -- no device needed --
but unlike the checks it replaces, each one asserts something that would
actually matter on a phone.
"""
import os
import subprocess
import sys
import tempfile
import unittest
import zipfile

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(REPO, 'tools'))

import verify_apk    # noqa: E402
import verify_dex    # noqa: E402

APK = os.path.join(REPO, 'Umbreon-Launcher.apk')
_baseline = {}


def build_baseline():
    """Zip apk_contents/ back into the stock APK, for diffing against."""
    if 'path' in _baseline:
        return _baseline['path']
    tmp = tempfile.mkdtemp()
    out = os.path.join(tmp, 'Evie-original.apk')
    contents = os.path.join(REPO, 'apk_contents')
    subprocess.run(['zip', '-q', '-X', '-0', out, 'resources.arsc'],
                   cwd=contents, check=True)
    subprocess.run(['zip', '-q', '-X', '-r', '-9', out, '.',
                    '-x', 'resources.arsc', '-x', 'META-INF/*'],
                   cwd=contents, check=True)
    _baseline['path'] = out
    return out


@unittest.skipUnless(os.path.exists(APK),
                     'Umbreon-Launcher.apk not built; run tools/build.sh')
class TestBuiltApk(unittest.TestCase):
    """One test per structural check, so a failure names itself."""

    @classmethod
    def setUpClass(cls):
        cls.results = {label: (ok, detail)
                       for ok, label, detail in verify_apk.check_all(APK)}

    def assertCheck(self, label):
        ok, detail = self.results[label]
        self.assertTrue(ok, f'{label}: {detail}')

    def test_signed(self):
        self.assertCheck('APK is signed')

    def test_resources_uncompressed(self):
        # Android 11+ will not install an APK with a deflated resources.arsc.
        self.assertCheck('resources.arsc is uncompressed')

    def test_entries_aligned(self):
        self.assertCheck('every stored entry is aligned')

    def test_no_bloat_components(self):
        self.assertCheck('no ad/feed/telemetry component declared')

    def test_launcher_components_intact(self):
        self.assertCheck('launcher components all still declared')

    def test_no_density_lock(self):
        # <compatible-screens> is why the stock APK reports "not compatible"
        # on phones that are not density 560.
        self.assertCheck('no <compatible-screens> density lock')

    def test_no_ad_or_telemetry_classes(self):
        self.assertCheck('no ad-serving or telemetry classes in the dex')

    def test_valid_zip(self):
        with zipfile.ZipFile(APK) as z:
            self.assertIsNone(z.testzip())

    def test_has_both_dex(self):
        with zipfile.ZipFile(APK) as z:
            self.assertIn('classes.dex', z.namelist())
            self.assertIn('classes2.dex', z.namelist())


@unittest.skipUnless(os.path.exists(APK),
                     'Umbreon-Launcher.apk not built; run tools/build.sh')
class TestNoDanglingReferences(unittest.TestCase):
    """The strip must not have broken a single reference.

    This is the test that stands between a smaller APK and a launcher that
    dies with NoClassDefFoundError once you open the app drawer.
    """

    @classmethod
    def setUpClass(cls):
        base = build_baseline()
        cls.types, cls.methods, _n, _d = verify_dex.analyze(APK)
        cls.base_types, cls.base_methods, _n, _d = verify_dex.analyze(base)

    def test_no_new_unresolved_types(self):
        new = self.types - self.base_types
        self.assertEqual(new, set(), f'strip broke {len(new)} type references')

    def test_no_new_unresolved_methods(self):
        new = self.methods - self.base_methods
        self.assertEqual(new, set(), f'strip broke {len(new)} method references')

    def test_actually_removed_something(self):
        """Guard against a build that silently strips nothing."""
        _t, _m, ours, _d = verify_dex.analyze(APK)
        _t2, _m2, theirs, _d2 = verify_dex.analyze(build_baseline())
        self.assertLess(ours, theirs * 0.9,
                        'expected at least 10% of classes to be gone')


@unittest.skipUnless(os.path.exists(APK),
                     'Umbreon-Launcher.apk not built; run tools/build.sh')
class TestShims(unittest.TestCase):
    """Every shim must still be in the dex under its original name."""

    @classmethod
    def setUpClass(cls):
        cls.types = verify_apk.dex_type_strings(APK)

    def test_shims_present(self):
        for shim in verify_apk.shim_classes():
            self.assertIn(shim, self.types, f'{shim} missing from the dex')

    def test_crashlytics_still_resolvable(self):
        # 33 launcher classes call Crashlytics.logException in catch blocks.
        self.assertIn('Lcom/crashlytics/android/Crashlytics;', self.types)


if __name__ == '__main__':
    unittest.main(verbosity=2)

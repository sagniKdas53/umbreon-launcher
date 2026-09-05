"""Unit tests for the strip pipeline itself.

These run with no APK and no network -- they build tiny smali trees in a temp
directory and check that the analysis does what it claims. The regression test
for desugared lambda names is the important one: an earlier regex missed those
names entirely and the strip deleted 197 classes that surviving code still
referenced.
"""
import os
import sys
import tempfile
import unittest
import zipfile

sys.path.insert(0, os.path.join(os.path.dirname(os.path.dirname(
    os.path.abspath(__file__))), 'tools'))

import patch          # noqa: E402
import smaliref       # noqa: E402
import strip          # noqa: E402
import zipalign       # noqa: E402


def write_class(root, name, body=''):
    path = os.path.join(root, name + '.smali')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        fh.write(f'.class public L{name};\n.super Ljava/lang/Object;\n{body}')
    return path


class TestReferenceExtraction(unittest.TestCase):
    def test_plain_descriptor(self):
        hard, _soft = smaliref.refs_in_text(
            'invoke-static {}, Lcom/foo/Bar;->x()V', {'com/foo/Bar'})
        self.assertIn('com/foo/Bar', hard)

    def test_desugared_lambda_name(self):
        """D8 names lambdas with '-' and '$'; the regex must accept both."""
        cls = 'com/evie/-$$Lambda$View$A8gEL-qPJaT4'
        hard, _soft = smaliref.refs_in_text(
            f'invoke-static {{}}, L{cls};->run()V', {cls})
        self.assertIn(cls, hard)

    def test_string_constant_is_soft_not_hard(self):
        hard, soft = smaliref.refs_in_text(
            'const-string v0, "com.foo.Bar"', {'com/foo/Bar'})
        self.assertNotIn('com/foo/Bar', hard)
        self.assertIn('com/foo/Bar', soft)

    def test_super_and_field_types_count(self):
        hard, _ = smaliref.refs_in_text(
            '.super Lcom/foo/Base;\n.field x:Lcom/foo/Other;',
            {'com/foo/Base', 'com/foo/Other'})
        self.assertEqual(hard, {'com/foo/Base', 'com/foo/Other'})


class TestClosedSet(unittest.TestCase):
    """The deletion set must never contain something kept code points at."""

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.src = self.tmp.name
        os.makedirs(os.path.join(self.src, 'res'))
        with open(os.path.join(self.src, 'AndroidManifest.xml'), 'w') as fh:
            fh.write('<manifest package="is.shortcut"></manifest>')
        self.smali = os.path.join(self.src, 'smali')

    def tearDown(self):
        self.tmp.cleanup()

    def plan(self):
        return strip.plan(self.src)

    def test_isolated_bloat_is_deleted(self):
        write_class(self.smali, 'com/voxel/launcher3/Launcher')
        write_class(self.smali, 'com/crashlytics/android/Alone')
        _d, _r, _s, deletable, boundary = self.plan()
        self.assertIn('com/crashlytics/android/Alone', deletable)
        self.assertEqual(boundary, set())

    def test_referenced_bloat_is_held_back(self):
        write_class(self.smali, 'com/voxel/launcher3/Launcher',
                    'invoke-static {}, Lcom/crashlytics/android/Used;->x()V\n')
        write_class(self.smali, 'com/crashlytics/android/Used')
        _d, _r, _s, deletable, boundary = self.plan()
        self.assertNotIn('com/crashlytics/android/Used', deletable)
        self.assertIn('com/crashlytics/android/Used', boundary)

    def test_hold_back_is_transitive(self):
        """Holding A back must hold back everything A needs, or A breaks."""
        write_class(self.smali, 'com/voxel/launcher3/Launcher',
                    'invoke-static {}, Lcom/crashlytics/android/A;->x()V\n')
        write_class(self.smali, 'com/crashlytics/android/A',
                    'invoke-static {}, Lcom/crashlytics/android/B;->y()V\n')
        write_class(self.smali, 'com/crashlytics/android/B')
        write_class(self.smali, 'com/crashlytics/android/Unreached')
        _d, _r, _s, deletable, _b = self.plan()
        self.assertNotIn('com/crashlytics/android/A', deletable)
        self.assertNotIn('com/crashlytics/android/B', deletable)
        self.assertIn('com/crashlytics/android/Unreached', deletable)

    def test_no_kept_class_references_anything_deleted(self):
        """The invariant the whole design rests on."""
        write_class(self.smali, 'com/voxel/launcher3/Launcher',
                    'invoke-static {}, Lcom/crashlytics/android/A;->x()V\n')
        write_class(self.smali, 'com/crashlytics/android/A',
                    'invoke-static {}, Lcom/aol/B;->y()V\n')
        write_class(self.smali, 'com/aol/B')
        write_class(self.smali, 'com/aol/C')
        defined, refs, _s, deletable, _b = self.plan()
        for kept in set(defined) - deletable:
            self.assertFalse(refs[kept] & deletable,
                             f'{kept} would reference deleted classes')

    def test_layout_referenced_view_survives(self):
        write_class(self.smali, 'com/voxel/launcher3/Launcher')
        write_class(self.smali, 'com/example/CustomView')
        with open(os.path.join(self.src, 'res', 'main.xml'), 'w') as fh:
            fh.write('<com.example.CustomView android:id="@+id/x"/>')
        defined, _r, _s, deletable, _b = self.plan()
        self.assertNotIn('com/example/CustomView', deletable)


class TestStubBodies(unittest.TestCase):
    def test_void(self):
        self.assertIn('return-void', patch.stub_body('()V'))

    def test_boolean_returns_false(self):
        body = patch.stub_body('()Z')
        self.assertIn('const/4 v0, 0x0', body)
        self.assertIn('return v0', body)

    def test_object_returns_null(self):
        self.assertIn('return-object v0', patch.stub_body('()Ljava/lang/String;'))

    def test_array_returns_null(self):
        self.assertIn('return-object v0', patch.stub_body('()[I'))

    def test_wide_uses_two_registers(self):
        body = patch.stub_body('()J')
        self.assertIn('.locals 2', body)
        self.assertIn('return-wide v0', body)


class TestZipalign(unittest.TestCase):
    def test_stored_entries_get_aligned(self):
        tmp = tempfile.TemporaryDirectory()
        src = os.path.join(tmp.name, 'in.zip')
        dst = os.path.join(tmp.name, 'out.zip')
        with zipfile.ZipFile(src, 'w') as z:
            z.writestr('a', b'x' * 3)                    # odd length
            z.writestr(zipfile.ZipInfo('resources.arsc'), b'y' * 7)
            z.writestr('padme.png', b'z' * 5)
        # everything written by writestr defaults to STORED here
        self.assertTrue(zipalign.check(src), 'fixture should start misaligned')
        zipalign.align(src, dst)
        self.assertEqual(zipalign.check(dst), [])
        with zipfile.ZipFile(src) as a, zipfile.ZipFile(dst) as b:
            self.assertEqual([i.filename for i in a.infolist()],
                             [i.filename for i in b.infolist()])
            for name in a.namelist():
                self.assertEqual(a.read(name), b.read(name))
        tmp.cleanup()


if __name__ == '__main__':
    unittest.main(verbosity=2)

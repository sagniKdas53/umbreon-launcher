"""Reference extraction for a baksmali'd source tree.

Everything here is deliberately over-inclusive: when in doubt we record a
reference. An extra edge only costs us deletion opportunities; a missed edge
costs a NoClassDefFoundError on someone's phone.
"""
import os
import re

# Type descriptors: Lcom/example/Foo; -- also catches the ones embedded in
# method signatures, field types, .super/.implements lines and annotations.
#
# The '-' in the character classes is not decoration. D8 names desugared
# lambdas things like `Lcom/evie/sidescreen/-$$Lambda$SideScreenView$A8gEL...;`
# and an earlier version of this regex, which allowed only word characters,
# silently missed every reference to them. The strip then deleted lambdas that
# surviving code still called, and verify_dex.py caught 197 broken type
# references in the built APK. Keep the hyphen.
DESC_RE = re.compile(r'L([A-Za-z_$\-][A-Za-z0-9_$\-]*(?:/[A-Za-z0-9_$\-]+)*);')
# Dotted names inside string constants, for reflective lookups.
STRING_RE = re.compile(r'"((?:[A-Za-z_$][A-Za-z0-9_$]*\.)+[A-Za-z_$][A-Za-z0-9_$]*)"')
CLASS_DECL_RE = re.compile(r'^\.class\b.*?L([^;]+);', re.M)


def class_of_path(root, path):
    """smali/com/foo/Bar.smali -> com/foo/Bar"""
    rel = os.path.relpath(path, root)
    return os.path.splitext(rel)[0].replace(os.sep, '/')


def iter_smali(trees):
    for root in trees:
        for dirpath, _dirs, files in os.walk(root):
            for fn in files:
                if fn.endswith('.smali'):
                    yield root, os.path.join(dirpath, fn)


def refs_in_text(text, defined):
    """(hard, soft) class names referenced by this smali body.

    Hard refs are type descriptors -- the verifier resolves these, so removing
    the target breaks the referring class. Soft refs are dotted names sitting
    in string constants: a reflective lookup that, in every case we care about,
    sits behind a Class.forName in a try/catch. They are reported rather than
    treated as edges, so a deletion never silently changes what a reflective
    probe finds.
    """
    hard = set(DESC_RE.findall(text))
    soft = set()
    for dotted in STRING_RE.findall(text):
        slashed = dotted.replace('.', '/')
        if slashed in defined:
            soft.add(slashed)
    return hard, soft


def build_index(trees):
    """-> (defined: {class -> path}, refs, soft_refs)"""
    defined = {}
    bodies = {}
    for root, path in iter_smali(trees):
        with open(path, 'r', encoding='utf-8', errors='replace') as fh:
            text = fh.read()
        m = CLASS_DECL_RE.search(text)
        name = m.group(1) if m else class_of_path(root, path)
        defined[name] = path
        bodies[name] = text
    names = set(defined)
    refs, soft = {}, {}
    for n, t in bodies.items():
        h, s = refs_in_text(t, names)
        refs[n] = h & names
        soft[n] = s & names
    return defined, refs, soft


# --- resource XML ---------------------------------------------------------
# Layouts name custom views as the tag itself (<com.foo.MyView .../>) or via
# class=/android:name=. Anything a layout can inflate has to survive.
RES_TAG_RE = re.compile(r'<((?:[A-Za-z_$][A-Za-z0-9_$]*\.)+[A-Za-z0-9_$]+)')
RES_ATTR_RE = re.compile(r'(?:class|android:name|name)="((?:[A-Za-z_$][A-Za-z0-9_$]*\.)+[A-Za-z0-9_$]+)"')


def refs_in_resources(res_dirs, defined):
    found = set()
    for root in res_dirs:
        for dirpath, _dirs, files in os.walk(root):
            for fn in files:
                if not fn.endswith('.xml'):
                    continue
                p = os.path.join(dirpath, fn)
                with open(p, 'r', encoding='utf-8', errors='replace') as fh:
                    text = fh.read()
                for m in RES_TAG_RE.findall(text) + RES_ATTR_RE.findall(text):
                    slashed = m.replace('.', '/')
                    if slashed in defined:
                        found.add(slashed)
    return found

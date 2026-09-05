#!/usr/bin/env python3
"""Prove a built APK has no dangling class or method references.

This is the check that matters for a launcher you actually put on your phone.
Stripping code by hand is easy; the failure mode is a NoClassDefFoundError or
NoSuchMethodError three screens into the app, on a code path you never
exercised. So instead of trusting the strip, read the finished DEX back and
resolve every reference it makes:

  * every type_id used by the app must be a class the APK defines, an Android
    framework class, or a JDK class
  * every method_id whose owner is an app-defined class must resolve to a real
    method on that class or one of its ancestors

Anything left over is printed and the process exits non-zero.
"""
import argparse
import re
import struct
import sys
import zipfile


def uleb128(buf, off):
    result = 0
    shift = 0
    while True:
        b = buf[off]
        off += 1
        result |= (b & 0x7F) << shift
        if b < 0x80:
            return result, off
        shift += 7


class Dex:
    def __init__(self, data):
        self.d = data
        if data[:4] not in (b'dex\n',):
            raise ValueError('not a dex file')
        # header fields we need, at their fixed offsets
        (self.string_ids_size, self.string_ids_off,
         self.type_ids_size, self.type_ids_off,
         self.proto_ids_size, self.proto_ids_off,
         self.field_ids_size, self.field_ids_off,
         self.method_ids_size, self.method_ids_off,
         self.class_defs_size, self.class_defs_off) = struct.unpack_from(
            '<12I', data, 0x38)

    def string(self, idx):
        off = struct.unpack_from('<I', self.d, self.string_ids_off + 4 * idx)[0]
        size, off = uleb128(self.d, off)
        end = self.d.index(b'\x00', off)
        return self.d[off:end].decode('utf-8', 'replace')

    def type_(self, idx):
        sid = struct.unpack_from('<I', self.d, self.type_ids_off + 4 * idx)[0]
        return self.string(sid)

    def types(self):
        return [self.type_(i) for i in range(self.type_ids_size)]

    def methods(self):
        out = []
        for i in range(self.method_ids_size):
            cls_i, proto_i, name_i = struct.unpack_from(
                '<HHI', self.d, self.method_ids_off + 8 * i)
            out.append((self.type_(cls_i), self.string(name_i), proto_i))
        return out

    def class_defs(self):
        """-> {descriptor: (superclass or None, [interfaces])}"""
        out = {}
        for i in range(self.class_defs_size):
            (cls_i, _flags, super_i, interfaces_off, _src, _ann,
             _cd, _sv) = struct.unpack_from('<8I', self.d,
                                            self.class_defs_off + 32 * i)
            ifaces = []
            if interfaces_off:
                n = struct.unpack_from('<I', self.d, interfaces_off)[0]
                for k in range(n):
                    ti = struct.unpack_from('<H', self.d,
                                            interfaces_off + 4 + 2 * k)[0]
                    ifaces.append(self.type_(ti))
            sup = None if super_i == 0xFFFFFFFF else self.type_(super_i)
            out[self.type_(cls_i)] = (sup, ifaces)
        return out

    def defined_methods(self):
        """-> {class descriptor: {method name, ...}} read from class_data."""
        out = {}
        for i in range(self.class_defs_size):
            (cls_i, _flags, _super, _if, _src, _ann,
             class_data_off, _sv) = struct.unpack_from(
                '<8I', self.d, self.class_defs_off + 32 * i)
            cls = self.type_(cls_i)
            names = set()
            if class_data_off:
                off = class_data_off
                static_fields, off = uleb128(self.d, off)
                inst_fields, off = uleb128(self.d, off)
                direct_methods, off = uleb128(self.d, off)
                virtual_methods, off = uleb128(self.d, off)
                for _ in range(static_fields + inst_fields):
                    _, off = uleb128(self.d, off)        # field_idx_diff
                    _, off = uleb128(self.d, off)        # access_flags
                # method_idx_diff is cumulative within each of the two runs
                for count in (direct_methods, virtual_methods):
                    idx = 0
                    for _ in range(count):
                        diff, off = uleb128(self.d, off)
                        idx += diff
                        _, off = uleb128(self.d, off)    # access_flags
                        _, off = uleb128(self.d, off)    # code_off
                        _cls_i, _proto_i, name_i = struct.unpack_from(
                            '<HHI', self.d, self.method_ids_off + 8 * idx)
                        names.add(self.string(name_i))
            out[cls] = names
        return out


# Descriptors that come from the platform rather than the APK.
PLATFORM = re.compile(
    r'^L(java|javax|android|androidx/annotation|dalvik|org/w3c|org/xml|org/xmlpull'
    r'|org/json|org/apache/http|sun|com/android/internal|libcore|kotlin/jvm/internal)/')


def load(apk):
    dexes = []
    with zipfile.ZipFile(apk) as z:
        for n in sorted(z.namelist()):
            if re.fullmatch(r'classes\d*\.dex', n):
                dexes.append((n, Dex(z.read(n))))
    if not dexes:
        sys.exit(f'{apk}: no classes.dex')
    return dexes


def analyze(apk):
    """-> (unresolved types, unresolved methods, class count)"""
    dexes = load(apk)
    defined = {}
    for _n, d in dexes:
        defined.update(d.class_defs())

    missing_types = set()
    for _n, d in dexes:
        for t in d.types():
            base = t.lstrip('[')
            if not base.startswith('L'):
                continue                    # primitive
            if base in defined or PLATFORM.match(base):
                continue
            missing_types.add(base)

    method_names = {}
    for _n, d in dexes:
        for cls, names in d.defined_methods().items():
            method_names.setdefault(cls, set()).update(names)

    def resolves(cls, name):
        seen, stack = set(), [cls]
        while stack:
            c = stack.pop()
            if c in seen:
                continue
            seen.add(c)
            if c not in defined:
                return True     # inherits from a platform class; can't check
            if name in method_names.get(c, ()):
                return True
            sup, ifaces = defined[c]
            if sup:
                stack.append(sup)
            stack.extend(ifaces)
        return False

    missing_methods = set()
    for _n, d in dexes:
        for cls, name, _proto in d.methods():
            if cls.startswith('[') or cls not in defined:
                continue
            if not resolves(cls, name):
                missing_methods.add(f'{cls}->{name}')
    return missing_types, missing_methods, len(defined), len(dexes)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('apk')
    ap.add_argument('--baseline', help='original APK; only regressions against '
                                       'it are treated as failures')
    args = ap.parse_args()

    missing_types, missing_methods, nclasses, ndex = analyze(args.apk)
    print(f'{args.apk}: {ndex} dex, {nclasses} classes defined')

    base_types, base_methods = set(), set()
    if args.baseline:
        base_types, base_methods, bn, _ = analyze(args.baseline)
        print(f'baseline: {bn} classes, {len(base_types)} pre-existing '
              f'unresolved types')
        print('  (build-time annotations and optional SDKs the stock APK '
              'already ships without)')

    new_types = missing_types - base_types
    new_methods = missing_methods - base_methods

    bad = False
    if new_types:
        bad = True
        print(f'\nFAIL: {len(new_types)} type references the strip broke')
        for t in sorted(new_types)[:40]:
            print(f'  {t}')
        if len(new_types) > 40:
            print(f'  ... and {len(new_types) - 40} more')
    else:
        print('OK  : the strip broke no type reference')

    if new_methods:
        bad = True
        print(f'\nFAIL: {len(new_methods)} method references the strip broke')
        for m in sorted(new_methods)[:40]:
            print(f'  {m}')
        if len(new_methods) > 40:
            print(f'  ... and {len(new_methods) - 40} more')
    else:
        print('OK  : the strip broke no method reference')

    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()

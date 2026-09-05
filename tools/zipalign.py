#!/usr/bin/env python3
"""zipalign, without the Android SDK.

Android mmaps uncompressed entries straight out of the APK, which only works
if their data starts on a 4-byte boundary (a page boundary for shared objects
the loader maps in place). The SDK's zipalign does this; this is the same
thing in a form the build can rely on without build-tools installed.

Alignment is achieved by padding each entry's local-header `extra` field, so
the entry contents are untouched -- which is why running this after a v1 JAR
signature is safe. Run it *before* apksigner instead: a v2 signature covers
the whole file, so nothing may move afterwards.
"""
import argparse
import os
import shutil
import zipfile

DEFAULT_ALIGN = 4
SO_ALIGN = 4096          # .so entries get mapped, so they want a page boundary
LOCAL_HEADER_FIXED = 30  # signature, version, flags, ..., name len, extra len


def alignment_for(name):
    return SO_ALIGN if name.endswith('.so') else DEFAULT_ALIGN


def check(path):
    """-> list of (name, data_offset, required alignment) that are misaligned."""
    bad = []
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            if info.compress_type != zipfile.ZIP_STORED:
                continue        # compressed entries are read, not mapped
            with open(path, 'rb') as fh:
                fh.seek(info.header_offset + 26)
                name_len = int.from_bytes(fh.read(2), 'little')
                extra_len = int.from_bytes(fh.read(2), 'little')
            data_off = (info.header_offset + LOCAL_HEADER_FIXED
                        + name_len + extra_len)
            need = alignment_for(info.filename)
            if data_off % need:
                bad.append((info.filename, data_off, need))
    return bad


def align(src, dst):
    with zipfile.ZipFile(src) as zin:
        infos = zin.infolist()
        payload = {i.filename: zin.read(i.filename) for i in infos}
    with open(dst, 'wb') as raw, zipfile.ZipFile(raw, 'w') as zout:
        for info in infos:
            out = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            out.compress_type = info.compress_type
            out.external_attr = info.external_attr
            out.internal_attr = info.internal_attr
            out.create_system = info.create_system
            if info.compress_type == zipfile.ZIP_STORED:
                need = alignment_for(info.filename)
                header = (LOCAL_HEADER_FIXED
                          + len(info.filename.encode('utf-8')))
                pad = -(raw.tell() + header) % need
                out.extra = b'\x00' * pad
            zout.writestr(out, payload[info.filename])


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('apk')
    ap.add_argument('out', nargs='?', help='defaults to aligning in place')
    ap.add_argument('--check', action='store_true',
                    help='report misalignment, change nothing')
    args = ap.parse_args()

    bad = check(args.apk)
    if args.check:
        for name, off, need in bad[:10]:
            print(f'  misaligned ({need}): {name} @ {off}')
        if len(bad) > 10:
            print(f'  ... and {len(bad) - 10} more')
        print(f'{len(bad)} misaligned stored entries')
        raise SystemExit(1 if bad else 0)

    dst = args.out or args.apk + '.aligned'
    align(args.apk, dst)
    left = check(dst)
    if left:
        raise SystemExit(f'still misaligned after aligning: {left[:3]}')
    if not args.out:
        shutil.move(dst, args.apk)
        dst = args.apk
    n = sum(1 for _ in bad)
    print(f'  aligned {os.path.basename(dst)} ({n} entries needed moving)')


if __name__ == '__main__':
    main()

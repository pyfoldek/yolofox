#!/usr/bin/env python3
"""Makes a test copy of the arm64 APK that runs on an x86_64 emulator.

The app code does not depend on the processor, so only the native libraries and Gecko's own
archive are replaced with those of Mozilla's Firefox build of the same version. Never release it.
Usage: x86.py <our arm64 apk> <Mozilla's x86_64 apk> <output apk>
"""
import sys
import zipfile

ours, mozilla, output = sys.argv[1:]
borrowed = lambda name: name.startswith("lib/") or name == "assets/omni.ja"


def copy(source, target, wanted):
    for info in source.infolist():
        if wanted(info.filename):
            target.writestr(info, source.read(info), info.compress_type, 1)


with zipfile.ZipFile(ours) as a, zipfile.ZipFile(mozilla) as b, zipfile.ZipFile(output, "w") as out:
    signature = lambda n: n.startswith("META-INF/") and n.endswith((".SF", ".RSA", ".EC", ".MF"))
    copy(a, out, lambda n: not borrowed(n) and not signature(n))
    copy(b, out, borrowed)
    have = {n.split("/")[-1] for n in a.namelist() if n.startswith("lib/")}
    got = {n.split("/")[-1] for n in b.namelist() if n.startswith("lib/")}
    print("libraries missing in Mozilla's build:", sorted(have - got) or "none")

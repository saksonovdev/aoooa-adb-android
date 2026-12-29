"""Verify signed ADB+ APKs against the installed user base before publishing."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess
import struct
import zipfile

from version import TAG, published

PACKAGE = "com.github.saksonovdev.aoooa.adb"
# Public certificate of 2026.12.29-2(v2.10.1). Changing it breaks in-place updates.
SIGNER = "0deadedae354c5c803f9b7c091371179d18c6c528872be86a41b7f3a7917acf8"


def version_code(tag):
    match = TAG.fullmatch(tag)
    if not match:
        raise ValueError(f"Invalid ADB+ version: {tag}")
    return int(match[1].replace(".", "")) * 100 + int(match[2])


def check_manifest(badging, certificates, floor):
    fields = dict(re.findall(r"(\w+)='([^']*)'", badging.splitlines()[0]))
    if fields.get("name") != PACKAGE or "application-debuggable" in badging:
        raise ValueError("Expected a non-debuggable ADB+ APK")
    if "android.permission.REQUEST_INSTALL_PACKAGES" in badging:
        raise ValueError("Unexpected local package installation permission")
    signers = re.findall(r"^Signer #\d+ certificate SHA-256 digest: (\w+)$", certificates, re.M)
    if signers != [SIGNER]:
        raise ValueError("Signing certificate does not match published ADB+ APKs")
    tag = fields["versionName"]
    code = int(fields["versionCode"])
    if code != version_code(tag) or code <= floor:
        raise ValueError(f"Inconsistent or non-increasing versionCode {code} (previous: {floor})")
    return tag


def check_elf(data):
    if data[:6] != b"\x7fELF\x02\x01" or struct.unpack_from("<H", data, 18)[0] != 183:
        raise ValueError("Expected AArch64 ELF")
    offset = struct.unpack_from("<Q", data, 32)[0]
    size, count = struct.unpack_from("<HH", data, 54)
    loads = 0
    for i in range(count):
        kind, _, pos, address, _, _, _, align = struct.unpack_from("<IIQQQQQQ", data, offset + i * size)
        if kind == 1:  # PT_LOAD
            loads += 1
            if align < 16384 or align & (align - 1) or (address - pos) % 16384:
                raise ValueError("Unaligned ELF LOAD segment")
    if not loads:
        raise ValueError("Missing ELF LOAD segments")


def check_payload(apk, sha):
    with zipfile.ZipFile(apk) as archive:
        expected = {"plus-source.txt": sha.encode()}
        for name in ("LICENSE", "THIRD_PARTY_NOTICES", "docs/help.md", "docs/en/help.md", "docs/ru/help.md"):
            expected[name] = Path(name).read_bytes()
        for name, value in expected.items():
            if archive.read("assets/" + name) != value:
                raise ValueError("Wrong APK asset: " + name)
        names = archive.namelist()
        if len(set(names)) != len(names):
            raise ValueError("Duplicate APK entries")
        for abi in ("arm64-v8a", "armeabi-v7a"):
            if apk.name.endswith(("-universal.apk", "-" + abi + ".apk")):
                if f"lib/{abi}/libaoooa_adb_native.so" not in names:
                    raise ValueError("Missing native library: " + abi)
        for name in names:
            if name.startswith("lib/arm64-v8a/") and name.endswith(".so"):
                check_elf(archive.read(name))


def verify(apks, sdk, rebuild=False):
    tools = Path(sdk) / "build-tools/35.0.0"
    sha = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    floor = 0 if rebuild else max([2026122902] + [
        version_code(row["tag_name"]) for row in published()
        if not row["draft"] and row["published_at"] and TAG.fullmatch(row["tag_name"])
    ])
    versions = set()
    for apk in apks:
        certs = subprocess.check_output(
            [tools / "apksigner", "verify", "--print-certs", apk], text=True)
        manifest = subprocess.check_output([tools / "aapt", "dump", "badging", apk], text=True)
        tag = check_manifest(manifest, certs, floor)
        check_payload(apk, sha)
        subprocess.run([tools / "zipalign", "-c", "-P", "16", "4", apk], check=True)
        versions.add(tag)
        print(tag, hashlib.sha256(apk.read_bytes()).hexdigest(), apk.name)
    if len(versions) != 1:
        raise ValueError("Expected APKs for a single release")
    return versions.pop()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rebuild", action="store_true", help="Offline check only; not for publication")
    parser.add_argument("apks", type=Path, nargs="+")
    args = parser.parse_args()
    try:
        verify(args.apks, os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"], args.rebuild)
    except (ValueError, KeyError, OSError, subprocess.CalledProcessError) as exc:
        parser.exit(1, f"Release verification failed: {exc}\n")

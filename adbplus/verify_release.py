"""Verify signed ADB+ APKs against the installed user base before publishing."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess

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
    signers = re.findall(r"^Signer #\d+ certificate SHA-256 digest: (\w+)$", certificates, re.M)
    if signers != [SIGNER]:
        raise ValueError("Signing certificate does not match published ADB+ APKs")
    tag = fields["versionName"]
    code = int(fields["versionCode"])
    if code != version_code(tag) or code <= floor:
        raise ValueError(f"Inconsistent or non-increasing versionCode {code} (previous: {floor})")
    return tag


def verify(apks, sdk, rebuild=False):
    tools = Path(sdk) / "build-tools/35.0.0"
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
        versions.add(tag)
        print(tag, hashlib.sha256(apk.read_bytes()).hexdigest(), apk.name)
    if len(versions) != 1:
        raise ValueError("Expected APKs for a single release")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rebuild", action="store_true", help="Offline check only; not for publication")
    parser.add_argument("apks", type=Path, nargs="+")
    args = parser.parse_args()
    try:
        verify(args.apks, os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"], args.rebuild)
    except (ValueError, KeyError, OSError, subprocess.CalledProcessError) as exc:
        parser.exit(1, f"Release verification failed: {exc}\n")

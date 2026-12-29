"""Publish a verified universal Release APK from the current tested adbplus commit."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile

from verify_release import verify, version_code
from version import REPO, TAG


def output(*args):
    return subprocess.check_output(args, text=True).strip()


def check_available(tag, sha, refs):
    if f"{sha}\trefs/heads/adbplus" not in refs.splitlines():
        raise ValueError("adbplus moved; rebuild the new tip")
    for line in refs.splitlines():
        ref = line.split("\t")[1]
        if ref.startswith("refs/tags/"):
            existing = ref[len("refs/tags/"):]
            if TAG.fullmatch(existing) and version_code(existing) >= version_code(tag):
                raise ValueError(f"Version reserved by {existing}")


def publish(apk, stable, changes):
    if output("git", "status", "--porcelain") or not apk.name.endswith("-universal.apk"):
        raise ValueError("Expected a clean checkout and a universal APK")
    sha = output("git", "rev-parse", "HEAD")
    tag = verify([apk], os.environ["ANDROID_HOME"])
    url = f"https://github.com/{REPO}"
    refs = output("git", "ls-remote", "--refs", url + ".git", "refs/heads/adbplus", "refs/tags/*")
    check_available(tag, sha, refs)
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    date, rev = TAG.fullmatch(tag).groups()
    notes = f"""{changes}

Aoooa ADB+ · Release · ARM64 / ARM32 · versionCode {version_code(tag)}

SHA-256: `{digest}`

Неофициальный форк [aoooa-adb](https://github.com/aoooa101/aoooa-adb-android) © 2026 aoooa.
Изменения © saksonovdev {date}. [GPL v3 или более поздняя версия]({url}/blob/{sha}/LICENSE), без гарантий.
[Сторонние компоненты]({url}/blob/{sha}/THIRD_PARTY_NOTICES) · [Исходники ZIP]({url}/archive/{sha}.zip) · [Сборка]({url}/blob/{sha}/adbplus/README.md)

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the [Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).

`./gradlew -I adbplus/adbplus.gradle -PplusDate={date.replace('.', '-')} -PplusRevision={rev} -PplusSourceRef={sha} :app:assembleRelease`
"""
    # Creating a ref fails atomically on conflict. Never update or delete an existing tag.
    subprocess.run(["gh", "api", f"repos/{REPO}/git/refs", "-f", f"ref=refs/tags/{tag}",
                    "-f", f"sha={sha}", "--silent"], check=True)
    with tempfile.TemporaryDirectory() as folder:
        asset = Path(folder) / apk.name.replace("(v", "-v").replace(")", "")
        asset.write_bytes(apk.read_bytes())
        if hashlib.sha256(asset.read_bytes()).hexdigest() != digest:
            raise ValueError("APK changed during publication")
        subprocess.run(["gh", "release", "create", tag, asset, "--repo", REPO, "--verify-tag",
                        "--title", "Aoooa ADB+ " + tag, "--notes-file", "-",
                        *(["--latest"] if stable else ["--prerelease"])], input=notes, text=True, check=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stable", action="store_true")
    parser.add_argument("--changes", required=True)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    publish(args.apk, args.stable, args.changes)

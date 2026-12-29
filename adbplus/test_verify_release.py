import unittest
from unittest.mock import patch
from datetime import date
from version import reserved, select
import struct
from publish import check_available
from verify_release import check_elf

from verify_release import PACKAGE, SIGNER, check_manifest


class ReleaseTest(unittest.TestCase):
    def test_interrupted_upload_reserves_revision(self):
        refs = "abc\trefs/tags/2026.12.29-9(v2.10.1)\n"
        with patch("version.published", return_value=[]), patch("version.subprocess.check_output", return_value=refs):
            self.assertEqual(select(date(2026, 12, 29), "auto", "", reserved)[1], 10)

    def test_reserved_tag_and_stale_commit(self):
        tag = "2026.12.29-3(v2.10.1)"
        refs = "abc\trefs/heads/adbplus"
        check_available(tag, "abc", refs)
        with self.assertRaises(ValueError):
            check_available(tag, "def", refs)
        for occupied in (tag, "2026.12.29-3(v2.11)", "2026.12.30-1(v2.11)"):
            with self.assertRaises(ValueError):
                check_available(tag, "abc", refs + "\ndef\trefs/tags/" + occupied)

    def test_load_segments(self):
        elf = bytearray(120)
        elf[:6] = b"\x7fELF\x02\x01"
        struct.pack_into("<H", elf, 18, 183)
        struct.pack_into("<Q", elf, 32, 64)
        struct.pack_into("<HH", elf, 54, 56, 1)
        struct.pack_into("<IIQQQQQQ", elf, 64, 1, 0, 0, 0, 0, 0, 0, 16384)
        check_elf(elf)
        struct.pack_into("<Q", elf, 112, 4096)
        with self.assertRaises(ValueError):
            check_elf(elf)

    apk = f"package: name='{PACKAGE}' versionCode='2026122903' versionName='2026.12.29-3(v2.10.1)'"
    cert = f"Signer #1 certificate SHA-256 digest: {SIGNER}"

    def test_update(self):
        self.assertEqual(check_manifest(self.apk, self.cert, 2026122902), "2026.12.29-3(v2.10.1)")

    def test_reject_incompatible_artifacts(self):
        for manifest, cert in [
            (self.apk + "\napplication-debuggable", self.cert),
            (self.apk + "\nuses-permission: name='android.permission.REQUEST_INSTALL_PACKAGES'", self.cert),
            (self.apk.replace(PACKAGE, "com.aoooa.adb"), self.cert),
            (self.apk.replace("2903", "2904"), self.cert),
            (self.apk, self.cert.replace(SIGNER, "0" * 64)),
            (self.apk, self.cert + "\n" + self.cert.replace("#1", "#2")),
        ]:
            with self.subTest(manifest=manifest, cert=cert), self.assertRaises(ValueError):
                check_manifest(manifest, cert, 2026122902)

    def test_reject_repeat_and_downgrade(self):
        for previous in [2026122903, 2026123001]:
            with self.assertRaises(ValueError):
                check_manifest(self.apk, self.cert, previous)

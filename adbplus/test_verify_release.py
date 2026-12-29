import unittest

from verify_release import PACKAGE, SIGNER, check_manifest


class ReleaseTest(unittest.TestCase):
    apk = f"package: name='{PACKAGE}' versionCode='2026122903' versionName='2026.12.29-3(v2.10.1)'"
    cert = f"Signer #1 certificate SHA-256 digest: {SIGNER}"

    def test_update(self):
        self.assertEqual(check_manifest(self.apk, self.cert, 2026122902), "2026.12.29-3(v2.10.1)")

    def test_reject_incompatible_artifacts(self):
        for manifest, cert in [
            (self.apk + "\napplication-debuggable", self.cert),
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

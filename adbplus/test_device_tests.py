import tempfile
import unittest
from pathlib import Path
from device_tests import required, verify


class ReportTest(unittest.TestCase):
    def test_inventory(self):
        classes = {name.split('.')[-1] for name, _ in required()}
        self.assertTrue(set(('ManagerScrollTest McpNetworkTest RussianLayoutTest UiCommandSelectionTest '
                             'UiConfirmationTest UiFavoritesTest UiLanguageTest UiProfilesTest '
                             'PlusAboutTest PlusIconTest UiGeneralTest UiGuideTest UiLinksTest '
                             'UiObtainiumTest UiBackupTest UiHistoryTest AdbNativeTest PrefsTest '
                             'McpHandshakeTest').split()) <= classes)

    def test_mixed_results(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            report = folder / 'TEST-api35.xml'
            expected = {('A', 'one'), ('A', 'two')}
            first = '<testcase classname="A" name="one"/>'
            second = '<testcase classname="A" name="two">{}</testcase>'
            for tag in ('<failure/>', '<error/>', '<skipped/>', None, ''):
                case = second.format(tag) if tag is not None else ''
                report.write_text('<testsuite>' + first + case + '</testsuite>')
                if tag == '':
                    verify(expected, folder)
                else:
                    with self.assertRaises(ValueError):
                        verify(expected, folder)

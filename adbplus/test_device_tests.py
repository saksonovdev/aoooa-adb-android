import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from device_tests import required, selected_classes, verify


class ReportTest(unittest.TestCase):
    def test_inventory(self):
        classes = {name.split('.')[-1] for name in selected_classes()}
        self.assertTrue(set(('ManagerScrollTest McpNetworkTest RussianLayoutTest UiCommandSelectionTest '
                             'UiConfirmationTest UiFavoritesTest UiLanguageTest UiProfilesTest '
                             'PlusAboutTest PlusIconTest UiGeneralTest UiGuideTest UiLinksTest '
                             'UiObtainiumTest UiBackupTest UiHistoryTest AdbNativeTest PrefsTest '
                             'McpHandshakeTest UiNavigationTest UiEmptyBackupTest UiTokenTest '
                             'UiNewCategoryTest UiCommandNamesTest').split()) <= classes)

    def test_compiled_annotations(self):
        output = '''Classfile SampleTest.class
  this_class: #2                          // example/SampleTest
{
  public final void first();
    RuntimeVisibleAnnotations:
      0: #12()
        org.junit.Test
  public final void helper();
    RuntimeVisibleAnnotations:
      0: #13()
        org.junit.Before
  public final void second();
    RuntimeVisibleAnnotations:
      0: #12(#14=J#15)
        org.junit.Test(
          timeout=500l
        )
}
'''
        with patch('device_tests.selected_classes', return_value={'example.SampleTest'}), \
                patch('device_tests.subprocess.check_output', return_value=output) as javap:
            self.assertEqual(required(), {('example.SampleTest', 'first'), ('example.SampleTest', 'second')})
            javap.return_value = ''
            with self.assertRaises(ValueError):
                required()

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

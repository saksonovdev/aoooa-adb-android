import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from device_tests import required, selected_sources, verify


class ReportTest(unittest.TestCase):
    def test_inventory(self):
        classes = {Path(name).stem for name in selected_sources()}
        self.assertTrue(set(('ManagerScrollTest McpNetworkTest RussianLayoutTest UiCommandSelectionTest '
                             'UiConfirmationTest UiFavoritesTest UiLanguageTest UiProfilesTest '
                             'PlusAboutTest PlusIconTest UiGeneralTest UiGuideTest UiLinksTest '
                             'UiObtainiumTest UiBackupTest UiHistoryTest AdbNativeTest PrefsTest '
                             'McpHandshakeTest TerminalActionsTest UiNavigationTest UiEmptyBackupTest UiTokenTest '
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
SourceFile: "SampleTest.kt"
'''
        output += output.replace('example/SampleTest', 'example/MoreChecks')
        with patch('device_tests.selected_sources', return_value={'SampleTest.kt'}), \
                patch('device_tests.Path.rglob', return_value=[Path('SampleTest.class')]), \
                patch('device_tests.Path.read_bytes', return_value=b'Lorg/junit/Test;'), \
                patch('device_tests.subprocess.check_output', return_value=output) as javap:
            self.assertEqual(required(), {(cls, name) for cls in ('example.SampleTest', 'example.MoreChecks')
                                          for name in ('first', 'second')})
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

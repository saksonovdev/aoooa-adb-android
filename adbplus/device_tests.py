"""Select ADB+ Android tests and verify every expected method in connected XML."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET


# Shared app test sources also contain hardware-only tests; keep this list explicit.
SHARED = ('AdbNative', 'Prefs', 'McpHandshake', 'ManagerScroll', 'McpNetwork',
          'RussianLayout', 'UiCommandSelection', 'UiConfirmation', 'UiFavorites',
          'UiLanguage', 'UiProfiles', 'UiBackup', 'UiHistory')


def required():
    root = Path('app/src/androidTest/java/com/aoooa/adb')
    files = [root / (name + 'Test.kt') for name in SHARED]
    files.extend(Path('adbplus/androidTest').rglob('*.kt'))
    methods = set()
    for path in files:
        text = path.read_text()
        annotations = re.findall(r'(?m)^\s*@Test\b', text)
        if not annotations and path.parent != root:
            continue
        package = re.search(r'(?m)^package ([\w.]+)', text)
        classes = re.findall(r'(?m)^(?:internal |public )?class (\w+Test)\b', text)
        names = re.findall(r'(?m)^\s*@Test\s+fun\s+(\w+)\s*\(', text)
        if not package or len(classes) != 1 or not names or len(names) != len(annotations):
            raise ValueError(f'Cannot discover tests in {path}')
        methods.update((package[1] + '.' + classes[0], name) for name in names)
    return methods


def verify(expected, folder):
    passed = set()
    for path in folder.rglob('TEST-*.xml'):
        for case in ET.parse(path).iter('testcase'):
            method = case.get('classname'), case.get('name')
            if any(case.find(tag) is not None for tag in ('failure', 'error', 'skipped')):
                raise ValueError(f'Unsuccessful Android test: {method}')
            passed.add(method)
    if expected - passed:
        raise ValueError(f'Missing Android tests: {sorted(expected - passed)}')


if __name__ == '__main__':
    expected = required()
    if len(sys.argv) == 1:
        print(','.join(sorted({cls for cls, _ in expected})))
    else:
        verify(expected, Path(sys.argv[1]))
        print(f'Checked {len(expected)} Android tests')

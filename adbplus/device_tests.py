"""Select fork tests and check the connected-test XML, including skipped classes."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET


def required():
    classes = {'com.aoooa.adb.' + name for name in (
        'AdbNativeTest', 'PrefsTest', 'McpHandshakeTest', 'UiBackupTest', 'UiHistoryTest')}
    for path in Path('adbplus/androidTest').rglob('*.kt'):
        text = path.read_text()
        if '@Test' not in text:
            continue
        package = re.search(r'(?m)^package ([\w.]+)', text)
        names = re.findall(r'(?m)^(?:internal |public )?class (\w+Test)\b', text)
        if not package or not names:
            raise ValueError(f'Cannot discover tests in {path}')
        classes.update(package[1] + '.' + name for name in names)
    return classes


if __name__ == '__main__':
    expected = required()
    if len(sys.argv) == 1:
        print(','.join(sorted(expected)))
    else:
        passed = set()
        for path in Path(sys.argv[1]).rglob('TEST-*.xml'):
            for case in ET.parse(path).iter('testcase'):
                if not any(case.find(tag) is not None for tag in ('failure', 'error', 'skipped')):
                    passed.add(case.get('classname'))
        if expected - passed:
            sys.exit('No passing tests for: ' + ', '.join(sorted(expected - passed)))

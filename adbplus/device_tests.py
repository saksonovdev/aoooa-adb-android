"""Select ADB+ Android tests and verify every expected method in connected XML."""
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET


# Shared app test sources also contain hardware-only tests; keep this list explicit.
SHARED = ('AdbNative', 'Prefs', 'McpHandshake', 'ManagerScroll', 'McpNetwork',
          'RussianLayout', 'UiCommandSelection', 'UiConfirmation', 'UiFavorites',
          'UiLanguage', 'UiProfiles', 'UiBackup', 'UiHistory')


def selected_classes():
    root = Path('app/src/androidTest/java/com/aoooa/adb')
    files = [root / (name + 'Test.kt') for name in SHARED]
    files.extend(Path('adbplus/androidTest').rglob('*.kt'))
    selected = set()
    for path in files:
        text = path.read_text()
        package = re.search(r'(?m)^\s*package\s+([\w.]+)', text)
        classes = re.findall(r'\bclass\s+(\w+Test)\b', text)
        if not package or not classes:
            raise ValueError(f'Cannot discover tests in {path}')
        selected.update(package[1] + '.' + cls for cls in classes)
    return selected


def compiled_tests(output):
    """Read method annotations from JDK 17 javap without loading Android classes."""
    for block in re.split(r'(?m)^Classfile ', output)[1:]:
        cls = re.search(r'(?m)^  this_class:.*// ([\w/$]+)$', block)
        if not cls:
            raise ValueError('Missing JVM class name')
        body = block.partition('\n{\n')[2].partition('\n}')[0]
        for member in re.split(r'(?m)(?=^  \S)', body):
            if re.search(r'(?m)^        org\.junit\.Test(?:\(|$)', member):
                name = re.match(r'^  public (?:final )?void (.+)\(\)', member)
                if not name:
                    raise ValueError(f'Unsupported Android test in {cls[1]}: {member.splitlines()[0]}')
                yield cls[1].replace('/', '.'), name[1]


def required():
    folder = Path('app/build/adbplus/tmp/kotlin-classes/debugAndroidTest')
    selected = selected_classes()
    classes = [folder / (cls.replace('.', '/') + '.class') for cls in sorted(selected)]
    output = subprocess.check_output(['javap', '-p', '-v', *classes], text=True)
    methods = set(compiled_tests(output))
    missing = selected - {cls for cls, _ in methods}
    if missing:
        raise ValueError(f'No compiled Android tests: {sorted(missing)}')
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
    if len(sys.argv) == 1:
        print(','.join(sorted(selected_classes())))
    else:
        expected = required()
        verify(expected, Path(sys.argv[1]))
        print(f'Checked {len(expected)} Android tests')

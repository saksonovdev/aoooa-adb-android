"""Select ADB+ Android tests and verify every expected method in connected XML."""
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET


# Shared app test sources also contain hardware-only tests; keep this list explicit.
SHARED = ('AdbNative', 'CommandEditor', 'MainActivitySmoke', 'ManagerScroll', 'McpHandshake',
          'McpNetwork', 'Prefs', 'RussianLayout', 'StatusBarTheme', 'TerminalActions', 'UiBackup',
          'UiCommandSelection', 'UiConfirmation', 'UiFavorites', 'UiHistory', 'UiLanguage', 'UiProfiles')


def selected_sources():
    # SourceFile in a JVM class contains only the basename. Avoid accidentally
    # selecting a hardware test from a different directory with the same name.
    files = [path.name for path in Path('adbplus/androidTest').rglob('*.kt')]
    shared = [path.name for path in Path('app/src/androidTest').rglob('*.kt')]
    selected = set(files) | {name + 'Test.kt' for name in SHARED}
    for name in selected:
        if (files + shared).count(name) != 1:
            raise ValueError(f'Missing or ambiguous test source: {name}')
    return selected


def compiled_tests(output, selected):
    """Read method annotations from JDK 17 javap without loading Android classes."""
    for block in re.split(r'(?m)^Classfile ', output)[1:]:
        cls = re.search(r'(?m)^  this_class:.*// ([\w/$]+)$', block)
        source = re.search(r'(?m)^SourceFile: "([^"]+)"$', block)
        if not cls or not source:
            raise ValueError('Missing JVM class name or source file')
        if source[1] not in selected:
            continue
        body = block.partition('\n{\n')[2].partition('\n}')[0]
        for member in re.split(r'(?m)(?=^  \S)', body):
            if re.search(r'(?m)^        org\.junit\.Test(?:\(|$)', member):
                name = re.match(r'^  public (?:final )?void (.+)\(\)', member)
                if not name:
                    raise ValueError(f'Unsupported Android test in {cls[1]}: {member.splitlines()[0]}')
                yield source[1], cls[1].replace('/', '.'), name[1]


def required():
    folder = Path('app/build/adbplus/tmp/kotlin-classes/debugAndroidTest')
    selected = selected_sources()
    classes = [f for f in folder.rglob('*.class') if b'Lorg/junit/Test;' in f.read_bytes()]
    if not classes:
        raise ValueError('Compile :app:compileDebugAndroidTestKotlin before discovering tests')
    output = subprocess.check_output(['javap', '-p', '-v', *classes], text=True)
    methods = set(compiled_tests(output, selected))
    missing = selected - {source for source, _, _ in methods}
    if missing:
        raise ValueError(f'No compiled Android tests: {sorted(missing)}')
    return {(cls, name) for _, cls, name in methods}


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

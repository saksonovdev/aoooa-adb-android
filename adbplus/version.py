"""Select an ADB+ version without creating tags or releases."""
import datetime as dt
import json
import re
import subprocess
import sys

REPO = 'saksonovdev/aoooa-adbplus'
TAG = re.compile(r'(\d{4}\.\d{2}\.\d{2})-([1-9][0-9]?)\(v[^()]+\)')


def select(today, revision, date, releases):
    if revision not in ('', 'auto'):
        if not re.fullmatch('[1-9][0-9]?', revision):
            raise ValueError('revision must be auto or 1..99')
        return (dt.date.fromisoformat(date) if date else today), int(revision)
    if date:
        raise ValueError('rebuild requires both a date and a revision')
    day = today.strftime('%Y.%m.%d')
    high = 0
    for row in releases():
        if row['draft'] or not row['published_at']:
            continue
        tag = row['tag_name']
        match = TAG.fullmatch(tag)
        if match and match[1] == day:
            high = max(high, int(match[2]))
        elif tag.startswith(day + '-'):
            raise ValueError('Unrecognized release tag for today: ' + tag)
    if high == 99:
        raise ValueError('No remaining revisions for this UTC day')
    return today, high + 1


def published():
    raw = subprocess.check_output(['gh', 'api', '--paginate',
        f'repos/{REPO}/releases?per_page=100', '--jq',
        '.[] | {tag_name,draft,published_at}'], text=True)
    return [json.loads(line) for line in raw.splitlines() if line.strip()]


def reserved():
    yield from published()
    refs = subprocess.check_output(["git", "ls-remote", "--refs", "--tags",
                                    f"https://github.com/{REPO}.git"], text=True)
    for line in refs.splitlines():
        tag = line.split("\trefs/tags/", 1)[1]
        if TAG.fullmatch(tag):
            yield {"tag_name": tag, "draft": False, "published_at": True}


if __name__ == '__main__':
    rev, date = (sys.argv[1:] + ['', ''])[:2]
    try:
        print(*select(dt.datetime.now(dt.timezone.utc).date(), rev, date, reserved))
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        sys.exit(f'Cannot select ADB+ version: {exc}')

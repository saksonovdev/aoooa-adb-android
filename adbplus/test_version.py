import datetime as dt
import unittest
from version import select

TODAY = dt.date(2026, 12, 29)


def row(rev, day=29, draft=False, pre=True):
    return dict(tag_name=f'2026.12.{day}-{rev}(v2.10.1)', draft=draft,
                prerelease=pre, published_at='2026-12-29T00:01:00Z')


class VersionTest(unittest.TestCase):
    def test_reset(self):
        self.assertEqual(select(TODAY, 'auto', '', lambda: [row(8, 28)]), (TODAY, 1))

    def test_max_and_repeat(self):
        rows = [row(2, pre=False), row(99, draft=True), row(10), row(3)]
        for _ in range(2):
            self.assertEqual(select(TODAY, '', '', lambda: rows), (TODAY, 11))

    def test_rebuild_offline(self):
        self.assertEqual(select(TODAY, '5', '2026-12-28', None), (dt.date(2026, 12, 28), 5))

    def test_limit(self):
        with self.assertRaises(ValueError):
            select(TODAY, '', '', lambda: [row(99)])

    def test_bad_inputs(self):
        for rev in ('0', '100', 'x', 'auto'):
            with self.assertRaises(ValueError):
                select(TODAY, rev, '2026-12-28', None)

    def test_error_not_first(self):
        with self.assertRaises(OSError):
            select(TODAY, '', '', lambda: self.fail_api())

    def fail_api(self):
        raise OSError('offline')

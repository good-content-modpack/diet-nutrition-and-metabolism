import concurrent.futures
import importlib.util
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
import unittest
import zipfile

SCRIPT = Path(__file__).with_name('immutable-provider.py')
SPEC = importlib.util.spec_from_file_location('immutable_provider', SCRIPT)
PROVIDER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(PROVIDER)


class ImmutableProviderTest(unittest.TestCase):
    def test_concurrent_first_publication_has_one_complete_winner(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / 'fixture.jar'
            source.write_bytes(b'bytes for local resolution' * 90_000)
            destination = root / 'snapshots'
            expected = PROVIDER.digest(source)
            with concurrent.futures.ThreadPoolExecutor(6) as workers:
                results = list(workers.map(lambda n: PROVIDER.snapshot(source, destination, 'fixture', expected), range(12)))
            self.assertEqual(1, len(set(results)))
            sha, winner = results[0]
            self.assertEqual(expected, sha)
            self.assertEqual(expected, PROVIDER.digest(winner))
            self.assertEqual([winner], list(destination.rglob('*.jar')))

    def test_failed_publication_leaves_no_partial_file_and_retries_cleanly(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / 'fixture.jar'
            source.write_bytes(b'bytes')
            destination = root / 'snapshots'
            with patch.object(PROVIDER.os, 'link', side_effect=OSError('interrupted publication')):
                with self.assertRaisesRegex(OSError, 'interrupted'):
                    PROVIDER.snapshot(source, destination, 'fixture')
            self.assertEqual([], list(destination.rglob('*.jar')))
            self.assertEqual([], list(destination.glob('.incoming*')))
            _, winner = PROVIDER.snapshot(source, destination, 'fixture')
            self.assertEqual(source.read_bytes(), winner.read_bytes())
            winner.write_bytes(b'corrupt winner')
            with self.assertRaisesRegex(ValueError, 'Corrupted immutable'):
                PROVIDER.snapshot(source, destination, 'fixture')

    def test_a_renamed_old_version_is_not_qualified(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / 'fixture-1.0.1.jar'
            cache = root / 'snapshots'
            with zipfile.ZipFile(source, 'w') as jar:
                jar.writestr('META-INF/mods.toml', '[[mods]]\nmodId="fixture"\nversion="1.0.0"\n')
            with self.assertRaisesRegex(ValueError, 'Wrong provider version'):
                PROVIDER.snapshot(source, cache, 'fixture', mod_id='fixture', version='1.0.1')
            self.assertEqual([], list(cache.rglob('*.jar')))
            PROVIDER.snapshot(source, cache, 'fixture', mod_id='fixture', version='1.0.0')

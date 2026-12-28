import importlib.util
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch


SCRIPT = Path(__file__).with_name('bootstrap-wrapper.py')
SPEC = importlib.util.spec_from_file_location('bootstrap_wrapper', SCRIPT)
WRAPPER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(WRAPPER)


class BootstrapWrapperTest(unittest.TestCase):
    def test_repository_configuration_has_one_pinned_distribution(self):
        props = SCRIPT.with_name('wrapper').joinpath('gradle-wrapper.properties').read_text(encoding='ascii')
        self.assertIn(WRAPPER.pinned_version(props), WRAPPER.DISTRIBUTIONS)

    def test_rejects_ambiguous_properties_before_returning_for_an_existing_pinned_jar(self):
        with TemporaryDirectory() as temp:
            path = Path(temp) / 'gradle' / 'wrapper'
            path.mkdir(parents=True)
            jar = path / 'gradle-wrapper.jar'
            jar.write_bytes(b'unit fixture wrapper')
            props = path / 'gradle-wrapper.properties'
            pinned = ('distributionUrl=https\\://services.gradle.org/distributions/gradle-8.5-bin.zip\n'
                      f'distributionSha256Sum={WRAPPER.DISTRIBUTIONS["8.5"]}\n')
            with patch.object(WRAPPER, '__file__', path.parent / SCRIPT.name), \
                 patch.dict(WRAPPER.WRAPPERS, {'8.5': WRAPPER.digest(jar.read_bytes())}), \
                 patch.object(WRAPPER.urllib.request, 'urlopen', side_effect=AssertionError('No download expected')):
                props.write_text(pinned, encoding='ascii')
                WRAPPER.main()
                for override in (
                    'distributionUrl=https://example.invalid/other.zip\ndistributionSha256Sum=' + '0' * 64,
                    'distributionUrl: https://example.invalid/other.zip',
                    'distribution\\Url=https://example.invalid/other.zip',
                    'ignored=value\\\n  distributionUrl=https://example.invalid/other.zip',
                    'distributionSha256Sum=' + WRAPPER.DISTRIBUTIONS['8.5'],
                ):
                    with self.subTest(override=override):
                        props.write_text(pinned + override + '\n', encoding='ascii')
                        with self.assertRaises(RuntimeError):
                            WRAPPER.main()
                        self.assertEqual(jar.read_bytes(), b'unit fixture wrapper')

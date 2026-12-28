import json
from pathlib import Path
import tempfile
import unittest
import zipfile

from check_runtime_refmap import CONFIG, PREFIX, REFMAP, REQUIRED, validate


class RuntimeRefmapTest(unittest.TestCase):
    def test_exact_runtime_copy_and_required_mappings(self):
        table = {PREFIX + key: value for key, value in REQUIRED.items()}
        expected = json.dumps({'mappings': table, 'data': {'searge': table}}).encode()
        with tempfile.TemporaryDirectory() as directory:
            archive = Path(directory) / 'unit-fixture.zip'
            for case in ('valid', 'missing', 'bad-json', 'missing-selector', 'stale-copy'):
                with self.subTest(case=case):
                    payload = expected
                    if case == 'bad-json':
                        payload = b'{'
                    if case == 'missing-selector':
                        changed = dict(table)
                        del changed[PREFIX + 'FruitFoodEffectMixin']
                        payload = json.dumps({'mappings': changed, 'data': {'searge': changed}}).encode()
                    with zipfile.ZipFile(archive, 'w') as jar:
                        jar.writestr(CONFIG, json.dumps({'refmap': REFMAP}))
                        if case != 'missing':
                            jar.writestr(REFMAP, payload)
                    if case == 'valid':
                        validate(archive, expected)
                    else:
                        compile_source = expected + b' ' if case == 'stale-copy' else payload
                        with self.assertRaises(ValueError):
                            validate(archive, compile_source)

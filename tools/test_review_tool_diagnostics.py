import html
import importlib.util
from pathlib import Path
import subprocess
import sys
import tempfile
import types
import unittest
from unittest.mock import patch


TOOLS = Path(__file__).resolve().parent


class ReviewToolDiagnosticsTest(unittest.TestCase):
    def test_icon_generator_identifies_invalid_or_unreadable_atlas(self):
        with tempfile.TemporaryDirectory() as scratch:
            root = Path(scratch)
            atlas = root / 'art/reference/nutrition_readiness_concepts.png'
            atlas.parent.mkdir(parents=True)
            subprocess.run(['javac', '-d', scratch, str(TOOLS / 'GenerateNutritionIcons.java')],
                           check=True, capture_output=True, text=True)
            for payload in (None, b'', b'not an atlas'):
                with self.subTest(payload=payload):
                    if payload is not None:
                        atlas.write_bytes(payload)
                    result = subprocess.run(['java', f'-Djava.io.tmpdir={scratch}', '-cp', scratch,
                                             'GenerateNutritionIcons', scratch], capture_output=True, text=True)
                    self.assertNotEqual(0, result.returncode)
                    reason = 'Cannot read concept atlas' if payload is None else 'Unsupported or invalid concept atlas image'
                    self.assertIn(f'{reason}: {atlas}', result.stderr)
                    self.assertNotIn('NullPointerException', result.stderr)
                    self.assertFalse((root / 'src').exists())

    def test_review_tab_matches_each_heading_and_escapes_special_characters(self):
        # These are metadata-only tests: no recordings loaded and no renderer or encoder runs.
        spec = importlib.util.spec_from_file_location('review_metadata_only', TOOLS / 'render_identity_audio.py')
        renderer = importlib.util.module_from_spec(spec)
        with patch.dict(sys.modules, {'numpy': types.ModuleType('numpy')}):
            spec.loader.exec_module(renderer)
        def placeholder(path, _samples, _key):
            path.write_bytes(b'unit-placeholder')
        with (
            tempfile.TemporaryDirectory() as scratch,
            patch.object(renderer, 'verify_sources'),
            patch.object(renderer, 'candidates', return_value=dict.fromkeys(('impact_a', 'impact_c', 'endurance_e'))),
            patch.object(renderer, 'master', side_effect=lambda sample: sample),
            patch.object(renderer, 'write_ogg', side_effect=placeholder),
            patch.object(renderer, 'metrics', side_effect=lambda name, _samples: {'candidate': name}),
        ):
            root = Path(scratch)
            for index, (flags, label) in enumerate((
                ([], 'physical-foley base A/B'), (['--revisions'], 'full-band revisions'),
                (['--endurance-followup'], 'processed Endurance revisions'),
            )):
                output = root / str(index)
                with patch.object(sys, 'argv', ['renderer', '--output', str(output), *flags]):
                    renderer.main()
                self.assert_review_title(output, 'Better Survival Physiology — ' + label)
            output = root / 'escaped'
            title = 'A&B <take> "one"'
            renderer.write_review(output, {'impact_a': None}, title=title)
            self.assert_review_title(output, title)

    def assert_review_title(self, output, title):
        page = (output / 'review.html').read_text(encoding='utf-8')
        escaped = html.escape(title)
        self.assertIn(f'<title>{escaped}</title>', page)
        self.assertIn(f'<h1>{escaped}</h1>', page)

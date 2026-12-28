import contextlib
import io
import itertools
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

import numpy as np
from PIL import Image

import generate_identity_assets as importer
import render_identity_audio as renderer


class IdentityToolsTest(unittest.TestCase):
    def test_clipped_sample_releases_before_the_dry_boundary(self):
        with patch.object(renderer, 'with_room_decay', side_effect=lambda samples, **_: samples):
            dry = renderer.mix(.1, (.01, 1., np.ones(renderer.RATE)))
        self.assertEqual(1., dry[int(.05 * renderer.RATE)])
        self.assertEqual(0., dry[-1])
        self.assertLess(abs(dry[-2]), 1e-5)

    def test_unchanged_variant_matches_exactly_one_mastering_pass(self):
        class SilentFoley:
            def shape(self, *args, **kwargs):
                return np.zeros(64)

        keys = list(renderer.SELECTIONS.values())
        core = np.random.default_rng(93).normal(size=renderer.RATE)
        with patch.object(renderer, 'filtered', side_effect=lambda signal, **_: signal):
            expected = renderer.master(core)
            variants = renderer.contextual_variants(SilentFoley(), dict.fromkeys(keys, core))
        for values in variants.values():
            np.testing.assert_array_equal(expected, values['impact'])

    def test_conflicting_modes_are_usage_errors(self):
        for a, b in itertools.combinations((['--revisions'], ['--endurance-followup'], ['--final-output', 'unused']), 2):
            with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(SystemExit) as error:
                renderer.parse_args(a + b)
            self.assertEqual(2, error.exception.code)

    def test_import_copies_exact_placeholder_bytes_without_other_namespace_changes(self):
        with tempfile.TemporaryDirectory() as scratch:
            root = Path(scratch)
            source = root / 'sources'
            source.mkdir()
            badge = root / 'badge.png'
            Image.new('RGBA', (144, 18)).save(badge)
            for name in (*importer.ASPECTS, 'tempo_broken'):
                (source / f'{name}.ogg').write_bytes(name.encode())
            for ns in ('nutrition_and_metabolism', 'other'):
                with patch.object(sys, 'argv', ['importer', '--badge-source', str(badge), '--resource-root',
                        str(root / 'output'), '--namespace', ns, '--audio-from', str(source)]):
                    importer.main()
                cue = root / 'output' / 'assets' / ns / 'sounds' / 'aspect' / 'tempo_broken.ogg'
                if ns == 'other':
                    self.assertFalse(cue.exists())
                else:
                    self.assertEqual(b'tempo_broken', cue.read_bytes())

    def test_java_icon_generator_creates_absent_target_directory(self):
        with tempfile.TemporaryDirectory() as scratch:
            root = Path(scratch)
            reference = root / 'art' / 'reference' / 'nutrition_readiness_concepts.png'
            reference.parent.mkdir(parents=True)
            Image.new('RGB', (1536, 1024)).save(reference)
            subprocess.run(['java', str(Path(__file__).with_name('GenerateNutritionIcons.java')), str(root)],
                           check=True, capture_output=True, text=True)
            with Image.open(root / 'src/main/resources/assets/nutrition_and_metabolism/textures/gui/nutrition_states.png') as image:
                self.assertEqual((144, 18), image.size)

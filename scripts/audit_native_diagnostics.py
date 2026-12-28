#!/usr/bin/env python3
"""Narrow owning-gate check: required count and actual latest/DEBUG failed operations."""
from pathlib import Path
import sys
import re

THIRST_APPLICATION = re.compile(
    r'^\[[^\]\r\n]+\] \[[^\]\r\n]+/DEBUG\] \[mixin/\]: '
    r'Mixing thirst\.AddLootTableModifierMixin from cross_mod_fixes\.mixins\.json '
    r'into dev\.ghen\.thirst\.foundation\.common\.loot\.AddLootTableModifier$')

FAILURES = ('/ERROR]', '/FATAL]', '[ERROR]', '[FATAL]', 'Mixin apply failed',
            'Could not decode GlobalLootModifier')


GAME_TEST_HEADER = r'^\[[^\]\r\n]+\] \[[^\]\r\n]+/INFO\] \[net\.minecraft\.gametest\.framework\.GameTestServer/\]: '
COMPLETE = re.compile(GAME_TEST_HEADER + r'=+ (\d+) GAME TESTS COMPLETE =+$', re.MULTILINE)
PASSED = re.compile(GAME_TEST_HEADER + r'All (\d+) required tests passed :\)$', re.MULTILINE)


def check_native_texts(latest, debug, required, thermal=False):
    if COMPLETE.findall(latest) != [str(required)] or PASSED.findall(latest) != [str(required)]:
        raise AssertionError('Missing exact required native completion')
    failures = [(name, number, line) for name, text in [('latest', latest), ('debug', debug)]
                for number, line in enumerate(text.splitlines(), 1)
                if any(cause in line for cause in FAILURES)]
    if failures:
        raise AssertionError(f'Native failed operations (original logs retained): {failures[:8]}')
    if not debug.strip():
        raise AssertionError('Missing/empty actual native DEBUG evidence')
    if thermal:
        if not re.search(r'^\[[^\]\r\n]+\] \[[^\]\r\n]+/DEBUG\] \[[^\]\r\n]+\]: ', debug, re.MULTILINE):
            raise AssertionError('Missing actual thermal DEBUG evidence')
        return
    applications = sum(bool(THIRST_APPLICATION.fullmatch(line)) for line in debug.splitlines())
    if applications != 1:
        raise AssertionError(f'Expected exactly one native Thirst production Mixin application witness; found {applications}')


if __name__ == '__main__':
    required, latest, debug, *profile = sys.argv[1:]
    if profile not in ([], ['--thermal']):
        raise ValueError('Unknown native diagnostics profile')
    check_native_texts(Path(latest).read_text(), Path(debug).read_text(), int(required), bool(profile))

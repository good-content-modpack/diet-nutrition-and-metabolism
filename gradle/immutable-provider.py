#!/usr/bin/env python3
"""Stream a reviewed local provider into an immutable, content-addressed Gradle input."""
import argparse
import hashlib
import os
from pathlib import Path
import tempfile
import tomllib
import zipfile


def digest(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def require_identity(path, mod_id, version):
    with zipfile.ZipFile(path) as jar:
        matches = [entry for entry in tomllib.loads(jar.read('META-INF/mods.toml').decode('utf-8'))['mods']
                   if entry.get('modId') == mod_id]
        if len(matches) != 1:
            raise ValueError(f'Wrong provider mod identity: expected exactly one {mod_id}')
        found = matches[0].get('version')
        if found == '${file.jarVersion}':
            main = jar.read('META-INF/MANIFEST.MF').decode('utf-8').replace('\r\n', '\n').split('\n\n', 1)[0]
            versions = [line.removeprefix('Implementation-Version: ').strip()
                        for line in main.splitlines() if line.startswith('Implementation-Version: ')]
            found = versions[0] if len(versions) == 1 else None
        if found != version:
            raise ValueError(f'Wrong provider version for {mod_id}: expected {version}, got {found!r}')


def snapshot(original, directory, artifact, expected_sha=None, mod_id=None, version=None, flat=False):
    if not original.is_file() or original.is_symlink():
        raise ValueError(f'Provider input is not a regular archive: {original}')
    directory.mkdir(parents=True, exist_ok=True)
    fd, name = tempfile.mkstemp(dir=directory, prefix='.incoming-provider-')
    temporary = Path(name)
    try:
        hasher = hashlib.sha256()
        with os.fdopen(fd, 'wb') as stream, original.open('rb') as source:
            while chunk := source.read(1024 * 1024):
                hasher.update(chunk)
                stream.write(chunk)
            stream.flush()
            os.fsync(stream.fileno())
        sha = hasher.hexdigest()
        if expected_sha is not None and sha != expected_sha:
            raise ValueError(f'Provider SHA-256 mismatch: {original}: {sha}')
        if mod_id is not None:
            require_identity(temporary, mod_id, version)
        parent = directory if flat else directory / sha
        parent.mkdir(exist_ok=True)
        if parent.is_symlink():
            raise ValueError(f'Provider snapshot directory is a symlink: {parent}')
        target = parent / f'{artifact}-{sha}.jar'
        # A hard link presents the whole closed file at once and cannot replace an admitted winner.
        try:
            os.link(temporary, target)
        except FileExistsError:
            if target.is_symlink() or not target.is_file() or digest(target) != sha:
                raise ValueError(f'Corrupted immutable provider snapshot: {target}') from None
        return sha, target
    finally:
        temporary.unlink(missing_ok=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('original', type=Path)
    parser.add_argument('directory', type=Path)
    parser.add_argument('artifact')
    parser.add_argument('--sha256')
    parser.add_argument('--mod-id')
    parser.add_argument('--version')
    parser.add_argument('--flat', action='store_true')
    args = parser.parse_args()
    if not args.artifact or not args.artifact.replace('-', '').isalnum() or bool(args.mod_id) != bool(args.version):
        parser.error('Invalid artifact name or incomplete provider identity')
    sha, _ = snapshot(args.original, args.directory, args.artifact, args.sha256, args.mod_id, args.version, args.flat)
    print(sha)

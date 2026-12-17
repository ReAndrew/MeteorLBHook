"""Fetch the menu and resource-pack files for the offline 26.3 test client."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import subprocess

root = Path(__file__).resolve().parents[2] / 'refs' / 'fabric'
index = json.loads((root / 'version-26.3.json').read_text())['assetIndex']
assets = root / 'assets'


def fetch(url, dest, digest):
    if dest.exists() and hashlib.sha1(dest.read_bytes()).hexdigest() == digest:
        return
    dest.parent.mkdir(parents=True, exist_ok=True)
    payload = subprocess.check_output(['curl', '-fsSL', '--max-time', '45', '--retry', '2', url])
    if hashlib.sha1(payload).hexdigest() != digest:
        raise ValueError(f'Hash mismatch for {dest}')
    dest.write_bytes(payload)


def download(digest):
    relative = digest[:2] + '/' + digest
    fetch('https://resources.download.minecraft.net/' + relative, assets / 'objects' / relative, digest)


manifest = assets / 'indexes' / (index['id'] + '.json')
fetch(index['url'], manifest, index['sha1'])
objects = json.loads(manifest.read_text())['objects']
digests = {entry['hash'] for name, entry in objects.items()
           if name.startswith(('minecraft/font/', 'minecraft/resourcepacks/', 'minecraft/textures/',
                               'icons/icon_', 'realms/lang/')) or name in ('pack.mcmeta', 'minecraft/sounds.json')}
with ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(download, digests))
print(f'Verified {len(digests)} client assets from index {index["id"]}')

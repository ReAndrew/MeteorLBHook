"""Prepare the pinned MCL build inputs next to a fresh checkout."""
from argparse import ArgumentParser
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from pathlib import Path
from subprocess import run
from tempfile import TemporaryDirectory
from zipfile import ZipFile


HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]
REFS = PROJECT.parent / "refs"


def target(name):
    path = Path(name)
    if path.is_absolute() or ".." in path.parts:
        raise ValueError(f"Invalid dependency path {name}")
    return (PROJECT / "libs" if path.parts[0] == "test-addons" else REFS) / path


def verify(path, digest):
    actual = sha256(path.read_bytes()).hexdigest()
    if actual != digest:
        raise ValueError(f"SHA-256 mismatch for {path}: {actual}, expected {digest}")


def prepare(with_tests):
    locks = ["deps.lock", "fixtures.lock"] if with_tests else ["deps.lock"]
    entries = [line.split() for lock in locks for line in (HERE / lock).read_text().splitlines()
               if line.strip() and not line.startswith("#")]
    parents = {url: target(name) for _, name, url in entries if "!/" not in url}

    def fetch(entry):
        digest, name, source = entry
        out = target(name)
        if out.exists():
            verify(out, digest)
            return
        out.parent.mkdir(exist_ok=True, parents=True)
        url, _, member = source.partition("!/")
        with TemporaryDirectory(dir=out.parent) as tmp:
            download = Path(tmp) / out.name
            if member:
                with ZipFile(parents[url]) as jar:
                    download.write_bytes(jar.read(member))
            else:
                run(["curl", "--proto", "=https", "--proto-redir", "=https",
                     "-fsSL", "--retry", "3", "--connect-timeout", "15", "--max-time", "120",
                     "--output", download, url], check=True)
            verify(download, digest)
            download.replace(out)

    # Only open an embedded library after verifying its containing JAR.
    with ThreadPoolExecutor(max_workers=6) as pool:
        for nested in (False, True):
            list(pool.map(fetch, (row for row in entries if ("!/" in row[2]) == nested)))
    if with_tests:
        sums = REFS / "addons" / "SHA256SUMS"
        if not sums.exists():
            sums.write_text("".join(f"{digest}  {Path(name).name}\n" for digest, name, _ in entries
                                    if name.startswith("addons/")))
    print(f"Verified {len(entries)} inputs from {', '.join(locks)}")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("--tests", action="store_true", help="also fetch the Fabric test fixtures")
    prepare(parser.parse_args().tests)

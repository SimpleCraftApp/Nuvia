"""Reproduce the v53 and indexed duplicate scans with synthetic common-prefix payloads."""

import argparse
import hashlib
import json
import sqlite3
import subprocess
import sys
import tempfile
from pathlib import Path
from time import perf_counter

PREFIX = bytes(8192)
MISSING = "content://fixture/"


def peak_working_set_bytes():
    if sys.platform != "win32":
        import resource

        rss = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss
        return rss if sys.platform == "darwin" else rss * 1024

    import ctypes
    from ctypes import wintypes

    class Counters(ctypes.Structure):
        _fields_ = [("size", wintypes.DWORD), ("faults", wintypes.DWORD)] + [
            (name, ctypes.c_size_t) for name in
            ("peak", "working", "peak_paged", "paged", "peak_nonpaged", "nonpaged", "pagefile", "peak_pagefile")
        ]

    counters = Counters()
    counters.size = ctypes.sizeof(counters)
    current = ctypes.windll.kernel32.GetCurrentProcess
    current.restype = wintypes.HANDLE
    read = ctypes.windll.psapi.GetProcessMemoryInfo
    read.argtypes = [wintypes.HANDLE, ctypes.POINTER(Counters), wintypes.DWORD]
    if not read(current(), ctypes.byref(counters), counters.size):
        raise ctypes.WinError()
    return counters.peak


def scan(db, size, legacy):
    db.executescript("""
        CREATE TABLE seen(prefix TEXT NOT NULL, digest TEXT, uri TEXT PRIMARY KEY, snapshot TEXT NOT NULL);
        CREATE INDEX by_prefix ON seen(prefix,digest);
        CREATE TABLE matches(id INTEGER PRIMARY KEY, uri TEXT UNIQUE, keeper TEXT, copy TEXT);
    """)
    if not legacy:
        db.execute("CREATE UNIQUE INDEX one_unhashed ON seen(prefix) WHERE digest IS NULL")
    bytes_hashed = candidate_visits = 0

    def digest(payload):
        nonlocal bytes_hashed
        bytes_hashed += len(payload)
        return hashlib.sha256(payload).hexdigest()

    def full(uri):
        return digest(PREFIX + int(uri.removeprefix(MISSING)).to_bytes(4, "big"))

    for i in range(size):
        uri = f"{MISSING}{i}"
        snapshot = json.dumps({"uri": uri, "name": f"fixture-{i}", "bytes": 8196, "duration": 3500})
        prefix = digest(PREFIX)
        current = None
        if legacy:
            candidates = db.execute("SELECT snapshot,digest FROM seen WHERE prefix=? AND uri<>?", (prefix, uri))
            for previous, known in candidates:
                candidate_visits += 1
                peer = json.loads(previous)["uri"]
                if current is None:
                    current = full(uri)
                if known is None:
                    db.execute("UPDATE seen SET digest=? WHERE uri=?", (full(peer), peer))
                else:
                    assert known != current
        elif db.execute("SELECT 1 FROM seen WHERE prefix=? AND uri<>? LIMIT 1", (prefix, uri)).fetchone():
            current = full(uri)
            first = db.execute("SELECT snapshot FROM seen WHERE prefix=? AND digest IS NULL", (prefix,)).fetchone()
            if first is not None:
                candidate_visits += 1
                peer = json.loads(first[0])["uri"]
                db.execute("UPDATE seen SET digest=? WHERE uri=?", (full(peer), peer))
            for _ in db.execute("SELECT snapshot FROM seen WHERE prefix=? AND digest=? AND uri<>?",
                                (prefix, current, uri)):
                raise AssertionError("This fixture has distinct full digests")
        db.execute("INSERT INTO seen VALUES (?,?,?,?)", (prefix, current, uri, snapshot))
    return bytes_hashed, candidate_visits


def measure(size, legacy):
    with tempfile.TemporaryDirectory(prefix="nuvia-duplicate-") as location:
        folder = Path(location)
        started = perf_counter()
        db = sqlite3.connect(folder / "scan.db")
        try:
            hashed, visited = scan(db, size, legacy)
            before_commit = sum(p.stat().st_size for p in folder.iterdir())
            db.commit()
            scratch = max(before_commit, sum(p.stat().st_size for p in folder.iterdir()))
        finally:
            db.close()
        return {
            "rows": size,
            "algorithm": "v53" if legacy else "indexed",
            "elapsed_ms": round((perf_counter() - started) * 1000, 2),
            "bytes_hashed": hashed,
            "candidate_rows_materialized": visited,
            "scratch_bytes_observed": scratch,
            "host_peak_working_set_bytes": peak_working_set_bytes(),
        }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sizes", nargs="+", type=int, default=[1000, 10000, 50000])
    parser.add_argument("--legacy-limit", type=int, default=1000, help="Skip full v53 runs above this row count")
    parser.add_argument("--sample", nargs=2, metavar=("ALGORITHM", "SIZE"), help=argparse.SUPPRESS)
    args = parser.parse_args()
    if args.sample:
        algorithm, size = args.sample
        print(json.dumps(measure(int(size), legacy=algorithm == "v53")))
        return
    results = []
    for size in args.sizes:
        if size < 2:
            parser.error("size must be at least 2")
        algorithms = ["v53", "indexed"] if size <= args.legacy_limit else ["indexed"]
        samples = [
            json.loads(subprocess.check_output([sys.executable, __file__, "--sample", algorithm, str(size)], text=True))
            for algorithm in algorithms
        ]
        results.append({
            "rows": size,
            "v53_candidate_visits_for_this_fixture": size * (size - 1) // 2,
            "measured": samples,
        })
    print(json.dumps({"sqlite": sqlite3.sqlite_version, "results": results}, indent=2))


if __name__ == "__main__":
    main()

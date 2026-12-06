"""Local Stage 8E.3A baseline tools. No application data is created or changed on Android."""

import argparse
from collections import defaultdict
from contextlib import closing
from datetime import datetime, timezone
from hashlib import file_digest
import json
from pathlib import Path
import re
import sqlite3
from statistics import median
import subprocess
import tempfile
from time import perf_counter_ns
from zipfile import BadZipFile, ZipFile

PACKAGE = "com.simplecraft.nuvia"


def apk_category(name):
    if name.startswith("lib/"):
        return "native"
    if re.fullmatch(r"classes\d*\.dex", name):
        return "dex"
    if name in {"AndroidManifest.xml", "resources.arsc"} or name.startswith("res/"):
        return "android_resources"
    if name.endswith(".traineddata"):
        return "ocr_models"
    if name.lower().endswith((".ttf", ".otf", ".woff", ".woff2")):
        return "fonts"
    if name.startswith("assets/licenses/") or "NOTICES" in name:
        return "notices"
    if name.startswith("assets/flutter_assets/"):
        return "other_flutter_assets"
    return "other"


def inspect_apk(path):
    counts = defaultdict(lambda: {"entries": 0, "zip_bytes": 0, "raw_bytes": 0})
    libraries = {}
    fonts = {}
    with ZipFile(path) as apk:
        for entry in apk.infolist():
            if entry.is_dir():
                continue
            category = apk_category(entry.filename)
            stats = counts[category]
            stats["entries"] += 1
            stats["zip_bytes"] += entry.compress_size
            stats["raw_bytes"] += entry.file_size
            if category == "native":
                libraries[entry.filename] = entry.file_size
            elif category == "fonts":
                fonts[entry.filename] = entry.compress_size
    size = path.stat().st_size
    with path.open("rb") as apk:
        sha256 = file_digest(apk, "sha256").hexdigest()
    return {
        "apk": path.name, "bytes": size, "sha256": sha256, "categories": dict(counts),
        "native_libraries": libraries, "fonts": fonts,
        "zip_overhead_bytes": size - sum(group["zip_bytes"] for group in counts.values()),
    }


def query_sample(db, sql, params=(), repeats=9):
    timings = []
    count = 0
    for _ in range(repeats):
        start = perf_counter_ns()
        count = sum(1 for _ in db.execute(sql, params))
        timings.append((perf_counter_ns() - start) / 1e6)
    plan = [step[-1] for step in db.execute("EXPLAIN QUERY PLAN " + sql, params)]
    return {"rows": count, "median_ms": round(median(timings), 3), "query_plan": plan}


def sqlite_baseline(db_path, size):
    # The catalog/index shapes follow the audited paths. This is desktop SQLite,
    # with synthetic metadata and warmed queries. It is not Android MediaStore or SQLCipher.
    with closing(sqlite3.connect(db_path)) as db:
        db.executescript("""
        CREATE TABLE item(id TEXT PRIMARY KEY, parent TEXT, name TEXT, mime TEXT,
                          taken INTEGER, bytes INTEGER, state TEXT);
        CREATE INDEX global_date ON item(state,taken,id);
        CREATE INDEX folder_date ON item(parent,state,taken,id);
        CREATE INDEX global_name ON item(state,name COLLATE NOCASE,id);
        CREATE INDEX global_size ON item(state,bytes,id);
        CREATE TABLE seen(prefix TEXT, digest TEXT, uri TEXT PRIMARY KEY, snapshot TEXT NOT NULL);
        CREATE INDEX by_prefix ON seen(prefix, digest);
        """)
        db.executemany("INSERT INTO item VALUES(?,?,?,?,?,?,?)", (
            (f"{i:012d}", str(i % 256), f"Fixture {i:05d}",
             "video/mp4" if i % 5 == 0 else "image/jpeg",
             1700000000 + i // 4, 65536 + i % 200, "ready") for i in range(size)
        ))
        # Adversarial bucket: equal size and prefix, distinct full digests.
        db.executemany("INSERT INTO seen VALUES(?,?,?,?)", (
            ("same-prefix", f"{i:064x}", f"content://fixture/{i}", f"snapshot-{i}")
            for i in range(size)
        ))
        db.commit()
        pivot = db.execute(
            "SELECT taken,id FROM item ORDER BY taken DESC,id DESC LIMIT 1 OFFSET ?", (size - 50,)
        ).fetchone()
        sort_comparisons = {}
        for name, column, descending in (
            ("newest", "taken", True), ("oldest", "taken", False),
            ("name", "name COLLATE NOCASE", False), ("size", "bytes", True),
        ):
            direction = "DESC" if descending else "ASC"
            comparator = "<" if descending else ">"
            order = f" ORDER BY {column} {direction}, id {direction}"
            scan = " FROM item WHERE state='ready' AND mime!='album'"
            offset = size - 49
            key = db.execute(f"SELECT {column},id{scan}{order} LIMIT 1 OFFSET ?", (offset - 1,)).fetchone()
            offset_sql = f"SELECT *{scan}{order} LIMIT 49 OFFSET ?"
            if name == "name":
                seek = f" AND {column}{comparator}=? AND ({column},id){comparator}(?,?)"
                seek_args = (key[0], key[0], key[1])
            else:
                seek = f" AND ({column},id){comparator}(CAST(? AS INTEGER),?)"
                seek_args = (str(key[0]), key[1])
            seek_sql = f"SELECT *{scan}{seek}{order} LIMIT 49"
            assert db.execute(offset_sql, (offset,)).fetchall() == db.execute(seek_sql, seek_args).fetchall()
            sort_comparisons[name] = {
                "offset": query_sample(db, offset_sql, (offset,)),
                "keyset": query_sample(db, seek_sql, seek_args),
            }
        return {
            "records": size,
            "database_bytes": db_path.stat().st_size,
            "vault_sort_comparisons": sort_comparisons,
            "album_full_projection": query_sample(
                db, "SELECT parent,name,mime,taken,bytes FROM item WHERE state='ready'"
            ),
            "vault_deep_offset": query_sample(
                db, "SELECT * FROM item WHERE state='ready' AND mime!='album' "
                "ORDER BY taken DESC,id DESC LIMIT 49 OFFSET ?", (size - 49,)
            ),
            "vault_keyset_probe": query_sample(
                db, "SELECT * FROM item WHERE state='ready' AND mime!='album' AND (taken,id)<(?,?) "
                "ORDER BY taken DESC,id DESC LIMIT 49", pivot
            ),
            "duplicate_prefix_candidates": query_sample(
                db, "SELECT snapshot,digest FROM seen WHERE prefix=? AND uri!=?",
                ("same-prefix", "content://fixture/new")
            ),
            "duplicate_digest_probe": query_sample(
                db, "SELECT snapshot,digest FROM seen WHERE prefix=? AND digest=? AND uri!=?",
                ("same-prefix", "not-present", "content://fixture/new")
            ),
            "worst_case_candidate_visits_for_full_scan": size * (size - 1) // 2,
        }


def benchmark_sqlite(sizes):
    with tempfile.TemporaryDirectory(prefix="nuvia-audit-") as workspace:
        return {"sqlite_version": sqlite3.sqlite_version, "trials_per_query": 9,
                "results": [sqlite_baseline(Path(workspace) / f"{n}.db", n) for n in sizes]}


def capture_device(adb, serial):
    started_at = datetime.now(timezone.utc)
    prefix = [adb, "-s", serial] if serial else [adb]

    def shell(*args):
        return subprocess.run([*prefix, "shell", *args], check=True, capture_output=True,
                              text=True, errors="replace", timeout=30).stdout

    pids = shell("pidof", PACKAGE).split()
    if not pids or not all(pid.isascii() and pid.isdecimal() for pid in pids):
        raise ValueError("Nuvia has no running process on the selected device")
    memory_keys = {
        "Java Heap", "Native Heap", "Code", "Stack", "Graphics", "Private Other", "System",
        "TOTAL PSS", "TOTAL RSS", "TOTAL SWAP PSS",
    }
    memory = []
    for pid in pids:
        report = shell("dumpsys", "meminfo", pid)
        rows = {}
        in_summary = False
        for line in report.splitlines():
            if "App Summary" in line:
                in_summary = True
            elif in_summary:
                for label, value in re.findall(r"([A-Za-z ]+):\s*(\d+)", line):
                    if label.strip() in memory_keys:
                        rows[label.strip()] = int(value)
        memory.append({"pid": int(pid), "app_summary_kib": rows})
    frame_text = shell("dumpsys", "gfxinfo", PACKAGE)
    frame_keys = {"Total frames rendered", "Janky frames", "Janky frames (legacy)",
                  "50th percentile", "90th percentile", "95th percentile", "99th percentile"}
    frames = {}
    for line in frame_text.splitlines():
        key, _, value = line.strip().partition(":")
        if key in frame_keys:
            frames[key] = value.strip()
    cpu_text = shell("dumpsys", "cpuinfo")
    cpu = [line.strip() for line in cpu_text.splitlines()
           if re.search(rf"\d+/{re.escape(PACKAGE)}(?::[^ :]+)?\s*:", line)]
    sdk = shell("getprop", "ro.build.version.sdk").strip()
    return {"started_at_utc": started_at.isoformat(),
            "finished_at_utc": datetime.now(timezone.utc).isoformat(), "sdk": sdk,
            "process_memory": memory, "gfxinfo_cumulative": frames, "cpuinfo_recent_window": cpu}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="mode", required=True)
    apk = commands.add_parser("apk", help="Inspect an existing APK without rebuilding it")
    apk.add_argument("file", type=Path)
    sql = commands.add_parser("sqlite", help="Benchmark synthetic catalog and duplicate query shapes")
    sql.add_argument("--sizes", type=int, nargs="+", default=[1000, 10000, 50000])
    device = commands.add_parser("device", help="Read aggregate data from a running Android installation")
    device.add_argument("--adb", default="adb")
    device.add_argument("--serial")
    args = parser.parse_args()
    try:
        if args.mode == "apk":
            result = inspect_apk(args.file)
        elif args.mode == "sqlite":
            if any(size < 100 or size > 500000 for size in args.sizes):
                parser.error("--sizes values must be between 100 and 500000")
            result = benchmark_sqlite(args.sizes)
        else:
            result = capture_device(args.adb, args.serial)
    except subprocess.CalledProcessError as error:
        details = (error.stderr or "").strip()
        parser.exit(2, f"ADB read failed: {details or 'check the device and app state'}\n")
    except (BadZipFile, OSError, ValueError, subprocess.TimeoutExpired) as error:
        parser.exit(2, f"{error}\n")
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()

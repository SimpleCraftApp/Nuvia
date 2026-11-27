"""Match the resolved Android runtime and hosted Dart lockfile against OSV advisories."""
import json
from pathlib import Path
import re
import sys
import time
from urllib.request import Request, urlopen


def coordinates(graph, lockfile):
    packages = set()
    for line in graph.splitlines():
        match = re.search(r"(?:\+|\\)--- ([\w.-]+):([\w.-]+):([^ (]+)(?: -> ([^ (]+))?", line)
        if match:
            group, artifact, requested, selected = match.groups()
            coordinate = selected or requested
            if coordinate.count(":") == 2:
                group, artifact, coordinate = coordinate.split(":")
            packages.add(("Maven", f"{group}:{artifact}", coordinate))
    if not any(name == "net.zetetic:sqlcipher-android" for _, name, _ in packages):
        raise ValueError("Runtime graph does not contain the encrypted catalog dependency")
    for match in re.finditer(r"^  ([a-z][\w]*):\n((?:    [^\n]*\n)+)", lockfile, re.M):
        name, record = match.groups()
        if "    source: hosted\n" in record:
            version = re.search(r'^    version: "([^"]+)"$', record, re.M).group(1)
            packages.add(("Pub", name, version))
    if not any(ecosystem == "Pub" for ecosystem, _, _ in packages):
        raise ValueError("No hosted packages read from pubspec.lock")
    return sorted(packages)


def query(packages):
    payload = {"queries": [{"package": {"ecosystem": e, "name": n}, "version": v} for e, n, v in packages]}
    request = Request("https://api.osv.dev/v1/querybatch", data=json.dumps(payload).encode(),
                      headers={"Content-Type": "application/json"})
    for attempt in range(3):
        try:
            with urlopen(request, timeout=30) as response:
                return json.load(response)["results"]
        except OSError:
            if attempt == 2:
                raise
            time.sleep(2 ** attempt)


if __name__ == "__main__":
    packages = coordinates(Path(sys.argv[1]).read_text(), Path("pubspec.lock").read_text())
    results = query(packages)
    if len(results) != len(packages):
        raise ValueError("Incomplete advisory response")
    print(f"Queried {len(packages)} resolved coordinates. Review reported IDs for applicability.")
    for coordinate, result in zip(packages, results):
        if result.get("next_page_token"):
            raise ValueError("Advisory response requires additional retrieval")
        identifiers = sorted(v["id"] for v in result.get("vulns", []))
        print(*coordinate, ", ".join(identifiers) if identifiers else "no version match")

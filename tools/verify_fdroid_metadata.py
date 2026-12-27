#!/usr/bin/env python3
"""Check repository listing files and the pinned Gradle wrapper."""

import hashlib
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
METADATA = ROOT / "fastlane/metadata/android/en-US"


def require(condition, description):
    if not condition:
        raise SystemExit(description)


def check_text(path, limit):
    value = path.read_text(encoding="utf-8").strip()
    require(0 < len(value) <= limit, f"{path.name} must have 1–{limit} characters")
    return value


def verify():
    require(check_text(METADATA / "title.txt", 50) == "Nuvia", "Unexpected title")
    check_text(METADATA / "short_description.txt", 80)
    check_text(METADATA / "full_description.txt", 4000)
    entries = sorted((METADATA / "changelogs").glob("*.txt"))
    require(METADATA / "changelogs/70.txt" in entries, "Build 70 changelog missing")
    for entry in entries:
        require(re.fullmatch(r"[1-9][0-9]*", entry.stem), f"Invalid version: {entry.name}")
        check_text(entry, 500)

    images = METADATA / "images"
    for filename, size in (("icon.png", (512, 512)), ("featureGraphic.png", (1024, 500))):
        data = (images / filename).read_bytes()
        require(data.startswith(bytes.fromhex("89504e470d0a1a0a")), f"Invalid PNG: {filename}")
        dimensions = tuple(int.from_bytes(data[i : i + 4], "big") for i in (16, 20))
        require(dimensions == size, f"Wrong dimensions: {filename}")
    screenshots = sorted((images / "phoneScreenshots").iterdir())
    require(bool(screenshots), "Missing phone screenshots")
    for path in screenshots:
        data = path.read_bytes()
        if path.suffix.lower() in {".jpg", ".jpeg"}:
            valid = data[:3] == bytes.fromhex("ffd8ff") and data[-2:] == bytes.fromhex("ffd9")
        else:
            valid = path.suffix == ".png" and data.startswith(bytes.fromhex("89504e470d0a1a0a"))
        require(valid, f"Invalid phone screenshot: {path.name}")

    wrapper = ROOT / "android/gradle/wrapper"
    props = dict(line.split("=", 1) for line in
                 (wrapper / "gradle-wrapper.properties").read_text().splitlines() if "=" in line)
    require(props.get("distributionUrl") == r"https\://services.gradle.org/distributions/gradle-8.11.1-bin.zip",
            "Unexpected distribution URL")
    require(props.get("distributionSha256Sum") ==
            "f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6",
            "Unexpected distribution checksum")
    digest = hashlib.sha256((wrapper / "gradle-wrapper.jar").read_bytes()).hexdigest()
    require(digest == "2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046",
            "Unexpected wrapper checksum")
    print(f"Verified listing metadata, {len(screenshots)} phone captures and Gradle 8.11.1 wrapper")


if __name__ == "__main__":
    verify()

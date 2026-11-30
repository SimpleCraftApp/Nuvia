"""Create disposable, deterministic media libraries for Stage 8A device comparisons."""

import argparse
import hashlib
import json
import shutil
from pathlib import Path

from PIL import Image, ImageDraw

VIDEO = (
    Path(__file__).resolve().parents[1]
    / "android/app/src/androidTest/assets/nuvia-player-fixture.mkv"
)


def sample(width: int, height: int, seed: int) -> Image.Image:
    image = Image.new("RGB", (width, height), (35, 49, 62))
    draw = ImageDraw.Draw(image)
    for index in range(10):
        x = (seed * 17 + index * 83) % width
        y = (seed * 23 + index * 53) % height
        color = (35 + index * 17, 70 + index * 12, 160 - index * 9)
        draw.rectangle((x, y, x + width // 4, y + height // 5), fill=color)
    return image


def generate(destination: Path, count: int) -> dict:
    destination.mkdir(parents=True, exist_ok=False)
    templates = destination / "templates"
    templates.mkdir()
    image = sample(720, 480, 1)
    exif = image.getexif()
    exif[274] = 6
    image.save(templates / "photo.jpg", quality=90, exif=exif)
    image.close()
    large = sample(6400, 4800, 1)
    large.save(templates / "large.jpg", quality=90)
    large.close()
    phases = [sample(320, 240, seed) for seed in range(1, 4)]
    for extension in ("gif", "webp"):
        phases[0].save(
            templates / f"animation.{extension}",
            save_all=True,
            append_images=phases[1:],
            duration=160,
            loop=0,
        )
    for frame in phases:
        frame.close()

    types = {"photo": 0, "large": 0, "video": 0, "gif": 0, "webp": 0}
    folders = [destination / f"NuviaPerf-{idx + 1:02d}" for idx in range(10)]
    for folder in folders:
        folder.mkdir()
    total = 0
    for index in range(count):
        remainder = index % 20
        kind, data = {
            0: ("large", templates / "large.jpg"),
            3: ("video", VIDEO),
            6: ("gif", templates / "animation.gif"),
            9: ("webp", templates / "animation.webp"),
        }.get(remainder, ("photo", templates / "photo.jpg"))
        path = folders[(index // 20) % len(folders)] / f"{index:06d}-{kind}{data.suffix}"
        shutil.copyfile(data, path)
        total += path.stat().st_size
        types[kind] += 1
    report = {
        "files": count,
        "types": types,
        "bytes": total,
        "fixtureSha256": {
            p.name: hashlib.sha256(p.read_bytes()).hexdigest()
            for p in sorted([*templates.iterdir(), VIDEO])
        },
    }
    for asset in templates.iterdir():
        asset.unlink()
    templates.rmdir()
    (destination / "manifest.json").write_text(json.dumps(report, indent=2) + "\n")
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", type=Path, help="A new directory for the fixture")
    parser.add_argument("--count", type=int, choices=(1000, 10000), required=True)
    args = parser.parse_args()
    print(json.dumps(generate(args.destination, args.count), indent=2))


if __name__ == "__main__":
    main()

"""Prepare the pinned six-language OCR inputs for an offline Android build."""

import argparse
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha1, sha256
from io import BytesIO
from pathlib import Path
import tarfile
from urllib.request import urlopen


AAR_NAME = "tesseract4android-4.9.0.aar"
AAR_URL = f"https://jitpack.io/cz/adaptech/tesseract4android/tesseract4android/4.9.0/{AAR_NAME}"
AAR_HASH = "bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a"
RAW = "https://raw.githubusercontent.com/"
DATA = "tesseract-ocr/tessdata_fast/87416418657359cb625c412a48b6e1d6d41c29bd/"
MODELS = {
    "eng": "bbef4675053b5b468cdb477053e28b1c698ba08e",
    "deu": "97ed7b2b60f2771c07040660ef0f6daf596dc7bf",
    "fra": "d9e2b2160be0d1ca3b8f1bf2730fae476ef3b4a6",
    "spa": "72e901f13ca52cfe34cf239a368b9ed3c0ddaf26",
    "por": "e9f373e95c66b4bf557c263721ef31f78e5bc301",
    "ind": "3013f50cd2af9aceca00e865ed889144865f0848",
}
NOTICES = {
    "wrapper.txt": RAW + "adaptech-cz/Tesseract4Android/4.9.0/LICENSE",
    "tesseract.txt": RAW + "tesseract-ocr/tesseract/5.5.1/LICENSE",
    "tessdata_fast.txt": RAW + DATA + "LICENSE",
    "leptonica.txt": RAW + "DanBloomberg/leptonica/1.85.0/leptonica-license.txt",
    "libpng.txt": RAW + "pnggroup/libpng/v1.6.48/LICENSE",
    "libjpeg.txt": "https://www.ijg.org/files/jpegsrc.v9f.tar.gz",
}


def fetch(url, limit):
    with urlopen(url, timeout=25) as response:
        data = response.read(limit + 1)
    if not data or len(data) > limit:
        raise ValueError(f"Unexpected input length from {url}")
    return data


def git_blob(data):
    return sha1(f"blob {len(data)}\0".encode() + data).hexdigest()


def write_verified(path, data, digest, expected):
    if digest(data) != expected:
        raise ValueError(f"Unexpected checksum for {path.name}")
    path.write_bytes(data)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("destination", nargs="?", type=Path, default=Path(".dart_tool/nuvia-ocr"))
    root = parser.parse_args().destination.resolve()
    model_dir = root / "latin" / "tessdata"
    notice_dir = root / "latin" / "licenses" / "tesseract"
    model_dir.mkdir(parents=True, exist_ok=True)
    notice_dir.mkdir(parents=True, exist_ok=True)

    aar = root / AAR_NAME
    artifact = aar.read_bytes() if aar.is_file() else fetch(AAR_URL, 14_000_000)
    write_verified(aar, artifact, lambda data: sha256(data).hexdigest(), AAR_HASH)

    def model(item):
        language, expected = item
        path = model_dir / f"{language}.traineddata"
        data = path.read_bytes() if path.is_file() else fetch(RAW + DATA + path.name, 5_000_000)
        write_verified(path, data, git_blob, expected)

    def notice(item):
        name, url = item
        data = fetch(url, 2_000_000 if name == "libjpeg.txt" else 100_000)
        if name == "libjpeg.txt":
            with tarfile.open(fileobj=BytesIO(data), mode="r:gz") as archive:
                with archive.extractfile("jpeg-9f/README") as readme:
                    data = readme.read()
        (notice_dir / name).write_bytes(data)

    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(model, MODELS.items()))
        list(pool.map(notice, NOTICES.items()))
    print(f"Prepared {len(MODELS)} OCR languages and {len(NOTICES)} notices in {root}")


if __name__ == "__main__":
    main()

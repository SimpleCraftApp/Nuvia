"""Validate the Flutter/Android release locale lists and message catalogs offline."""

import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android/app/src/main"
RES = ANDROID / "res"
ARB = ROOT / "lib/l10n"
BASE_TAG = "en"
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
POSITION = re.compile(r"%(\d+\$)?(?:[-+.,0-9]*)([sdf])")
MOJIBAKE = re.compile(r"\ufffd|â€|ðŸ|ï¿½|[\u0080-\u009f]")


def read(path):
    return path.read_text(encoding="utf-8")


def pairs(rows):
    result = {}
    for key, value in rows:
        if key in result:
            raise ValueError(f"Duplicate ARB key: {key}")
        result[key] = value
    return result


def placeholders(message):
    message = re.sub(r"\b(zero|one|two|few|many|other|=\d+)\s+\{", r"\1{", message)
    return set(re.findall(r"(?<![A-Za-z0-9])\{\s*([a-zA-Z]\w*)\s*[,}]", message))


def catalog(path):
    resource = json.loads(read(path), object_pairs_hook=pairs)
    for key, value in resource.items():
        if key.startswith("@"):
            continue
        if not isinstance(value, str) or not value.strip():
            raise ValueError(f"{path}: empty message {key}")
    return resource


def plain_messages(resource):
    return {key: value for key, value in resource.items() if not key.startswith("@")}


def android_catalog(directory):
    result = {}
    for path in sorted(directory.glob("*.xml")):
        for node in ET.parse(path).getroot():
            if node.tag not in {"string", "plurals"} or node.get("translatable") == "false":
                continue
            key = node.get("name")
            if key in result:
                raise ValueError(f"{path}: duplicate resource {key}")
            if node.tag == "plurals":
                values = {item.get("quantity"): "".join(item.itertext()) for item in node}
                if "other" not in values or not all(value.strip() for value in values.values()):
                    raise ValueError(f"{path}: incomplete plural {key}")
                result[key] = (node.tag, values)
            else:
                value = "".join(node.itertext())
                if not value.strip():
                    raise ValueError(f"{path}: empty resource {key}")
                result[key] = (node.tag, {"other": value})
    return result


def arguments(message):
    return sorted(set(POSITION.findall(message.replace("%%", ""))))


def compare_android(base, translated, tag):
    if base.keys() != translated.keys():
        raise ValueError(f"Android {tag}: missing {base.keys() - translated.keys()}, extra {translated.keys() - base.keys()}")
    for key, (kind, values) in translated.items():
        base_kind, base_values = base[key]
        if kind != base_kind:
            raise ValueError(f"Android {tag}: mismatched resource kind for {key}")
        for quantity, value in values.items():
            if arguments(value) != arguments(base_values.get(quantity, base_values["other"])):
                raise ValueError(f"Android {tag}: mismatched arguments in {key}/{quantity}")


def android_directory(tag):
    language, *subtags = tag.split("-")
    if not subtags:
        return RES / f"values-{language}"
    if len(subtags) == 1 and len(subtags[0]) == 2:
        return RES / f"values-{language}-r{subtags[0]}"
    return RES / ("values-b+" + tag.replace("-", "+"))


def check():
    config = ET.parse(RES / "xml/locales_config.xml").getroot()
    released = {locale.attrib[ANDROID_NS + "name"] for locale in config}
    dart = read(ARB / "localization.dart")
    kotlin = read(ANDROID / "kotlin/com/aylinlabs/nuvia/NuviaLocales.kt")
    dart_set = re.search(r"shippedLocaleTags = \{([^}]*)\}", dart).group(1)
    kotlin_set = re.search(r"supportedTags = setOf\(([^)]*)\)", kotlin).group(1)
    if released != set(re.findall(r"'([^']+)'", dart_set)) or released != set(re.findall(r'"([^"]+)"', kotlin_set)):
        raise ValueError("Flutter, Android and system Settings must expose the same locales")

    catalogs = {data["@@locale"].replace("_", "-"): data for path in ARB.glob("app_*.arb") if (data := catalog(path))}
    if set(catalogs) != released or BASE_TAG not in released:
        raise ValueError("Release locale metadata must match the complete ARB files")
    origin = catalogs[BASE_TAG]
    base = plain_messages(origin)
    base_android = android_catalog(RES / "values")
    for tag, resource in catalogs.items():
        messages = plain_messages(resource)
        if messages.keys() != base.keys():
            raise ValueError(f"Flutter {tag}: missing {base.keys() - messages.keys()}, extra {messages.keys() - base.keys()}")
        for key, value in messages.items():
            metadata = origin.get("@" + key, {}).get("placeholders", {})
            if placeholders(value) != metadata.keys():
                raise ValueError(f"Flutter {tag}: mismatched placeholders for {key}")
        if tag != BASE_TAG:
            compare_android(base_android, android_catalog(android_directory(tag)), tag)

    for directory, extensions in ((ROOT / "lib", {".dart", ".arb"}), (ANDROID, {".kt", ".xml"})):
        for path in directory.rglob("*"):
            if path.suffix in extensions and "generated" not in path.parts:
                if MOJIBAKE.search(read(path)):
                    raise ValueError(f"Likely encoding corruption in {path.relative_to(ROOT)}")
    print(f"{len(released)} release locale(s), {len(base)} Flutter messages, {len(base_android)} Android messages.")


if __name__ == "__main__":
    check()

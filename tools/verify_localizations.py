"""Validate the Flutter/Android release locale lists and message catalogs offline."""

import argparse
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android/app/src/main"
RES = ANDROID / "res"
ARB = ROOT / "lib/l10n"
BASE_TAG = "en"
# Flutter's generator needs a language-only catalog for a region-specific locale.
# Keep Brazilian Portuguese as the only Portuguese choice in all shipped lists.
FLUTTER_GENERATOR_ALIASES = {"pt": "pt-BR", "zh": "zh-Hans"}
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
POSITION = re.compile(r"%(\d+\$)?(?:[-+.,0-9]*)([sdf])")
MOJIBAKE = re.compile(r"\ufffd|â€|ðŸ|ï¿½|[\u0080-\u009f]")
PLURAL_CATEGORIES = {
    "it": {"one", "many", "other"},
    "ar": {"zero", "one", "two", "few", "many", "other"},
    "ru": {"one", "few", "many", "other"},
    "es": {"one", "many", "other"},
    "fr": {"one", "many", "other"},
    "pt": {"one", "many", "other"},
    "id": {"other"}, "ja": {"other"}, "ko": {"other"}, "zh": {"other"},
}
PLURAL_START = re.compile(r"{\s*(\w+)\s*,\s*plural\s*,")
PLURAL_BRANCH = re.compile(r"\s*(zero|one|two|few|many|other|=\d+)\s*{")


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


def plural_categories(tag):
    return PLURAL_CATEGORIES.get(tag.split("-")[0], {"one", "other"})


def icu_plurals(message):
    for match in PLURAL_START.finditer(message):
        cursor = match.end()
        categories = set()
        while branch := PLURAL_BRANCH.match(message, cursor):
            category = branch[1]
            if category in categories:
                raise ValueError(f"Repeated plural category {category}")
            categories.add(category)
            cursor = branch.end()
            depth = 1
            while depth and cursor < len(message):
                depth += (message[cursor] == "{") - (message[cursor] == "}")
                cursor += 1
            if depth:
                raise ValueError("Unclosed ICU plural branch")
        yield match[1], categories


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
                if len(values) != len(node) or "other" not in values or not all(value.strip() for value in values.values()):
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
        if kind == "plurals" and set(values) != plural_categories(tag):
            raise ValueError(f"Android {tag}: expected {sorted(plural_categories(tag))} in {key}, got {sorted(values)}")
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


def check(generated_dir):
    config = ET.parse(RES / "xml/locales_config.xml").getroot()
    tags = [locale.attrib[ANDROID_NS + "name"] for locale in config]
    released = set(tags)
    if len(tags) != len(released):
        raise ValueError("Duplicate Android system locale")
    dart = read(ARB / "localization.dart")
    kotlin = read(ANDROID / "kotlin/com/simplecraft/nuvia/NuviaLocales.kt")
    dart_set = re.search(r"shippedLocaleTags = \{([^}]*)\}", dart).group(1)
    kotlin_set = re.search(r"supportedTags = setOf\(([^)]*)\)", kotlin).group(1)
    if released != set(re.findall(r"'([^']+)'", dart_set)) or released != set(re.findall(r'"([^"]+)"', kotlin_set)):
        raise ValueError("Flutter, Android and system Settings must expose the same locales")

    catalogs = {}
    for path in ARB.glob("app_*.arb"):
        data = catalog(path)
        tag = data["@@locale"].replace("_", "-")
        if tag in catalogs or path.stem != "app_" + tag.replace("-", "_"):
            raise ValueError(f"Locale and filename mismatch or duplicate locale in {path.name}")
        catalogs[tag] = data
    for alias, target in FLUTTER_GENERATOR_ALIASES.items():
        if target in released:
            if alias in released or alias not in catalogs or target not in catalogs:
                raise ValueError(f"Expected a generator-only fallback {alias} for {target}")
            base_variant = plain_messages(catalogs.pop(alias))
            if plain_messages(catalogs[target]) != base_variant:
                raise ValueError(f"{alias} must match the shipped {target} catalog")
    if set(catalogs) != released or BASE_TAG not in released:
        raise ValueError("Release locale metadata must match the complete ARB files")
    origin = catalogs[BASE_TAG]
    base = plain_messages(origin)
    base_android = android_catalog(RES / "values")
    generated = ARB / "generated"
    for key, (kind, values) in base_android.items():
        if kind == "plurals" and set(values) != plural_categories(BASE_TAG):
            raise ValueError(f"Android {BASE_TAG}: incomplete plural {key}")
    getters = read(generated / "app_localizations.dart")
    for tag, resource in catalogs.items():
        messages = plain_messages(resource)
        if messages.keys() != base.keys():
            raise ValueError(f"Flutter {tag}: missing {base.keys() - messages.keys()}, extra {messages.keys() - base.keys()}")
        for key, value in messages.items():
            metadata = origin.get("@" + key, {}).get("placeholders", {})
            if placeholders(value) != metadata.keys():
                raise ValueError(f"Flutter {tag}: mismatched placeholders for {key}")
            translation_metadata = resource.get("@" + key, {}).get("placeholders", metadata)
            types = {name: entry.get("type", "Object") for name, entry in metadata.items()}
            if types != {name: entry.get("type", "Object") for name, entry in translation_metadata.items()}:
                raise ValueError(f"Flutter {tag}: mismatched placeholder types for {key}")
            if tag == BASE_TAG:
                signature = re.search(rf"\bString (?:get {key};|{key}\(([^)]*)\);)", getters)
                if signature is None or set(re.findall(r"(\w+)\s+(\w+)", signature[1] or "")) != {
                    (kind, name) for name, kind in types.items()
                }:
                    raise ValueError(f"Generated Dart signature is stale for {key}")
            for argument, categories in icu_plurals(value):
                named = {category for category in categories if not category.startswith("=")}
                required = plural_categories(tag)
                if types.get(argument) not in {"int", "num", "double"} or named != required:
                    raise ValueError(f"Flutter {tag}: invalid plural in {key}, expected {sorted(required)}")
        if tag != BASE_TAG:
            compare_android(base_android, android_catalog(android_directory(tag)), tag)

    for directory, extensions in ((ROOT / "lib", {".dart", ".arb"}), (ANDROID, {".kt", ".xml"})):
        for path in directory.rglob("*"):
            if path.suffix in extensions and "generated" not in path.parts:
                if MOJIBAKE.search(read(path)):
                    raise ValueError(f"Likely encoding corruption in {path.relative_to(ROOT)}")
    print(f"{len(released)} release locale(s), {len(base)} Flutter messages, {len(base_android)} Android messages.")
    if generated_dir:
        def accessors(directory):
            return {
                path.name: re.sub(
                    r"(?m)^/// import '[^']+/app_localizations\.dart';$",
                    "/// import '<generated-directory>/app_localizations.dart';",
                    read(path),
                )
                for path in directory.glob("app_localizations*.dart")
            }

        checked_in = accessors(generated)
        regenerated = accessors(generated_dir)
        if checked_in != regenerated:
            raise ValueError("Generated Flutter accessors differ from freshly generated and formatted catalogs")
        print("Checked-in Flutter accessors match regenerated output.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--generated-dir", type=Path, help="Compare with freshly generated, formatted Dart accessors")
    check(parser.parse_args().generated_dir)

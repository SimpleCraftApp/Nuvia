"""Report localized references and likely hardcoded UI copy without executing the app."""

import re
from collections import defaultdict

from verify_localizations import ANDROID, ROOT, read


FEATURES = {
    "App Lock, credentials and biometrics": r"AppLock|Biometric|Credential|VaultInputs|Privacy",
    "Encrypted backup and recovery": r"Backup|Recovery",
    "Private Vault": r"Private|Vault",
    "Photo editor": r"PhotoEditor|photo_editor",
    "Wallpaper": r"Wallpaper|wallpaper",
    "Viewer, playback and details": r"Viewer|viewer|Playback|Video|MediaDetails|Sidecar",
    "Recycle Bin and media management": r"Bin|bin_|Management|management|Storage|storage|Selection|selection",
    "Settings and About": r"Settings|settings|Preferences|preferences|about_nuvia|Navigation|Dock|v4_picker",
    "Diagnostics": r"Diagnostics|diagnostics|Startup",
    "Photos, Albums and search": r"Gallery|gallery|albums|photos|filters|Album",
}
PATTERNS = {
    ".dart": (
        r"\b(?:Text|TextSpan|Tooltip|Semantics)\(\s*([\"'])(.*?)\1",
        r"\b(?:label|labelText|tooltip|hintText|semanticLabel|title|subtitle|message):\s*([\"'])(.*?)\1",
    ),
    ".kt": (
        r"\b(?:setTitle|setMessage|setHint|setText|setPositiveButton|setNegativeButton|button|label|setting|groupHeading|page|feedback)\(\s*(?:[\w.]+,\s*)?([\"'])(.*?)\1",
        r"\b(?:contentDescription|tooltipText|hint|text)\s*=\s*([\"'])(.*?)\1",
    ),
}
# Only exact display values whose spelling must be preserved. Each entry names its reason.
ALLOWLIST = {
    ("android/app/src/main/kotlin/com/simplecraft/nuvia/MediaViewerActivity.kt", "Google Lens"): "Google product name",
    ("lib/app/app.dart", "Nuvia"): "Application name",
    ("lib/screens/about_nuvia.dart", "Nuvia"): "Product wordmark",
    ("lib/screens/gallery_preferences_section.dart", "Nuvia"): "Product wordmark sample",
    ("lib/screens/photos_screen.dart", "Nuvia"): "Product wordmark",
    ("lib/widgets/nuvia_wordmark.dart", "Nuvia"): "Product wordmark",
}
REFERENCE = {
    ".dart": re.compile(r"\bl10n\s*\.\s*(\w+)"),
    ".kt": re.compile(r"\bR\.(string|plurals)\.(\w+)"),
}


def feature(path):
    return next((name for name, pattern in FEATURES.items() if re.search(pattern, path.stem)), "Shared components")


def audit():
    references = defaultdict(lambda: (set(), set()))
    findings = []
    for directory, suffix in ((ROOT / "lib", ".dart"), (ANDROID / "kotlin", ".kt")):
        for path in sorted(directory.rglob("*" + suffix)):
            if "generated" in path.parts:
                continue
            location = path.relative_to(ROOT).as_posix()
            source = read(path)
            references[feature(path)][suffix == ".kt"].update(REFERENCE[suffix].findall(source))
            for pattern in PATTERNS[suffix]:
                for match in re.finditer(pattern, source):
                    literal = match[2]
                    if (
                        not re.search(r"\b[A-Za-z]{2,}\b", literal)
                        or literal.startswith(("$", "assets/"))
                        or (location, literal) in ALLOWLIST
                    ):
                        continue
                    line = source.count("\n", 0, match.start()) + 1
                    findings.append((location, line, literal))

    print("Unique catalog references by feature (shared keys may count in multiple rows):")
    for name, (dart, native) in sorted(references.items()):
        print(f"  {name}: {len(dart)} Flutter, {len(native)} Android")
    for path, line, literal in sorted(set(findings)):
        print(f"  {path}:{line}: {literal}")
    print(f"{len(set(findings))} likely hardcoded UI literal(s) found by this scan.")
    return bool(findings)


if __name__ == "__main__":
    raise SystemExit(audit())

"""Check the Android backup and transport policy in a merged release manifest."""

import sys
from pathlib import Path
from xml.etree import ElementTree


ANDROID = "{http://schemas.android.com/apk/res/android}"
SOURCE = Path(__file__).resolve().parents[1] / "android/app/src/main/res/xml"
BACKUP_DOMAINS = {
    "root", "file", "database", "sharedpref", "external", "device_root",
    "device_file", "device_database", "device_sharedpref",
}


def verify_exclusions(section: ElementTree.Element) -> None:
    assert not section.findall("include"), "Unexpected platform-backup inclusion"
    assert {entry.get("domain") for entry in section.findall("exclude")
            if entry.get("path") == "."} == BACKUP_DOMAINS


def main() -> None:
    manifest = ElementTree.parse(sys.argv[1]).getroot()
    app = manifest.find("application")
    assert app is not None
    assert app.attrib[ANDROID + "allowBackup"] == "false"
    assert app.attrib[ANDROID + "usesCleartextTraffic"] == "false"
    assert app.attrib[ANDROID + "dataExtractionRules"] == "@xml/data_extraction_rules"
    assert app.attrib[ANDROID + "fullBackupContent"] == "@xml/backup_rules"
    verify_exclusions(ElementTree.parse(SOURCE / "backup_rules.xml").getroot())
    modes = ElementTree.parse(SOURCE / "data_extraction_rules.xml").getroot()
    for tag in ("cloud-backup", "device-transfer"):
        section = modes.find(tag)
        assert section is not None
        verify_exclusions(section)

    activities = {entry.attrib[ANDROID + "name"].rsplit(".", 1)[-1]: entry
                  for entry in app.findall("activity")}
    for name in ("CloudBackupActivity", "PublicBackupActivity", "VaultActivity"):
        assert activities[name].attrib[ANDROID + "exported"] == "false"
    callback = activities["CloudBackupRedirectActivity"]
    assert callback.attrib[ANDROID + "exported"] == "true"
    assert callback.attrib[ANDROID + "noHistory"] == "true"
    routes = callback.findall("intent-filter/data")
    assert len(routes) == 1
    assert routes[0].attrib[ANDROID + "scheme"] == "msauth"
    package = manifest.attrib["package"]
    assert package == "com.simplecraft.nuvia"
    assert routes[0].attrib[ANDROID + "host"] == package
    sharing = [provider for provider in app.findall("provider")
               if provider.attrib[ANDROID + "authorities"] == package + ".publicshares"]
    assert len(sharing) == 1
    assert sharing[0].attrib[ANDROID + "exported"] == "false"
    assert sharing[0].attrib[ANDROID + "grantUriPermissions"] == "true"
    print("Merged release backup policy and private activity boundaries verified.")


if __name__ == "__main__":
    main()

"""Check what Xcode packaged, including the widget and system permission prompts."""
from pathlib import Path
import json
import plistlib
import sys

ROOT = Path(__file__).resolve().parents[1]


def validate_table(bundle, source):
    catalog = json.loads(source.read_text(encoding="utf8"))["strings"]
    languages = set(catalog[next(iter(catalog))]["localizations"])
    files = {p.parent.stem: p for p in bundle.glob(f"*.lproj/{source.stem}.strings")}
    if set(files) != languages:
        raise ValueError(f"{bundle.name} {source.stem} locale mismatch: {languages ^ set(files)}")
    for code, path in files.items():
        expected = {key: row["localizations"][code]["stringUnit"]["value"]
                    for key, row in catalog.items()}
        actual = plistlib.loads(path.read_bytes())
        if actual != expected:
            changed = sorted(key for key in actual.keys() | expected.keys()
                             if actual.get(key) != expected.get(key))
            raise ValueError(f"{path}: mismatched keys {changed}")
    print(bundle.name, source.stem, len(files), "locales,", len(catalog), "keys each")


def validate_resources(app):
    widget = app / "PlugIns/ShiftroviaWidgets.appex"
    for bundle in (app, widget):
        validate_table(bundle, ROOT / "Shared/Localizable.xcstrings")
    validate_table(app, ROOT / "App/InfoPlist.xcstrings")


if __name__ == "__main__":
    validate_resources(Path(sys.argv[1]))

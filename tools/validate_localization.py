"""Validate resource structure, format placeholders and base-resource coverage. Does not certify translations."""
import json, re, xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

root = Path(__file__).resolve().parents[1]
res = root / "app/src/main/res"
base = json.loads((root / "tools/strings-en.json").read_text(encoding="utf-8"))
rows = []
for path in sorted(res.glob("values*/strings.xml")):
    tree = ET.parse(path).getroot()
    items = {e.attrib["name"]: e.text or "" for e in tree.findall("string")}
    missing = sorted(set(base) - set(items))
    duplicates = [k for k, count in Counter((e.tag, e.attrib.get("name")) for e in tree).items() if count > 1]
    placeholders = [key for key in base.keys() & items.keys() if sorted(re.findall(r"%\d+\$[ds]", base[key])) != sorted(re.findall(r"%\d+\$[ds]", items[key]))]
    blank = [k for k, value in items.items() if not value.strip()]
    commands = tree.find("string-array[@name='voice_commands']")
    command_errors = commands is None or len(commands) != 5 or any(not (n.text or "").strip() for n in commands)
    rows.append({"resources": path.parent.name, "strings": len(items), "expected": len(base), "missing": missing,
                 "duplicates": duplicates, "placeholder_errors": placeholders, "blank": blank, "command_errors": command_errors,
                 "structure": "PASS" if not (missing or duplicates or placeholders or blank or command_errors) else "FAIL",
                 "professional_language_review": "NOT TESTED", "device_layout_review": "NOT TESTED"})
output = root / "deliverables/localization/validation"
output.mkdir(parents=True, exist_ok=True)
(output / "resource-validation.json").write_text(json.dumps(rows, indent=2, ensure_ascii=False), encoding="utf-8")
print(f'{len(rows)} resource sets; {len(base)} base strings; failures={sum(r["structure"] != "PASS" for r in rows)}')
raise SystemExit(any(r["structure"] != "PASS" for r in rows))

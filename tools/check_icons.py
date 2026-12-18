#!/usr/bin/env python3
"""Fail if a menu entry or bar button has no Phosphor icon. Run from the repo root before every PATCH."""
import glob, re, sys

SRC = "app/src/main/java/com/marlin/app"
HAS_ICON = re.compile(r"withIcon\(|icon\s*=|Icons\.|ph_ic_")


def plain(label):
    label = label.replace("✓ ", "").replace(" ▴", "")
    return re.sub(r" \(\d+\)$", "", label)


icons = set(re.findall(r'^\s*"([^"]+)" to R\.drawable\.ph_ic_', open(f"{SRC}/Icons.kt", encoding="utf-8").read(), re.M))
missing = {}
for f in sorted(glob.glob(f"{SRC}/*.kt")):
    if f.endswith("Icons.kt"):
        continue
    lines = open(f, encoding="utf-8").read().split("\n")
    for n, line in enumerate(lines, 1):
        ahead = " ".join(lines[n - 1:n + 6]) if line.rstrip().endswith("{") else line
        for m in re.finditer(r'(?:MenuEntry|IconTap)\(\s*(?:[A-Za-z]+\(\s*"[^"]*"\s*\)\s*,\s*)?"([^"$]+)"', line):
            name = plain(m.group(1))
            ok = name in icons or name.split(":")[0].strip() in icons or name.startswith("تكبير ")
            if not ok and not HAS_ICON.search(ahead):
                missing.setdefault(name, f"{f.split('/')[-1]}:{n}")
for name, where in missing.items():
    print(f"NO ICON: {name}  ({where})")
print(f"missing: {len(missing)}")
sys.exit(1 if missing else 0)

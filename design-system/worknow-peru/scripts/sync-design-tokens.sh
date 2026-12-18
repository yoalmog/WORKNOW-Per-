#!/usr/bin/env bash
# Sync DESIGN TOKENS from tokens.json to Android XML resources.
# Requires: python3, jq
set -euo pipefail

TOKEN_FILE="design-system/worknow-peru/tokens.json"
ANDROID_DIR="native-android/app/src/main/res/values"

# Ensure output directory exists
mkdir -p "$ANDROID_DIR"

# ------- colours -------
echo "Generating colours.xml..."
python3 << PY
import json, pathlib
tokens = json.loads(pathlib.Path("$TOKEN_FILE").read_text())
color = tokens.get("color", {})
lines = ["<?xml version='1.0' encoding='utf-8'?>", "<resources>"]
for name, cfg in color.items():
    val = cfg.get("$value", "")
    lines.append(f"  <color name=\"{name}\">{val}</color>")
lines.append("</resources>")
path = pathlib.Path("$ANDROID_DIR/colors.xml")
path.write_text("\n".join(lines) + "\n", encoding="utf-8")
print(f"Wrote {path}")
PY

# ------- dimensions (radius + spacing) -------
echo "Generating dimens.xml..."
python3 << PY
import json, pathlib
tokens = json.loads(pathlib.Path("$TOKEN_FILE").read_text())
radius = tokens.get("radius", {})
spacing = tokens.get("spacing", {})
dims = {**radius, **spacing}
lines = ["<?xml version='1.0' encoding='utf-8'?>", "<resources>"]
for name, cfg in dims.items():
    val = cfg.get("$value", "")
    lines.append(f"  <dimen name=\"{name}\">{val}</dimen>")
lines.append("</resources>")
path = pathlib.Path("$ANDROID_DIR/dimens.xml")
path.write_text("\n".join(lines) + "\n", encoding="utf-8")
print(f"Wrote {path}")
PY

# ------- fontfamily (Inter) -------
echo "Generating fontfamily.xml..."
python3 << PY
path = pathlib.Path("$ANDROID_DIR/fontfamily.xml")
path.write_text("<?xml version='1.0' encoding='utf-8'?>\n<resources>\n  <fontFamily android:name=\"Inter\"/>\n</resources>\n", encoding="utf-8")
print(f"Wrote {path}")
PY

echo "✅ Sync complete. XML files are under $ANDROID_DIR"
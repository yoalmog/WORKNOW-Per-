#!/usr/bin/env python3
"""Generate Android resource XML files from the WORKNOW Perú design tokens.

The script reads ``design-system/worknow-peru/tokens.json`` and writes three
files under ``app/src/main/res/values/`` (the path can be overridden by
changing the ``OUTPUT_DIR`` variable).

Created files
-------------
* ``colors.xml``   – colour tokens (canvas, surface, ink, primary, etc.)
* ``dimens.xml``   – radius and spacing dimensions
* ``fontfamily.xml`` – a basic font‑family entry (Inter)

Run
---
    python3 design-system/worknow-peru/scripts/generate_android_tokens.py
"""
import json
import pathlib
import sys

# ----------------------------------------------------------------------
# Configuration ---------------------------------------------------------
# ----------------------------------------------------------------------
TOKEN_FILE = pathlib.Path(__file__).resolve().parent.parent / "tokens.json"
# Output directory relative to the repository root; adjust if your Android
# project stores resources elsewhere.
OUTPUT_DIR = pathlib.Path("app/src/main/res/values")
# ----------------------------------------------------------------------
def write_file(name: str, lines: list[str]) -> None:
    """Write an XML resource file."""
    out = OUTPUT_DIR / name
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"✅ Generated {out}")

def main() -> int:
    # ------------------------------------------------------------------
    # Load the JSON token file
    # ------------------------------------------------------------------
    if not TOKEN_FILE.is_file():
        print(f"❌ Token file not found: {TOKEN_FILE}", file=sys.stderr)
        return 1
    tokens = json.loads(TOKEN_FILE.read_text(encoding="utf-8"))

    # ------------------------------------------------------------------
    # 1️⃣ colours
    # ------------------------------------------------------------------
    colors = tokens.get("color", {})
    color_lines = ["<?xml version='1.0' encoding='utf-8'?>", "<resources>"]
    for name, cfg in colors.items():
        colour_val = cfg.get("$value", "")
        color_lines.append(f'  <color name="{name}">{colour_val}</color>')
    color_lines.append("</resources>")
    write_file("colors.xml", color_lines)

    # ------------------------------------------------------------------
    # 2️⃣ dimensions (radius + spacing)
    # ------------------------------------------------------------------
    radius = tokens.get("radius", {})
    spacing = tokens.get("spacing", {})
    dims = {**radius, **spacing}
    dim_lines = ["<?xml version='1.0' encoding='utf-8'?>", "<resources>"]
    for name, cfg in dims.items():
        val = cfg.get("$value", "")
        dim_lines.append(f'  <dimen name="{name}">{val}</dimen>')
    dim_lines.append("</resources>")
    write_file("dimens.xml", dim_lines)

    # ------------------------------------------------------------------
    # 3️⃣ basic font‑family entry
    # ------------------------------------------------------------------
    font_lines = [
        "<?xml version='1.0' encoding='utf-8'?>",
        "<resources>",
        '  <fontFamily android:name="Inter"/>',
        "</resources>",
    ]
    write_file("fontfamily.xml", font_lines)

    print("\n🎉 All Android resource files have been generated under "
          f"{OUTPUT_DIR}\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())

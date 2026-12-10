"""One sheet per Corrupted from the Corrupted check: night, walking, swinging, its skill, day and from
behind, side by side; and the row of all of them.

Usage: corrupted_sheets.py <in dir of corrupted_*.png> <out dir>
"""
import re
import sys
from collections import defaultdict
from pathlib import Path

from PIL import Image, ImageDraw

CELL_W, CELL_H, LABEL = 480, 270, 18
NAME = re.compile(r"corrupted_(\d+)_([a-z_]+?)_(night|walk|swing|skill|day|back|row_night|row_day)(?:_(\d+))?\.png$")
ORDER = ["night", "walk", "swing", "skill", "day", "back"]


def main() -> None:
    src, out = Path(sys.argv[1]), Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    kinds: dict[str, list] = defaultdict(list)
    for f in sorted(src.glob("corrupted_*.png")):
        m = NAME.match(f.name)
        if not m:
            continue
        if m[3].startswith("row"):
            Image.open(f).convert("RGB").save(out / f.name.replace("corrupted_9_", ""))
            continue
        kinds[f"{m[1]}_{m[2]}"].append((ORDER.index(m[3]), int(m[4] or 0), m[3], f))
    for kind, shots in sorted(kinds.items()):
        shots.sort()
        cols = 4
        rows = (len(shots) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * CELL_W, rows * (CELL_H + LABEL)), (24, 20, 28))
        draw = ImageDraw.Draw(sheet)
        for n, (_, k, what, f) in enumerate(shots):
            img = Image.open(f).convert("RGB")
            img.thumbnail((CELL_W, CELL_H))
            x, y = (n % cols) * CELL_W, (n // cols) * (CELL_H + LABEL)
            sheet.paste(img, (x + (CELL_W - img.width) // 2, y + LABEL))
            draw.text((x + 6, y + 3), f"{kind} {what} {k}", fill=(230, 204, 142))
        sheet.save(out / f"sheet_{kind}.png")
        print(kind, len(shots))


if __name__ == "__main__":
    main()

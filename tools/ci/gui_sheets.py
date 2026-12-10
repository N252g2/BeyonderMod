"""One sheet per screen from the GUI scale check: the screen at every size side by side.

Usage: gui_sheets.py <in dir of gui_<size>_<screen>.png> <out dir>
Each cell is the screenshot shrunk to fit 640 x 360, labelled with the window size, the GUI scale and
the GUI size it gives (what the screen has to lay itself out in).
"""
import re
import sys
from collections import defaultdict
from pathlib import Path

from PIL import Image, ImageDraw

CELL_W, CELL_H, LABEL = 640, 360, 18
NAME = re.compile(r"gui_(\d+)x(\d+)s(\d+)_(.+)\.png$")


def main() -> None:
    src, out = Path(sys.argv[1]), Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    screens: dict[str, list] = defaultdict(list)
    for f in sorted(src.glob("gui_*.png")):
        m = NAME.match(f.name)
        if m:
            w, h, s, screen = int(m[1]), int(m[2]), int(m[3]), m[4]
            screens[screen].append((-(w // s) * (h // s), w, h, s, f))
    for screen, shots in screens.items():
        shots.sort()
        cols = 3
        rows = (len(shots) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * CELL_W, rows * (CELL_H + LABEL)), (24, 20, 28))
        draw = ImageDraw.Draw(sheet)
        for n, (_, w, h, s, f) in enumerate(shots):
            img = Image.open(f).convert("RGB")
            img.thumbnail((CELL_W, CELL_H))
            x = (n % cols) * CELL_W
            y = (n // cols) * (CELL_H + LABEL)
            sheet.paste(img, (x + (CELL_W - img.width) // 2, y + LABEL))
            draw.text((x + 6, y + 3), f"{w}x{h} window, scale {s} -> {w // s}x{h // s} GUI", fill=(230, 204, 142))
        sheet.save(out / f"sheet_{screen}.png")
        print(screen, len(shots))


if __name__ == "__main__":
    main()

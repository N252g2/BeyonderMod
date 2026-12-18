"""The rifle cartridge icon: two long brass cartridges with lead bullets, laid crosswise.

Run from the repo root:  python3 tools/gen_cartridge.py
32 x 32 shaded pixel art with the helpers of gen_items32.py. Original art, generated here.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from gen_items32 import Canvas, dark, ramp, sparkle  # noqa: E402

BRASS = ramp("5a3c12", "8c6420", "c09238", "e2be5e", "f8e6a4")
LEAD = ramp("2a2a30", "45454e", "66666f", "8e8e98", "c4c4cc")


def cartridge(cv, x0, y0, x1, y1):
    """One cartridge from its base (x0, y0) to its tip (x1, y1): a rimmed brass case, a neck, a lead bullet."""
    length = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / length, (y1 - y0) / length
    nx, ny = -uy, ux
    for i in range(int(length * 3)):
        t = i / 3.0
        f = t / length
        if f < 0.06:
            half, pal = 2.4, BRASS        # the rim
        elif f < 0.62:
            half, pal = 2.0, BRASS        # the case
        elif f < 0.72:
            half, pal = 2.0 - (f - 0.62) * 8.0, BRASS  # the shoulder to the neck
        elif f < 0.78:
            half, pal = 1.2, BRASS        # the neck
        else:
            half, pal = 1.2 * math.sqrt(max(0.0, (1.0 - f) / 0.22)) + 0.2, LEAD  # the bullet, rounding to a point
        for k in range(-int(half * 3), int(half * 3) + 1):
            s = k / 3.0
            px, py = x0 + ux * t + nx * s, y0 + uy * t + ny * s
            # light from the top left: the side facing it is brighter
            lit = 0.55 - s / (half + 0.01) * 0.45
            idx = max(0, min(4, int(lit * 5)))
            if f < 0.06 and abs(s) > 1.9:
                idx = max(0, idx - 1)
            cv.put(int(px), int(py), pal[idx], outline=dark(pal[0], 0.6))


def main():
    cv = Canvas()
    cartridge(cv, 6, 27, 22, 5)
    cartridge(cv, 11, 29, 28, 12)
    cv.outline()
    sparkle(cv, 16, 9, (255, 248, 210))
    cv.save("rifle_cartridge")
    print("rifle cartridge icon written")


if __name__ == "__main__":
    main()

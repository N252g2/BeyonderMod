"""The Beyonder characteristic icon: a faceted crystal with a burning core, drawn in greys so the game can
tint it with each pathway's colour (client: RegisterColorHandlersEvent, tint index 0).

Run from the repo root:  python3 tools/gen_characteristic.py
Uses the shading helpers of gen_items32.py. Original art, generated here.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from gen_items32 import Canvas, N, LIGHT, line, sparkle  # noqa: E402

GREYS = [(52, 52, 56), (92, 92, 98), (140, 140, 146), (190, 190, 196), (232, 232, 236), (255, 255, 255)]
OUTLINE = (34, 34, 38)


def facet_shade(nx, ny, nz):
    l = nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2]
    return max(0.0, min(1.0, 0.32 + 0.68 * l))


def characteristic():
    cv = Canvas()
    cx, cy = 16.0, 16.5
    top, bottom, half = 3.5, 29.5, 8.5     # a long octahedron: tips at top and bottom, widest at the waist
    waist = 13.5
    cv.glow(cx, cy, 15.5, (235, 235, 240), 95)
    for y in range(N):
        for x in range(N):
            px, py = x + 0.5, y + 0.5
            if py < top or py > bottom:
                continue
            w = half * ((py - top) / (waist - top) if py <= waist else (bottom - py) / (bottom - waist))
            dx = px - cx
            if abs(dx) > w:
                continue
            # four facets: left/right of the ridge, above/below the waist
            sx = -1 if dx < 0 else 1
            sy = -1 if py <= waist else 1
            n = (sx * 0.62, sy * 0.38, 0.69)
            # a facet edge (the ridge and the waist) catches the light
            ridge = abs(dx) < 0.75 or abs(py - waist) < 0.6
            t = facet_shade(*n)
            # the core: a burning heart a third of the way down, brighter toward it
            core = math.hypot(dx * 1.25, (py - (waist + 1.0)) * 0.8)
            t = max(t * 0.85, 1.08 - core / 5.0)
            if ridge:
                t = min(1.0, t + 0.22)
            i = min(len(GREYS) - 1, int(t * (len(GREYS) - 0.01)))
            cv.put(x, y, GREYS[i], outline=OUTLINE)
    # thin inner veins spiralling from the heart
    for k in range(2):
        a0 = k * math.pi + 0.6
        prev = None
        for step in range(9):
            r = 2.2 + step * 0.5
            a = a0 + step * 0.35
            p = (int(round(cx + math.cos(a) * r * 0.85)), int(round(waist + 1.0 + math.sin(a) * r * 1.25)))
            if prev is not None:
                line(cv, prev[0], prev[1], p[0], p[1], (250, 250, 252), 110)
            prev = p
    cv.outline()
    sparkle(cv, 11, 8, (255, 255, 255), big=True)
    sparkle(cv, 25, 20, (240, 240, 245))
    sparkle(cv, 7, 24, (230, 230, 235))
    cv.save("characteristic")


if __name__ == "__main__":
    characteristic()
    print("characteristic icon written")

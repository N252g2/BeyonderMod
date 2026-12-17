"""Icons of the worn Sealed Artifacts: The Gambler's Last Coin, the Drowned Lantern and the Mourning Veil.

Run from the repo root:  python3 tools/gen_artifacts.py
32 x 32 shaded pixel art with the helpers of gen_items32.py. Original art, generated here.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from gen_items32 import Canvas, N, dark, line, ramp, sparkle  # noqa: E402


def gamblers_coin():
    gold = ramp("5a3a10", "8a5c1a", "b8862c", "dcb24a", "f4dc8a")
    out = dark(gold[0], 0.6)
    cv = Canvas()
    cv.glow(16, 16, 15, (200, 60, 40), 60)                      # a faint red warmth
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            r = math.hypot(dx, dy)
            if r > 11.0:
                continue
            if r > 9.4:                                         # the rim: lit top left, shadowed bottom right
                lit = (-dx - dy) / (r * 1.414)
                c = gold[4] if lit > 0.55 else gold[3] if lit > 0.0 else gold[1] if lit > -0.6 else gold[0]
            elif r > 8.4:                                       # the groove inside the rim
                c = gold[1]
            else:                                               # the face: a smooth fall of light
                t = 0.55 - (dx + dy) / 26.0
                c = gold[4] if t > 0.95 else gold[3] if t > 0.55 else gold[2]
            cv.put(x, y, c, outline=out)
    # a die's face struck on it: five pips
    for (x, y) in ((12, 12), (19, 12), (15, 15), (12, 18), (19, 18)):
        for (ox, oy, c) in ((0, 0, gold[0]), (1, 0, gold[1]), (0, 1, gold[1]), (1, 1, gold[4])):
            cv.put(x + ox, y + oy, c)
    # a crack from the rim toward the middle
    for (a, b) in zip([(24, 8), (22, 11), (23, 13), (20, 16)], [(22, 11), (23, 13), (20, 16), (19, 18)]):
        line(cv, a[0], a[1], b[0], b[1], (70, 22, 14), 240)
    cv.outline()
    sparkle(cv, 10, 9, (255, 250, 220), big=True)
    cv.save("gamblers_coin")


def drowned_lantern():
    brass = ramp("2a2418", "4a3e24", "6e5e34", "98844a", "c8b47a")
    glass = ramp("0e3a2a", "18624a", "2e9a6e", "6ad8a0", "d0ffe8")
    cv = Canvas()
    cv.glow(16, 18, 14, (90, 230, 160), 90)
    # the ring on top
    for a in range(0, 360, 10):
        t = math.radians(a)
        cv.put(int(16 + math.cos(t) * 3), int(4 + math.sin(t) * 2.2), brass[3], outline=dark(brass[0], 0.6))
    # cap
    for y in range(6, 10):
        w = 3 + (y - 6) * 2
        for x in range(16 - w, 16 + w):
            cv.put(x, y, brass[min(4, 1 + (16 + w - x) * 3 // (2 * w))], outline=dark(brass[0], 0.6))
    # the glass, glowing cold green, between four posts
    for y in range(10, 24):
        for x in range(9, 23):
            d = math.hypot((x + 0.5 - 16) / 6.5, (y + 0.5 - 17) / 7.5)
            i = max(0, min(4, int((1.15 - d) * 4.2)))
            cv.put(x, y, glass[i], outline=dark(brass[0], 0.6))
    for x in (9, 15, 16, 22):
        for y in range(10, 24):
            cv.put(x, y, brass[2] if x < 16 else brass[1], outline=dark(brass[0], 0.6))
    # the flame
    for (x, y, c) in ((16, 15, (220, 255, 230)), (15, 16, (170, 250, 200)), (16, 16, (255, 255, 255)),
                      (17, 16, (170, 250, 200)), (16, 17, (200, 255, 220)), (16, 18, (120, 230, 170))):
        cv.put(x, y, c)
    # base
    for y in range(24, 27):
        for x in range(8, 24):
            cv.put(x, y, brass[1 + (y == 24)], outline=dark(brass[0], 0.6))
    # weed trailing from the base, and a drip
    for (x, y) in ((10, 27), (10, 28), (11, 29), (21, 27), (22, 28)):
        cv.put(x, y, (40, 110, 60), outline=(14, 40, 22))
    cv.put(18, 29, (120, 200, 220), 200)
    cv.outline()
    sparkle(cv, 12, 12, (230, 255, 240))
    cv.save("drowned_lantern")


def mourning_veil():
    lace = ramp("0c0a10", "1c1824", "302a3c", "4c4260", "7a6a96")
    cv = Canvas()
    cv.glow(16, 16, 15, (120, 90, 170), 50)
    # a draped veil: a rounded crown that falls in folds to a scalloped hem
    for y in range(4, 29):
        half = 4 + (y - 4) * 0.42 if y < 22 else 4 + 18 * 0.42 - (y - 22) * 0.15
        for x in range(N):
            dx = x + 0.5 - 16
            if abs(dx) > half:
                continue
            if y >= 26 and (int(x) % 4 in (0, 3)) and y > 26:
                continue  # scallops
            fold = math.cos(dx * 1.15 + y * 0.05)
            i = max(0, min(4, int(1.6 + fold * 1.4 - (y - 4) / 30)))
            # lace: a lattice of holes, never on the folds' crests
            if y > 9 and (x + y) % 4 == 0 and (x - y) % 4 == 0 and i < 3:
                continue
            cv.put(x, y, lace[i], outline=(6, 4, 8))
    # a band of jet beads at the brow
    for x in range(11, 22, 2):
        cv.put(x, 8, (150, 140, 170))
    cv.outline()
    sparkle(cv, 20, 7, (210, 200, 240))
    cv.save("mourning_veil")


if __name__ == "__main__":
    gamblers_coin()
    drowned_lantern()
    mourning_veil()
    print("artifact icons written")

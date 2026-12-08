"""Beyonder's item icons at 32x32: shaded pixel art drawn from shapes.

Run from the repo root:  python3 tools/gen_items32.py
Every icon is lit from the top left, shaded on a hand-picked colour ramp (dark → light), and gets a
coloured outline one step darker than its darkest shade, the way good item sprites are drawn.
All of it is original and generated here so it can be re-tuned.
"""
import math
import os
import random

from PIL import Image

ITEM = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "beyonder", "textures", "item")
N = 32
LIGHT = (-0.55, -0.65, 0.52)  # from the top left, towards the viewer
_l = math.sqrt(sum(c * c for c in LIGHT))
LIGHT = tuple(c / _l for c in LIGHT)


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*hexes):
    return [hexc(h) for h in hexes]


class Canvas:
    def __init__(self):
        self.px = [[None] * N for _ in range(N)]   # (r, g, b, a)
        self.outline_of = [[None] * N for _ in range(N)]  # outline colour for this pixel's layer

    def put(self, x, y, c, a=255, outline=None):
        if 0 <= x < N and 0 <= y < N:
            if a >= 255 or self.px[y][x] is None:
                self.px[y][x] = tuple(c) + (a,)
            else:
                r0, g0, b0, a0 = self.px[y][x]
                t = a / 255.0
                self.px[y][x] = (int(r0 + (c[0] - r0) * t), int(g0 + (c[1] - g0) * t), int(b0 + (c[2] - b0) * t), max(a0, a))
            if outline is not None:
                self.outline_of[y][x] = outline

    def glow(self, cx, cy, radius, c, strength=120):
        """A soft halo painted under everything (only into empty or translucent pixels)."""
        for y in range(N):
            for x in range(N):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if d < radius:
                    a = int(strength * (1 - d / radius) ** 2)
                    if a > 8 and (self.px[y][x] is None or self.px[y][x][3] < a):
                        self.px[y][x] = tuple(c) + (a,)

    def outline(self):
        src = [row[:] for row in self.px]
        for y in range(N):
            for x in range(N):
                cur = src[y][x]
                if cur is not None and cur[3] >= 200:
                    continue
                best = None
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < N and 0 <= ny < N and src[ny][nx] is not None and src[ny][nx][3] >= 200 \
                            and self.outline_of[ny][nx] is not None:
                        best = self.outline_of[ny][nx]
                        break
                if best is not None:
                    self.px[y][x] = tuple(best) + (255,)

    def save(self, name):
        img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        p = img.load()
        for y in range(N):
            for x in range(N):
                if self.px[y][x] is not None:
                    p[x, y] = self.px[y][x]
        os.makedirs(ITEM, exist_ok=True)
        img.save(os.path.join(ITEM, name + ".png"))


def shade_index(normal, pal, ambient=0.28, spec=True, dither_xy=None):
    nx, ny, nz = normal
    lam = max(0.0, nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2])
    v = ambient + (1 - ambient) * lam
    if spec:
        # Blinn-ish highlight for the top-left glint
        hx, hy, hz = LIGHT[0], LIGHT[1], LIGHT[2] + 1
        hl = math.sqrt(hx * hx + hy * hy + hz * hz)
        sp = max(0.0, (nx * hx + ny * hy + nz * hz) / hl) ** 24
        v += sp * 0.8
    v = max(0.0, min(0.999, v))
    f = v * len(pal)
    i = int(f)
    if dither_xy is not None:
        x, y = dither_xy
        if (f - i) > 0.62 and (x + y) % 2 == 0 and i + 1 < len(pal):
            i += 1
    return min(len(pal) - 1, i)


def ellipsoid(cv, cx, cy, rx, ry, pal, outline, rz=None, ambient=0.28, spec=True, clip=None):
    rz = rz or min(rx, ry)
    for y in range(N):
        for x in range(N):
            dx = (x + 0.5 - cx) / rx
            dy = (y + 0.5 - cy) / ry
            d = dx * dx + dy * dy
            if d <= 1.0 and (clip is None or clip(x, y)):
                nz = math.sqrt(max(0.0, 1 - d))
                n = (dx, dy, nz)
                cv.put(x, y, pal[shade_index(n, pal, ambient, spec, (x, y))], outline=outline)


def polygon_fill(cv, pts, pal, outline, normal_fn=None):
    """Fills a polygon; normal_fn(x, y) gives the surface normal for shading."""
    for y in range(N):
        for x in range(N):
            if inside(pts, x + 0.5, y + 0.5):
                n = normal_fn(x, y) if normal_fn else (0, 0, 1)
                cv.put(x, y, pal[shade_index(n, pal, 0.3, False, (x, y))], outline=outline)


def inside(pts, x, y):
    c = False
    n = len(pts)
    for i in range(n):
        x1, y1 = pts[i]
        x2, y2 = pts[(i + 1) % n]
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            c = not c
    return c


def line(cv, x0, y0, x1, y1, c, a=255, outline=None, width=1):
    steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(steps + 1):
        t = i / steps
        x = x0 + (x1 - x0) * t
        y = y0 + (y1 - y0) * t
        for w in range(width):
            cv.put(int(round(x)) + (w if abs(y1 - y0) > abs(x1 - x0) else 0),
                   int(round(y)) + (w if abs(y1 - y0) <= abs(x1 - x0) else 0), c, a, outline)


def sparkle(cv, x, y, c, big=False):
    cv.put(x, y, c)
    for d in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cv.put(x + d[0], y + d[1], c, 170)
    if big:
        for d in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            cv.put(x + d[0], y + d[1], c, 90)


# ---------------------------------------------------------------- palettes

GREEN = ramp("1f3a2b", "2f5a3a", "467a4a", "6a9e5c", "9cc77a")
LAVENDER = ramp("3a2668", "5a3c9a", "7d5cc8", "a688e6", "d2c2fa")
MOSS = ramp("17322e", "24504a", "357066", "4f9484", "86c2ae")
ASH = ramp("3c3a44", "5a5864", "7c7a86", "a3a1ac", "cfcdd6")
SILK = ramp("1a1424", "2c2240", "43355e", "5f4c82", "8a76b0")
WOOD = ramp("3a2418", "5a3824", "7a5032", "9c6c44", "c08e5e")
SCLERA = ramp("6a6e5e", "9aa08a", "c4c9b0", "e2e6d0", "f8faf0")
IRIS = ramp("0e3a38", "17605a", "22887c", "3cb4a0", "8ae6d0")
GLASS = ramp("2e3a52", "4a5c7e", "7088ac", "a2b8d6", "e0ecfa")
CRIMSON = ramp("3a0a12", "6a1420", "a01e2e", "d23a44", "ff8a80")
PAPER = ramp("8a6a44", "b0905e", "d2b47e", "e8d2a2", "f6ead0")
COPPER = ramp("4a2416", "7a3c22", "a85a34", "d0804e", "f0b080")
SILVER = ramp("4a5060", "727a8c", "9ca4b4", "c8ced8", "f2f4f8")
GOLDR = ramp("5a3c10", "8a6018", "c08e28", "e8bc48", "fff0a0")
BRASS = ramp("4a3410", "7a5a20", "a88030", "d0a848", "f4dc90")
LEAD = ramp("2a2c34", "44464e", "60626c", "868894", "b4b6c0")
WAX = {
    "seer": ramp("1a2250", "263a80", "3858b0", "5a80d8", "9ab8f4"),
    "clown": ramp("3a0c10", "6a1418", "9c2228", "cc3c3c", "f07a70"),
    "magician": ramp("24103a", "3e1c64", "5c2c90", "8048bc", "b88ae6"),
}


def dark(c, k=0.55):
    return tuple(int(v * k) for v in c)


# ---------------------------------------------------------------- ingredients

def starlit_lavender():
    cv = Canvas()
    cv.glow(17, 9, 14, (150, 140, 255), 70)
    out_g = dark(GREEN[0], 0.7)
    # stems
    line(cv, 15, 30, 17, 12, GREEN[2], outline=out_g)
    line(cv, 16, 30, 18, 12, GREEN[1], outline=out_g)
    line(cv, 16, 24, 9, 15, GREEN[2], outline=out_g)
    line(cv, 17, 21, 24, 13, GREEN[2], outline=out_g)
    # leaves
    for (x, y, dx) in ((13, 26, -1), (19, 25, 1)):
        for i in range(5):
            cv.put(x + dx * i, y - i // 2, GREEN[3 if i < 2 else 2], outline=out_g)
            cv.put(x + dx * i, y - i // 2 + 1, GREEN[1], outline=out_g)
    # flower spikes: little florets stacked up each stem
    out_l = dark(LAVENDER[0], 0.8)
    for (sx, sy, ex, ey) in ((17, 13, 18, 3), (9, 16, 7, 8), (24, 14, 26, 6)):
        n = 6
        for i in range(n):
            t = i / (n - 1)
            x = sx + (ex - sx) * t
            y = sy + (ey - sy) * t
            r = 2.3 - t * 0.9
            ellipsoid(cv, x + (1.2 if i % 2 else -1.2) * (1 - t * 0.5), y, r, r * 0.9, LAVENDER, out_l)
    cv.outline()
    sparkle(cv, 21, 3, (235, 240, 255), big=True)
    sparkle(cv, 5, 6, (220, 228, 255))
    sparkle(cv, 28, 10, (220, 228, 255))
    cv.save("starlit_lavender")


def dream_moss():
    cv = Canvas()
    cv.glow(16, 18, 15, (110, 210, 200), 55)
    out = dark(MOSS[0], 0.7)
    rnd = random.Random(3)
    lumps = [(16, 19, 10, 7), (10, 17, 6, 5), (22, 16, 6, 5), (16, 13, 6, 4.5), (12, 22, 5, 4), (21, 22, 5, 4)]
    for (x, y, rx, ry) in lumps:
        ellipsoid(cv, x, y, rx, ry, MOSS, out, spec=False)
    # fronds: tiny lighter tufts on top
    for _ in range(26):
        x = rnd.randint(7, 25)
        y = rnd.randint(10, 24)
        if cv.px[y][x] is not None:
            cv.put(x, y - 1, MOSS[4] if rnd.random() < 0.4 else MOSS[3], outline=out)
    cv.outline()
    for (x, y) in ((7, 8), (24, 7), (16, 5), (27, 13)):
        cv.put(x, y, (190, 255, 240))
        cv.put(x + 1, y, (120, 220, 210), 140)
    cv.save("dream_moss")


def wraith_ash():
    cv = Canvas()
    out = dark(ASH[0], 0.7)
    # a shallow pewter dish
    for y in range(24, 29):
        half = 13 - (y - 24) * 1.4
        for x in range(N):
            if abs(x + 0.5 - 16) <= half:
                k = 3 if y == 24 else 2 if y < 27 else 1
                cv.put(x, y, LEAD[k], outline=dark(LEAD[0], 0.7))
    # the heap of ash: a cone, shaded as a dome
    for y in range(13, 25):
        for x in range(N):
            h = (25 - y) / 12.0
            half = 11 * (1 - h) + 1
            dx = (x + 0.5 - 16) / half
            if abs(dx) <= 1:
                n = (dx * 0.8, -0.6, 0.5)
                cv.put(x, y, ASH[shade_index(n, ASH, 0.35, False, (x, y))], outline=out)
    rnd = random.Random(9)
    for _ in range(10):  # cinders still glowing pale blue
        x, y = rnd.randint(9, 23), rnd.randint(16, 24)
        if cv.px[y][x] is not None:
            cv.put(x, y, (170, 220, 240))
    cv.outline()
    # a wisp of the restless dead curling up
    for i in range(26):
        t = i / 25
        x = 16 + math.sin(t * 7) * 5 * t
        y = 13 - t * 12
        cv.put(int(x), int(y), (200, 230, 245), int(200 * (1 - t) + 40))
        cv.put(int(x) + 1, int(y), (150, 190, 220), int(110 * (1 - t)))
    cv.save("wraith_ash")


def shadow_silk():
    cv = Canvas()
    outw = dark(WOOD[0], 0.7)
    outs = dark(SILK[0], 0.6)
    # spool flanges
    for y0 in (5, 25):
        ellipsoid(cv, 16, y0 + 1, 10, 2.3, WOOD, outw, spec=False)
    # the thread wound around the barrel
    for y in range(7, 26):
        for x in range(N):
            dx = (x + 0.5 - 16) / 8.5
            if abs(dx) <= 1:
                n = (dx, 0.0, math.sqrt(1 - dx * dx))
                idx = shade_index(n, SILK, 0.25, True, (x, y))
                if (y + (x // 3)) % 3 == 0:
                    idx = max(0, idx - 1)  # the winding
                cv.put(x, y, SILK[idx], outline=outs)
    ellipsoid(cv, 16, 6, 10, 2.3, WOOD, outw, spec=False)
    cv.outline()
    # a loose end trailing off
    for i in range(14):
        cv.put(26 + i // 4, 18 + i, SILK[3], outline=outs)
    for (x, y) in ((11, 12), (19, 17), (13, 21)):
        cv.put(x, y, (200, 180, 255))
    cv.save("shadow_silk")


def phantom_eye():
    cv = Canvas()
    cv.glow(16, 16, 16, (80, 220, 200), 50)
    ellipsoid(cv, 16, 16, 12.5, 11, SCLERA, dark(SCLERA[0], 0.5))
    # veins
    rnd = random.Random(5)
    for _ in range(6):
        a = rnd.random() * math.tau
        x, y = 16 + math.cos(a) * 11, 16 + math.sin(a) * 10
        for i in range(6):
            x += (16 - x) * 0.12 + rnd.uniform(-0.8, 0.8)
            y += (16 - y) * 0.12 + rnd.uniform(-0.8, 0.8)
            cv.put(int(x), int(y), (170, 90, 90), 150)
    # iris and a slit pupil
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - 17, y + 0.5 - 16)
            if d <= 6.5:
                ring = 1.0 - d / 6.5
                k = int(ring * 3.5) + (1 if (int(math.atan2(y - 16, x - 17) * 6) % 2 == 0) else 0)
                cv.put(x, y, IRIS[max(0, min(4, k))])
            if abs(x + 0.5 - 17) < 1.2 - abs(y + 0.5 - 16) * 0.06 and abs(y + 0.5 - 16) < 5.5:
                cv.put(x, y, (8, 14, 16))
    cv.put(13, 12, (255, 255, 255))
    cv.put(14, 12, (230, 255, 250))
    cv.put(13, 13, (210, 240, 235))
    cv.outline()
    cv.save("phantom_eye")


def mirror_shard():
    cv = Canvas()
    out = (30, 36, 54)
    pts = [(9, 3), (24, 8), (27, 15), (19, 30), (6, 21), (5, 11)]

    def normal(x, y):
        # facets: split the shard into a lit upper-left plane and a darker lower-right one
        return (-0.4, -0.6, 0.7) if x + y < 30 else (0.5, 0.4, 0.75)
    polygon_fill(cv, pts, GLASS, out, normal)
    # reflected sky streaks
    for i in range(9):
        cv.put(9 + i, 8 + i, GLASS[4])
        cv.put(10 + i, 8 + i, GLASS[3])
    for i in range(5):
        cv.put(17 + i, 21 + i // 2, GLASS[4], 200)
    # a reflection that is not yours: a violet eye in the glass
    ellipsoid(cv, 15, 18, 3.2, 1.8, ramp("3a1a5a", "5c2c90", "8a50c8", "b88ae6", "e0ccff"), out, spec=False)
    cv.put(15, 18, (20, 10, 30))
    cv.outline()
    sparkle(cv, 22, 9, (255, 255, 255))
    cv.save("mirror_shard")


def crimson_spore():
    cv = Canvas()
    cv.glow(16, 16, 16, (255, 60, 70), 120)
    ellipsoid(cv, 16, 16, 8, 8, CRIMSON, dark(CRIMSON[0], 0.6), ambient=0.35)
    # a lighter, pulsing core showing through the membrane
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - 15, y + 0.5 - 15)
            if d < 3.5:
                cv.put(x, y, (255, 170, 150), int(200 * (1 - d / 3.5)))
    rnd = random.Random(11)
    for _ in range(8):  # spines
        a = rnd.random() * math.tau
        for r in (8.5, 9.5, 10.5):
            cv.put(int(16 + math.cos(a) * r), int(16 + math.sin(a) * r), CRIMSON[2 if r < 10 else 3], int(255 - (r - 8) * 70))
    cv.outline()
    for (x, y) in ((5, 7), (27, 9), (25, 26), (7, 25)):
        cv.put(x, y, (255, 120, 110))
    cv.save("crimson_spore")


# ---------------------------------------------------------------- formulas

def formula(name, wax=None):
    cv = Canvas()
    out = dark(PAPER[0], 0.6)
    rnd = random.Random(len(name))
    # a sheet of parchment, its top edge curling over
    for y in range(4, 29):
        for x in range(6, 26):
            wave = math.sin(y * 0.6) * 0.06
            k = 2 + (1 if x < 12 else 0) - (1 if x > 22 else 0)
            if (x * 7 + y * 13) % 17 == 0:
                k -= 1  # foxing
            cv.put(x, y, PAPER[max(0, min(4, k + (1 if wave > 0.04 else 0)))], outline=out)
    for x in range(6, 26):  # the rolled top edge
        cv.put(x, 3, PAPER[4], outline=out)
        cv.put(x, 4, PAPER[3], outline=out)
        cv.put(x, 5, PAPER[1], outline=out)
    for y in range(25, 29):  # dog-eared bottom right corner
        for x in range(26 - (y - 24), 26):
            cv.px[y][x] = None
    for i in range(4):
        cv.put(22 + i, 28 - i, PAPER[0], outline=out)
    cv.outline()
    # lines of faded script
    ink = (64, 46, 40)
    for row, length in ((8, 15), (11, 13), (14, 16), (17, 10), (20, 12)):
        x = 8
        while x < 8 + length:
            w = rnd.randint(1, 3)
            for i in range(w):
                yy = row + (1 if rnd.random() < 0.25 else 0)
                cv.put(x + i, yy, ink, 210)
            x += w + 1
    # a little circle diagram, as alchemists draw
    for a in range(0, 360, 30):
        cv.put(int(21 + math.cos(math.radians(a)) * 2.5), int(18 + math.sin(math.radians(a)) * 2.5), (120, 40, 40), 200)
    # the wax seal, with a ribbon tail
    pal = wax or WAX[name.split("_")[0]]
    ellipsoid(cv, 13, 25, 4.2, 3.8, pal, dark(pal[0], 0.6))
    for i in range(4):
        cv.put(11 - i // 2, 28 + i // 2, pal[1])
        cv.put(15 + i // 2, 28 + i // 2, pal[1])
    cv.put(13, 25, pal[0])
    cv.put(12, 24, pal[4])
    cv.save(name)


# ---------------------------------------------------------------- coins and rounds

def coin(name, pal, symbol):
    cv = Canvas()
    out = dark(pal[0], 0.6)
    # a coin seen at a slight tilt: the face, then the milled edge below it
    for y in range(N):
        for x in range(N):
            dx = (x + 0.5 - 16) / 12.5
            dy = (y + 0.5 - 17.5) / 10.5
            if dx * dx + dy * dy <= 1.0:
                cv.put(x, y, pal[1] if (x % 2) else pal[0], outline=out)  # edge
    for y in range(N):
        for x in range(N):
            dx = (x + 0.5 - 16) / 12.5
            dy = (y + 0.5 - 15.5) / 10.5
            d = dx * dx + dy * dy
            if d <= 1.0:
                rim = d > 0.72
                n = (dx * 0.5, dy * 0.5, 0.8) if not rim else (dx, dy, 0.4)
                idx = shade_index(n, pal, 0.35, True, (x, y))
                if rim:
                    idx = min(4, idx + 1)
                cv.put(x, y, pal[idx], outline=out)
    # embossed symbol: light on the upper-left edges, dark on the lower-right
    for (x, y) in symbol:
        cv.put(x, y, pal[4])
        cv.put(x + 1, y + 1, pal[0], 200)
    cv.outline()
    sparkle(cv, 10, 9, (255, 255, 255))
    cv.save(name)


def symbol_points(kind):
    pts = []
    if kind == "penny":       # a single bar and dot: one penny
        pts += [(15, y) for y in range(11, 20)] + [(16, y) for y in range(11, 20)]
    elif kind == "soli":      # a crescent moon
        for a in range(40, 330, 12):
            pts.append((int(16 + math.cos(math.radians(a)) * 5), int(15.5 + math.sin(math.radians(a)) * 5)))
            pts.append((int(16 + math.cos(math.radians(a)) * 4), int(15.5 + math.sin(math.radians(a)) * 4)))
    else:                     # a crown
        base = [(x, 19) for x in range(11, 22)] + [(x, 18) for x in range(11, 22)]
        spikes = [(11, 17), (11, 16), (11, 15), (13, 17), (14, 16), (16, 17), (16, 16), (16, 15), (16, 14),
                  (18, 16), (19, 17), (21, 17), (21, 16), (21, 15)]
        pts += base + spikes
    return pts


def round_icon(name, tip_pal):
    cv = Canvas()
    for (ox, oy, lean) in ((10, 9, 0.0), (21, 5, 0.0)):
        out = dark(BRASS[0], 0.6)
        # brass case: a vertical cylinder
        for y in range(oy + 8, oy + 22):
            for x in range(ox - 3, ox + 4):
                xx = x + lean * (y - oy)
                dx = (xx + 0.5 - ox) / 3.5
                if abs(dx) <= 1:
                    n = (dx, 0.0, math.sqrt(1 - dx * dx))
                    cv.put(int(round(xx)), y, BRASS[shade_index(n, BRASS, 0.3, True, (x, y))], outline=out)
        for x in range(ox - 4, ox + 5):  # the rim
            cv.put(x, oy + 22, BRASS[1], outline=out)
            cv.put(x, oy + 21, BRASS[2], outline=out)
        for x in range(ox - 3, ox + 4):  # the crimp where the bullet meets the case
            cv.put(x, oy + 8, BRASS[0], outline=out)
        # the bullet: a rounded nose
        outt = dark(tip_pal[0], 0.6)
        for y in range(oy, oy + 9):
            t = (y - oy) / 8.0
            half = 3.3 * math.sqrt(max(0.0, t)) + 0.4
            for x in range(ox - 4, ox + 5):
                xx = x + lean * (y - oy)
                dx = (xx + 0.5 - ox) / half
                if abs(dx) <= 1:
                    n = (dx, -0.7 * (1 - t), math.sqrt(max(0.05, 1 - dx * dx)))
                    cv.put(int(round(xx)), y, tip_pal[shade_index(n, tip_pal, 0.3, True, (x, y))], outline=outt)
    cv.outline()
    cv.save(name)


# ---------------------------------------------------------------- potions and the pendulum

def potion(name, liquid, shape, wax=None):
    cv = Canvas()
    glow = liquid[3]
    cv.glow(16, 20, 15, glow, 60)
    outg = dark(GLASS[0], 0.6)
    if shape == "round":      # Seer: a round flask
        body = lambda x, y: ((x + 0.5 - 16) / 10.5) ** 2 + ((y + 0.5 - 20) / 9.5) ** 2 <= 1
        neck = (13, 19, 4, 11)
        surface = 17
    elif shape == "tall":     # Clown: a tall shouldered bottle
        def body(x, y):
            if 12 <= y <= 29:
                half = 8.5 if y > 15 else 8.5 - (15 - y) * 1.6
                return abs(x + 0.5 - 16) <= half
            return False
        neck = (13, 19, 3, 12)
        surface = 16
    elif shape == "squat":    # a wide flask, low on the table
        body = lambda x, y: ((x + 0.5 - 16) / 12.0) ** 2 + ((y + 0.5 - 22.5) / 7.5) ** 2 <= 1
        neck = (13, 19, 7, 16)
        surface = 20
    elif shape == "vial":     # a slender vial with a rounded foot
        def body(x, y):
            if 9 <= y <= 25:
                return abs(x + 0.5 - 16) <= 5.0
            return ((x + 0.5 - 16) / 5.0) ** 2 + ((y + 0.5 - 25) / 4.5) ** 2 <= 1
        neck = (14, 18, 4, 9)
        surface = 13
    else:                     # Magician: a faceted vial
        def body(x, y):
            if 10 <= y <= 29:
                half = 7.5 - max(0, y - 25) * 1.2
                return abs(x + 0.5 - 16) <= half
            return False
        neck = (13, 19, 3, 10)
        surface = 14
    # glass body with the liquid inside
    for y in range(N):
        for x in range(N):
            if body(x, y):
                dx = (x + 0.5 - 16) / 10
                n = (dx, 0.1, math.sqrt(max(0.0, 1 - dx * dx)))
                if y >= surface:
                    idx = shade_index(n, liquid, 0.4, False, (x, y))
                    cv.put(x, y, liquid[idx], outline=outg)
                else:
                    cv.put(x, y, GLASS[shade_index(n, GLASS, 0.4, False, (x, y))], 140, outline=outg)
    # neck
    x0, x1, y0, y1 = neck
    for y in range(y0, y1):
        for x in range(x0, x1):
            k = 3 if x == x0 + 1 else 1 if x == x1 - 1 else 2
            cv.put(x, y, GLASS[k], 170, outline=outg)
    # cork and wax
    for y in range(y0 - 3, y0 + 1):
        for x in range(x0 + 1, x1 - 1):
            cv.put(x, y, WOOD[3 if x == x0 + 1 else 2], outline=dark(WOOD[0], 0.6))
    wax = wax or WAX["clown"]
    for x in range(x0, x1):
        cv.put(x, y0 + 1, wax[2], outline=dark(wax[0], 0.6))
        cv.put(x, y0 + 2, wax[1], outline=dark(wax[0], 0.6))
    cv.put(x1 - 2, y0 + 3, wax[1], outline=dark(wax[0], 0.6))
    cv.outline()
    # surface line, glints and floating motes
    for x in range(N):
        if cv.px[surface][x] is not None and body(x, surface):
            cv.put(x, surface, liquid[4], 200)
    for (gx, gy) in ((11, 21), (11, 22), (12, 20), (11, 23)):
        if body(gx, gy):
            cv.put(gx, gy, (255, 255, 255), 220)
    rnd = random.Random(len(name) * 7)
    for _ in range(5):
        x, y = rnd.randint(12, 20), rnd.randint(surface + 2, 27)
        if body(x, y):
            cv.put(x, y, liquid[4])
    cv.save(name)


def pendulum():
    cv = Canvas()
    cv.glow(19, 23, 12, (160, 200, 255), 80)
    out = dark(BRASS[0], 0.6)
    # chain links
    for i in range(6):
        x, y = 7 + i * 1.9, 3 + i * 2.0
        if i % 2 == 0:
            ellipsoid(cv, x, y, 1.6, 1.1, BRASS, out, spec=False)
        else:
            ellipsoid(cv, x, y, 0.9, 1.5, BRASS, out, spec=False)
    ellipsoid(cv, 5, 2, 2.2, 2.2, BRASS, out)  # the ring you hold
    ellipsoid(cv, 19, 15.5, 3.0, 1.8, BRASS, out)  # cap
    # crystal: two facets, pointed tip
    crystal = ramp("2a3a6a", "3e5c9c", "6a8ccc", "a2c2f0", "e8f4ff")
    left = [(14, 17), (19, 17), (19, 31)]
    right = [(19, 17), (24, 17), (19, 31)]
    polygon_fill(cv, left, crystal, dark(crystal[0], 0.6), lambda x, y: (-0.6, -0.4, 0.7))
    polygon_fill(cv, right, crystal, dark(crystal[0], 0.6), lambda x, y: (0.6, 0.2, 0.7))
    cv.outline()
    sparkle(cv, 17, 19, (255, 255, 255))
    cv.save("spirit_pendulum")


# ---------------------------------------------------------------- Sequence 9 ingredients of the other pathways

def ramp_from(hexstr):
    """A five-step ramp (dark to light) around one colour."""
    c = hexc(hexstr)
    mix = lambda k: tuple(int(v * k) for v in c)
    light = tuple(int(v + (255 - v) * 0.55) for v in c)
    return [mix(0.28), mix(0.5), mix(0.75), c, light]


def mound(cv, cx, top, bottom, half_width, pal, out):
    """A heap of powder, shaded as a dome."""
    for y in range(top, bottom + 1):
        for x in range(N):
            h = (bottom - y) / float(bottom - top)
            half = half_width * (1 - h) + 1
            dx = (x + 0.5 - cx) / half
            if abs(dx) <= 1:
                cv.put(x, y, pal[shade_index((dx * 0.8, -0.6, 0.5), pal, 0.35, False, (x, y))], outline=out)


def teardrop(cv, cx, cy, r, pal, out):
    """A drop: round below, pointed above."""
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            inside_round = dx * dx + dy * dy <= r * r
            inside_tip = -r * 2.2 <= dy <= 0 and abs(dx) <= r * (1 + dy / (r * 2.2))
            if inside_round or inside_tip:
                n = (dx / (r * 1.2), dy / (r * 2.0), 0.6)
                cv.put(x, y, pal[shade_index(n, pal, 0.35, True, (x, y))], outline=out)


def threshold_dust():
    pal = ramp("1c4a52", "2c7480", "48a6b0", "7ed6dc", "d0fbff")
    cv = Canvas()
    cv.glow(16, 14, 15, (120, 230, 240), 70)
    # a doorway of light standing in the dust
    for y in range(3, 18):
        for x in range(11, 22):
            if y >= 8 or (x + 0.5 - 16.5) ** 2 + (y + 0.5 - 8) ** 2 <= 30:
                edge = x in (11, 21) or (y < 8 and (x + 0.5 - 16.5) ** 2 + (y + 0.5 - 8) ** 2 > 18)
                cv.put(x, y, (230, 255, 255), 210 if edge else 90)
    mound(cv, 16, 17, 28, 13, pal, dark(pal[0], 0.6))
    rnd = random.Random(21)
    for _ in range(16):
        x, y = rnd.randint(5, 27), rnd.randint(18, 27)
        if cv.px[y][x] is not None and cv.px[y][x][3] >= 200:
            cv.put(x, y, pal[4])
    cv.outline()
    sparkle(cv, 7, 9, (230, 255, 255), big=True)
    sparkle(cv, 26, 12, (200, 245, 250))
    cv.save("threshold_dust")


def glimmer_mite():
    pal = ramp("2c2a3c", "4c4866", "7a74a0", "aaa4d0", "eceaff")
    out = dark(pal[0], 0.6)
    cv = Canvas()
    cv.glow(16, 16, 14, (200, 190, 255), 50)
    segs = [(24, 8, 3.6), (20.5, 11.5, 4.2), (17, 15, 4.6), (13.5, 18.5, 4.4), (10.3, 21.7, 3.8), (7.5, 24.5, 3.0), (5.3, 26.7, 2.2)]
    for i, (x, y, r) in enumerate(segs):  # legs first, so the body sits over them
        if 1 <= i <= 4:
            line(cv, x - 2, y + 2, x - 5, y + 6, pal[1], outline=out)
            line(cv, x + 2, y - 2, x + 6, y - 4, pal[1], outline=out)
    for (x, y, r) in reversed(segs):
        ellipsoid(cv, x, y, r, r * 0.85, pal, out)
        # a dark seam where this plate meets the one in front of it
        for k in range(-3, 4):
            px, py = x + 0.7 * r + k * 0.7, y - 0.7 * r + k * 0.7
            if 0 <= int(py) < N and 0 <= int(px) < N and cv.px[int(py)][int(px)] is not None:
                cv.put(int(px), int(py), pal[0])
    line(cv, 26, 6, 29, 2, pal[2], outline=out)
    line(cv, 27, 7, 31, 6, pal[2], outline=out)
    cv.outline()
    sparkle(cv, 22, 7, (255, 255, 255))
    sparkle(cv, 15, 13, (255, 255, 255))
    cv.save("glimmer_mite")


def unblinking_eye():
    cv = Canvas()
    cv.glow(16, 16, 16, (255, 190, 80), 50)
    flesh = ramp("3a4a3e", "5a7060", "86a08a", "b2c8b0", "dce8d6")
    # the spines a guardian's eye grows round it
    for a in range(0, 360, 45):
        r0, r1 = 10.5, 14.5
        x0, y0 = 16 + math.cos(math.radians(a)) * r0, 16 + math.sin(math.radians(a)) * r0
        x1, y1 = 16 + math.cos(math.radians(a)) * r1, 16 + math.sin(math.radians(a)) * r1
        line(cv, x0, y0, x1, y1, (226, 150, 70), outline=(90, 50, 20))
    ellipsoid(cv, 16, 16, 11.5, 11, flesh, dark(flesh[0], 0.5))
    iris = ramp("4a2a0a", "7a4a14", "b07a20", "e0b040", "fff0a0")
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d <= 7:
                k = int((1.0 - d / 7) * 3.6) + (1 if int(math.atan2(y - 16, x - 16) * 5) % 2 == 0 else 0)
                cv.put(x, y, iris[max(0, min(4, k))])
            if d <= 2.6:
                cv.put(x, y, (12, 8, 6))
    cv.put(13, 12, (255, 255, 255))
    cv.put(14, 12, (255, 250, 230))
    cv.outline()
    cv.save("unblinking_eye")


def petal(name, pal, glow, seed):
    cv = Canvas()
    cv.glow(16, 16, 15, glow, 70)
    out = dark(pal[0], 0.6)
    rnd = random.Random(seed)
    # two petals: a big one and a smaller one behind it
    for (cx, cy, length, width, angle) in ((11, 21, 9, 4.5, -0.9), (17, 18, 12, 6.0, -0.7)):
        ca, sa = math.cos(angle), math.sin(angle)
        for y in range(N):
            for x in range(N):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                u = dx * ca + dy * sa          # along the petal
                v = -dx * sa + dy * ca         # across it
                if 0 <= u <= length:
                    half = width * math.sin(math.pi * (u / length) ** 0.8)
                    if abs(v) <= half:
                        n = (-0.3 + v / (half + 0.5) * 0.5, -0.5, 0.75)
                        k = shade_index(n, pal, 0.4, False, (x, y))
                        if abs(v) < 0.6 and u > 1:
                            k = max(0, k - 1)   # the vein down the middle
                        cv.put(x, y, pal[k], outline=out)
    cv.outline()
    for _ in range(3):
        sparkle(cv, rnd.randint(5, 27), rnd.randint(3, 12), pal[4])
    cv.save(name)


def storm_pearl():
    pal = ramp("1a2a40", "2e4a6c", "50749c", "88aed0", "e0f0ff")
    cv = Canvas()
    cv.glow(16, 17, 15, (140, 190, 255), 70)
    ellipsoid(cv, 16, 17, 9, 9, pal, dark(pal[0], 0.6), ambient=0.3)
    # a lightning thread caught inside
    bolt = [(19, 10), (15, 16), (18, 17), (13, 24)]
    for (a, b) in zip(bolt, bolt[1:]):
        line(cv, a[0], a[1], b[0], b[1], (255, 250, 200), 230)
    cv.outline()
    sparkle(cv, 12, 12, (255, 255, 255), big=True)
    sparkle(cv, 26, 6, (220, 235, 255))
    cv.save("storm_pearl")


def luminous_ink():
    cv = Canvas()
    cv.glow(15, 22, 13, (80, 255, 220), 80)
    jar = ramp("101820", "1c2a36", "2c4252", "486478", "7a98aa")
    out = dark(jar[0], 0.5)
    ink = ramp("0a4a40", "10786a", "20b09a", "60e8cc", "c8fff2")
    for y in range(15, 29):
        for x in range(N):
            dx = (x + 0.5 - 15) / 8.5
            if abs(dx) <= 1 - max(0, y - 26) * 0.1:
                n = (dx, 0.1, math.sqrt(max(0.0, 1 - dx * dx)))
                if y >= 19:
                    cv.put(x, y, ink[shade_index(n, ink, 0.45, False, (x, y))], outline=out)
                else:
                    cv.put(x, y, jar[shade_index(n, jar, 0.4, True, (x, y))], outline=out)
    for x in range(11, 20):  # the rim
        cv.put(x, 14, jar[3], outline=out)
    # a quill standing in it
    vane = ramp("8a8a90", "b0b0b8", "d4d4dc", "eeeef4", "ffffff")
    line(cv, 16, 17, 27, 2, (60, 50, 40), outline=(30, 24, 20))
    for i in range(12):
        t = i / 11
        x, y = 18 + t * 9, 14 - t * 12
        w = 2.5 * math.sin(math.pi * t)
        for k in range(int(w) + 1):
            cv.put(int(x - k), int(y - k * 0.3), vane[2 + (k == 0)], outline=dark(vane[0], 0.6))
            cv.put(int(x + k), int(y + k * 0.3), vane[3], outline=dark(vane[0], 0.6))
    cv.outline()
    for (x, y) in ((12, 21), (17, 24)):
        cv.put(x, y, ink[4])
    cv.save("luminous_ink")


def whisperwisp():
    pal = ramp("2a0e1c", "4e1a34", "803052", "b8607e", "f0c0d4")
    cv = Canvas()
    cv.glow(15, 17, 15, (220, 110, 160), 80)
    # a curling tail, thinning as it goes
    for i in range(40):
        t = i / 39
        x = 15 + math.sin(t * 6.5) * 6 * t + t * 8
        y = 20 - t * 18
        r = 3.6 * (1 - t) + 0.6
        ellipsoid(cv, x, y, r, r, pal, dark(pal[0], 0.6), spec=False, ambient=0.5)
    ellipsoid(cv, 14, 21, 6.5, 6.5, pal, dark(pal[0], 0.6), ambient=0.45)
    # a mouth that keeps murmuring
    for (x, y) in ((11, 20), (16, 20), (13, 23), (14, 23)):
        cv.put(x, y, dark(pal[0], 0.6))
    cv.outline()
    sparkle(cv, 6, 8, (255, 210, 230))
    sparkle(cv, 26, 24, (255, 210, 230))
    cv.save("whisperwisp")


def midnight_dew():
    pal = ramp("0e1030", "1c2260", "343c9c", "6672d8", "c4ccff")
    cv = Canvas()
    cv.glow(16, 18, 15, (110, 120, 255), 70)
    out = dark(pal[0], 0.6)
    teardrop(cv, 11, 22, 5.0, pal, out)
    teardrop(cv, 22, 19, 4.0, pal, out)
    teardrop(cv, 18, 9, 2.8, pal, out)
    cv.outline()
    for (x, y) in ((9, 20), (21, 17), (17, 8)):
        cv.put(x, y, (255, 255, 255))
    sparkle(cv, 6, 7, (220, 225, 255), big=True)
    sparkle(cv, 27, 9, (200, 205, 255))
    cv.save("midnight_dew")


def grave_frost():
    bone = ramp("6a6458", "948c7c", "bcb4a2", "dcd6c6", "f6f2ea")
    ice = ramp("2a4a5a", "4a7c90", "7ab4c8", "b4e2ee", "f0ffff")
    cv = Canvas()
    cv.glow(16, 16, 15, (170, 230, 255), 60)
    outb = dark(bone[0], 0.6)
    # a bone: a shaft with knobbed ends, lying across
    line(cv, 8, 24, 24, 8, bone[2], outline=outb, width=3)
    for (x, y) in ((6, 24), (8, 26), (24, 6), (26, 8)):
        ellipsoid(cv, x, y, 2.6, 2.6, bone, outb, spec=False)
    # rime crystals growing on it
    outi = dark(ice[0], 0.6)
    for (cx, cy, h) in ((13, 17, 8), (19, 13, 6), (10, 21, 5), (22, 11, 4)):
        pts = [(cx - 1.6, cy), (cx, cy - h), (cx + 1.6, cy)]
        polygon_fill(cv, pts, ice, outi, lambda x, y: (-0.5, -0.5, 0.7))
    cv.outline()
    sparkle(cv, 13, 9, (255, 255, 255), big=True)
    sparkle(cv, 25, 18, (230, 250, 255))
    cv.save("grave_frost")


def champion_sinew():
    pal = ramp("3a1010", "6a2018", "984030", "c87050", "f0b090")
    cv = Canvas()
    out = dark(pal[0], 0.6)
    # a thick twisted cord in a loose S, its strands spiralling round it
    pts = []
    for i in range(120):
        t = i / 119
        pts.append((5 + t * 22, 16 + math.sin(t * math.pi * 1.6 + 0.3) * 8))
    for i, (x, y) in enumerate(pts):
        ellipsoid(cv, x, y, 3.0, 3.0, pal, out, spec=False, ambient=0.4)
    for i, (x, y) in enumerate(pts):  # the twist: dark diagonal grooves every few pixels
        if i % 9 == 0 and 0 < i < 118:
            dx, dy = pts[i + 1][0] - x, pts[i + 1][1] - y
            l = math.hypot(dx, dy) or 1
            nx, ny = -dy / l, dx / l
            for k in (-2, -1, 0, 1, 2):
                cv.put(int(round(x + nx * k + dx / l * k * 0.6)), int(round(y + ny * k + dy / l * k * 0.6)), pal[1])
    cv.outline()
    for i in (20, 60, 100):  # glints along the top of the cord
        cv.put(int(pts[i][0]), int(pts[i][1] - 2), pal[4])
    # frayed ends
    for (x, y) in ((3, 12), (2, 14), (3, 16), (29, 21), (30, 19), (29, 23)):
        cv.put(x, y, pal[3], outline=out)
    cv.save("champion_sinew")


def widow_venom():
    venom = ramp("1a2a0a", "2e5a14", "4c8c20", "80c840", "d8ff9a")
    potion("widow_venom", venom, "vial", ramp("1a0a1e", "34143c", "54205e", "7c3a8a", "b070c0"))


def felons_blood():
    pal = ramp("2a0406", "500a0e", "86141a", "c02a2a", "ff8a80")
    cv = Canvas()
    cv.glow(16, 20, 14, (220, 40, 40), 70)
    teardrop(cv, 16, 21, 7.5, pal, dark(pal[0], 0.6))
    cv.outline()
    cv.put(13, 18, (255, 220, 210))
    cv.put(13, 19, (255, 180, 170))
    for (x, y) in ((7, 29), (25, 28), (27, 29)):
        cv.put(x, y, pal[2])
    cv.save("felons_blood")


def quarry_heart():
    pal = ramp("2a0608", "5a1016", "901e24", "c8403c", "f89a88")
    cv = Canvas()
    cv.glow(16, 17, 14, (255, 80, 60), 50)
    out = dark(pal[0], 0.6)
    ellipsoid(cv, 12, 13, 6, 6, pal, out, ambient=0.35)
    ellipsoid(cv, 20, 13, 6, 6, pal, out, ambient=0.35)
    pts = [(6.3, 15), (25.7, 15), (16, 28)]
    polygon_fill(cv, pts, pal, out, lambda x, y: ((x - 16) / 14.0, 0.3, 0.8))
    # vessels on top
    for (x0, y0, x1, y1) in ((14, 8, 13, 3), (18, 8, 20, 3)):
        line(cv, x0, y0, x1, y1, pal[1], outline=out, width=2)
    cv.outline()
    cv.put(10, 10, (255, 210, 200))
    cv.put(11, 10, (255, 180, 170))
    cv.save("quarry_heart")


def starglass_splinter():
    pal = ramp("221040", "3e2470", "6644a8", "a07ad8", "e8dcff")
    cv = Canvas()
    cv.glow(16, 16, 16, (180, 140, 255), 70)
    out = dark(pal[0], 0.6)
    shards = [([(10, 28), (13, 6), (18, 4), (19, 28)], (-0.5, -0.4, 0.75)),
              ([(17, 28), (23, 12), (26, 14), (24, 28)], (0.5, -0.2, 0.8)),
              ([(6, 28), (5, 18), (9, 16), (11, 28)], (-0.6, 0.2, 0.75))]
    for pts, n in shards:
        polygon_fill(cv, pts, pal, out, lambda x, y, n=n: n)
    for i in range(18):  # the bright edge of the main facet
        cv.put(15, 7 + i, pal[4], 200)
    cv.outline()
    sparkle(cv, 17, 8, (255, 255, 255), big=True)
    sparkle(cv, 27, 6, (230, 220, 255))
    sparkle(cv, 6, 10, (230, 220, 255))
    cv.save("starglass_splinter")


def thinking_copper():
    pal = ramp("4a2010", "7a3a1c", "b05c2c", "d88a50", "ffc89a")
    cv = Canvas()
    out = dark(pal[0], 0.6)
    for (x, y, rx, ry) in ((15, 19, 9, 7), (10, 21, 5, 4), (21, 17, 5, 5), (16, 14, 5, 4)):
        ellipsoid(cv, x, y, rx, ry, pal, out)
    rnd = random.Random(31)
    for _ in range(7):  # verdigris spots
        x, y = rnd.randint(8, 24), rnd.randint(13, 25)
        if cv.px[y][x] is not None:
            cv.put(x, y, (90, 180, 150))
    cv.outline()
    # a strange current crackling off it
    for path in (((22, 10), (25, 7), (24, 5), (28, 2)), ((8, 14), (5, 11), (7, 9), (3, 6)), ((25, 22), (29, 23), (28, 26))):
        for (a, b) in zip(path, path[1:]):
            line(cv, a[0], a[1], b[0], b[1], (140, 220, 255), 230)
    sparkle(cv, 28, 2, (220, 245, 255))
    cv.save("thinking_copper")


def fortune_clover():
    leaf = ramp("143a14", "1e5a1e", "2e862c", "52b844", "a8ec88")
    cv = Canvas()
    cv.glow(16, 14, 14, (180, 255, 120), 50)
    out = dark(leaf[0], 0.6)
    line(cv, 16, 16, 20, 30, leaf[1], outline=out, width=2)
    for a in (0, 90, 180, 270):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        # a heart-shaped leaf: two lobes out at the edge, narrowing to a point at the middle
        for y in range(N):
            for x in range(N):
                dx, dy = x + 0.5 - 16, y + 0.5 - 14
                u = dx * ca + dy * sa
                v = -dx * sa + dy * ca
                if u < 0.8:
                    continue
                lobe = min(math.hypot(u - 7.0, v - 2.6), math.hypot(u - 7.0, v + 2.6)) <= 3.4
                wedge = u <= 7.5 and abs(v) <= (u - 0.8) * 0.75
                if lobe or wedge:
                    n = (-0.3 + v * 0.08, -0.4 + (u - 6) * 0.05, 0.8)
                    k = shade_index(n, leaf, 0.4, False, (x, y))
                    if abs(v) < 0.6:
                        k = max(0, k - 1)  # the crease down each leaf
                    cv.put(x, y, leaf[k], outline=out)
    cv.outline()
    for a in (0, 90, 180, 270):  # pale chevrons on the leaves
        cv.put(int(16 + math.cos(math.radians(a)) * 6), int(14 + math.sin(math.radians(a)) * 6), leaf[4])
    sparkle(cv, 27, 4, (255, 240, 140), big=True)
    sparkle(cv, 5, 25, (255, 240, 140))
    cv.save("fortune_clover")


def living_seed():
    husk = ramp("3a2410", "5c3a1a", "86582a", "b08046", "dcb47a")
    leaf = ramp("143a14", "1e5a1e", "2e862c", "52b844", "a8ec88")
    cv = Canvas()
    cv.glow(16, 18, 14, (160, 255, 120), 45)
    ellipsoid(cv, 15, 22, 7, 5.5, husk, dark(husk[0], 0.6))
    out = dark(leaf[0], 0.6)
    line(cv, 16, 18, 17, 9, leaf[2], outline=out, width=2)
    for (cx, cy, rx, ry) in ((12, 9, 4.5, 2.5), (21, 7, 4.5, 2.5)):
        ellipsoid(cv, cx, cy, rx, ry, leaf, out, spec=False)
    cv.outline()
    for (x, y) in ((12, 20), (13, 19)):
        cv.put(x, y, husk[4])
    sparkle(cv, 25, 15, (220, 255, 200))
    cv.save("living_seed")


def rusted_shackle():
    rust = ramp("2a1408", "4e2810", "7a4018", "a86a3a", "d8a070")
    cv = Canvas()
    out = dark(rust[0], 0.5)
    # the cuff: a thick ring seen at an angle
    for y in range(N):
        for x in range(N):
            dx, dy = (x + 0.5 - 13) / 9.5, (y + 0.5 - 17) / 8.0
            d = math.sqrt(dx * dx + dy * dy)
            if 0.62 <= d <= 1.0:
                tube = (d - 0.81) / 0.19
                n = (dx * 0.6, dy * 0.6 + tube * 0.3, 0.7)
                cv.put(x, y, rust[shade_index(n, rust, 0.35, True, (x, y))], outline=out)
    # a few chain links hanging off it
    for i, (cx, cy) in enumerate(((22, 18), (25, 22), (27, 27))):
        rx, ry = (2.2, 1.4) if i % 2 == 0 else (1.4, 2.2)
        for y in range(N):
            for x in range(N):
                d = math.hypot((x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry)
                if 0.45 <= d <= 1.15:
                    cv.put(x, y, rust[2 if d < 0.8 else 3], outline=out)
    cv.outline()
    rnd = random.Random(41)
    for _ in range(10):
        x, y = rnd.randint(3, 28), rnd.randint(8, 28)
        if cv.px[y][x] is not None and cv.px[y][x][3] >= 200:
            cv.put(x, y, (150, 70, 30))
    cv.save("rusted_shackle")


def oathbound_wax():
    wax = ramp("0c0a10", "1e1a26", "342c40", "52466a", "8a7aa8")
    gold = ramp("5a3c10", "8a6018", "c08e28", "e8bc48", "fff0a0")
    cv = Canvas()
    out = (6, 4, 8)
    # a blob of black sealing wax with a ragged edge
    rnd = random.Random(51)
    radius = [10.5 + rnd.uniform(-1.2, 1.2) for _ in range(16)]
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            a = (math.atan2(dy, dx) + math.pi) / math.tau * 16
            r = radius[int(a) % 16] * (1 - (a % 1)) + radius[(int(a) + 1) % 16] * (a % 1)
            d = math.hypot(dx, dy)
            if d <= r:
                n = (dx / r * 0.7, dy / r * 0.7, 0.7)
                cv.put(x, y, wax[shade_index(n, wax, 0.3, True, (x, y))], outline=out)
    # the pressed seal: a ring and a crown in tarnished gold
    for a in range(0, 360, 10):
        cv.put(int(16 + math.cos(math.radians(a)) * 6.5), int(16 + math.sin(math.radians(a)) * 6.5), gold[2])
    crown = [(12, 18), (12, 13), (14, 15), (16, 12), (18, 15), (20, 13), (20, 18)]
    polygon_fill(cv, crown, gold, dark(gold[0], 0.5), lambda x, y: (-0.4, -0.5, 0.7))
    cv.outline()
    cv.put(16, 12, gold[4])
    cv.save("oathbound_wax")


def trial_wind():
    pal = ramp("2a4a5a", "4a7a8e", "7ab0c4", "b8e2ee", "f4ffff")
    cv = Canvas()
    cv.glow(16, 16, 14, (170, 230, 255), 45)
    out = dark(pal[0], 0.6)
    # three thin gusts winding into a spiral, each fading as it leaves the eye
    for k in range(3):
        for i in range(90):
            t = i / 89
            a = t * math.tau * 0.9 + k * math.tau / 3
            r = 2.5 + t * 11
            x = 16 + math.cos(a) * r
            y = 16 + math.sin(a) * r * 0.8
            cv.put(int(x), int(y), pal[3 if t < 0.6 else 2], outline=out)
            if t < 0.7:
                cv.put(int(x + 0.6), int(y + 0.6), pal[4 if t < 0.3 else 3], outline=out)
    ellipsoid(cv, 16, 16, 2.6, 2.6, pal, out)
    cv.outline()
    sparkle(cv, 16, 16, (255, 255, 255))
    sparkle(cv, 27, 5, (230, 250, 255))
    cv.save("trial_wind")


PATHWAY_COLOURS = {
    "apprentice": "6FE0E8", "marauder": "A59BC2", "spectator": "E58FD0", "bard": "FFD24A", "sailor": "2F7FC8",
    "reader": "EDE8D6", "secrets_suppliant": "A2445E", "sleepless": "5A5FC8", "corpse_collector": "B4C7C2",
    "warrior": "D98E3F", "assassin": "C44FA0", "hunter": "E5532E", "mystery_pryer": "9468D6", "savant": "4CB8A0",
    "monster": "9BD64C", "planter": "4FA846", "apothecary": "E07A9A", "criminal": "B3262E", "prisoner": "A86A4A",
    "lawyer": "B8A26A", "arbiter": "5FB0E8",
}
SHAPES = ["round", "tall", "facet", "squat", "vial"]


def sequence_nine():
    threshold_dust()
    glimmer_mite()
    unblinking_eye()
    petal("noonbloom_petal", ramp("6a4a08", "a07410", "d8a820", "f8d050", "fff4b0"), (255, 220, 90), 61)
    petal("moonpetal", ramp("4a3440", "7a5a6a", "b08ca0", "dcc0cc", "fff4f8"), (255, 190, 220), 62)
    storm_pearl()
    luminous_ink()
    whisperwisp()
    midnight_dew()
    grave_frost()
    champion_sinew()
    widow_venom()
    felons_blood()
    quarry_heart()
    starglass_splinter()
    thinking_copper()
    fortune_clover()
    living_seed()
    rusted_shackle()
    oathbound_wax()
    trial_wind()
    for i, (pathway, colour) in enumerate(PATHWAY_COLOURS.items()):
        pal = ramp_from(colour)
        formula(pathway + "_formula", pal)
        potion(pathway + "_potion", pal, SHAPES[i % len(SHAPES)], pal)


# ---------------------------------------------------------------- Sequence 8 ingredients

def curve(cv, pts_fn, steps, radius_fn, pal, out, spec=False, ambient=0.4):
    """A tube along a curve: pts_fn(t) gives the centre, radius_fn(t) the thickness."""
    for i in range(steps):
        t = i / (steps - 1)
        x, y = pts_fn(t)
        r = radius_fn(t)
        ellipsoid(cv, x, y, r, r, pal, out, spec=spec, ambient=ambient)


def trickster_ember():
    coal = ramp("120e0c", "241c18", "3a2e28", "54443a", "76645a")
    fire = ramp("6a1a04", "b04008", "e87818", "ffb840", "fff0b0")
    cv = Canvas()
    cv.glow(16, 18, 15, (90, 220, 230), 70)
    out = dark(coal[0], 0.6)
    for (x, y, rx, ry) in ((16, 22, 9, 6), (11, 20, 5, 4), (21, 19, 5, 4.5)):
        ellipsoid(cv, x, y, rx, ry, coal, out, spec=False)
    # glowing cracks
    for path in (((9, 22), (13, 20), (16, 23), (21, 20), (24, 22)), ((14, 26), (17, 24), (19, 26))):
        for (a, b) in zip(path, path[1:]):
            line(cv, a[0], a[1], b[0], b[1], fire[3], 240)
    # a flame that is not quite the colour a flame should be
    teal = ramp("0a4048", "147078", "28a8b0", "70e0e8", "e0ffff")
    teardrop(cv, 16, 13, 3.6, teal, dark(teal[0], 0.6))
    teardrop(cv, 16, 14, 2.0, fire, dark(fire[0], 0.6))
    cv.outline()
    sparkle(cv, 8, 9, (200, 255, 255))
    sparkle(cv, 25, 7, (255, 220, 150), big=True)
    cv.save("trickster_ember")


def gilded_tongue():
    gold = GOLDR
    cv = Canvas()
    cv.glow(16, 16, 14, (255, 220, 120), 50)
    out = dark(gold[0], 0.55)
    # a long tongue curling from root to tip
    curve(cv, lambda t: (8 + t * 15, 24 - t * 10 - math.sin(t * math.pi) * 4), 40,
          lambda t: 3.2 + t * 1.6, gold, out, spec=True, ambient=0.35)
    for i in range(18):  # the groove down its middle
        t = 0.1 + i / 17 * 0.8
        cv.put(int(8 + t * 15), int(24 - t * 10 - math.sin(t * math.pi) * 4), gold[1])
    cv.outline()
    sparkle(cv, 20, 9, (255, 255, 230), big=True)
    sparkle(cv, 6, 14, (255, 240, 190))
    cv.save("gilded_tongue")


def echoing_tear():
    pal = ramp("3a4a5a", "6a8094", "a2b8c8", "d4e4ee", "ffffff")
    cv = Canvas()
    cv.glow(16, 18, 15, (200, 230, 255), 60)
    # rings of the echo, spreading
    for r, a in ((13.5, 90), (11, 130), (8.5, 170)):
        for k in range(0, 360, 6):
            cv.put(int(16 + math.cos(math.radians(k)) * r), int(20 + math.sin(math.radians(k)) * r * 0.45), pal[3], a)
    teardrop(cv, 16, 18, 5.5, pal, dark(pal[0], 0.6))
    cv.outline()
    cv.put(14, 16, (255, 255, 255))
    cv.put(14, 17, (240, 250, 255))
    sparkle(cv, 26, 8, (230, 245, 255))
    cv.save("echoing_tear")


def flower(name, pal, centre, glow, petals=5, seed=1):
    cv = Canvas()
    cv.glow(16, 15, 15, glow, 60)
    out = dark(pal[0], 0.6)
    leaf = ramp("143a14", "1e5a1e", "2e862c", "52b844", "a8ec88")
    line(cv, 16, 18, 18, 30, leaf[2], outline=dark(leaf[0], 0.6), width=2)
    ellipsoid(cv, 21, 25, 4, 2, leaf, dark(leaf[0], 0.6), spec=False)
    for k in range(petals):
        a = k / petals * math.tau - math.pi / 2
        ellipsoid(cv, 16 + math.cos(a) * 5.5, 14 + math.sin(a) * 5.5, 4.2, 4.2, pal, out, spec=False, ambient=0.45)
    ellipsoid(cv, 16, 14, 3, 3, centre, dark(centre[0], 0.6))
    cv.outline()
    rnd = random.Random(seed)
    for _ in range(2):
        sparkle(cv, rnd.randint(4, 28), rnd.randint(2, 10), pal[4])
    cv.save(name)


def dawn_bloom():
    flower("dawn_bloom", ramp("6a2010", "b04a24", "e8804a", "ffb888", "fff0e0"),
           ramp("6a4a08", "a07410", "d8a820", "f8d050", "fff4b0"), (255, 170, 110), 6, 71)


def healing_blossom():
    flower("healing_blossom", ramp("6a2a4a", "a0507a", "d080a8", "f0b4d0", "fff0f8"),
           ramp("1e5a1e", "2e862c", "52b844", "8ad870", "d0ffb8"), (150, 255, 170), 5, 72)


def rage_spine():
    pal = ramp("3a0a0a", "701810", "b03018", "e86030", "ffb080")
    cv = Canvas()
    cv.glow(16, 20, 14, (255, 90, 40), 60)
    out = dark(pal[0], 0.6)
    # three barbed spines fanned from a knot
    for angle, length in ((-1.9, 16), (-1.35, 20), (-0.85, 15)):
        tip = (16 + math.cos(angle) * length, 27 + math.sin(angle) * length)
        pts = [(16 - 2.2 * math.sin(angle), 27 + 2.2 * math.cos(angle)), tip, (16 + 2.2 * math.sin(angle), 27 - 2.2 * math.cos(angle))]
        polygon_fill(cv, pts, pal, out, lambda x, y, a=angle: (math.cos(a + 1.6) * 0.5, -0.5, 0.7))
    ellipsoid(cv, 16, 27, 3.5, 2.6, pal, out)
    cv.outline()
    sparkle(cv, 10, 6, (255, 200, 160))
    sparkle(cv, 24, 4, (255, 220, 190), big=True)
    cv.save("rage_spine")


def reasoning_lens():
    brass = BRASS
    cv = Canvas()
    out = dark(brass[0], 0.6)
    line(cv, 20, 20, 28, 29, WOOD[2], outline=dark(WOOD[0], 0.6), width=3)
    for y in range(N):
        for x in range(N):
            d = math.hypot(x + 0.5 - 13, y + 0.5 - 13)
            if d <= 9.5:
                if d >= 7.6:
                    n = ((x - 13) / 9.5 * 0.7, (y - 13) / 9.5 * 0.7, 0.7)
                    cv.put(x, y, brass[shade_index(n, brass, 0.35, True, (x, y))], outline=out)
                else:
                    cv.put(x, y, GLASS[3 if (x - y) in (-6, -5, -4) else 2], 150, outline=out)
    cv.outline()
    # a tiny diagram seen through the glass
    for (a, b) in (((10, 15), (13, 10)), ((13, 10), (16, 15)), ((10, 15), (16, 15))):
        line(cv, a[0], a[1], b[0], b[1], (60, 40, 30), 200)
    sparkle(cv, 9, 8, (255, 255, 255))
    cv.save("reasoning_lens")


def listening_shell():
    pal = ramp("0a2a30", "124850", "1e7078", "48a8ac", "b8f0f0")
    inner = ramp("4a2a3a", "7a4a5e", "b07a8c", "e0b0bc", "fff0f4")
    cv = Canvas()
    cv.glow(16, 17, 15, (60, 200, 210), 60)
    out = dark(pal[0], 0.6)
    # the spire: whorls shrinking up toward the top left, a dark seam between each
    whorls = [(19, 19, 8.5), (13.5, 13.5, 6.0), (9.5, 9.5, 4.2), (6.8, 6.8, 2.8), (5.0, 5.0, 1.8)]
    for (x, y, r) in reversed(whorls):
        ellipsoid(cv, x, y, r, r * 0.9, pal, out, ambient=0.4)
    for (x, y, r) in whorls[1:]:
        for k in range(-int(r), int(r) + 1):
            px, py = x + r * 0.62 + k * 0.7, y + r * 0.62 - k * 0.7
            if 0 <= int(py) < N and 0 <= int(px) < N and cv.px[int(py)][int(px)] is not None:
                cv.put(int(px), int(py), pal[0])
    # the mouth you put to your ear
    ellipsoid(cv, 20, 22, 4.2, 5.2, inner, dark(inner[0], 0.6), spec=False, ambient=0.5)
    ellipsoid(cv, 21, 23, 2.0, 3.0, ramp("1a0c14", "1a0c14", "2a1420", "3a1e2c", "4a2838"), None, spec=False)
    cv.outline()
    sparkle(cv, 26, 6, (190, 255, 255), big=True)
    sparkle(cv, 5, 26, (150, 240, 240))
    cv.save("listening_shell")


def feather(name, vane, shaft, glow, cut=False, sparkles=((25, 5), (6, 20))):
    cv = Canvas()
    cv.glow(16, 16, 15, glow, 60)
    out = dark(vane[0], 0.6)
    length = 16 if cut else 22
    for i in range(length):
        t = i / 21
        x, y = 7 + t * 18, 27 - t * 22
        w = 4.2 * math.sin(math.pi * min(1.0, t * 1.05 + 0.05))
        for k in range(1, int(w) + 1):
            cv.put(int(x - k * 0.8), int(y - k * 0.6), vane[2 if k > 1 else 3], outline=out)
            cv.put(int(x + k * 0.8), int(y + k * 0.6), vane[3 if k > 1 else 4], outline=out)
    if cut:  # a straight, shorn edge
        t = (length - 1) / 21
        x, y = 7 + t * 18, 27 - t * 22
        line(cv, x - 3.5, y - 2.6, x + 3.5, y + 2.6, vane[1], outline=out)
    line(cv, 5, 30, 7 + (length - 1) / 21 * 18, 27 - (length - 1) / 21 * 22, shaft, outline=out)
    cv.outline()
    for (x, y) in sparkles:
        sparkle(cv, x, y, vane[4], big=(x > 20))
    cv.save(name)


def nocturne_quill():
    feather("nocturne_quill", ramp("0c0e2a", "1a1e50", "2e347e", "5058b8", "a8b0ff"), (30, 26, 40), (90, 100, 230))


def shorn_feather():
    feather("shorn_feather", ramp("3a4450", "68788a", "a0b0c2", "d4dee8", "ffffff"), (90, 96, 110), (190, 220, 255),
            cut=True, sparkles=((24, 4), (7, 14)))


def restless_earth():
    pal = ramp("1a120c", "2e2018", "48342a", "64503e", "8a7660")
    soul = (110, 230, 240)
    cv = Canvas()
    cv.glow(16, 12, 14, soul, 60)
    mound(cv, 16, 16, 29, 13, pal, dark(pal[0], 0.6))
    # a faint face pressed into the soil, and a wisp leaving it
    for (x, y) in ((12, 22), (19, 22), (14, 25), (15, 25), (16, 25), (17, 25)):
        cv.put(x, y, pal[0])
    for i in range(24):
        t = i / 23
        x = 16 + math.sin(t * 7) * 3 * t
        y = 16 - t * 13
        cv.put(int(x), int(y), soul, int(220 * (1 - t) + 30))
    cv.outline()
    sparkle(cv, 21, 4, (200, 250, 255))
    cv.save("restless_earth")


def brawlers_knuckle():
    pal = ramp("3a2a10", "6a4c1c", "9c7430", "c8a050", "f0d898")
    cv = Canvas()
    out = dark(pal[0], 0.55)
    # four rings in a row, and the grip under them
    for i in range(4):
        cx = 7.5 + i * 5.6
        for y in range(N):
            for x in range(N):
                d = math.hypot((x + 0.5 - cx) / 3.2, (y + 0.5 - 13) / 3.6)
                if 0.5 <= d <= 1.0:
                    n = ((x - cx) / 4, (y - 13) / 4, 0.7)
                    cv.put(x, y, pal[shade_index(n, pal, 0.35, True, (x, y))], outline=out)
    for y in range(17, 23):
        for x in range(5, 28):
            half = 3 - abs(y - 19.5) * 0.4
            if abs(x + 0.5 - 16) <= 11 - max(0, y - 20) * 2:
                cv.put(x, y, pal[3 if y < 19 else 2 if y < 21 else 1], outline=out)
    cv.outline()
    sparkle(cv, 9, 9, (255, 250, 220), big=True)
    cv.save("brawlers_knuckle")


def rancor_gland():
    pal = ramp("2a3010", "4a5a1a", "70862a", "a2b846", "e0f0a0")
    vein = (160, 50, 80)
    cv = Canvas()
    cv.glow(16, 17, 14, (180, 230, 90), 50)
    out = dark(pal[0], 0.6)
    ellipsoid(cv, 15, 16, 9, 8, pal, out, ambient=0.35)
    ellipsoid(cv, 21, 21, 4.5, 4, pal, out, ambient=0.35)
    for path in (((9, 13), (13, 16), (12, 20)), ((18, 10), (16, 15), (20, 19)), ((13, 16), (17, 17))):
        for (a, b) in zip(path, path[1:]):
            line(cv, a[0], a[1], b[0], b[1], vein, 210)
    teardrop(cv, 22, 29, 1.6, pal, out)
    cv.outline()
    cv.put(11, 11, (255, 255, 230))
    cv.save("rancor_gland")


def horn(name, pal, base, tip, bend, thick, bands, glow=None, crack=False):
    cv = Canvas()
    if glow:
        cv.glow(16, 16, 14, glow, 45)
    out = dark(pal[0], 0.55)
    pt = lambda t: (base[0] + (tip[0] - base[0]) * t + math.sin(t * math.pi) * bend[0],
                    base[1] + (tip[1] - base[1]) * t + math.sin(t * math.pi) * bend[1])
    curve(cv, pt, 50, lambda t: thick * (1 - t) ** 0.8 + 0.6, pal, out, spec=True, ambient=0.35)
    for k in range(1, bands + 1):  # growth rings
        t = k / (bands + 1) * 0.8
        x, y = pt(t)
        r = thick * (1 - t) ** 0.8 + 0.6
        for j in range(-int(r), int(r) + 1):
            cv.put(int(x + j * 0.7), int(y - j * 0.7), pal[1])
    if crack:
        x, y = pt(0.85)
        line(cv, x - 1, y - 1, x + 1, y + 2, pal[0])
    cv.outline()
    return cv


def goading_horn():
    cv = horn("goading_horn", ramp("4a3a24", "7a6040", "a88a60", "d0b88a", "f4e8c8"), (8, 27), (24, 5), (6, 4), 4.2, 5,
              glow=(255, 140, 80))
    sparkle(cv, 6, 8, (255, 200, 150))
    cv.save("goading_horn")


def ravager_horn():
    cv = horn("ravager_horn", ramp("181614", "2e2a26", "48423c", "6a625a", "9a9086"), (6, 26), (27, 10), (2, -9), 5.6, 3,
              crack=True)
    sparkle(cv, 24, 4, (230, 220, 210), big=True)
    cv.save("ravager_horn")


def tempered_bone():
    bone = ramp("141214", "26222a", "3a3640", "565260", "807c8a")
    ember = (255, 140, 50)
    cv = Canvas()
    cv.glow(16, 16, 15, (255, 120, 40), 55)
    outb = dark(bone[0], 0.6)
    line(cv, 8, 24, 24, 8, bone[2], outline=outb, width=3)
    for (x, y) in ((6, 24), (8, 26), (24, 6), (26, 8)):
        ellipsoid(cv, x, y, 2.6, 2.6, bone, outb, spec=False)
    cv.outline()
    for path in (((10, 21), (13, 19), (14, 17)), ((17, 15), (19, 12), (21, 11))):  # the seams it was tempered along
        for (a, b) in zip(path, path[1:]):
            line(cv, a[0], a[1], b[0], b[1], ember, 240)
    sparkle(cv, 26, 20, (255, 200, 120), big=True)
    cv.save("tempered_bone")


def relic_shard():
    clay = ramp("4a2410", "7a3c1c", "a85a30", "cc7c48", "eca878")
    cv = Canvas()
    out = dark(clay[0], 0.55)
    pts = [(5, 20), (9, 7), (19, 4), (27, 10), (25, 24), (14, 28)]
    polygon_fill(cv, pts, clay, out, lambda x, y: (-0.3 + x * 0.01, -0.5 + y * 0.01, 0.75))
    cv.outline()
    # a painted figure and a border, half worn away
    ink = (40, 24, 16)
    for x in range(8, 25):
        if x % 3:
            cv.put(x, 10 + (x // 4) % 2, ink, 200)
    for (a, b) in (((13, 14), (16, 22)), ((16, 22), (19, 14)), ((12, 17), (20, 17))):
        line(cv, a[0], a[1], b[0], b[1], ink, 190)
    ellipsoid(cv, 16, 12.5, 1.6, 1.6, ramp("281810", "281810", "281810", "281810", "281810"), None, spec=False)
    sparkle(cv, 25, 5, (255, 230, 200))
    cv.save("relic_shard")


def reckoning_crystal():
    pal = ramp("300408", "600c14", "a01c24", "e04848", "ffb0a8")
    cv = Canvas()
    cv.glow(16, 17, 15, (255, 60, 60), 70)
    out = dark(pal[0], 0.6)
    for pts, n in (([(12, 28), (14, 6), (19, 6), (20, 28)], (-0.5, -0.4, 0.75)),
                   ([(18, 28), (23, 13), (27, 16), (25, 28)], (0.5, -0.2, 0.8)),
                   ([(6, 28), (6, 17), (10, 15), (12, 28)], (-0.6, 0.2, 0.75))):
        polygon_fill(cv, pts, pal, out, lambda x, y, n=n: n)
    for i in range(6):  # tick marks, as on a counting rule
        cv.put(16, 9 + i * 3, pal[4])
        cv.put(17, 9 + i * 3, pal[4], 150)
    cv.outline()
    sparkle(cv, 15, 7, (255, 230, 230), big=True)
    sparkle(cv, 27, 8, (255, 180, 180))
    cv.save("reckoning_crystal")


def bond_hair():
    hair = ramp("3a2410", "5c3a1a", "86582a", "b48448", "e0bc84")
    ribbon = ramp("4a0c18", "7c1828", "b82a3c", "e85868", "ffa8b0")
    cv = Canvas()
    cv.glow(16, 16, 14, (255, 180, 200), 40)
    out = dark(hair[0], 0.6)
    # a lock of hair in a loose S, gathered at the top and parting at the ends
    centre = lambda t: (9 + t * 14 + math.sin(t * math.tau) * 4.5, 4 + t * 24)
    for k in range(7):
        off = (k - 3) * 0.75
        for i in range(80):
            t = i / 79
            x, y = centre(t)
            spread = 0.6 + t * 1.6
            cv.put(int(x + off * spread), int(y), hair[1 + (k + i // 10) % 4], outline=out)
    # the ribbon tying it, with two tails
    x, y = centre(0.18)
    for yy in range(int(y) - 1, int(y) + 2):
        for xx in range(int(x) - 4, int(x) + 5):
            cv.put(xx, yy, ribbon[3 if yy == int(y) - 1 else 2], outline=dark(ribbon[0], 0.6))
    line(cv, x - 1, y + 1, x - 5, y + 6, ribbon[2], outline=dark(ribbon[0], 0.6), width=2)
    line(cv, x + 1, y + 1, x + 4, y + 7, ribbon[1], outline=dark(ribbon[0], 0.6), width=2)
    cv.outline()
    sparkle(cv, 26, 6, (255, 230, 240))
    cv.save("bond_hair")


def mad_fuse():
    cord = ramp("143a14", "1e5a1e", "2e862c", "52b844", "a8ec88")
    cv = Canvas()
    cv.glow(24, 6, 10, (255, 220, 120), 90)
    out = dark(cord[0], 0.6)
    # a coiled fuse, its loose end burning
    for i in range(90):
        t = i / 89
        a = t * math.tau * 2.2
        r = 8 * (1 - t * 0.5)
        x = 14 + math.cos(a) * r
        y = 21 + math.sin(a) * r * 0.55
        cv.put(int(x), int(y), cord[2 + (i // 6) % 2], outline=out)
        cv.put(int(x), int(y) + 1, cord[1], outline=out)
    line(cv, 21, 19, 24, 7, cord[2], outline=out, width=2)
    cv.outline()
    sparkle(cv, 24, 6, (255, 255, 200), big=True)
    for (x, y) in ((27, 4), (21, 3), (28, 8), (26, 2)):
        cv.put(x, y, (255, 190, 80))
    cv.save("mad_fuse")


def marshal_star():
    pal = ramp("4a5060", "727a8c", "9ca4b4", "c8ced8", "f2f4f8")
    gold = GOLDR
    cv = Canvas()
    cv.glow(16, 16, 15, (180, 210, 255), 45)
    out = dark(pal[0], 0.55)
    pts = []
    for k in range(12):
        a = k / 12 * math.tau - math.pi / 2
        r = 13 if k % 2 == 0 else 6
        pts.append((16 + math.cos(a) * r, 16 + math.sin(a) * r))
    polygon_fill(cv, pts, pal, out, lambda x, y: ((x - 16) / 20, (y - 16) / 20, 0.8))
    for k in range(6):  # ball tips
        a = k / 6 * math.tau - math.pi / 2
        ellipsoid(cv, 16 + math.cos(a) * 12.5, 16 + math.sin(a) * 12.5, 1.8, 1.8, pal, out)
    ellipsoid(cv, 16, 16, 4.5, 4.5, gold, dark(gold[0], 0.55))
    cv.outline()
    sparkle(cv, 14, 14, (255, 255, 255))
    sparkle(cv, 27, 26, (230, 240, 255), big=True)
    cv.save("marshal_star")


SEQUENCE_EIGHT = {  # pathway: (potion name, formula colour)
    "apprentice": ("trickmaster", "3FB8C8"), "marauder": ("swindler", "8A7FB0"), "spectator": ("telepathist", "C86AB4"),
    "bard": ("light_suppliant", "F0C030"), "sailor": ("folk_of_rage", "2A64B0"),
    "reader": ("student_of_ratiocination", "D8D0B8"), "secrets_suppliant": ("listener", "8A3450"),
    "sleepless": ("midnight_poet", "4A4FB0"), "corpse_collector": ("gravedigger", "98ACA6"), "warrior": ("pugilist", "C07830"),
    "assassin": ("instigator", "A83E88"), "hunter": ("provoker", "C84422"), "mystery_pryer": ("melee_scholar", "7A54B8"),
    "savant": ("archaeologist", "3C9C88"), "monster": ("robot", "80B83C"), "planter": ("doctor", "3E9038"),
    "apothecary": ("beast_tamer", "C86482"), "criminal": ("unwinged_angel", "941E26"), "prisoner": ("lunatic", "8C5638"),
    "lawyer": ("barbarian", "9C8852"), "arbiter": ("sheriff", "4A94CC"),
}


def sequence_eight():
    for fn in (trickster_ember, gilded_tongue, echoing_tear, dawn_bloom, rage_spine, reasoning_lens, listening_shell,
               nocturne_quill, restless_earth, brawlers_knuckle, rancor_gland, goading_horn, tempered_bone, relic_shard,
               reckoning_crystal, healing_blossom, bond_hair, shorn_feather, mad_fuse, ravager_horn, marshal_star):
        fn()
    for i, (pathway, (name, colour)) in enumerate(SEQUENCE_EIGHT.items()):
        liquid = ramp_from(colour)
        wax = ramp_from(PATHWAY_COLOURS[pathway])
        formula(name + "_formula", wax)
        # a different flask from the pathway's Sequence 9 potion, sealed in the pathway's colour
        potion(name + "_potion", liquid, SHAPES[(i + 2) % len(SHAPES)], wax)


def main():
    starlit_lavender()
    dream_moss()
    wraith_ash()
    shadow_silk()
    phantom_eye()
    mirror_shard()
    crimson_spore()
    for f in ("seer_formula", "clown_formula", "magician_formula"):
        formula(f, None)
    coin("copper_penny", COPPER, symbol_points("penny"))
    coin("silver_soli", SILVER, symbol_points("soli"))
    coin("gold_pound", GOLDR, symbol_points("pound"))
    round_icon("revolver_round", LEAD)
    round_icon("silver_round", ramp("6a7488", "98a2b4", "c4ccd8", "e6eaf2", "ffffff"))
    potion("seer_potion", ramp("1c2a6a", "2e4aa0", "4a70d0", "7aa0f0", "c0d8ff"), "round")
    potion("clown_potion", ramp("4a0c14", "7c1822", "b02a32", "e04a48", "ff9a88"), "tall")
    potion("magician_potion", ramp("2a0e4a", "481e7a", "6c34b0", "9a5ad8", "dcb8ff"), "facet")
    pendulum()
    sequence_nine()
    sequence_eight()
    print("32px item icons written")


if __name__ == "__main__":
    main()

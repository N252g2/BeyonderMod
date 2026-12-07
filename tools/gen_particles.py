"""Beyonder's particle sprites: the pieces every power's effect is made of.

Run from the repo root:  python3 tools/gen_particles.py
Writes textures/particle/*.png and the particles/*.json that name them. Sprites are white (or
grey) on transparency so the game can tint them with a pathway's colour; most are drawn large and
scaled down for clean edges, then given a soft halo, in a crisp, cel-shaded style. All original.
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "beyonder")
TEX = os.path.join(ROOT, "textures", "particle")
DEF = os.path.join(ROOT, "particles")
SS = 4  # supersampling for line art


def save(img, name):
    os.makedirs(TEX, exist_ok=True)
    img.save(os.path.join(TEX, name + ".png"))


def field(size, fn):
    """An image whose every pixel is fn(u, v) -> (grey 0..1, alpha 0..1), u and v from -1 to 1."""
    img = Image.new("RGBA", (size, size) if isinstance(size, int) else size, (0, 0, 0, 0))
    w, h = img.size
    px = img.load()
    for y in range(h):
        for x in range(w):
            u = (x + 0.5) / w * 2 - 1
            v = (y + 0.5) / h * 2 - 1
            g, a = fn(u, v)
            a = max(0.0, min(1.0, a))
            if a > 0.003:
                g = max(0.0, min(1.0, g))
                c = int(g * 255)
                px[x, y] = (c, c, c, int(a * 255))
    return img


def lineart(size, draw_fn, glow=0.0, glow_radius=2.0):
    """Draws white line art large, scales it down, and adds a soft halo under it."""
    big = Image.new("L", (size * SS, size * SS), 0)
    draw_fn(ImageDraw.Draw(big), size * SS)
    small = big.resize((size, size), Image.LANCZOS)
    alpha = small
    if glow > 0:
        halo = small.filter(ImageFilter.GaussianBlur(glow_radius))
        alpha = Image.eval(Image.merge("RGB", (small, halo, halo)).convert("L"), lambda a: a)
        a1 = small.load()
        a2 = halo.load()
        out = Image.new("L", small.size, 0)
        po = out.load()
        for y in range(size):
            for x in range(size):
                po[x, y] = min(255, int(a1[x, y] + a2[x, y] * glow))
        alpha = out
    img = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    img.putalpha(alpha)
    return img


# ---------------------------------------------------------------- light

def glow():
    """Soft light: bright at the heart and thinning steadily to nothing, so it reads as a glow, not a ball."""
    def f(u, v):
        r = min(1.0, math.hypot(u, v))
        return 1.0, (1 - r) ** 2.2 * (0.75 + 0.25 * math.exp(-r * r * 18))
    save(field(64, f), "glow")


def core():
    def f(u, v):
        d = math.hypot(u, v)
        return 1.0, (1 - d) ** 3 * 1.6 if d < 1 else 0
    save(field(16, f), "core")


def spark():
    def f(u, v):
        taper = (1 - abs(u)) ** 1.4
        thick = 0.18 * taper + 0.02
        a = math.exp(-(v / thick) ** 2) * taper
        return 1.0, a * 1.4
    save(field((64, 16), f), "spark")


def star():
    def f(u, v):
        d = math.hypot(u, v)
        a = 0.0
        for ax, ay, length, width in ((1, 0, 1.0, 0.07), (0, 1, 1.0, 0.07), (0.707, 0.707, 0.5, 0.05), (0.707, -0.707, 0.5, 0.05)):
            along = abs(u * ax + v * ay)
            across = abs(-u * ay + v * ax)
            if along < length:
                t = 1 - along / length
                a = max(a, math.exp(-(across / (width * t + 0.005)) ** 2) * t ** 1.5)
        a = max(a, math.exp(-d * d * 30) * 1.2)
        a += math.exp(-d * d * 6) * 0.25
        return 1.0, a
    save(field(32, f), "star")


def mote():
    def f(u, v):
        diamond = abs(u) + abs(v)
        return 1.0, (1 - diamond) * 2 if diamond < 1 else 0
    save(field(8, f), "mote")


def plus():
    def f(u, v):
        bar = min(max(abs(u) - 0.18, abs(v) - 0.8), max(abs(u) - 0.8, abs(v) - 0.18))
        a = 1.0 if bar < 0 else math.exp(-(bar / 0.12) ** 2) * 0.7
        return 1.0, a
    save(field(16, f), "plus")


def ring(name, radius, width, inner_fade):
    # Large: a ring can sweep metres wide, and the particle atlas is magnified without smoothing.
    def f(u, v):
        d = math.hypot(u, v)
        if inner_fade:  # shockwave: a hard outer edge fading towards the middle
            if d > radius:
                return 1.0, math.exp(-((d - radius) / 0.03) ** 2)
            return 1.0, max(0.0, 1 - (radius - d) / width) ** 1.8
        return 1.0, math.exp(-((d - radius) / width) ** 2) + math.exp(-((d - radius) / (width * 4)) ** 2) * 0.25
    save(field(256, f), name)


def slash():
    """A crescent sword-arc: thick and bright in the middle, thinning to points at both ends."""
    oc, ro = (0.0, 0.62), 1.0
    ic, ri = (0.0, 1.02), 1.06

    def f(u, v):
        do = math.hypot(u - oc[0], v - oc[1])
        di = math.hypot(u - ic[0], v - ic[1])
        if v > 0.45:
            return 0.0, 0.0
        if do > ro:
            return 1.0, math.exp(-((do - ro) / 0.04) ** 2) * 0.45 if di >= ri else 0.0
        if di < ri:
            return 0.0, 0.0
        depth = (ro - do) / max(0.001, (di - ri) + (ro - do))  # 0 at the outer edge, 1 at the inner
        ends = min(1.0, (0.45 - v) / 0.5)
        return 1.0, min(1.0, (1 - depth) ** 1.3 * 1.5) * ends ** 0.6
    save(field(128, f), "slash")


def impact():
    rnd = random.Random(7)
    spikes = [(rnd.random() * math.tau, 0.55 + rnd.random() * 0.45, 0.04 + rnd.random() * 0.05) for _ in range(14)]

    def f(u, v):
        d = math.hypot(u, v)
        ang = math.atan2(v, u)
        a = 0.0
        for (s, length, width) in spikes:
            diff = math.atan2(math.sin(ang - s), math.cos(ang - s))
            if 0.18 < d < length:
                t = (d - 0.18) / (length - 0.18)
                wedge = width * (1 - t)
                a = max(a, 1.0 if abs(diff) < wedge else math.exp(-((abs(diff) - wedge) / 0.02) ** 2))
        return 1.0, a
    save(field(64, f), "impact")


# ---------------------------------------------------------------- line art

def glyph():
    """A magic circle: a double rim with tick runes, a ring of small marks, and two crossed squares."""
    def draw(d, s):
        c = s / 2
        lw = int(s * 0.026)

        def circle(r, w):
            d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=w)
        circle(s * 0.47, lw)
        circle(s * 0.40, lw)
        circle(s * 0.25, max(1, lw // 2 + 1))
        for i in range(48):  # rune ticks between the rims
            a = i / 48 * math.tau
            r0, r1 = s * (0.41 if i % 4 else 0.405), s * (0.44 if i % 4 else 0.465)
            if i % 4 == 2:
                continue
            d.line((c + math.cos(a) * r0, c + math.sin(a) * r0, c + math.cos(a) * r1, c + math.sin(a) * r1), fill=255, width=max(1, lw // 2))
        for k in range(2):  # two squares turned against each other
            pts = [(c + math.cos(a) * s * 0.395, c + math.sin(a) * s * 0.395)
                   for a in (k * math.pi / 4 + j * math.pi / 2 for j in range(4))]
            d.polygon(pts, outline=255, width=max(1, lw * 2 // 3))
        for j in range(8):  # little circles where the corners meet the rim
            a = j * math.pi / 4
            x, y = c + math.cos(a) * s * 0.395, c + math.sin(a) * s * 0.395
            r = s * 0.028
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)
        r = s * 0.06
        d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=lw)
    save(lineart(128, draw, glow=0.9, glow_radius=2.6), "glyph")


def door():
    def draw(d, s):
        lw = int(s * 0.05)
        x0, x1 = s * 0.28, s * 0.72
        top, bottom = s * 0.30, s * 0.96
        d.line((x0, top, x0, bottom), fill=255, width=lw)
        d.line((x1, top, x1, bottom), fill=255, width=lw)
        d.arc((x0, s * 0.08, x1, s * 0.52), 180, 360, fill=255, width=lw)
        d.line((x0 - s * 0.06, bottom, x1 + s * 0.06, bottom), fill=255, width=lw)
        # a keyhole of light in the middle
        r = s * 0.05
        d.ellipse((s * 0.5 - r, s * 0.55 - r, s * 0.5 + r, s * 0.55 + r), fill=255)
        d.polygon([(s * 0.47, s * 0.57), (s * 0.53, s * 0.57), (s * 0.55, s * 0.68), (s * 0.45, s * 0.68)], fill=255)
    save(lineart(64, draw, glow=1.0, glow_radius=2.0), "door")


def eye():
    def draw(d, s):
        lw = int(s * 0.06)
        c = s / 2
        d.arc((s * 0.06, s * 0.20, s * 0.94, s * 1.10), 205, 335, fill=255, width=lw)
        d.arc((s * 0.06, s * -0.10, s * 0.94, s * 0.80), 25, 155, fill=255, width=lw)
        r = s * 0.17
        d.ellipse((c - r, c - r, c + r, c + r), outline=255, width=lw)
        r = s * 0.07
        d.ellipse((c - r, c - r, c + r, c + r), fill=255)
        for a in (-60, -90, -120):  # lashes of light above
            x = c + math.cos(math.radians(a)) * s * 0.36
            y = c + math.sin(math.radians(a)) * s * 0.36
            x2 = c + math.cos(math.radians(a)) * s * 0.47
            y2 = c + math.sin(math.radians(a)) * s * 0.47
            d.line((x, y, x2, y2), fill=255, width=lw // 2)
    save(lineart(32, draw, glow=0.8, glow_radius=1.2), "eye")


def note():
    def draw(d, s):
        r = s * 0.17
        cx, cy = s * 0.36, s * 0.74
        d.ellipse((cx - r * 1.2, cy - r, cx + r * 1.2, cy + r), fill=255)
        d.rectangle((cx + r * 0.9, s * 0.16, cx + r * 1.25, cy), fill=255)
        d.polygon([(cx + r * 0.9, s * 0.16), (s * 0.84, s * 0.34), (s * 0.80, s * 0.44), (cx + r * 1.2, s * 0.30)], fill=255)
    save(lineart(16, draw, glow=0.6, glow_radius=0.8), "note")


# ---------------------------------------------------------------- things

def cel(size, mask_fn, light=0.95, shade=0.62, edge=0.02):
    """A shape filled in two tones (lit upper left, shaded lower right), anime style."""
    def f(u, v):
        inside, nx, ny = mask_fn(u, v)
        if inside <= 0:
            return 0.0, 0.0
        lit = light if nx * -0.6 + ny * -0.8 > -0.15 else shade
        return lit, min(1.0, inside / edge)
    return field(size, f)


def smoke():
    for i, blobs in enumerate((
            [(0.0, 0.1, 0.55), (-0.35, 0.25, 0.4), (0.35, 0.3, 0.38), (0.05, -0.3, 0.38)],
            [(0.0, 0.0, 0.62), (-0.3, -0.3, 0.35), (0.38, 0.12, 0.34)],
            [(-0.15, 0.15, 0.5), (0.3, -0.1, 0.45), (0.0, 0.42, 0.3)])):
        def mask(u, v, blobs=blobs):
            best = (-1, 0, 0)
            for (bx, by, r) in blobs:
                dd = r - math.hypot(u - bx, v - by)
                if dd > best[0]:
                    best = (dd, (u - bx) / r, (v - by) / r)
            return best
        save(cel(32, mask, 0.92, 0.66, 0.08), f"smoke_{i}")


def flame():
    for i in range(4):
        sway = math.sin(i * 1.7 + 0.4) * 0.3
        lick = 0.12 * math.sin(i * 2.3)

        def f(u, v, sway=sway, lick=lick):
            # a tongue of fire, pointed and swaying at the top, round at the bottom, with a pale core
            t = (v + 1) / 2  # 0 at the top, 1 at the bottom
            cx = sway * (1 - t) ** 2 + lick * math.sin(t * 9) * (1 - t)
            width = 0.66 * math.sin(math.pi * min(1.0, t ** 1.7)) ** 0.7
            dx = abs(u - cx)
            if dx > width or t > 0.97:
                return 0.0, 0.0
            inner = dx < width * 0.5 and t > 0.55
            return (1.0 if inner else 0.8), min(1.0, (width - dx) / 0.07)
        save(field(32, f), f"flame_{i}")


def wisp():
    def f(u, v):
        # a round head below with a curling tail rising from it
        d = math.hypot(u, v - 0.35)
        a = max(0.0, 1 - d / 0.45)
        for k in range(12):
            t = k / 11
            tx = math.sin(t * 4) * 0.25 * t
            ty = 0.35 - t * 1.25
            r = 0.38 * (1 - t) + 0.05
            dd = math.hypot(u - tx, v - ty)
            a = max(a, max(0.0, 1 - dd / r) * (1 - t * 0.6))
        return 1.0, min(1.0, a * 1.8) ** 1.3
    save(field(32, f), "wisp")


def leaf():
    def mask(u, v):
        # a pointed oval along the diagonal
        a, b = (u + v) / 1.414, (u - v) / 1.414
        inside = 1 - (a / 0.92) ** 2 - (b / (0.42 * (1 - abs(a) ** 2) + 0.01)) ** 2
        return inside, b, a
    img = cel(16, mask, 0.95, 0.7, 0.15)
    px = img.load()
    for k in range(3, 13):  # the midrib
        if px[k, k][3] > 0:
            px[k, k] = (170, 170, 170, 255)
    save(img, "leaf")


def petal():
    def mask(u, v):
        t = (v + 1) / 2
        width = 0.75 * math.sin(math.pi * min(1, t ** 0.6))
        inside = (width - abs(u)) if 0 < t < 1 else -1
        return inside, u, v
    save(cel(16, mask, 1.0, 0.78, 0.15), "petal")


def shard():
    pts = [(-0.7, 0.8), (-0.2, -0.9), (0.75, 0.45)]

    def mask(u, v):
        def edge(p, q):
            return (q[0] - p[0]) * (v - p[1]) - (q[1] - p[1]) * (u - p[0])
        e = [edge(pts[i], pts[(i + 1) % 3]) for i in range(3)]
        inside = min(e) if all(x >= 0 for x in e) or all(x <= 0 for x in e) else -1
        inside = abs(inside) if inside != -1 else -1
        return inside, u + 0.2, v
    save(cel(16, mask, 1.0, 0.6, 0.12), "shard")


def card():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((4, 2, 11, 13), fill=(248, 245, 236, 255), outline=(70, 62, 80, 255))
    d.polygon([(7.5, 5.5), (9.5, 8), (7.5, 10.5), (5.5, 8)], fill=(196, 40, 52, 255))
    d.point((5, 3), fill=(196, 40, 52, 255))
    d.point((10, 12), fill=(196, 40, 52, 255))
    save(img, "card")


def paper():
    rnd = random.Random(3)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(2, 4), (12, 2), (14, 11), (4, 14)], fill=(236, 228, 206, 255), outline=(150, 136, 110, 255))
    for y in (6, 8, 10):
        x0 = 5 + rnd.randint(0, 1)
        d.line((x0, y, x0 + 5, y - 1), fill=(150, 140, 125, 255))
    save(img, "paper")


DEFS = {
    "glow": ["glow"], "core": ["core"], "spark": ["spark"], "star": ["star"], "mote": ["mote"], "plus": ["plus"],
    "ring": ["ring"], "shock": ["shock"], "slash": ["slash"], "impact": ["impact"], "glyph": ["glyph"],
    "door": ["door"], "eye": ["eye"], "note": ["note"], "smoke": ["smoke_0", "smoke_1", "smoke_2"],
    "flame": ["flame_0", "flame_1", "flame_2", "flame_3"], "wisp": ["wisp"], "leaf": ["leaf"], "petal": ["petal"],
    "shard": ["shard"], "card": ["card"], "paper": ["paper"],
}


def main():
    glow()
    core()
    spark()
    star()
    mote()
    plus()
    ring("ring", 0.86, 0.035, False)
    ring("shock", 0.9, 0.45, True)
    slash()
    impact()
    glyph()
    door()
    eye()
    note()
    smoke()
    flame()
    wisp()
    leaf()
    petal()
    shard()
    card()
    paper()
    os.makedirs(DEF, exist_ok=True)
    for name, textures in DEFS.items():
        with open(os.path.join(DEF, name + ".json"), "w") as f:
            json.dump({"textures": ["beyonder:" + t for t in textures]}, f, indent=2)
            f.write("\n")
    print(f"{len(DEFS)} particle types written")


if __name__ == "__main__":
    main()

"""Paints the Beyonder title screen: a night over Tingen under the red moon, in layers for parallax.

Every layer is original pixel art drawn here from code (no reference images). The view is 640x360;
each layer is painted a little larger (PAD) so it can drift with the mouse. Writes
src/main/resources/assets/beyonder/textures/gui/title/*.png, the logo (rendered with Cinzel
Decorative, OFL; the text image is ours to ship) and a preview to /tmp/title_preview.png.

Layers, back to front: sky (stars, red horizon), moon + moon_glow, clouds (tiles across), far (the
city's skyline), windows_far_a/_b (its lit windows, in two sets flickered in code), mid (the cathedral's
clock tower and the terraces), windows_mid_a/_b, clock (the lit clock face), fog (tiles across), near (the
rooftop and the lamp), lamp_glow, watcher (six frames of his coat in the wind), puff (smoke), vignette. Plus crow (two frames), sigil and logo.
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "beyonder", "textures", "gui", "title")
W, H = 640, 360
PAD = 24
LW, LH = W + 2 * PAD, H + 2 * PAD  # every parallax layer is this big
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def hexc(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def lerp(a, b, t):
    return a + (b - a) * t


def mix(c1, c2, t):
    return tuple(int(round(lerp(c1[i], c2[i], t))) for i in range(len(c1)))


def gradient(stops, t):
    """stops: [(t, colour), ...] sorted."""
    t = max(0.0, min(1.0, t))
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1:
            return mix(c0, c1, (t - t0) / max(1e-6, t1 - t0))
    return stops[-1][1]


def dither_band(v, x, y, levels):
    """Quantises 0..1 to `levels` steps with a 4x4 ordered dither (the pixel-art banding)."""
    f = v * (levels - 1)
    base = int(f)
    frac = f - base
    return min(levels - 1, base + (1 if frac > (BAYER[y % 4][x % 4] + 0.5) / 16 else 0)) / (levels - 1)


class Noise:
    def __init__(self, seed):
        r = random.Random(seed)
        self.p = list(range(256))
        r.shuffle(self.p)
        self.p += self.p

    def _grad(self, h, x, y):
        return ((h & 1) * 2 - 1) * x + ((h & 2) - 1) * y

    def __call__(self, x, y):
        xi, yi = int(math.floor(x)) & 255, int(math.floor(y)) & 255
        xf, yf = x - math.floor(x), y - math.floor(y)
        u, v = xf * xf * (3 - 2 * xf), yf * yf * (3 - 2 * yf)
        p = self.p
        a, b = p[xi] + yi, p[xi + 1] + yi
        n = lerp(lerp(self._grad(p[a], xf, yf), self._grad(p[b], xf - 1, yf), u),
                 lerp(self._grad(p[a + 1], xf, yf - 1), self._grad(p[b + 1], xf - 1, yf - 1), u), v)
        return n * 0.5 + 0.5

    def fbm(self, x, y, octaves=4):
        s, a, f, n = 0.0, 0.5, 1.0, 0.0
        for _ in range(octaves):
            s += a * self(x * f, y * f)
            n += a
            a *= 0.5
            f *= 2.0
        return s / n


def tile_noise(noise, x, y, period, scale):
    """Noise that repeats every `period` pixels across (for strips that scroll forever)."""
    t = x / period
    a = noise.fbm(x / scale, y / scale)
    b = noise.fbm((x - period) / scale, y / scale)
    return lerp(a, b, t)


# ---------------------------------------------------------------- palette

INK = hexc("07060b")
NIGHT_TOP = hexc("06070f")
NIGHT_MID = hexc("141227")
NIGHT_LOW = hexc("2b1230")
HORIZON = hexc("5a1626")
HORIZON_HOT = hexc("8c2228")
MOON = hexc("b5232b")
MOON_LIGHT = hexc("ec5a4a")
MOON_DARK = hexc("6e121c")
WARM = hexc("f0b45a")
WARM_DIM = hexc("b8743a")
FAR = hexc("1b1426")
FAR_RIM = hexc("40182a")
MID = hexc("0f0b15")
MID2 = hexc("130e1b")
MID_RIM = hexc("4a1a26")
NEAR = hexc("08070c")
NEAR_RIM = hexc("6a2030")
SLATE = hexc("16121e")

MOON_C = (PAD + 476, PAD + 122)
MOON_R = 54


def sky():
    img = Image.new("RGBA", (LW, LH))
    px = img.load()
    r = random.Random(1)
    mx, my = MOON_C
    for y in range(LH):
        for x in range(LW):
            t = y / (LH * 0.78)
            stops = [(0.0, NIGHT_TOP), (0.45, NIGHT_MID), (0.78, NIGHT_LOW), (1.0, HORIZON)]
            c = gradient(stops, dither_band(min(1.0, t), x, y, 22))
            # the moon warms the sky around it
            d = math.hypot(x - mx, (y - my) * 1.1)
            warm = max(0.0, 1.0 - d / 300.0) ** 2
            c = mix(c, HORIZON_HOT, dither_band(warm * 0.55, x, y, 10))
            px[x, y] = c
    for _ in range(260):
        x, y = r.randrange(LW), int(r.random() ** 1.6 * LH * 0.7)
        if math.hypot(x - mx, (y - my) * 1.1) < 230:
            continue
        b = r.random()
        fade = 1.0 - y / (LH * 0.7)
        col = mix(px[x, y], hexc("d8d4ec"), (0.35 + 0.65 * b) * fade)
        px[x, y] = col
        if b > 0.93 and fade > 0.5:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                px[x + dx, y + dy] = mix(px[x + dx, y + dy], col, 0.45)
    return img


def moon():
    size = MOON_R * 2 + 4
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    n = Noise(7)
    c = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = (x + 0.5 - c) / MOON_R, (y + 0.5 - c) / MOON_R
            d = dx * dx + dy * dy
            if d > 1.0:
                continue
            z = math.sqrt(1.0 - d)
            light = max(0.0, (-dx * 0.55 - dy * 0.45 + z * 0.7))
            maria = n.fbm(x / 22.0, y / 22.0, 5)
            v = 0.45 + 0.55 * light - (0.28 if maria > 0.55 else 0.0) - 0.1 * (maria - 0.5)
            v = dither_band(max(0.0, min(1.0, v)), x, y, 7)
            col = gradient([(0.0, MOON_DARK), (0.55, MOON), (1.0, MOON_LIGHT)], v)
            # craters
            px[x, y] = col
    r = random.Random(3)
    for _ in range(14):
        a, rr = r.random() * math.tau, r.random() ** 0.7 * MOON_R * 0.8
        cx, cy, cr = c + math.cos(a) * rr, c + math.sin(a) * rr, 1.5 + r.random() * 4
        for y in range(int(cy - cr - 1), int(cy + cr + 2)):
            for x in range(int(cx - cr - 1), int(cx + cr + 2)):
                if 0 <= x < size and 0 <= y < size and px[x, y][3] and math.hypot(x - cx, y - cy) <= cr:
                    edge = math.hypot(x - cx, y - cy) > cr - 1.2
                    px[x, y] = mix(px[x, y], MOON_LIGHT if edge and x > cx else MOON_DARK, 0.45)
    return img


def moon_glow():
    size = 420
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c)
            if d < MOON_R - 2:
                continue
            a = max(0.0, 1.0 - (d - MOON_R) / (c - MOON_R)) ** 2.2
            px[x, y] = (255, 70, 60, int(150 * a))
    return img


def clouds():
    img = Image.new("RGBA", (LW, 200), (0, 0, 0, 0))
    px = img.load()
    n = Noise(11)
    for y in range(200):
        for x in range(LW):
            band = math.exp(-((y - 60) / 26.0) ** 2) * 0.9 + math.exp(-((y - 118) / 10.0) ** 2) * 1.2
            v = tile_noise(n, x, y * 3.2, LW, 70.0)
            a = max(0.0, (v - 0.46) * 3.6) * band
            if a <= 0.02:
                continue
            a = dither_band(min(1.0, a), x, y, 6)
            under = max(0.0, min(1.0, (y % 100) / 100.0))
            col = mix(hexc("1c1630"), hexc("6a2434"), under * 0.85)
            px[x, y] = col[:3] + (int(225 * a),)
    return img


def windows_into(px, x0, y0, x1, y1, r, chance, dim=False):
    """Little lit windows on a building face; returns the windows so they can be split into flicker sets."""
    found = []
    for y in range(y0, y1, 4):
        for x in range(x0, x1, 3):
            if r.random() < chance:
                found.append((x, y))
    return found


def far_city():
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = random.Random(21)
    base = PAD + 262
    x = 0
    lit = []
    while x < LW:
        w = r.randint(10, 34)
        h = r.randint(14, 46)
        kind = r.random()
        top = base - h
        d.rectangle([x, top, x + w, base + 40], fill=FAR)
        if kind < 0.35:  # pitched roof
            d.polygon([(x - 1, top), (x + w // 2, top - r.randint(5, 12)), (x + w + 1, top)], fill=FAR)
        elif kind < 0.48:  # spire
            sx = x + w // 2
            d.polygon([(sx - 3, top), (sx, top - r.randint(18, 34)), (sx + 3, top)], fill=FAR)
        elif kind < 0.62:  # chimney stacks
            for _ in range(r.randint(1, 3)):
                cx = x + r.randint(1, max(2, w - 4))
                ch = r.randint(5, 16)
                d.rectangle([cx, top - ch, cx + 2, top], fill=FAR)
        elif kind < 0.7:  # a dome
            d.pieslice([x, top - w // 2, x + w, top + w // 2], 180, 360, fill=FAR)
        for (wx, wy) in windows_into(None, x + 2, top + 3, x + w - 2, base - 14, r, 0.07):
            lit.append((wx, wy))
        x += w + r.randint(-3, 2)
    # factory stacks and a dockside crane to the right
    for sx in (PAD + 560, PAD + 588):
        d.rectangle([sx, base - 92, sx + 5, base], fill=FAR)
    d.line([(PAD + 610, base - 70), (PAD + 610, base), (PAD + 640, base - 70), (PAD + 600, base - 70)], fill=FAR, width=2)
    # rim of red light from the moon along the tops
    px = img.load()
    for y in range(1, LH):
        for xx in range(LW):
            if px[xx, y][3] and not px[xx, y - 1][3]:
                px[xx, y] = FAR_RIM
    # haze: the bottom of the far city sinks into fog
    for y in range(base - 30, LH):
        t = min(1.0, (y - (base - 30)) / 60.0)
        for xx in range(LW):
            if px[xx, y][3]:
                px[xx, y] = mix(px[xx, y], hexc("3a1a2c"), t * 0.7)
    return img, lit


def mid_city():
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = random.Random(33)
    base = PAD + 300
    lit = []
    # terraces: long rows of houses with chimneys and dormers
    x = 0
    while x < LW:
        w = r.randint(26, 52)
        h = r.randint(26, 44)
        top = base - h
        roof = r.randint(8, 14)
        tone = MID if r.random() < 0.5 else MID2
        d.rectangle([x, top, x + w, LH], fill=tone)
        d.polygon([(x - 2, top + 1), (x + 4, top - roof), (x + w - 4, top - roof), (x + w + 2, top + 1)], fill=tone)
        for _ in range(r.randint(1, 3)):
            cx = x + r.randint(3, w - 6)
            ch = r.randint(6, 12)
            d.rectangle([cx, top - roof - ch, cx + 4, top - roof + 2], fill=MID)
            d.rectangle([cx - 1, top - roof - ch - 1, cx + 5, top - roof - ch], fill=MID)
        if r.random() < 0.5:  # dormer
            dx = x + r.randint(6, w - 12)
            d.polygon([(dx, top - roof + 6), (dx + 4, top - roof), (dx + 8, top - roof + 6)], fill=MID)
            lit.append((dx + 3, top - roof + 4))
        for fy in range(top + 6, base - 16, 9):
            for fx in range(x + 4, x + w - 4, 7):
                if r.random() < 0.18:
                    lit.append((fx, fy))
        x += w + r.randint(-3, 1)
    # the cathedral: a black clock tower rising over the left of the city
    tx = PAD + 214
    tw = 30
    d.rectangle([tx, PAD + 132, tx + tw, LH], fill=MID)
    d.rectangle([tx - 6, PAD + 200, tx + tw + 6, LH], fill=MID)
    d.rectangle([tx - 22, PAD + 246, tx + tw + 34, LH], fill=MID)  # the nave
    d.polygon([(tx - 24, PAD + 247), (tx + tw // 2 + 6, PAD + 222), (tx + tw + 36, PAD + 247)], fill=MID)
    d.polygon([(tx - 2, PAD + 133), (tx + tw // 2, PAD + 70), (tx + tw + 2, PAD + 133)], fill=MID)  # the spire
    for px_ in (tx - 2, tx + tw - 1):  # corner pinnacles
        d.polygon([(px_, PAD + 133), (px_ + 1.5, PAD + 112), (px_ + 3, PAD + 133)], fill=MID)
    d.line([(tx + tw // 2, PAD + 70), (tx + tw // 2, PAD + 58)], fill=MID, width=1)
    d.line([(tx + tw // 2 - 3, PAD + 62), (tx + tw // 2 + 3, PAD + 62)], fill=MID, width=1)
    # three tall lancet windows, the checkered glass faintly lit red and blue from inside
    px = img.load()
    for gx in (tx + 6, tx + 14, tx + 22):
        for gy in range(PAD + 204, PAD + 230):
            for gxx in range(gx, gx + 3):
                if gy < PAD + 206 and gxx != gx + 1:
                    continue  # the pointed top
                red = ((gxx - gx) + (gy - PAD) // 2) % 2 == 0
                px[gxx, gy] = hexc("7e1626") if red else hexc("1c2860")
    # the moon's rim light along the roofs (top edges only, so walls stay solid)
    for y in range(1, LH):
        for xx in range(LW):
            if px[xx, y][3] and px[xx, y][:3] in (MID[:3], MID2[:3]) and not px[xx, y - 1][3]:
                px[xx, y] = MID_RIM
    return img, lit, (tx + tw // 2, PAD + 156)


def clock(at):
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    px = img.load()
    cx, cy = at
    for y in range(cy - 9, cy + 10):
        for x in range(cx - 9, cx + 10):
            d = math.hypot(x - cx, y - cy)
            if d <= 7.5:
                px[x, y] = hexc("e8d8a8") if d < 6.5 else hexc("a88a50")
            elif d <= 9.5:
                a = 1 - (d - 7.5) / 2
                px[x, y] = (232, 200, 140, int(120 * a))
    for k in range(12):
        a = k / 12 * math.tau
        px[int(round(cx + math.cos(a) * 6)), int(round(cy + math.sin(a) * 6))] = hexc("6a5434")
    return img


def windows(lit, seed, haze_y):
    """Splits the lit windows into two flicker sets. Windows below haze_y sit in the fog, so they are
    drawn half-lit, the fog swallowing them, rather than as bright spots."""
    r = random.Random(seed)
    a = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    b = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    for (x, y) in lit:
        target = a if r.random() < 0.5 else b
        p = target.load()
        col = WARM if r.random() < 0.6 else WARM_DIM
        if y > haze_y + 10:
            continue  # deep in the fog: no light shows
        if y > haze_y:
            col = col[:3] + (int(255 * (1.0 - (y - haze_y) / 14.0)),)
        tall = 3 if r.random() < 0.4 else 2
        for dx in range(2):
            for dy in range(tall):
                if 0 <= x + dx < LW and 0 <= y + dy < LH:
                    p[x + dx, y + dy] = col
    return a, b


def fog(seed, y_center, thickness, alpha, colour):
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    px = img.load()
    n = Noise(seed)
    for y in range(LH):
        band = math.exp(-((y - y_center) / thickness) ** 2)
        below = 1.0 if y > y_center else 0.0
        for x in range(LW):
            v = tile_noise(n, x, y * 2.5, LW, 90.0)
            a = max(band, below * min(1.0, (y - y_center) / thickness)) * (0.55 + 0.9 * (v - 0.5))
            a = max(0.0, min(1.0, a))
            if a > 0:
                px[x, y] = colour[:3] + (int(alpha * a),)
    return img


def near():
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # a low roofline across the bottom, rising to a ridge on the right where the watcher stands
    d.polygon([(0, PAD + 338), (PAD + 140, PAD + 332), (PAD + 300, PAD + 334), (PAD + 330, PAD + 306),
               (PAD + 360, PAD + 300), (PAD + 420, PAD + 258), (PAD + 560, PAD + 252), (PAD + 600, PAD + 268),
               (LW, PAD + 276), (LW, LH), (0, LH)], fill=NEAR)
    # chimney stack with pots on the ridge
    d.rectangle([PAD + 580, PAD + 214, PAD + 604, PAD + 262], fill=NEAR)
    d.rectangle([PAD + 578, PAD + 210, PAD + 606, PAD + 215], fill=NEAR)
    for cx in (PAD + 583, PAD + 593):
        d.rectangle([cx, PAD + 200, cx + 6, PAD + 211], fill=NEAR)
    # a gas lamp on a wall bracket, mid-left
    lx, ly = PAD + 318, PAD + 262
    d.rectangle([lx - 1, ly, lx + 1, PAD + 306], fill=NEAR)
    d.line([(lx, ly + 4), (lx + 10, ly + 4)], fill=NEAR, width=2)
    d.polygon([(lx + 6, ly - 8), (lx + 10, ly - 13), (lx + 14, ly - 8)], fill=NEAR)  # lantern cap
    d.rectangle([lx + 7, ly - 8, lx + 13, ly + 1], fill=hexc("ffd27a"))  # lit glass
    d.rectangle([lx + 9, ly - 8, lx + 11, ly + 1], fill=hexc("fff0c0"))
    d.rectangle([lx + 8, ly + 1, lx + 12, ly + 3], fill=NEAR)
    px = img.load()
    # slate courses: faint lighter rows on the roof, catching moonlight near the ridge
    for y in range(PAD + 250, LH):
        for x in range(LW):
            if px[x, y][:3] != NEAR[:3]:
                continue
            if PAD + 576 <= x <= PAD + 608 and y < PAD + 268:
                continue  # the chimney stack is brick, not roof slate
            row = (y - PAD) % 5
            stagger = ((y - PAD) // 5) % 2 * 4
            if row == 0 or (x + stagger) % 8 == 0:
                fade = max(0.0, 1.0 - (y - (PAD + 252)) / 110.0)
                if fade > 0:
                    px[x, y] = mix(NEAR, SLATE, fade * (1.0 if row == 0 else 0.6))
    # rim light: the moon is up and to the left of the watcher, so the tops and his left side catch it
    for y in range(1, LH):
        for x in range(1, LW):
            if px[x, y][3] and px[x, y][:3] in (NEAR[:3], INK[:3]):
                if not px[x, y - 1][3]:
                    px[x, y] = NEAR_RIM
    return img, (lx + 10, ly - 4)


WATCHER_W, WATCHER_H, WATCHER_FRAMES = 40, 80, 6
WATCHER_FEET = (PAD + 492, PAD + 256)  # where his feet stand in layer coordinates


def watcher():
    """The watcher on the ridge, six frames of his coat tails and scarf blowing in the wind (to the left).
    A plain silhouette: against the moonlit sky any rim reads as a dark outline."""
    sheet = Image.new("RGBA", (WATCHER_W * WATCHER_FRAMES, WATCHER_H), (0, 0, 0, 0))
    for f in range(WATCHER_FRAMES):
        img = Image.new("RGBA", (WATCHER_W, WATCHER_H), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        fx, fy = 22, 76
        phase = f / WATCHER_FRAMES * math.tau
        gust = math.sin(phase)
        gust2 = math.sin(phase * 2 + 0.7)
        # top hat: a crown a touch narrower at the top, the band, and the brim resting on his head
        d.polygon([(fx - 4, fy - 70), (fx + 3, fy - 70), (fx + 4, fy - 58), (fx - 5, fy - 58)], fill=INK)
        d.rectangle([fx - 7, fy - 58, fx + 6, fy - 57], fill=INK)
        # head, right under the brim: no gap between them
        d.rectangle([fx - 3, fy - 57, fx + 2, fy - 51], fill=INK)
        d.rectangle([fx - 2, fy - 50, fx + 1, fy - 50], fill=INK)  # the jaw
        # a high collar and sloping shoulders
        d.polygon([(fx - 3, fy - 50), (fx + 3, fy - 50), (fx + 7, fy - 45), (fx + 7, fy - 43), (fx - 7, fy - 43),
                   (fx - 7, fy - 45)], fill=INK)
        # the greatcoat, flaring to the hem
        coat = [(fx - 7, fy - 44), (fx + 7, fy - 44), (fx + 8, fy - 34), (fx + 9, fy - 18), (fx + 8, fy - 2),
                (fx - 7, fy - 2), (fx - 9 - gust, fy - 20), (fx - 7, fy - 36)]
        d.polygon(coat, fill=INK)
        # coat tails streaming left in the wind
        d.polygon([(fx - 7, fy - 3), (fx - 13 - 3 * gust, fy - 6 - 2 * gust2), (fx - 16 - 4 * gust, fy - 9 - gust2),
                   (fx - 9, fy - 17)], fill=INK)
        d.rectangle([fx - 5, fy - 2, fx - 2, fy + 1], fill=INK)  # legs
        d.rectangle([fx + 2, fy - 2, fx + 5, fy + 1], fill=INK)
        # a long scarf from the collar, flapping
        pts = [(fx - 3, fy - 47)]
        for i in range(1, 6):
            pts.append((fx - 3 - i * 3, fy - 47 + i * 0.8 + math.sin(phase + i * 0.9) * (0.6 + i * 0.5)))
        d.line(pts, fill=INK, width=2)
        d.line([(fx + 11, fy - 26), (fx + 15, fy + 1)], fill=INK, width=1)  # the cane
        d.line([(fx + 8, fy - 30), (fx + 11, fy - 26)], fill=INK, width=2)  # arm to the cane
        sheet.paste(img, (f * WATCHER_W, 0))
    return sheet


def puff():
    """A soft round puff of smoke (white, tinted in code)."""
    size = 16
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            dd = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if dd < 1.0:
                px[x, y] = (255, 255, 255, int(255 * (1.0 - dd) ** 1.6))
    return img

def lamp_glow(at):
    img = Image.new("RGBA", (LW, LH), (0, 0, 0, 0))
    px = img.load()
    cx, cy = at
    for y in range(cy - 70, cy + 70):
        for x in range(cx - 90, cx + 90):
            if 0 <= x < LW and 0 <= y < LH:
                d = math.hypot((x - cx) * 0.8, y - cy)
                a = max(0.0, 1.0 - d / 70.0) ** 2.4
                if a > 0:
                    px[x, y] = (255, 178, 90, int(170 * a))
    return img


def vignette():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    for y in range(H):
        for x in range(W):
            dx, dy = (x - W / 2) / (W / 2), (y - H / 2) / (H / 2)
            d = math.sqrt(dx * dx * 0.8 + dy * dy)
            a = max(0.0, (d - 0.55) / 0.7) ** 1.6
            # the left third is darker still, where the menu sits
            a = max(a, max(0.0, 1.0 - x / (W * 0.42)) ** 1.5 * 0.72)
            px[x, y] = (4, 3, 8, int(255 * min(0.92, a)))
    return img


def crow():
    img = Image.new("RGBA", (24, 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # frame 0: wings up; frame 1: wings down
    d.line([(1, 2), (4, 5), (6, 5), (9, 2)], fill=INK)
    d.point((5, 4), fill=INK)
    d.line([(13, 5), (16, 4), (18, 4), (21, 5)], fill=INK)
    d.line([(16, 4), (18, 5)], fill=INK)
    return img


def sigil():
    size = 512
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2
    gold = (226, 184, 102)
    def ring(r, w=2, a=200):
        d.ellipse([c - r, c - r, c + r, c + r], outline=gold + (a,), width=w)
    ring(250, 3, 180)
    ring(236, 1, 140)
    ring(176, 2, 160)
    ring(96, 2, 140)
    for k in range(72):
        a = k / 72 * math.tau
        r0 = 236 if k % 6 else 214
        d.line([(c + math.cos(a) * r0, c + math.sin(a) * r0), (c + math.cos(a) * 250, c + math.sin(a) * 250)],
               fill=gold + (170,), width=2 if k % 6 == 0 else 1)
    for k in range(12):  # twelve hours, twelve little eyes of the clock
        a = k / 12 * math.tau - math.pi / 2
        x, y = c + math.cos(a) * 206, c + math.sin(a) * 206
        d.ellipse([x - 9, y - 9, x + 9, y + 9], outline=gold + (170,), width=2)
        d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=gold + (170,))
    pts = [(c + math.cos(k / 7 * math.tau * 3 - math.pi / 2) * 176, c + math.sin(k / 7 * math.tau * 3 - math.pi / 2) * 176)
           for k in range(8)]
    d.line(pts, fill=gold + (130,), width=2)  # a seven-pointed star drawn in one stroke
    d.line([(c, c - 96), (c, c + 96)], fill=gold + (120,), width=1)
    d.line([(c - 96, c), (c + 96, c)], fill=gold + (120,), width=1)
    ring(18, 2, 200)
    return img


def logo():
    font_dir = os.environ.get("TITLE_FONTS", "/tmp/fonts")
    big = ImageFont.truetype(os.path.join(font_dir, "cinzel-decorative-bold.ttf"), 132)
    small = ImageFont.truetype(os.path.join(font_dir, "cinzel-bold.ttf"), 34)
    text = "BEYONDER"
    tw = big.getbbox(text)[2]
    Wd, Hd = tw + 80, 250
    mask = Image.new("L", (Wd, Hd), 0)
    ImageDraw.Draw(mask).text((40, 10), text, font=big, fill=255)
    # brass: a vertical gradient, bright along the top of the letters
    grad = Image.new("RGBA", (Wd, Hd))
    gp = grad.load()
    for y in range(Hd):
        t = (y - 30) / 120.0
        col = gradient([(0.0, hexc("fff2c4")), (0.35, hexc("f0cf7c")), (0.6, hexc("c08a34")), (1.0, hexc("7c5220"))], t)
        for x in range(Wd):
            gp[x, y] = col
    letters = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0))
    letters.paste(grad, (0, 0), mask)
    # an inner highlight along the top edges (emboss)
    up = mask.transform(mask.size, Image.AFFINE, (1, 0, 0, 0, 1, 2))
    edge = Image.eval(Image.composite(mask, Image.new("L", mask.size, 0), Image.eval(up, lambda v: 255 - v)), lambda v: v)
    hl = Image.new("RGBA", (Wd, Hd), (255, 250, 230, 0))
    hl.putalpha(Image.eval(edge, lambda v: int(v * 0.8)))
    letters = Image.alpha_composite(letters, hl)
    # a dark outline and a soft red glow behind
    outline = mask.filter(ImageFilter.MaxFilter(7))
    out = Image.new("RGBA", (Wd, Hd), (0, 0, 0, 0))
    glow = Image.new("RGBA", (Wd, Hd), (180, 30, 36, 0))
    glow.putalpha(mask.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * 0.55)))
    out = Image.alpha_composite(out, glow)
    ol = Image.new("RGBA", (Wd, Hd), (20, 12, 10, 0))
    ol.putalpha(outline)
    out = Image.alpha_composite(out, ol)
    out = Image.alpha_composite(out, letters)
    # the season line, with a rule and a diamond
    d = ImageDraw.Draw(out)
    sub = "SEASON 0  ·  TINGEN"
    sw = small.getbbox(sub)[2]
    sx = (Wd - sw) // 2
    d.text((sx, 176), sub, font=small, fill=hexc("d9c08a"))
    cy = 196
    for x0, x1 in ((40, sx - 24), (sx + sw + 24, Wd - 40)):
        d.line([(x0, cy), (x1, cy)], fill=hexc("a8823c"), width=2)
    for dx in (sx - 14, sx + sw + 14):
        d.polygon([(dx, cy - 6), (dx + 6, cy), (dx, cy + 6), (dx - 6, cy)], fill=hexc("d9b060"))
    return out.crop(out.getbbox())


def main():
    os.makedirs(OUT, exist_ok=True)
    layers = {}
    layers["sky"] = sky()
    layers["moon"] = moon()
    layers["moon_glow"] = moon_glow()
    layers["clouds"] = clouds()
    far, far_lit = far_city()
    mid, mid_lit, clock_at = mid_city()
    layers["far"] = far
    layers["mid"] = mid
    layers["windows_far_a"], layers["windows_far_b"] = windows(far_lit, 5, PAD + 236)
    layers["windows_mid_a"], layers["windows_mid_b"] = windows(mid_lit, 6, PAD + 254)
    layers["clock"] = clock(clock_at)
    layers["fog_far"] = fog(41, PAD + 258, 16, 170, hexc("6a3446"))
    layers["fog_near"] = fog(43, PAD + 300, 20, 175, hexc("54303e"))
    layers["near"], lamp_at = near()
    layers["lamp_glow"] = lamp_glow(lamp_at)
    layers["watcher"] = watcher()
    layers["puff"] = puff()
    layers["vignette"] = vignette()
    layers["crow"] = crow()
    layers["sigil"] = sigil()
    layers["logo"] = logo()
    for name, img in layers.items():
        img.save(os.path.join(OUT, name + ".png"), optimize=True)
    # a preview, composed the way the screen draws it at rest
    view = Image.new("RGBA", (LW, LH), (0, 0, 0, 255))
    view = Image.alpha_composite(view, layers["sky"])
    g = layers["moon_glow"]
    view.alpha_composite(g, (MOON_C[0] - g.width // 2, MOON_C[1] - g.height // 2))
    m = layers["moon"]
    view.alpha_composite(m, (MOON_C[0] - m.width // 2, MOON_C[1] - m.height // 2))
    cl = layers["clouds"]
    view.alpha_composite(cl, (0, PAD + 40))
    for k in ("far", "windows_far_a", "windows_far_b", "fog_far", "mid", "windows_mid_a", "windows_mid_b", "clock",
              "fog_near", "near", "lamp_glow"):
        view = Image.alpha_composite(view, layers[k])
    view.alpha_composite(layers["watcher"].crop((0, 0, WATCHER_W, WATCHER_H)), (WATCHER_FEET[0] - 22, WATCHER_FEET[1] - 76))
    view = view.crop((PAD, PAD, PAD + W, PAD + H))
    view = Image.alpha_composite(view, layers["vignette"])
    lg = layers["logo"]
    scale = 220 / lg.width
    lg2 = lg.resize((int(lg.width * scale), int(lg.height * scale)), Image.LANCZOS)
    view.alpha_composite(lg2, (28, 46))
    view.convert("RGB").resize((W * 2, H * 2), Image.NEAREST).save("/tmp/title_preview.png")
    print("title layers written:", ", ".join(sorted(layers)))


if __name__ == "__main__":
    main()

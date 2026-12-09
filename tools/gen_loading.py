"""Paints the Beyonder loading screen: the night train to Tingen crossing a stone viaduct over the river
under the red moon, in layers that scroll past at different speeds while the train holds still in the
middle of the view (so the world rushes by).

Every layer is original pixel art drawn here from code, in the title screen's palette (it borrows the
title's helpers, and in game its moon, moon glow and clouds). The view is 640x360. Writes
src/main/resources/assets/beyonder/textures/gui/loading/*.png and a preview to /tmp/loading_preview.png.

Layers, back to front: sky (stars, the moon's warmth), river (water with ripples, tiles across), far (the
city's skyline on the hills, tiles every 1280), bank (the far bank: trees, sheds, a crane, tiles every
960), mist (tiles across), viaduct (the deck, the rails and the arches, tiles every 640), train (three
carriages, the tender and the engine; wheels and rods are drawn in code), wheel_big, wheel_small, beam
(the headlamp), near (telegraph poles, wires and scrub, tiles every 640), vignette, puff (smoke), and
clipping (the newspaper cutting the tips are printed on).
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_title import (FAR, FAR_RIM, HORIZON, HORIZON_HOT, INK, MID, MID_RIM, NIGHT_LOW, NIGHT_MID,  # noqa: E402
                       NIGHT_TOP, WARM, WARM_DIM, Noise, dither_band, gradient, hexc, mix, tile_noise)

ROOT = os.path.join(os.path.dirname(__file__), "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "beyonder", "textures", "gui", "loading")
W, H = 640, 360
MOON_C = (132, 96)  # the title's moon is drawn here in code
RAIL_Y = 246  # where the wheels meet the rails, in view coordinates
BANK_Y = 266  # the far bank's edge on the water
WATER_Y = 334  # where the piers enter the river
TRAIN_RAIL = 60  # the rail line inside the train texture
STONE = hexc("130e19")
STONE_LIT = hexc("1e1624")
STONE_JOINT = hexc("0b0810")
BANK = hexc("150f1e")
BANK_RIM = hexc("3a1628")


def rim_tops(img, colour, also_left=False):
    """The moon's light along every top edge (and left edge: the moon is up and to the left)."""
    px = img.load()
    for y in range(1, img.height):
        for x in range(img.width):
            if px[x, y][3] < 200:
                continue
            if px[x, y - 1][3] < 200 or (also_left and px[x - 1, y][3] < 200):
                px[x, y] = colour[:3] + (px[x, y][3],)


def sky():
    img = Image.new("RGBA", (W, H))
    px = img.load()
    r = random.Random(3)
    mx, my = MOON_C
    for y in range(H):
        for x in range(W):
            t = y / (H * 0.72)
            c = gradient([(0.0, NIGHT_TOP), (0.45, NIGHT_MID), (0.8, NIGHT_LOW), (1.0, HORIZON)],
                         dither_band(min(1.0, t), x, y, 22))
            d = math.hypot(x - mx, (y - my) * 1.1)
            warm = max(0.0, 1.0 - d / 280.0) ** 2
            c = mix(c, HORIZON_HOT, dither_band(warm * 0.5, x, y, 10))
            px[x, y] = c
    for _ in range(220):
        x, y = r.randrange(1, W - 1), 1 + int(r.random() ** 1.5 * H * 0.55)
        if math.hypot(x - mx, (y - my) * 1.1) < 150:
            continue
        b = r.random()
        fade = 1.0 - y / (H * 0.6)
        col = mix(px[x, y], hexc("d8d4ec"), (0.35 + 0.65 * b) * max(0.0, fade))
        px[x, y] = col
        if b > 0.93 and fade > 0.5:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                px[x + dx, y + dy] = mix(px[x + dx, y + dy], col, 0.45)
    return img


def river():
    """The water from the far bank down: lighter where it mirrors the sky, darker close by, with
    ripples that tile across."""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    top = BANK_Y - 6
    for y in range(top, H):
        t = (y - top) / (H - top)
        base = mix(hexc("2c1532"), hexc("0b0911"), dither_band(t ** 0.8, 0, y, 14))
        for x in range(W):
            px[x, y] = base
    r = random.Random(8)
    for _ in range(520):
        y = top + int(r.random() ** 1.7 * (H - top))
        t = (y - top) / (H - top)
        length = int(4 + r.random() * 26 * (1.0 - t * 0.5))
        x0 = r.randrange(W)
        light = mix(px[0, y], hexc("5a2a48"), 0.55 * (1.0 - t) + 0.15)
        for i in range(length):
            px[(x0 + i) % W, y] = light
    return img


def periodic(x, period, terms):
    return sum(a * math.sin(2 * math.pi * (k * x / period) + p) for a, k, p in terms)


def far():
    """The city's skyline far off on the hills: a cathedral, spires, stacks, a few lights. Tiles every 1280."""
    period = 1280
    img = Image.new("RGBA", (period, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = random.Random(17)
    base = 238
    for x in range(period):
        hill = base - 6 - periodic(x, period, [(7, 1, 0.3), (4, 3, 1.1), (2, 7, 2.0)])
        d.line([(x, int(hill)), (x, BANK_Y + 4)], fill=FAR)
    lit = []
    for start, end in ((180, 620), (820, 1010)):
        x = start
        while x < end:
            w = r.randint(6, 18)
            h = r.randint(8, 30) if start == 180 else r.randint(6, 16)
            top = base - h
            d.rectangle([x, top, x + w, base], fill=FAR)
            kind = r.random()
            if kind < 0.3:
                d.polygon([(x - 1, top), (x + w // 2, top - r.randint(4, 9)), (x + w + 1, top)], fill=FAR)
            elif kind < 0.42:
                sx = x + w // 2
                d.polygon([(sx - 2, top), (sx, top - r.randint(12, 26)), (sx + 2, top)], fill=FAR)
            elif kind < 0.55:
                cx = x + r.randint(1, max(2, w - 3))
                d.rectangle([cx, top - r.randint(4, 12), cx + 1, top], fill=FAR)
            for wy in range(top + 3, base - 4, 4):
                for wx in range(x + 2, x + w - 1, 3):
                    if r.random() < 0.06:
                        lit.append((wx, wy))
            x += w + r.randint(-2, 3)
    # the cathedral, the tallest thing on the skyline
    cx = 400
    d.rectangle([cx - 9, base - 44, cx + 9, base], fill=FAR)
    d.polygon([(cx - 10, base - 44), (cx, base - 84), (cx + 10, base - 44)], fill=FAR)
    d.line([(cx, base - 84), (cx, base - 92)], fill=FAR)
    d.line([(cx - 2, base - 89), (cx + 2, base - 89)], fill=FAR)
    # mill chimneys
    for sx, h in ((560, 58), (574, 46), (930, 40)):
        d.rectangle([sx, base - h, sx + 3, base], fill=FAR)
    rim_tops(img, FAR_RIM)
    px = img.load()
    for (x, y) in lit:
        px[x, y] = WARM_DIM
    # the bottom sinks into the haze over the water
    for y in range(base - 16, BANK_Y + 5):
        t = min(1.0, (y - (base - 16)) / 30.0)
        for x in range(period):
            if px[x, y][3]:
                px[x, y] = mix(px[x, y], hexc("3a1a2c"), t * 0.65)
    return img


def bank():
    """The far riverbank: trees, warehouses and sheds, a crane on a wharf, a cottage or two. Tiles every 960."""
    period = 960
    img = Image.new("RGBA", (period, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = random.Random(29)
    ground = BANK_Y - 10
    d.rectangle([0, ground, period, BANK_Y], fill=BANK)
    lit = []
    x = 0
    while x < period - 30:
        kind = r.random()
        if kind < 0.45:  # a clump of trees
            for _ in range(r.randint(2, 5)):
                tx = x + r.randint(0, 22)
                rad = r.randint(5, 10)
                ty = ground - rad - r.randint(0, 6)
                d.ellipse([tx - rad, ty - rad, tx + rad, ty + rad], fill=BANK)
                d.rectangle([tx - 1, ty, tx + 1, ground], fill=BANK)
            x += r.randint(24, 40)
        elif kind < 0.7:  # a warehouse with a pitched roof
            w, h = r.randint(26, 50), r.randint(10, 20)
            d.rectangle([x, ground - h, x + w, ground], fill=BANK)
            d.polygon([(x - 2, ground - h), (x + w // 2, ground - h - r.randint(5, 9)), (x + w + 2, ground - h)], fill=BANK)
            for wx in range(x + 4, x + w - 3, 7):
                if r.random() < 0.3:
                    lit.append((wx, ground - h + 5))
            x += w + r.randint(6, 18)
        elif kind < 0.85:  # a cottage
            w, h = r.randint(12, 18), r.randint(8, 11)
            d.rectangle([x, ground - h, x + w, ground], fill=BANK)
            d.polygon([(x - 1, ground - h), (x + w // 2, ground - h - 6), (x + w + 1, ground - h)], fill=BANK)
            d.rectangle([x + w - 4, ground - h - 8, x + w - 2, ground - h - 2], fill=BANK)
            lit.append((x + 3, ground - h + 3))
            x += w + r.randint(10, 30)
        else:  # open ground
            x += r.randint(20, 50)
    # a wharf crane
    cx = 700
    d.rectangle([cx, ground - 30, cx + 3, ground], fill=BANK)
    d.line([(cx + 1, ground - 30), (cx + 34, ground - 40)], fill=BANK, width=2)
    d.line([(cx + 1, ground - 22), (cx + 34, ground - 40)], fill=BANK, width=1)
    d.line([(cx + 33, ground - 40), (cx + 33, ground - 18)], fill=BANK, width=1)
    rim_tops(img, BANK_RIM)
    px = img.load()
    for (wx, wy) in lit:
        for dx in range(2):
            for dy in range(2):
                px[wx + dx, wy + dy] = WARM
    return img


def mist():
    img = Image.new("RGBA", (W, 70), (0, 0, 0, 0))
    px = img.load()
    n = Noise(47)
    for y in range(70):
        band = math.exp(-((y - 34) / 14.0) ** 2)
        for x in range(W):
            v = tile_noise(n, x, y * 2.5, W, 80.0)
            a = band * max(0.0, 0.5 + 1.1 * (v - 0.5))
            a = dither_band(min(1.0, a), x, y, 8)
            if a > 0:
                px[x, y] = (110, 56, 78, int(140 * a))
    return img


def viaduct():
    """A stone viaduct seen side on: the rails, the deck and its cornice, and round arches on piers that
    stand in the river. Tiles every 640 (eight arches)."""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    span, pier = 80, 16
    rad = (span - pier) / 2
    deck_top, deck_bottom = RAIL_Y + 1, RAIL_Y + 15
    crown = deck_bottom + 4
    for x in range(W):
        k = x % span
        inside = k >= pier  # under an arch, not on a pier
        cx = pier + rad
        for y in range(deck_top, H):
            if y <= deck_bottom + 2:
                solid = True
            elif inside:
                dx = k + 0.5 - cx
                arch_top = crown + rad - math.sqrt(max(0.0, rad * rad - dx * dx))
                solid = y < arch_top
            else:
                solid = True
            if not solid:
                continue
            col = STONE
            # coursed stone: mortar every 5 rows, joints staggered
            row = (y - deck_top) // 5
            if (y - deck_top) % 5 == 0 or (x + (row % 2) * 6) % 12 == 0:
                col = STONE_JOINT
            if deck_bottom <= y <= deck_bottom + 2:  # the cornice
                col = STONE_LIT if y == deck_bottom else STONE_JOINT
            if not inside and y >= WATER_Y:  # the wet foot of the pier
                col = mix(col, hexc("1a0f1e"), 0.6)
            px[x, y] = col
        # the arch ring: a band of voussoirs along the curve
        if inside:
            dx = k + 0.5 - cx
            arch_top = crown + rad - math.sqrt(max(0.0, rad * rad - dx * dx))
            for t in range(1, 4):
                y = int(arch_top) - t
                if deck_bottom + 2 < y < H:
                    ang = math.atan2(arch_top - (crown + rad), dx)
                    px[x, y] = STONE_JOINT if int(ang * 9) % 2 == 0 and t == 2 else STONE_LIT
    # the rails and sleepers on top
    for x in range(W):
        px[x, RAIL_Y - 1] = hexc("6a3a4c")  # the moon on the rail head
        px[x, RAIL_Y] = hexc("2a2230")
        if x % 6 < 4:
            px[x, RAIL_Y + 1] = hexc("0d0a12")
    # moonlight down the left of every pier and along the cornice
    for x in range(W):
        if x % span == 0:
            for y in range(deck_bottom + 3, H):
                if px[x, y][3]:
                    px[x, y] = MID_RIM
    # a lighter ripple where each pier meets the water
    for x in range(W):
        k = x % span
        if k < pier or k > span - 2:
            px[x, WATER_Y] = hexc("4a2a40")
    return img


def near():
    """Telegraph poles and their wires along the line, and scrub at the bottom; they whip past. Tiles every 640."""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    poles = (150, 470)
    arm_y = 42
    pins = (-13, -6, 6, 13)
    for p in poles:
        d.rectangle([p - 2, 26, p + 2, H], fill=INK)
        d.rectangle([p - 16, arm_y, p + 16, arm_y + 2], fill=INK)
        d.rectangle([p - 12, arm_y + 9, p + 12, arm_y + 10], fill=INK)
        for q in pins:
            d.rectangle([p + q - 1, arm_y - 3, p + q + 1, arm_y - 1], fill=hexc("3a3040"))
    px = img.load()
    # wires: sagging from each pin to the same pin on the next pole (round the tile's edge too)
    for i, p in enumerate(poles):
        nxt = poles[(i + 1) % len(poles)] + (W if i == len(poles) - 1 else 0)
        for q in pins:
            x0, x1 = p + q, nxt + q
            for x in range(x0, x1 + 1):
                t = (x - x0) / (x1 - x0)
                y = arm_y - 3 + 22 * 4 * t * (1 - t) + abs(q) * 0.2
                px[x % W, int(y)] = INK[:3] + (230,)
    # scrub and grass along the bottom
    n = Noise(53)
    for x in range(W):
        h = 10 + 14 * tile_noise(n, x, 0, W, 30.0)
        for y in range(int(H - h), H):
            px[x, y] = INK
    r = random.Random(61)
    for _ in range(140):
        x = r.randrange(W)
        h = r.randint(4, 14)
        lean = r.choice((-1, 0, 1))
        base = H - 8
        for i in range(h):
            px[(x + (lean * i) // 4) % W, base - i] = INK
    return img


def train():
    """Three carriages, the tender and the engine, facing right. Wheels and rods are drawn in code."""
    tw, th = 344, 64
    img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    R = TRAIN_RAIL
    body = hexc("4a1418")
    body_dark = hexc("2e0c10")
    black = hexc("0e0b12")
    brass = hexc("b8903a")
    r = random.Random(71)
    for x0 in (0, 66, 132):  # carriages
        d.rectangle([x0 + 1, R - 33, x0 + 61, R - 10], fill=body)
        d.rectangle([x0 + 2, R - 37, x0 + 60, R - 33], fill=black)  # the roof
        d.rectangle([x0 + 4, R - 38, x0 + 58, R - 37], fill=black)
        d.rectangle([x0 + 1, R - 15, x0 + 61, R - 10], fill=body_dark)  # lower panels
        d.line([(x0 + 1, R - 16), (x0 + 61, R - 16)], fill=brass)  # the waist line
        d.rectangle([x0 + 3, R - 10, x0 + 59, R - 7], fill=black)  # underframe
        for bx in (x0, x0 + 59):  # buffers
            d.rectangle([bx - 2, R - 13, bx + 4, R - 11], fill=black)
        for i in range(6):
            wx = x0 + 5 + i * 9 + (2 if i >= 3 else 0)
            lit = r.random() < 0.8
            d.rectangle([wx, R - 29, wx + 5, R - 20], fill=WARM if lit else hexc("3a2420"))
            if lit and r.random() < 0.5:  # someone sitting by the window
                hx = wx + r.randint(1, 3)
                d.rectangle([hx, R - 26, hx + 1, R - 25], fill=hexc("2a1610"))
                d.rectangle([hx - 1, R - 24, hx + 2, R - 20], fill=hexc("2a1610"))
    # the tender, heaped with coal
    x0 = 198
    d.rectangle([x0, R - 28, x0 + 38, R - 9], fill=black)
    d.line([(x0, R - 16), (x0 + 38, R - 16)], fill=brass)
    for _ in range(40):
        cx = x0 + 3 + r.randint(0, 32)
        cy = R - 29 - r.randint(0, 4)
        d.rectangle([cx, cy, cx + 1, cy + 1], fill=hexc("26222c") if r.random() < 0.3 else black)
    d.rectangle([x0 + 2, R - 10, x0 + 36, R - 7], fill=black)
    # the engine
    x0 = 240
    d.rectangle([x0, R - 42, x0 + 22, R - 12], fill=black)  # the cab
    d.rectangle([x0 - 2, R - 45, x0 + 24, R - 42], fill=black)  # cab roof
    d.rectangle([x0 + 6, R - 36, x0 + 15, R - 28], fill=hexc("e08a3a"))  # firelight in the cab window
    d.rectangle([x0 + 6, R - 29, x0 + 15, R - 28], fill=hexc("f0b45a"))
    d.rectangle([x0 + 22, R - 30, x0 + 78, R - 13], fill=black)  # the boiler
    for bx in (x0 + 35, x0 + 52, x0 + 69):
        d.line([(bx, R - 30), (bx, R - 13)], fill=brass)
    d.ellipse([x0 + 42, R - 38, x0 + 54, R - 28], fill=black)  # the dome
    d.rectangle([x0 + 45, R - 38, x0 + 51, R - 37], fill=brass)
    d.rectangle([x0 + 66, R - 48, x0 + 73, R - 30], fill=black)  # the funnel
    d.rectangle([x0 + 64, R - 51, x0 + 75, R - 47], fill=black)
    d.rectangle([x0 + 74, R - 33, x0 + 84, R - 11], fill=black)  # the smokebox
    d.rectangle([x0 + 84, R - 34, x0 + 88, R - 30], fill=hexc("fff0c0"))  # the headlamp
    d.rectangle([x0, R - 13, x0 + 86, R - 12], fill=black)  # running board
    d.rectangle([x0 + 82, R - 12, x0 + 94, R - 8], fill=hexc("7a1a1a"))  # buffer beam
    d.rectangle([x0 + 94, R - 11, x0 + 97, R - 9], fill=black)  # buffers
    d.polygon([(x0 + 84, R - 8), (x0 + 98, R - 8), (x0 + 90, R)], fill=black)  # the cowcatcher
    d.rectangle([x0 + 60, R - 11, x0 + 79, R - 5], fill=black)  # the cylinder
    rim_tops(img, hexc("8a3a48"))
    # the lit glass and brass shouldn't be dulled by the rim
    px = img.load()
    for y in range(th):
        for x in range(tw):
            if px[x, y][:3] == hexc("8a3a48")[:3] and px[x, y + 1 if y + 1 < th else y][:3] == WARM[:3]:
                px[x, y] = WARM
    return img


def wheel(size, spokes):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - c, y + 0.5 - c
            dd = math.hypot(dx, dy)
            if dd > c:
                continue
            if dd > c - 1.6:
                col = hexc("3a2a32")  # the tyre
            elif dd < 1.6:
                col = hexc("2a2230")  # the hub
            else:
                ang = math.atan2(dy, dx) * spokes / (2 * math.pi)
                col = hexc("1c1520") if abs(ang - round(ang)) < 0.18 else hexc("0b0910")
            px[x, y] = col
    return img


def beam():
    """The headlamp's beam, reaching ahead of the engine (drawn additive)."""
    w, h = 220, 90
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = x / w
            spread = 3 + t * 40
            off = abs(y + 0.5 - h / 2) / spread
            if off > 1:
                continue
            a = (1 - t) ** 1.4 * (1 - off * off)
            px[x, y] = (255, 230, 170, int(140 * a))
    return img


def vignette():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    for y in range(H):
        for x in range(W):
            dx, dy = (x - W / 2) / (W / 2), (y - H / 2) / (H / 2)
            dd = math.sqrt(dx * dx * 0.8 + dy * dy)
            a = max(0.0, (dd - 0.6) / 0.7) ** 1.6
            a = max(a, max(0.0, (y - H * 0.72) / (H * 0.28)) ** 1.4 * 0.75)  # darker along the bottom for the text
            px[x, y] = (4, 3, 8, int(255 * min(0.9, a)))
    return img


def puff():
    size = 16
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            dd = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if dd < 1.0:
                px[x, y] = (255, 255, 255, int(255 * (1.0 - dd) ** 1.5))
    return img


def clipping():
    """A cutting from the evening paper: aged newsprint, torn edges, a fold, the masthead rules."""
    w, h = 256, 120
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    n = Noise(83)
    r = random.Random(89)
    # torn edges: each side wanders in and out a pixel or two
    left = [2 + r.choice((0, 0, 1, 1, 2)) for _ in range(h)]
    right = [w - 3 - r.choice((0, 0, 1, 1, 2)) for _ in range(h)]
    top = [2 + r.choice((0, 0, 1, 1, 2)) for _ in range(w)]
    bottom = [h - 3 - r.choice((0, 0, 1, 1, 2, 3)) for _ in range(w)]
    paper, dark = hexc("e4d6b4"), hexc("b8a47a")
    for y in range(h):
        for x in range(w):
            if not (left[y] <= x <= right[y] and top[x] <= y <= bottom[x]):
                continue
            v = n.fbm(x / 18.0, y / 18.0)
            edge = min(x - left[y], right[y] - x, y - top[x], bottom[x] - y)
            age = max(0.0, 1.0 - edge / 7.0) * 0.6 + max(0.0, v - 0.5) * 0.5
            col = mix(paper, dark, min(1.0, age))
            if x == w // 2 + 30:  # a fold
                col = mix(col, dark, 0.35)
            px[x, y] = col
    # masthead rules, under where the paper's name is printed
    for x in range(14, w - 14):
        px[x, 21] = hexc("3a2c20")
        px[x, 23] = hexc("3a2c20")
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    layers = {
        "sky": sky(), "river": river(), "far": far(), "bank": bank(), "mist": mist(), "viaduct": viaduct(),
        "near": near(), "train": train(), "wheel_big": wheel(18, 10), "wheel_small": wheel(10, 6), "beam": beam(),
        "vignette": vignette(), "puff": puff(), "clipping": clipping(),
    }
    for name, img in layers.items():
        img.save(os.path.join(OUT, name + ".png"), optimize=True)
    # a preview, at rest
    title = os.path.join(OUT, "..", "title")
    view = Image.new("RGBA", (W, H), (0, 0, 0, 255))
    view.alpha_composite(layers["sky"])
    for name, half in (("moon_glow", 210), ("moon", 56)):
        sprite = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sprite.paste(Image.open(os.path.join(title, name + ".png")).convert("RGBA"), (MOON_C[0] - half, MOON_C[1] - half))
        view.alpha_composite(sprite)
    view.alpha_composite(layers["river"])
    view.alpha_composite(layers["far"].crop((0, 0, W, H)))
    view.alpha_composite(layers["bank"].crop((0, 0, W, H)))
    view.alpha_composite(layers["mist"], (0, 262))
    view.alpha_composite(layers["viaduct"])
    t = layers["train"]
    tx, ty = 150, RAIL_Y - TRAIN_RAIL
    view.alpha_composite(t, (tx, ty))
    for wx, big in ((tx + 252, False), (tx + 278, True), (tx + 296, True), (tx + 316, False), (tx + 206, False),
                    (tx + 218, False), (tx + 230, False)):
        wimg = layers["wheel_big"] if big else layers["wheel_small"]
        view.alpha_composite(wimg, (wx - wimg.width // 2, RAIL_Y - wimg.height))
    for x0 in (0, 66, 132):
        for wx in (x0 + 7, x0 + 16, x0 + 46, x0 + 55):
            wimg = layers["wheel_small"]
            view.alpha_composite(wimg, (tx + wx - 5, RAIL_Y - 10))
    view.alpha_composite(layers["near"])
    view.alpha_composite(layers["vignette"])
    view.alpha_composite(layers["clipping"], (18, 226))
    view.convert("RGB").resize((W * 2, H * 2), Image.NEAREST).save("/tmp/loading_preview.png")
    print("loading layers written:", ", ".join(sorted(layers)))


if __name__ == "__main__":
    main()

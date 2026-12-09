"""Paints Beyonder's look for Minecraft's own menus: buttons, sliders, text fields, checkboxes, tabs,
scroll bars, and the backgrounds and rules of menu screens and lists, in the title screen's ink and brass.

They replace the vanilla sprites and textures of the same names (assets/minecraft/...), so every menu and
settings screen, and other mods' screens built from the same widgets, take the look. Each sprite that
stretches gets a .mcmeta saying how (nine-slice keeps the corners crisp).
"""
import json
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..")
MC = os.path.join(ROOT, "src", "main", "resources", "assets", "minecraft", "textures", "gui")
SPRITES = os.path.join(MC, "sprites", "widget")

INK = (16, 12, 20)
INK_TOP = (30, 23, 34)
INK_LOW = (12, 9, 15)
BRASS = (150, 116, 58)
BRASS_DARK = (74, 56, 30)
BRASS_HI = (232, 192, 104)
EDGE = (6, 4, 8)


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def save(img, name, nine=None, folder=SPRITES):
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(folder, name + ".png")
    img.save(path)
    meta = path + ".mcmeta"
    if nine:
        w, h, border = nine
        with open(meta, "w") as f:
            json.dump({"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": border}}}, f)
            f.write("\n")
    elif os.path.exists(meta):
        os.remove(meta)


def frame(w, h, fill_top, fill_low, border, inner=None, notch=True, glow=None):
    """A panel: a dark edge, a brass border with clipped corners, a fill that darkens downwards."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for y in range(h):
        for x in range(w):
            corner = notch and (x in (0, w - 1)) and (y in (0, h - 1))
            if corner:
                continue
            edge = x == 0 or y == 0 or x == w - 1 or y == h - 1
            ring = x == 1 or y == 1 or x == w - 2 or y == h - 2
            if edge:
                px[x, y] = rgba(EDGE)
            elif ring:
                # the brass catches light along the top
                px[x, y] = rgba(mix(border, BRASS_HI, 0.35) if y == 1 else border)
            else:
                t = (y - 2) / max(1, h - 5)
                c = mix(fill_top, fill_low, t)
                if inner and y == 2:
                    c = inner
                if glow:
                    d = min(x - 2, w - 3 - x, y - 2, h - 3 - y)
                    if d < 3:
                        c = mix(c, glow, 0.22 * (3 - d) / 3)
                px[x, y] = rgba(c)
    return img


def button():
    save(frame(200, 20, INK_TOP, INK_LOW, BRASS, inner=(44, 34, 46)), "button", (200, 20, 3))
    save(frame(200, 20, (52, 30, 36), (26, 15, 20), BRASS_HI, inner=(84, 52, 56), glow=(170, 60, 60)),
         "button_highlighted", (200, 20, 3))
    save(frame(200, 20, (20, 17, 22), (14, 12, 16), (66, 58, 52)), "button_disabled", (200, 20, 3))


def slider():
    for name, border in (("slider", BRASS_DARK), ("slider_highlighted", BRASS)):
        img = frame(200, 20, (12, 9, 14), (8, 6, 10), border)
        px = img.load()
        for x in range(4, 196):  # a groove along the middle
            px[x, 9] = rgba((6, 4, 8))
            px[x, 10] = rgba((40, 31, 30))
        save(img, name, (200, 20, 3))
    for name, hi in (("slider_handle", 0.0), ("slider_handle_highlighted", 0.45)):
        img = Image.new("RGBA", (8, 20), (0, 0, 0, 0))
        px = img.load()
        for y in range(20):
            for x in range(8):
                if (x in (0, 7)) and (y in (0, 19)):
                    continue
                if x in (0, 7) or y in (0, 19):
                    px[x, y] = rgba(EDGE)
                    continue
                t = y / 19
                c = mix(mix(BRASS_HI, BRASS, t), (255, 236, 180), hi * (1 - t))
                if x == 1:
                    c = mix(c, (255, 240, 200), 0.4)
                if x == 6:
                    c = mix(c, BRASS_DARK, 0.5)
                if y in (6, 9, 12) and 2 <= x <= 5:  # grip lines
                    c = mix(c, BRASS_DARK, 0.7)
                px[x, y] = rgba(c)
        save(img, name, (8, 20, 2))


def text_field():
    for name, border in (("text_field", (90, 72, 48)), ("text_field_highlighted", BRASS_HI)):
        img = Image.new("RGBA", (200, 20), (0, 0, 0, 0))
        px = img.load()
        for y in range(20):
            for x in range(200):
                edge = x == 0 or y == 0 or x == 199 or y == 19
                px[x, y] = rgba(border if edge else ((8, 6, 10) if y > 1 else (4, 3, 5)), 255 if edge else 235)
        save(img, name, (200, 20, 1))


def checkbox():
    for name, sel, hi in (("checkbox", False, False), ("checkbox_highlighted", False, True),
                          ("checkbox_selected", True, False), ("checkbox_selected_highlighted", True, True)):
        img = frame(17, 17, (10, 8, 12), (6, 5, 8), BRASS_HI if hi else BRASS, notch=True)
        if sel:
            px = img.load()
            # a brass diamond, like the title screen's menu marks
            for y in range(17):
                for x in range(17):
                    d = abs(x - 8) + abs(y - 8)
                    if d <= 4:
                        px[x, y] = rgba(mix(BRASS_HI, (255, 240, 200), 0.3) if d <= 1 else (BRASS_HI if hi else BRASS))
        save(img, name)


def scroller():
    img = frame(6, 32, mix(BRASS_HI, BRASS, 0.3), BRASS_DARK, BRASS, notch=False)
    save(img, "scroller", (6, 32, 2))
    bg = Image.new("RGBA", (6, 32), (0, 0, 0, 0))
    px = bg.load()
    for y in range(32):
        for x in range(6):
            px[x, y] = rgba((24, 19, 22) if x in (0, 5) else (8, 6, 10), 220)
    save(bg, "scroller_background", (6, 32, 1))


def tabs():
    for name, sel, hi in (("tab", False, False), ("tab_highlighted", False, True), ("tab_selected", True, False),
                          ("tab_selected_highlighted", True, True)):
        w, h = 130, 24
        img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        px = img.load()
        border = BRASS_HI if hi else (BRASS if sel else BRASS_DARK)
        for y in range(h):
            for x in range(w):
                if (x in (0, w - 1)) and y == 0:
                    continue
                edge = x == 0 or x == w - 1 or y == 0
                if not sel and y == h - 1:
                    edge = True
                if edge:
                    px[x, y] = rgba(border)
                else:
                    top = (46, 32, 40) if sel else (22, 17, 25)
                    low = (24, 17, 24) if sel else (13, 10, 15)
                    px[x, y] = rgba(mix(top, low, y / h))
        save(img, name, (w, h, 2))


def backgrounds():
    r = random.Random(5)
    # the dark veil over a menu: ink, a little uneven, so the blurred city shows through
    for name, alpha in (("menu_background", 150), ("inworld_menu_background", 110)):
        img = Image.new("RGBA", (32, 32))
        px = img.load()
        for y in range(32):
            for x in range(32):
                n = r.random()
                c = mix((10, 7, 13), (22, 15, 22), n * 0.5)
                px[x, y] = rgba(c, alpha + int(n * 12))
        save(img, name, folder=MC)
    for name, alpha in (("menu_list_background", 175), ("inworld_menu_list_background", 140)):
        img = Image.new("RGBA", (32, 32))
        px = img.load()
        for y in range(32):
            for x in range(32):
                n = r.random()
                c = mix((8, 6, 10), (16, 11, 15), n * 0.6)
                if (x + y * 3) % 11 == 0 and n > 0.6:  # faint fibres, like dark paper
                    c = mix(c, (40, 30, 30), 0.5)
                px[x, y] = rgba(c, alpha)
        save(img, name, folder=MC)
    # the rules under a screen's title and over its buttons: a brass line on a dark one
    for prefix in ("", "inworld_"):
        for name, rows in (("header_separator", (BRASS, EDGE)), ("footer_separator", (EDGE, BRASS))):
            img = Image.new("RGBA", (32, 2))
            px = img.load()
            for x in range(32):
                for y in range(2):
                    c = rows[y]
                    if c == BRASS and x % 16 == 8:
                        c = BRASS_HI
                    px[x, y] = rgba(c, 255 if c != EDGE else 200)
            save(img, prefix + name, folder=MC)
    # the strip behind the create-world tabs
    img = Image.new("RGBA", (32, 32))
    px = img.load()
    for y in range(32):
        for x in range(32):
            px[x, y] = rgba((10, 8, 12), 200)
    save(img, "tab_header_background", folder=MC)


def main():
    button()
    slider()
    text_field()
    checkbox()
    scroller()
    tabs()
    backgrounds()
    print("menu theme written")


if __name__ == "__main__":
    main()

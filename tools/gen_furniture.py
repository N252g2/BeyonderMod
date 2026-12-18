"""Tingen's doors and parlour furniture: textures, models, blockstates, loot, recipes, tags and names.

Run from the repo root:  python3 tools/gen_furniture.py
Uses the helpers of gen_city_blocks.py (same palette and rules). Original designs. The Java side
registers the same blocks in content/CityBlocks.java (doors are vanilla DoorBlocks; the rest are
block.TingenFacingBlock kinds: CHAIR, TABLE, BOOKCASE).
"""
import json
import os
import random
import sys
import zlib

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from gen_city_blocks import element as _element  # noqa: E402
from gen_city_blocks import (ASSETS, DATA, bs, horizontal, item_model, loot, model, new, planks,  # noqa: E402
                             rgb, save, wjson)

WALNUT = (92, 58, 36)
DARK = (54, 34, 22)
VELVET = (128, 30, 40)
BRASS = (198, 158, 72)
GREEN = (44, 86, 60)
ITEM_TEX = os.path.join(ASSETS, "textures", "item")


# ------------------------------------------------------------------ textures

def door(name, wood, top_glass=False, knob=True):
    """A four-panel Victorian door, as its bottom and top halves (16x16 each)."""
    for half in ("bottom", "top"):
        img, px = new()
        rnd = random.Random(zlib.crc32((name + half).encode()))
        for y in range(16):
            for x in range(16):
                k = 1.0 + (rnd.random() - 0.5) * 0.06
                c = rgb(wood, k)
                stile = x <= 2 or x >= 13 or 7 <= x <= 8          # the frame and the middle muntin
                rail = (half == "bottom" and (y >= 13 or y <= 1)) or (half == "top" and (y <= 1 or y >= 14))
                if not (stile or rail):
                    # a raised panel: lit edge top-left, shadow bottom-right
                    left = x in (3, 9)
                    right = x in (6, 12)
                    if y in (2,) or left:
                        c = rgb(wood, 1.18)
                    elif y in (12, 13) and half == "bottom" or right or (half == "top" and y == 13):
                        c = rgb(wood, 0.72)
                    else:
                        c = rgb(wood, 1.04 + (rnd.random() - 0.5) * 0.04)
                elif x in (2, 13):
                    c = rgb(wood, 0.82)                            # the frame's inner edge
                px[x, y] = c + (255,)
        if half == "top" and top_glass:
            # a glazed upper panel: clear glass with glazing bars
            for y in range(3, 12):
                for x in range(3, 13):
                    if x in (7, 8) or y == 7:
                        px[x, y] = rgb(wood, 0.9) + (255,)
                    else:
                        px[x, y] = (0, 0, 0, 0)
        if knob and half == "bottom":
            for (x, y, k) in ((11, 1, 1.3), (12, 1, 1.0), (11, 2, 0.85), (12, 2, 0.7)):
                px[x, y] = rgb(BRASS, k) + (255,)
            px[12, 4] = rgb(BRASS, 0.6) + (255,)                   # the keyhole plate
        save(img, f"{name}_{half}")
    # the item: both halves squeezed into a door shape
    top = Image.open(os.path.join(ASSETS, "textures", "block", f"{name}_top.png")).convert("RGBA")
    bot = Image.open(os.path.join(ASSETS, "textures", "block", f"{name}_bottom.png")).convert("RGBA")
    full = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    full.paste(top, (0, 0))
    full.paste(bot, (0, 16))
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    icon.paste(full.resize((8, 16), Image.NEAREST), (4, 0))
    os.makedirs(ITEM_TEX, exist_ok=True)
    icon.save(os.path.join(ITEM_TEX, name + ".png"))


def velvet():
    img, px = new()
    rnd = random.Random(7)
    for y in range(16):
        for x in range(16):
            k = 1.0 + 0.08 * ((x + y) % 4 == 0) - 0.06 * ((x - y) % 5 == 0) + (rnd.random() - 0.5) * 0.05
            if (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11), (8, 8)):
                k = 0.6                                          # buttoned
            px[x, y] = rgb(VELVET, k) + (255,)
    save(img, "parlour_velvet")


def books():
    """A bookcase front: two shelves of books in dull cloth and leather, walnut around them."""
    img, px = new()
    rnd = random.Random(23)
    colours = [(110, 34, 36), (40, 62, 90), (54, 80, 50), (120, 90, 50), (70, 40, 70), (150, 130, 96), (34, 34, 40)]
    for y in range(16):
        for x in range(16):
            px[x, y] = rgb(WALNUT, 0.95) + (255,)
    for shelf_top, shelf_bottom in ((1, 7), (9, 15)):
        x = 1
        while x < 15:
            w = rnd.choice((1, 2, 2, 3))
            h = rnd.choice((0, 0, 1, 2))
            c = rnd.choice(colours)
            for bx in range(x, min(15, x + w)):
                for by in range(shelf_top + h, shelf_bottom):
                    k = 1.15 if bx == x else 0.9 if bx == x + w - 1 else 1.0
                    if by == shelf_top + h + 1 or by == shelf_bottom - 2:
                        k *= 0.7 if w > 1 else 0.85              # bands on the spine
                    px[bx, by] = rgb(c, k) + (255,)
            x += w
        for bx in range(16):
            px[bx, shelf_bottom] = rgb(DARK, 1.0) + (255,)        # the shelf
    for by in range(16):
        px[0, by] = rgb(DARK, 1.1) + (255,)
        px[15, by] = rgb(DARK, 0.9) + (255,)
    save(img, "bookcase_front")


def brass():
    img, px = new()
    for y in range(16):
        for x in range(16):
            px[x, y] = rgb(BRASS, 1.15 - y * 0.03 + (0.1 if (x + y) % 7 == 0 else 0)) + (255,)
    save(img, "parlour_brass")


# ------------------------------------------------------------------ models and data

def door_json(name):
    t = {"bottom": f"beyonder:block/{name}_bottom", "top": f"beyonder:block/{name}_top"}
    for part in ("bottom_left", "bottom_left_open", "bottom_right", "bottom_right_open",
                 "top_left", "top_left_open", "top_right", "top_right_open"):
        model(f"{name}_{part}", {"parent": f"minecraft:block/door_{part}", "render_type": "minecraft:cutout", "textures": t})
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    variants = {}
    for facing, y0 in base.items():
        for half, h in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for opened in ("false", "true"):
                    y = y0
                    m = f"beyonder:block/{name}_{h}_{hinge}"
                    if opened == "true":
                        m += "_open"
                        y = (y0 + (90 if hinge == "left" else 270)) % 360
                    v = {"model": m}
                    if y:
                        v["y"] = y
                    variants[f"facing={facing},half={half},hinge={hinge},open={opened}"] = v
    bs(name, {"variants": variants})
    item_model(name, layer=f"beyonder:item/{name}")
    wjson(os.path.join(DATA, "beyonder", "loot_table", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"beyonder:{name}", "conditions": [
            {"condition": "minecraft:block_state_property", "block": f"beyonder:{name}", "properties": {"half": "lower"}}]}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": f"beyonder:blocks/{name}"})


def _fit(lo, hi):
    """Slides a UV span into the 0-16 sprite (pieces taller than a block would sample the atlas beyond it)."""
    span = hi - lo
    shift = -(lo // 16) * 16
    lo, hi = lo + shift, hi + shift
    if hi > 16:
        lo, hi = 16 - span, 16
    return lo, hi


def element(frm, to, tex, **kw):
    """gen_city_blocks.element with each face's UVs written out and kept inside the sprite."""
    e = _element(frm, to, tex, **kw)
    (x1, y1, z1), (x2, y2, z2) = frm, to
    default = {"down": (x1, 16 - z2, x2, 16 - z1), "up": (x1, z1, x2, z2),
               "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1), "south": (x1, 16 - y2, x2, 16 - y1),
               "west": (z1, 16 - y2, z2, 16 - y1), "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1)}
    for face, f in e["faces"].items():
        u1, v1, u2, v2 = default[face]
        u1, u2 = _fit(u1, u2)
        v1, v2 = _fit(v1, v2)
        f["uv"] = [round(u1, 3), round(v1, 3), round(u2, 3), round(v2, 3)]
    return e


def furniture_json():
    tex = {"w": "beyonder:block/walnut", "v": "beyonder:block/parlour_velvet", "b": "beyonder:block/parlour_brass"}
    # the chair faces north (its sitter looks north): back along the south edge
    model("parlour_chair", {"parent": "minecraft:block/block", "textures": {"particle": tex["w"], **tex}, "elements": [
        element([3, 0, 3], [4.5, 8, 4.5], "#w"), element([11.5, 0, 3], [13, 8, 4.5], "#w"),
        element([3, 0, 11.5], [4.5, 8, 13], "#w"), element([11.5, 0, 11.5], [13, 8, 13], "#w"),
        element([2.5, 8, 2.5], [13.5, 9, 13.5], "#w"),
        element([3, 9, 3], [13, 10.5, 12], "#v"),
        element([2.5, 9, 11.5], [4, 22, 13.5], "#w"), element([12, 9, 11.5], [13.5, 22, 13.5], "#w"),
        element([4, 12, 12], [12, 20.5, 13], "#v"),
        element([2.5, 20.5, 11.5], [13.5, 22, 13.5], "#w"),
        element([6.5, 22, 12], [9.5, 23, 13], "#w"),
    ]})
    horizontal("parlour_chair", "parlour_chair")
    model("parlour_table", {"parent": "minecraft:block/block", "textures": {"particle": tex["w"], **tex}, "elements": [
        element([1, 13, 1], [15, 15, 15], "#w"),
        element([2, 12, 2], [14, 13, 14], "#w"),
        element([6.5, 2, 6.5], [9.5, 12, 9.5], "#w"),
        element([5.5, 10.5, 5.5], [10.5, 12, 10.5], "#b"),
        element([5.5, 2, 5.5], [10.5, 3, 10.5], "#b"),
        element([2, 0, 7], [14, 2, 9], "#w"), element([7, 0, 2], [9, 2, 14], "#w"),
    ]})
    horizontal("parlour_table", "parlour_table")
    model("bookcase", {"parent": "minecraft:block/orientable", "textures": {
        "top": "beyonder:block/walnut", "front": "beyonder:block/bookcase_front", "side": "beyonder:block/walnut"}})
    horizontal("bookcase", "bookcase")
    for n in ("parlour_chair", "parlour_table", "bookcase"):
        item_model(n)
        loot(n)


def recipes():
    out = os.path.join(DATA, "beyonder", "recipe")

    def shaped(name, pattern, key, count=1):
        wjson(os.path.join(out, name + ".json"), {"type": "minecraft:crafting_shaped", "category": "building",
                                                  "pattern": pattern, "key": {k: {"item": v} for k, v in key.items()},
                                                  "result": {"id": f"beyonder:{name}", "count": count}})
    shaped("walnut_door", ["PP", "PN", "PP"], {"P": "minecraft:dark_oak_planks", "N": "minecraft:gold_nugget"}, 3)
    shaped("green_door", ["PP", "PD", "PP"], {"P": "minecraft:oak_planks", "D": "minecraft:green_dye"}, 3)
    shaped("parlour_chair", ["P  ", "PWP", "S S"], {"P": "minecraft:dark_oak_planks", "W": "minecraft:red_wool", "S": "minecraft:stick"}, 2)
    shaped("parlour_table", ["SSS", " T ", " T "], {"S": "minecraft:dark_oak_slab", "T": "minecraft:stick"})
    shaped("bookcase", ["PBP", "PBP", "PBP"], {"P": "minecraft:dark_oak_planks", "B": "minecraft:book"})


def tags_and_names(names):
    def add_tag(path, values):
        full = os.path.join(DATA, path)
        old = json.load(open(full)) if os.path.exists(full) else {"replace": False, "values": []}
        for v in values:
            if v not in old["values"]:
                old["values"].append(v)
        wjson(full, old)
    add_tag("minecraft/tags/block/mineable/axe.json", [f"beyonder:{n}" for n in names])
    doors = [f"beyonder:{n}" for n in names if n.endswith("_door")]
    for t in ("minecraft/tags/block/wooden_doors.json", "minecraft/tags/item/wooden_doors.json"):
        add_tag(t, doors)
    lp = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(lp))
    for n, t in names.items():
        lang[f"block.beyonder.{n}"] = t
    with open(lp, "w") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")


if __name__ == "__main__":
    planks("walnut", WALNUT, 41, weathered=False)
    door("walnut_door", WALNUT)
    door("green_door", GREEN, top_glass=True)
    velvet()
    books()
    brass()
    door_json("walnut_door")
    door_json("green_door")
    furniture_json()
    recipes()
    names = {"walnut_door": "Walnut Door", "green_door": "Green Door", "parlour_chair": "Parlour Chair",
             "parlour_table": "Parlour Table", "bookcase": "Bookcase"}
    tags_and_names(names)
    print("furniture:", " ".join(names))

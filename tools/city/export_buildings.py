"""Exports one of each kind of Tingen building as a structure, for /beyonder build <name>.

Run from the repo root:  python3 tools/city/export_buildings.py
Output: src/main/resources/data/beyonder/structure/tingen/<name>.nbt

These are the city's own designs (buildings.py and interiors.py), built once with a fixed seed and
given windows on both side walls, since they stand alone. The ground layer under each goes in too,
one block below the floor, so the front step lands on the pavement. Cells a building leaves
alone are simply left out of the structure, so placing it keeps whatever was there.
"""
import os
import random
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import buildings as B          # noqa: E402
import structure_nbt as NBT    # noqa: E402
from world import KEEP, P, split  # noqa: E402

OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "beyonder", "structure", "tingen")


def standalone(make, storeys, style_name):
    """A terrace building with windows on both end walls."""
    def build(rng):
        st = B.style(rng, style_name)
        v = make(rng, st, "left")
        B.end_windows(v, v.w, v.d, storeys, st, rng, "right")
        return v
    return build


BUILDINGS = {
    "terrace_house": standalone(lambda r, st, end: B.terrace_house(r, 6, 12, st, 3, oriel=True, lamp=True, end=end), 3, "daffodil"),
    "terrace_house_bay": standalone(lambda r, st, end: B.terrace_house(r, 7, 12, st, 3, bay=True, dormer=True, end=end), 3, "red"),
    "shop": standalone(lambda r, st, end: B.shop_house(r, 7, 12, st, 3, end=end), 3, "red"),
    "pub": standalone(lambda r, st, end: B.pub(r, 9, 13, st, 3, end=end), 3, "stock"),
    "tenement": standalone(lambda r, st, end: B.tenement(r, 11, 13, st, 5, end=end), 5, "soot"),
    "townhouse": standalone(lambda r, st, end: B.townhouse(r, 9, 16, st, 4, end=end), 4, "stucco"),
    "warehouse": standalone(lambda r, st, end: B.warehouse(r, 13, 18, st, 4, end=end), 4, "soot"),
    "villa": lambda r: B.villa(r, 22, 26, B.style(r, "stucco"), 2),
    "shack": lambda r: B.shack(r, 6, 7),
    "factory": lambda r: B.factory(r, 20, 22, B.style(r, "soot")),
}


def export(name, vol):
    sx, sy, sz = vol.w, vol.h + 1, vol.d
    signs = {(x, y, z): lines for x, y, z, lines in vol.signs}
    blocks = []
    used_top = 0
    for z in range(vol.d):
        for x in range(vol.w):
            g = int(vol.ground[z, x])
            if g != KEEP:
                blocks.append((x, 0, z, split(P.states[g]), None))
            for y in range(vol.h):
                i = int(vol.a[y, z, x])
                if i == KEEP:
                    continue
                state = split(P.states[i])
                if state[0] != "minecraft:air":
                    used_top = max(used_top, y + 1)
                lines = signs.get((x, y, z))
                blocks.append((x, y + 1, z, state, NBT.sign_nbt(state[0], lines) if lines else None))
    # trim the empty sky above the roof
    sy = used_top + 1
    blocks = [b for b in blocks if b[1] < sy]
    NBT.write((sx, sy, sz), blocks, os.path.join(OUT, name + ".nbt"))
    return sx, sy, sz


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, make in BUILDINGS.items():
        vol = make(random.Random(name))
        size = export(name, vol)
        print(f"{name}: {size[0]} x {size[2]}, {size[1]} high, {len(vol.signs)} signs")


if __name__ == "__main__":
    main()

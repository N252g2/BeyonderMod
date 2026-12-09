"""Draws Tingen as an inked city plan for the Tab menu's map: streets left as clean paper, buildings
hatched in sepia with ink outlines, parks washed olive with trees dotted in, water washed grey-green
with ripple lines and inked banks, all on aged paper. One pixel per block, the same size as the city.

Called by build_city.py once the city is generated. Writes
src/main/resources/assets/beyonder/textures/gui/map/tingen.png and the labels the game letters on top
(street, river, district and landmark names with where they go) to
src/main/resources/assets/beyonder/map/tingen.json.
"""
import json
import math
import os

import numpy as np
from PIL import Image
from scipy import ndimage

from world import P, split

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "beyonder")
PNG = os.path.join(RES, "textures", "gui", "map", "tingen.png")
JSON = os.path.join(RES, "map", "tingen.json")

PAPER = np.array([233, 220, 188], np.float32)
PAPER_DARK = np.array([214, 196, 158], np.float32)
ROAD = np.array([241, 232, 207], np.float32)
PAVEMENT = np.array([226, 212, 178], np.float32)
BUILDING = np.array([196, 174, 132], np.float32)
HATCH = np.array([140, 112, 78], np.float32)
INK = np.array([52, 40, 30], np.float32)
PARK = np.array([200, 202, 158], np.float32)
TREE = np.array([112, 122, 78], np.float32)
WATER = np.array([176, 190, 184], np.float32)
WATER_LINE = np.array([132, 150, 148], np.float32)
WATER_EDGE = np.array([62, 76, 82], np.float32)

# landmarks worth a name on the map (the Nighthawks' hall under the cathedral is not one of them)
PLACES = {
    "cathedral": "Saint Selena's Cathedral", "city_hall": "City Hall", "station": "Tingen Station",
    "university": "Khoy University", "market": "Market", "cemetery": "Raphael Cemetery", "gardens": "The Gardens",
    "opera": "Opera House", "tingen_university": "Tingen University", "docks": "The Docks", "works": "Ironworks",
    "brickfields": "Brickfields", "westbrook": "Westbrook", "eastwharf": "East Wharf", "asylum": "Asylum",
    "gaol": "Gaol", "blackthorn": "Blackthorn Security",
}
# districts, in the inner city's coordinates
DISTRICTS = [
    ("West Borough", 150, 330), ("Golden Indus", 380, 420), ("East Borough", 560, 300), ("Northside", 430, 60),
    ("South Bank", 330, 540), ("The Villas", 150, 600),
]


def kinds(cv, g):
    """Per column: 0 ground, 1 road, 2 pavement, 3 building, 4 park, 5 tree, 6 water."""
    a = cv.a
    h, d, w = a.shape
    solid = a != 0
    top = h - 1 - np.argmax(solid[::-1], axis=0)
    ids = np.take_along_axis(a, top[None], axis=0)[0]
    names = {}
    for i in np.unique(ids):
        names[int(i)] = split(P.states[int(i)])[0].replace("minecraft:", "") if int(i) < len(P.states) else ""
    leaves = np.vectorize(lambda i: names.get(int(i), "").endswith("leaves"))(ids)
    grass = np.vectorize(lambda i: names.get(int(i), "") in ("grass_block", "moss_block", "moss_carpet", "short_grass",
                                                              "tall_grass", "fern", "podzol"))(ids)
    k = np.zeros((d, w), np.uint8)
    k[(g.cell == 1) | (g.cell == 4) | (g.cell == 5)] = 2
    k[(g.cell == 3) | (g.cell == 2)] = 1
    raised = top >= cv.street + 2
    k[grass & ~raised] = 4
    k[raised & ~leaves] = 3
    k[leaves] = 5
    k[g.water] = 6
    return k


def render(cv, g, marks, inner_rivers, off):
    k = kinds(cv, g)
    d, w = k.shape
    rng = np.random.default_rng(7)
    noise = ndimage.gaussian_filter(rng.random((d, w)).astype(np.float32), 6)
    noise = (noise - noise.min()) / max(1e-6, noise.max() - noise.min())
    yy, xx = np.mgrid[0:d, 0:w]
    edge = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, d - 1 - yy)) / 60.0
    age = np.clip(0.55 * noise + 0.6 * (1 - np.clip(edge, 0, 1)) ** 2, 0, 1)[..., None]
    img = PAPER * (1 - age * 0.5) + PAPER_DARK * (age * 0.5)

    def paint(mask, colour):
        img[mask] = colour

    paint(k == 1, ROAD)
    paint(k == 2, PAVEMENT)
    park = k == 4
    img[park] = img[park] * 0.35 + PARK * 0.65
    stipple = park & (rng.random((d, w)) < 0.06)
    paint(stipple, TREE)
    # buildings: a sepia fill, hatched on the diagonal, with an ink outline
    b = k == 3
    paint(b, BUILDING)
    paint(b & ((xx + yy) % 4 == 0), HATCH)
    outline = b & ~ndimage.binary_erosion(b)
    paint(outline, INK)
    # trees: little round crowns with a dark rim
    t = k == 5
    crowns = ndimage.binary_dilation(t, iterations=1) & ~b
    paint(crowns, TREE)
    paint(crowns & ~ndimage.binary_erosion(crowns), TREE * 0.7)
    # water: a wash, ripple lines, inked banks
    wtr = k == 6
    paint(wtr, WATER)
    paint(wtr & (yy % 5 == 0) & (((xx // 9) + (yy // 5)) % 3 != 0), WATER_LINE)
    bank = ndimage.binary_dilation(wtr) & ~wtr
    paint(bank, WATER_EDGE)
    # quay walls and promenades get a fine rule
    paint(g.wall & ~wtr, INK * 1.2)
    out = np.clip(img, 0, 255).astype(np.uint8)
    os.makedirs(os.path.dirname(PNG), exist_ok=True)
    Image.fromarray(out, "RGB").save(PNG, optimize=True)

    labels = []
    for st in g.streets:
        length = st.b - st.a
        spots = (0.5,) if length < 320 else (0.25, 0.75)
        for f in spots:
            m = st.a + length * f
            x, z = (m, st.c) if st.axis == "x" else (st.c, m)
            labels.append({"t": st.name, "x": round(x), "z": round(z), "a": 0 if st.axis == "x" else 90,
                           "k": "avenue" if st.kind == "avenue" else "street"})
    for name, line in inner_rivers:
        i = len(line) // 2
        (x0, z0), (x1, z1) = line[max(0, i - 3)], line[min(len(line) - 1, i + 3)]
        ang = math.degrees(math.atan2(z1 - z0, x1 - x0))
        if ang > 90:
            ang -= 180
        if ang < -90:
            ang += 180
        labels.append({"t": name, "x": round(float(line[i][0]) + off), "z": round(float(line[i][1]) + off),
                       "a": round(ang), "k": "river"})
    for name, x, z in DISTRICTS:
        labels.append({"t": name, "x": x + off, "z": z + off, "a": 0, "k": "district"})
    for key, name in PLACES.items():
        if key in marks:
            x, _, z, _ = marks[key]
            labels.append({"t": name, "x": int(x), "z": int(z), "a": 0, "k": "place"})
    os.makedirs(os.path.dirname(JSON), exist_ok=True)
    with open(JSON, "w") as f:
        json.dump({"width": int(w), "depth": int(d), "labels": labels}, f, indent=1)
        f.write("\n")
    print(f"map plan: {w}x{d}, {len(labels)} labels")

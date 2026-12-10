"""Previews first-person weapon poses offline: draws an item model as the game would in the right hand
(vanilla's hand placement, the model's first-person display transform) after a combat pose's offset and
turn about the grip, projected with the hand camera (70 degree vertical field of view, 16:9).

    python3 tools/fp_preview.py longsword "0,0,0,0,0,0" "-0.28,0.12,0.08,-10,10,65" ...   -> /tmp/fp_preview.png

Each pose is dx,dy,dz,rx,ry,rz[,roll] exactly as in client/combat/CombatClips (view space; degrees; roll turns
the weapon about its own length first).
Used to tune the first-person keys without starting the game; the Combat check confirms in game.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "beyonder")
W, H = 960, 540
PIVOT = np.array([0.6, -0.58, -0.74])


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]])


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]])


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]])


def tr(x, y, z):
    m = np.eye(4)
    m[:3, 3] = [x, y, z]
    return m


def sc(s):
    return np.diag([s[0], s[1], s[2], 1.0])


def colour(model, ref):
    key = ref.lstrip("#")
    path = model["textures"][key].split(":")[1]
    im = Image.open(os.path.join(ROOT, "textures", path + ".png")).convert("RGB").resize((1, 1), Image.BOX)
    return im.getpixel((0, 0))


def faces(el):
    (x1, y1, z1), (x2, y2, z2) = el["from"], el["to"]
    c = [(x1, y1, z1), (x2, y1, z1), (x2, y2, z1), (x1, y2, z1), (x1, y1, z2), (x2, y1, z2), (x2, y2, z2), (x1, y2, z2)]
    quads = [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (3, 2, 6, 7), (0, 3, 7, 4), (1, 2, 6, 5)]
    shade = [0.8, 0.8, 0.5, 1.0, 0.6, 0.6]
    rot = el.get("rotation")
    pts = np.array(c, dtype=float)
    if rot:
        o = np.array(rot["origin"], dtype=float)
        a = math.radians(rot["angle"])
        m = {"x": rx(a), "y": ry(a), "z": rz(a)}[rot["axis"]][:3, :3]
        pts = (pts - o) @ m.T + o
    return [(pts[list(q)], s) for q, s in zip(quads, shade)]


def pose_matrix(p):
    dx, dy, dz, ax, ay, az = p[:6]
    roll = p[6] if len(p) > 6 else 0.0
    return (tr(dx, dy, dz) @ tr(*PIVOT) @ ry(math.radians(ay)) @ rx(math.radians(ax)) @ rz(math.radians(az))
            @ ry(math.radians(roll)) @ tr(*(-PIVOT)))


def render(name, poses, out):
    model = json.load(open(os.path.join(ROOT, "models", "item", name + ".json")))
    d = model["display"]["firstperson_righthand"]
    disp = (tr(*(np.array(d["translation"]) / 16.0)) @ rx(math.radians(d["rotation"][0])) @ ry(math.radians(d["rotation"][1]))
            @ rz(math.radians(d["rotation"][2])) @ sc(d["scale"]) @ tr(-0.5, -0.5, -0.5) @ sc([1 / 16.0] * 3))
    hand = tr(0.56, -0.52, -0.72)
    f = 1.0 / math.tan(math.radians(70) / 2)
    cols = min(len(poses), 3)
    rows = (len(poses) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * W // 2, rows * H // 2), (40, 44, 52))
    for i, p in enumerate(poses):
        img = Image.new("RGB", (W, H), (150, 160, 170))
        dr = ImageDraw.Draw(img)
        dr.line([(W / 2 - 8, H / 2), (W / 2 + 8, H / 2)], fill=(255, 255, 255))
        dr.line([(W / 2, H / 2 - 8), (W / 2, H / 2 + 8)], fill=(255, 255, 255))
        m = pose_matrix(p) @ hand @ disp
        polys = []
        for el in model["elements"]:
            col = colour(model, el["faces"]["north"]["texture"])
            for quad, shade in faces(el):
                v = np.c_[quad, np.ones(4)] @ m.T
                if np.any(v[:, 2] > -0.05):
                    continue
                xs = W / 2 + (v[:, 0] / -v[:, 2]) * f * H / 2
                ys = H / 2 - (v[:, 1] / -v[:, 2]) * f * H / 2
                polys.append((v[:, 2].mean(), list(zip(xs, ys)), tuple(int(c * shade) for c in col)))
        for _, pts, col in sorted(polys, key=lambda t: t[0]):
            dr.polygon(pts, fill=col, outline=tuple(max(0, c - 30) for c in col))
        dr.text((6, 6), ",".join(f"{x:g}" for x in p), fill=(0, 0, 0))
        sheet.paste(img.resize((W // 2, H // 2)), ((i % cols) * W // 2, (i // cols) * H // 2))
    sheet.save(out)


if __name__ == "__main__":
    weapon = sys.argv[1]
    poses = [tuple(float(x) for x in a.split(",")) for a in sys.argv[2:]] or [(0, 0, 0, 0, 0, 0)]
    render(weapon, poses, "/tmp/fp_preview.png")
    print("/tmp/fp_preview.png")

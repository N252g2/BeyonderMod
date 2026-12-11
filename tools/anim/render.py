#!/usr/bin/env python3
"""Draws AnimHarness frames: a Minecraft-shaped player (the game's own part sizes and pivots), posed
exactly as client.PlayerAnimator will pose it, for every bearing side by side.

    python3 tools/anim/render.py /tmp/anim/frames.json /tmp/anim/out [scenario ...]

Writes <scenario>.gif (all bearings, a three-quarter view above a side view) and <scenario>.png (a
sheet of key frames, for reading at a glance).
"""
import json
import math
import os
import sys

import cairocffi as cairo
import numpy as np
from PIL import Image

BEARINGS = ["NATURAL", "GENTLEMAN", "LADY", "DOCKHAND", "SCHOLAR"]
LABELS = {"NATURAL": "Natural", "GENTLEMAN": "Gentleman", "LADY": "Lady", "DOCKHAND": "Dockhand", "SCHOLAR": "Scholar"}

SKIN = (226, 186, 152)
HAIR = (70, 48, 34)
COLOURS = {  # coat, trousers, shoes, hat
    "NATURAL": ((112, 104, 96), (64, 62, 70), (40, 32, 28), None),
    "GENTLEMAN": ((40, 40, 48), (58, 56, 66), (24, 22, 22), "top"),
    "LADY": ((118, 40, 58), (96, 34, 50), (40, 28, 30), "bun"),
    "DOCKHAND": ((120, 86, 56), (70, 66, 78), (52, 38, 28), "cap"),
    "SCHOLAR": ((52, 72, 58), (60, 56, 52), (36, 30, 26), "specs"),
}

# part: pivot-relative boxes (from, size, colour key)
def part_boxes(bearing):
    coat, trousers, shoes, hat = COLOURS[bearing]
    head = [((-4, -8, -4), (8, 8, 8), SKIN), ((-4.25, -8.3, -4.25), (8.5, 2.6, 8.5), HAIR),
            ((-4.25, -8.3, 1.5), (8.5, 7.5, 2.8), HAIR),
            ((-3.0, -4.6, -4.25), (1.6, 1.2, 0.3), (30, 26, 30)), ((1.4, -4.6, -4.25), (1.6, 1.2, 0.3), (30, 26, 30))]
    if hat == "top":
        head += [((-3.3, -15.2, -3.3), (6.6, 7.2, 6.6), (26, 24, 28)), ((-5.2, -8.8, -5.2), (10.4, 0.8, 10.4), (26, 24, 28))]
    elif hat == "bun":
        head += [((-1.8, -10.4, 2.0), (3.6, 3.4, 3.4), HAIR)]
    elif hat == "cap":
        head += [((-4.6, -9.2, -4.6), (9.2, 1.9, 9.2), (78, 70, 62)), ((-4.0, -7.6, -7.4), (8, 0.6, 3.0), (78, 70, 62))]
    elif hat == "specs":
        head += [((-3.4, -5.0, -4.5), (2.4, 1.8, 0.3), (180, 170, 120)), ((1.0, -5.0, -4.5), (2.4, 1.8, 0.3), (180, 170, 120))]
    body = [((-4, 0, -2), (8, 12, 4), coat), ((-1.2, 0.2, -2.2), (2.4, 5, 0.3), (220, 216, 204))]
    rarm = [((-3, -2, -2), (4, 9, 4), coat), ((-3, 7, -2), (4, 3, 4), SKIN)]
    larm = [((-1, -2, -2), (4, 9, 4), coat), ((-1, 7, -2), (4, 3, 4), SKIN)]
    leg = [((-2, 0, -2), (4, 9.5, 4), trousers), ((-2, 9.5, -2.4), (4, 2.5, 4.4), shoes)]
    return [head, body, rarm, larm, leg, leg]


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


FACES = [  # corner indices of a box and their outward normal
    ((0, 1, 3, 2), (-1, 0, 0)), ((4, 6, 7, 5), (1, 0, 0)),
    ((0, 4, 5, 1), (0, -1, 0)), ((2, 3, 7, 6), (0, 1, 0)),
    ((0, 2, 6, 4), (0, 0, -1)), ((1, 5, 7, 3), (0, 0, 1)),
]


def box_corners(frm, size):
    x0, y0, z0 = frm
    sx, sy, sz = size
    return np.array([[x0 + i * sx, y0 + j * sy, z0 + k * sz] for i in (0, 1) for j in (0, 1) for k in (0, 1)], dtype=float)


class Scene:
    def __init__(self):
        self.quads = []   # (points (4,3) world, normal (3,), colour, alpha)

    def box(self, frm, size, colour, to_world, rot, alpha=1.0):
        pts = to_world(box_corners(frm, size))
        for idx, n in FACES:
            self.quads.append((pts[list(idx)], rot @ np.array(n, dtype=float), colour, alpha))


def model_to_frame(points, root, flat):
    """Model pixels -> the renderer's frame (blocks, y up, front -z), then the root and any lying flat."""
    f = np.stack([-points[:, 0] / 16.0, 1.501 - points[:, 1] / 16.0, points[:, 2] / 16.0], axis=1)
    rootx, rooty, rootz, pitch, roll, yaw = root
    m = rx(-pitch) @ rz(-roll)
    f = f @ m.T + np.array([rootx, rooty, -rootz])
    f = f @ ry(-math.radians(yaw)).T
    return flat(f)


def build(frame, bearing, scenario):
    scene = Scene()
    boxes = part_boxes(bearing)
    root = frame["root"]
    flat = lambda f: f
    flat_rot = np.eye(3)
    if frame["swim"] > 0.5:
        r = rx(math.radians(-90))
        flat = lambda f: (f + np.array([0, -1.0, 0.3])) @ r.T + np.array([0, 0.45, 0])
        flat_rot = r
    elif frame["fly"] > 0.5:
        r = rx(math.radians(-90))
        flat = lambda f: f @ r.T + np.array([0, 0.9, 0])
        flat_rot = r
    elif frame["sleep"] > 0.5:
        r = rx(math.radians(90))
        flat = lambda f: f @ r.T + np.array([0, 0.56, -0.9])
        flat_rot = r
    elif scenario == "jump":
        flat = lambda f: f + np.array([0, frame["y"], 0])
    elif frame["ride"] > 0.5:
        flat = lambda f: f + np.array([0, 0.5 if scenario == "ride" else 0.1, 0])
    base_rot = flat_rot @ ry(-math.radians(root[5])) @ rx(-root[3]) @ rz(-root[4])
    # the frame's x flips the model's, so a model rotation shows mirrored; fold that into the shading normals
    flipm = np.diag([-1.0, -1.0, 1.0])
    for i, p in enumerate(frame["parts"]):
        x, y, z, xr, yr, zr = p
        R = rz(zr) @ ry(yr) @ rx(xr)
        pos = np.array([x, y, z])
        to_world = lambda pts, R=R, pos=pos: model_to_frame(pts @ R.T + pos, root, flat)
        rot = base_rot @ flipm @ R
        for frm, size, col in boxes[i]:
            scene.box(frm, size, col, to_world, rot)
        if i in (2, 3):
            side = frame["right"] if i == 2 else frame["left"]
            item(scene, side, R, pos, root, flat, base_rot @ flipm, frame.get("blade") if i == 2 else None, i == 2)
    props(scene, frame, scenario)
    return scene


def quat(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def item(scene, kind, R, pos, root, flat, rot0, blade, right):
    if not kind:
        return
    hand = np.array([-1.0 if right else 1.0, 9.5, 0.0])
    # held items point forward from the fist and 10 degrees down the arm (anim.Blade.REST), turned by the blade's lie
    T = R @ quat(blade or [0, 0, 0, 1]) @ rx(math.radians(10))
    to_world = lambda pts: model_to_frame(pts @ T.T + (R @ hand) + pos, root, flat)
    rot = rot0 @ T
    if kind == "sword":
        scene.box((-0.5, -0.6, 0.5), (1.0, 1.2, 2.6), (90, 60, 40), to_world, rot)
        scene.box((-2.4, -0.6, -2.4), (4.8, 1.2, 1.0), (196, 160, 70), to_world, rot)
        scene.box((-0.6, -0.3, -16.5), (1.2, 0.6, 14.2), (200, 204, 214), to_world, rot)
    elif kind == "gun":
        scene.box((-0.6, -0.8, -1.5), (1.2, 3.5, 2.4), (90, 60, 40), to_world, rot)
        scene.box((-0.6, -1.6, -7.5), (1.2, 1.4, 6.5), (60, 60, 66), to_world, rot)
    elif kind == "torch":
        scene.box((-0.5, -0.5, -7.0), (1.0, 1.0, 8.0), (110, 80, 50), to_world, rot)
        scene.box((-0.8, -0.8, -9.0), (1.6, 1.6, 2.0), (255, 190, 60), to_world, rot)
    elif kind == "lantern":
        scene.box((-0.3, -0.3, -1.5), (0.6, 0.6, 1.5), (50, 50, 50), to_world, rot)
        scene.box((-2.0, 0.0, -4.5), (4.0, 5.0, 4.0), (60, 56, 52), to_world, rot)
        scene.box((-1.4, 0.8, -3.9), (2.8, 3.4, 2.8), (255, 200, 90), to_world, rot)
    elif kind == "item":
        scene.box((-1.6, -1.6, -3.6), (3.2, 3.2, 3.2), (150, 120, 90), to_world, rot)


def props(scene, frame, scenario):
    ident = lambda pts: pts
    if scenario == "climb":
        yaw = ry(-math.radians(frame["root"][5]))
        to_world = lambda pts: (pts / 16.0) @ yaw.T
        off = (frame["y"] * 16.0) % 4.0
        for side in (-7.0, 6.0):
            scene.box((side, -4, -7.0), (1.0, 40, 1.0), (120, 88, 52), to_world, yaw)
        for k in range(11):
            yy = k * 4.0 - off - 4
            if -4 <= yy <= 34:
                scene.box((-7.0, yy, -7.0), (14.0, 0.8, 0.8), (140, 104, 64), to_world, yaw)
    if scenario == "ride":
        to_world = lambda pts: pts / 16.0
        I = np.eye(3)
        scene.box((-5, 8, -13), (10, 12, 26), (120, 84, 56), to_world, I)
        scene.box((-3, 14, -24), (6, 14, 8), (120, 84, 56), to_world, I)
        for lx, lz in ((-4.5, -11), (1.5, -11), (-4.5, 8), (1.5, 8)):
            scene.box((lx, 0, lz), (3, 8, 3), (104, 72, 48), to_world, I)
    if scenario == "boat":
        to_world = lambda pts: pts / 16.0
        I = np.eye(3)
        scene.box((-10, 0, -18), (20, 2, 36), (130, 96, 60), to_world, I)
        scene.box((-10, 2, -18), (2, 6, 36), (140, 104, 66), to_world, I)
        scene.box((8, 2, -18), (2, 6, 36), (140, 104, 66), to_world, I)
    if scenario == "sleep":
        to_world = lambda pts: pts / 16.0
        I = np.eye(3)
        scene.box((-8, 0, -16), (16, 9, 32), (170, 40, 40), to_world, I)
        scene.box((-8, 9, -16), (16, 0.5, 32), (230, 228, 220), to_world, I)


def water_level(frame, scenario):
    if scenario in ("wade",):
        return 0.6
    if scenario == "tread":
        return 1.45
    if scenario == "swim":
        return 0.95
    return None


def draw(ctx, scene, view_yaw, view_pitch, cx, cy, scale, water=None):
    cam = rx(math.radians(view_pitch)) @ ry(math.radians(view_yaw))
    light = np.array([-0.45, 0.65, -0.62])
    light /= np.linalg.norm(light)
    # ground shadow
    ctx.save()
    ctx.translate(cx, cy)
    ctx.scale(1.0, 0.28)
    ctx.arc(0, 0, scale * 0.42, 0, 2 * math.pi)
    ctx.restore()
    ctx.set_source_rgba(0, 0, 0, 0.18)
    ctx.fill()
    items = []
    for pts, n, col, alpha in scene.quads:
        c = pts @ cam.T
        nc = cam @ n
        if nc[2] >= -1e-6:
            continue
        depth = c[:, 2].mean()
        shade = 0.5 + 0.5 * max(0.0, float(nc @ light))
        items.append((depth, c, col, shade, alpha))
    items.sort(key=lambda t: -t[0])
    for depth, c, col, shade, alpha in items:
        ctx.move_to(cx - c[0, 0] * scale, cy - c[0, 1] * scale)
        for k in range(1, 4):
            ctx.line_to(cx - c[k, 0] * scale, cy - c[k, 1] * scale)
        ctx.close_path()
        ctx.set_source_rgba(col[0] / 255 * shade, col[1] / 255 * shade, col[2] / 255 * shade, alpha)
        ctx.fill_preserve()
        ctx.set_source_rgba(0.08, 0.06, 0.06, 0.55)
        ctx.set_line_width(0.6)
        ctx.stroke()
    if water is not None:
        pts = np.array([[-0.9, water, -0.9], [0.9, water, -0.9], [0.9, water, 0.9], [-0.9, water, 0.9]]) @ cam.T
        ctx.move_to(cx - pts[0, 0] * scale, cy - pts[0, 1] * scale)
        for k in range(1, 4):
            ctx.line_to(cx - pts[k, 0] * scale, cy - pts[k, 1] * scale)
        ctx.close_path()
        ctx.set_source_rgba(0.25, 0.45, 0.75, 0.35)
        ctx.fill()
        # the water's front face down to the ground
        quad = np.array([[-0.9, water, -0.9], [0.9, water, -0.9], [0.9, 0, -0.9], [-0.9, 0, -0.9]]) @ cam.T
        ctx.move_to(cx - quad[0, 0] * scale, cy - quad[0, 1] * scale)
        for k in range(1, 4):
            ctx.line_to(cx - quad[k, 0] * scale, cy - quad[k, 1] * scale)
        ctx.close_path()
        ctx.set_source_rgba(0.2, 0.4, 0.7, 0.28)
        ctx.fill()


CELL_W, CELL_H, LABEL = 210, 250, 26
VIEWS = [(30.0, 12.0), (90.0, 6.0)]  # three-quarter front, side


def render_frame(frames_by_bearing, index, scenario):
    w, h = CELL_W * len(BEARINGS), LABEL + CELL_H * len(VIEWS)
    surf = cairo.ImageSurface(cairo.FORMAT_RGB24, w, h)
    ctx = cairo.Context(surf)
    ctx.set_source_rgb(0.93, 0.91, 0.87)
    ctx.paint()
    ctx.set_source_rgb(0.18, 0.15, 0.14)
    ctx.select_font_face("DejaVu Sans", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
    ctx.set_font_size(14)
    for col, b in enumerate(BEARINGS):
        frames = frames_by_bearing[b]
        frame = frames[min(index, len(frames) - 1)]
        text = LABELS[b]
        ext = ctx.text_extents(text)
        ctx.set_source_rgb(0.18, 0.15, 0.14)
        ctx.move_to(col * CELL_W + (CELL_W - ext[2]) / 2, 18)
        ctx.show_text(text)
        scene = build(frame, b, scenario)
        for row, (vy, vp) in enumerate(VIEWS):
            cx = col * CELL_W + CELL_W / 2
            cy = LABEL + row * CELL_H + CELL_H - 22
            draw(ctx, scene, vy, vp, cx, cy, 98.0, water_level(frame, scenario))
    ctx.set_source_rgb(0.4, 0.36, 0.34)
    ctx.set_font_size(11)
    ctx.move_to(6, h - 6)
    ctx.show_text(f"{scenario}  t={index}")
    buf = surf.get_data()
    arr = np.ndarray((h, w, 4), np.uint8, buf)[:, :, [2, 1, 0]].copy()
    return Image.fromarray(arr)


def main():
    src, out = sys.argv[1], sys.argv[2]
    only = set(sys.argv[3:])
    os.makedirs(out, exist_ok=True)
    data = json.load(open(src))
    by = {}
    for anim in data:
        by.setdefault(anim["scenario"], {})[anim["bearing"]] = anim["frames"]
    for scenario, frames_by_bearing in by.items():
        if only and scenario not in only:
            continue
        n = max(len(f) for f in frames_by_bearing.values())
        step = 2 if n > 120 else 1
        images = [render_frame(frames_by_bearing, i, scenario) for i in range(0, n, step)]
        pal = [im.convert("P", palette=Image.ADAPTIVE, colors=96) for im in images]
        pal[0].save(os.path.join(out, scenario + ".gif"), save_all=True, append_images=pal[1:], duration=50 * step, loop=0,
                    disposal=1)
        picks = [int(round(k * (len(images) - 1) / 5)) for k in range(6)]
        sheet_w = images[0].width // 2
        thumbs = [im.resize((im.width // 2, im.height // 2), Image.LANCZOS) for im in (images[p] for p in picks)]
        sheet = Image.new("RGB", (sheet_w * 2, thumbs[0].height * 3), (255, 255, 255))
        for k, th in enumerate(thumbs):
            sheet.paste(th, ((k % 2) * sheet_w, (k // 2) * th.height))
        sheet.save(os.path.join(out, scenario + ".png"))
        print(scenario, len(images), "frames")


if __name__ == "__main__":
    main()

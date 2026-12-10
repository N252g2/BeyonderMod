"""A software render of the Corrupted, for checking shapes and textures without starting the game.

Rays are cast through every pixel (orthographic) against every cube in its own frame, so depth is exact;
a see-through texel lets the ray on to the cube's far side (Minecraft draws both sides of a card and the
insides of a frayed box), and the glow sheet is added full-bright on top, as the game does. Lighting
copies Minecraft's two entity lights.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

from rig import faces, owners, transforms

VIEWS = [("front", 0, 10), ("three_quarter", 35, 14), ("side", 90, 6), ("back", 200, 14)]
L0 = np.array([0.2, 1.0, -0.7]) / np.linalg.norm([0.2, 1.0, -0.7])
L1 = np.array([-0.2, 1.0, 0.7]) / np.linalg.norm([-0.2, 1.0, 0.7])
FACE_OF = {(0, True): "right", (0, False): "left", (1, True): "top", (1, False): "bottom", (2, True): "front", (2, False): "back"}


def _basis(yaw, pitch):
    a, b = math.radians(yaw), math.radians(pitch)
    ca, sa, cb, sb = math.cos(a), math.sin(a), math.cos(b), math.sin(b)
    rx = np.array([ca, 0, sa])
    ry = np.array([sa * sb, cb, -ca * sb])
    d = np.array([-sa * cb, sb, ca * cb])
    return rx, ry, d


def _uvw(face, hp, c):
    (x0, y0, z0), (sx, sy, sz) = c.origin, c.size
    x1, z1 = x0 + sx, z0 + sz
    x, y, z = hp[:, 0], hp[:, 1], hp[:, 2]
    sx, sy, sz = max(sx, 1e-6), max(sy, 1e-6), max(sz, 1e-6)
    if face == "front":
        return (x - x0) / sx, (y - y0) / sy
    if face == "back":
        return (x1 - x) / sx, (y - y0) / sy
    if face == "right":
        return (z1 - z) / sz, (y - y0) / sy
    if face == "left":
        return (z - z0) / sz, (y - y0) / sy
    return (x - x0) / sx, (z1 - z) / sz


def _corners(c, R, t):
    (x0, y0, z0), (sx, sy, sz) = c.origin, c.size
    pts = np.array([[x0 + i * sx, y0 + j * sy, z0 + k * sz] for i in (0, 1) for j in (0, 1) for k in (0, 1)])
    return pts @ R.T + t


def render_view(model, base, glow, yaw, pitch, size, scale=None, centre=None):
    tf, owner = transforms(model), owners(model)
    rx, ry, D = _basis(yaw, pitch)
    cubes = list(model.cubes())
    frames = []
    allpts = []
    for c in cubes:
        R, t = tf[id(owner[id(c)])]
        R, t = np.array(R), np.array(t)
        corners = _corners(c, R, t)
        allpts.append(corners)
        frames.append((c, R, t, corners))
    allpts = np.concatenate(allpts)
    sxs, sys_ = allpts @ rx, allpts @ ry
    ground = np.array([[x, 24.0, z] for x in (-30, 30) for z in (-30, 30)])
    if scale is None:
        span = max(sxs.max() - sxs.min(), sys_.max() - sys_.min(), 1)
        scale = (size * 0.86) / span
    if centre is None:
        centre = ((sxs.max() + sxs.min()) / 2, (sys_.max() + sys_.min()) / 2)
    W = H = size
    depth = np.full((H, W), np.inf)
    colour = np.zeros((H, W, 3))
    gx, gy = np.meshgrid(np.arange(W) + 0.5, np.arange(H) + 0.5)
    X = (gx - W / 2) / scale + centre[0]
    Y = (gy - H / 2) / scale + centre[1]
    for c, R, t, corners in frames:
        px, py = corners @ rx, corners @ ry
        i0 = int(max(0, math.floor((px.min() - centre[0]) * scale + W / 2) - 1))
        i1 = int(min(W, math.ceil((px.max() - centre[0]) * scale + W / 2) + 1))
        j0 = int(max(0, math.floor((py.min() - centre[1]) * scale + H / 2) - 1))
        j1 = int(min(H, math.ceil((py.max() - centre[1]) * scale + H / 2) + 1))
        if i0 >= i1 or j0 >= j1:
            continue
        Xs, Ys = X[j0:j1, i0:i1].ravel(), Y[j0:j1, i0:i1].ravel()
        o = Xs[:, None] * rx + Ys[:, None] * ry - 500.0 * D
        ol = (o - t) @ R                     # into the cube's frame
        dl = R.T @ D
        dl = np.where(np.abs(dl) < 1e-9, 1e-9, dl)
        lo = np.array(c.origin)
        hi = lo + np.array(c.size)
        t1 = (lo - ol) / dl
        t2 = (hi - ol) / dl
        tmin, tmax = np.minimum(t1, t2), np.maximum(t1, t2)
        tn, tf_ = tmin.max(1), tmax.min(1)
        hit = tn <= tf_ + 1e-6
        if not hit.any():
            continue
        best = np.full(len(Xs), np.inf)
        col = np.zeros((len(Xs), 3))
        for which, tt, axis in (("in", tn, tmin.argmax(1)), ("out", tf_, tmax.argmin(1))):
            hp = ol + dl * tt[:, None]
            rgb = np.zeros((len(Xs), 3))
            ok = np.zeros(len(Xs), bool)
            for ax in range(3):
                for low in (True, False):
                    entering_low = dl[ax] > 0
                    face_low = entering_low if which == "in" else not entering_low
                    if face_low != low:
                        continue
                    sel = hit & (axis == ax) & ~np.isfinite(best)
                    if not sel.any():
                        continue
                    fname = FACE_OF[(ax, low)]
                    u, v, w, h = faces(c)[fname]
                    if w <= 0 or h <= 0:
                        continue
                    a, b = _uvw(fname, hp[sel], c)
                    ii = np.clip(np.floor(a * w), 0, w - 1).astype(int) + u
                    jj = np.clip(np.floor(b * h), 0, h - 1).astype(int) + v
                    texel = base[jj, ii]
                    opaque = texel[:, 3] >= 128
                    n = np.zeros(3)
                    n[ax] = -1.0 if low else 1.0
                    nw = R @ n
                    if nw @ D > 0:
                        nw = -nw
                    nup = np.array([nw[0], -nw[1], nw[2]])
                    light = min(1.0, 0.4 + 0.6 * (max(0, nup @ L0) + max(0, nup @ L1)))
                    shaded = texel[:, :3] * light + glow[jj, ii][:, :3]
                    idx = np.nonzero(sel)[0][opaque]
                    rgb[idx] = shaded[opaque]
                    ok[idx] = True
            take = ok & ~np.isfinite(best)
            best[take] = tt[take]
            col[take] = rgb[take]
        region_d = depth[j0:j1, i0:i1].ravel()
        region_c = colour[j0:j1, i0:i1].reshape(-1, 3)
        nearer = best < region_d
        region_d[nearer] = best[nearer]
        region_c[nearer] = col[nearer]
        depth[j0:j1, i0:i1] = region_d.reshape(j1 - j0, i1 - i0)
        colour[j0:j1, i0:i1] = region_c.reshape(j1 - j0, i1 - i0, 3)
    bg = np.zeros((H, W, 3))
    grad = np.linspace(0, 1, H)[:, None]
    bg[:] = (np.array([28, 27, 36]) * (1 - grad) + np.array([40, 37, 46]) * grad)[:, None, :]
    gl = (np.array([0, 24.0, 0]) @ ry - centre[1]) * scale + H / 2
    out = np.where(np.isfinite(depth)[..., None], colour, bg)
    img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    if 0 < gl < H:
        d.line([(0, gl), (W, gl)], fill=(70, 66, 76))
    return img, scale, centre


def render(model, tex_dir, size=480):
    base = np.array(Image.open(os.path.join(tex_dir, f"{model.name}.png")).convert("RGBA")).astype(float)
    glow = np.array(Image.open(os.path.join(tex_dir, f"{model.name}_glow.png")).convert("RGBA")).astype(float)
    images = []
    for label, yaw, pitch in VIEWS:
        img, _, _ = render_view(model, base, glow, yaw, pitch, size)
        ImageDraw.Draw(img).text((6, 4), f"{model.name} - {label}", fill=(220, 200, 150))
        images.append(img)
    sheet = Image.new("RGB", (size * len(images), size))
    for k, im in enumerate(images):
        sheet.paste(im, (k * size, 0))
    return sheet


def lineup(models, tex_dir, height=520):
    """All of them side by side at the same scale, three-quarter view."""
    tiles = []
    scale = height * 0.9 / 60.0
    for m in models:
        base = np.array(Image.open(os.path.join(tex_dir, f"{m.name}.png")).convert("RGBA")).astype(float)
        glow = np.array(Image.open(os.path.join(tex_dir, f"{m.name}_glow.png")).convert("RGBA")).astype(float)
        img, _, _ = render_view(m, base, glow, 30, 8, height, scale=scale, centre=(0, 24 - 30))
        tiles.append(img)
    sheet = Image.new("RGB", (height * len(tiles), height))
    for k, im in enumerate(tiles):
        sheet.paste(im, (k * height, 0))
    return sheet


def render_all(models, tex_dir, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    for m in models:
        render(m, tex_dir).save(os.path.join(out_dir, f"{m.name}.png"))
        print("preview", m.name)
    lineup(models, tex_dir).save(os.path.join(out_dir, "lineup.png"))

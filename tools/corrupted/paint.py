"""Paints the Corrupted's textures the way a pixel artist shades a blocky model, but worked out from the
model itself:

  1. every texel is placed in 3D (rest pose), so noise, folds and fibres run on across a face's edges
     and from one cube to the next;
  2. light is baked in gently: lighter on top and up high, darker underneath and near the ground, and an
     ambient-occlusion pass darkens texels that sit in a crease, under an overhang or against another
     part (Minecraft adds its own face shading on top, so this stays soft);
  3. each material has its own pattern (bone with pores and cracks, muscle fibre, cloth folds, hair
     strands, wood grain, glazed porcelain...) and hard materials get a bevel: a lit top edge and a dark
     lower edge, so plates read as plates;
  4. faces, eyes, mouths and lanterns are drawn on as decals; then every texel is snapped to its
     material's ramp (nine colours, shadows cooler and highlights warmer) with a light ordered dither.

Anything that glows goes on a second sheet, premultiplied, which the game adds full-bright on top.
"""
from __future__ import annotations

import math
import random
import zlib

import numpy as np
from PIL import Image

from rig import Model, faces, owners, transforms

STEPS = 9


def ramp(*stops, n=STEPS):
    out = []
    for k in range(n):
        t = k / (n - 1) * (len(stops) - 1)
        a = min(len(stops) - 2, int(math.floor(t)))
        f = t - a
        out.append(tuple(int(round(stops[a][c] + (stops[a + 1][c] - stops[a][c]) * f)) for c in range(3)))
    return out


# dark -> light; the darks lean cool (purple/blue), the lights warm
RAMPS = {
    "bone": ramp((34, 24, 38), (78, 62, 66), (128, 112, 100), (176, 160, 134), (214, 202, 172), (240, 234, 212)),
    "ivory": ramp((52, 36, 34), (120, 98, 80), (188, 170, 140), (232, 222, 196), (252, 248, 232)),
    "horn": ramp((16, 10, 16), (52, 40, 42), (100, 84, 74), (156, 138, 114), (206, 194, 168)),
    "claw": ramp((3, 2, 5), (16, 12, 18), (36, 30, 38), (66, 58, 66), (108, 100, 104)),
    "flesh": ramp((10, 4, 12), (30, 12, 32), (58, 24, 56), (92, 42, 84), (130, 70, 112), (170, 112, 140)),
    "meat": ramp((20, 3, 8), (58, 9, 18), (104, 20, 30), (150, 42, 46), (196, 84, 76), (232, 150, 128)),
    "skin": ramp((34, 28, 42), (78, 68, 82), (128, 116, 122), (176, 166, 162), (214, 206, 196), (240, 234, 222)),
    "sick": ramp((26, 14, 24), (68, 42, 52), (118, 86, 86), (164, 130, 116), (204, 172, 148), (232, 208, 182)),
    "cloth": ramp((5, 5, 10), (14, 16, 28), (26, 30, 48), (40, 46, 68), (60, 66, 90), (92, 96, 118)),
    "robe": ramp((14, 3, 7), (40, 8, 15), (74, 14, 22), (110, 26, 32), (146, 46, 44), (180, 78, 64)),
    "hair": ramp((3, 2, 5), (10, 8, 13), (20, 17, 24), (34, 30, 38), (54, 48, 58), (80, 72, 82)),
    "fur": ramp((6, 3, 8), (18, 10, 22), (34, 20, 40), (54, 34, 60), (80, 56, 84), (110, 84, 110)),
    "porcelain": ramp((44, 40, 56), (104, 100, 114), (162, 158, 162), (206, 202, 198), (234, 230, 222), (252, 250, 242)),
    "pod": ramp((30, 10, 24), (72, 30, 50), (122, 70, 86), (166, 114, 120), (204, 160, 156), (234, 206, 196)),
    "bark": ramp((8, 6, 8), (24, 16, 16), (44, 30, 28), (68, 48, 40), (96, 72, 56), (128, 102, 78)),
    "wood": ramp((14, 9, 8), (40, 26, 20), (72, 48, 34), (108, 76, 52), (146, 110, 76)),
    "iron": ramp((6, 6, 10), (22, 22, 28), (44, 42, 48), (72, 68, 72), (110, 104, 104), (156, 150, 144)),
    "brass": ramp((28, 16, 8), (72, 44, 18), (124, 86, 34), (176, 132, 58), (220, 180, 96), (250, 226, 160)),
    "leather": ramp((10, 6, 6), (30, 18, 16), (56, 36, 28), (86, 58, 42), (120, 86, 60)),
    "rope": ramp((30, 22, 16), (70, 54, 38), (116, 94, 66), (160, 136, 98), (196, 176, 136)),
    "wax": ramp((70, 54, 40), (150, 128, 100), (214, 198, 162), (244, 236, 210), (255, 252, 238)),
    "void": ramp((1, 0, 2), (4, 1, 5), (9, 3, 10), (16, 6, 16), (26, 10, 24)),
    "glass": ramp((120, 60, 20), (200, 120, 44), (240, 170, 80), (255, 210, 130), (255, 244, 200)),
    "bruise": ramp((24, 8, 26), (52, 22, 50), (86, 42, 72), (118, 70, 88), (150, 110, 100)),
    "rust": ramp((30, 10, 6), (70, 28, 12), (120, 54, 22), (166, 88, 40), (204, 130, 66)),
    "blood": ramp((12, 1, 3), (36, 3, 7), (66, 6, 12), (98, 12, 18), (136, 24, 26), (170, 44, 38)),
    "linen": ramp((52, 40, 34), (112, 96, 80), (170, 154, 128), (212, 198, 168), (238, 228, 204)),
    "velvet": ramp((20, 2, 8), (60, 6, 20), (110, 14, 34), (156, 32, 50), (196, 70, 80)),
    "silk": ramp((6, 14, 16), (20, 40, 44), (40, 70, 72), (70, 104, 100), (110, 140, 128), (150, 172, 156)),
    "tape": ramp((60, 40, 10), (150, 110, 30), (214, 174, 60), (244, 216, 110), (255, 240, 170)),
    "satin": ramp((3, 3, 6), (12, 11, 20), (24, 24, 38), (42, 42, 64), (70, 70, 100), (116, 114, 150)),
    "mirror": ramp((40, 48, 60), (92, 108, 124), (150, 168, 182), (198, 214, 222), (232, 242, 246), (255, 255, 255)),
    "silver": ramp((24, 24, 30), (70, 72, 80), (124, 126, 132), (176, 178, 182), (220, 222, 224), (248, 248, 246)),
}

# how each material is painted: centre of its ramp, pattern, dither strength, bevelled like a hard object
MATERIALS = {
    "bone": (4.6, "bone", 0.35, True),
    "ivory": (4.8, "ivory", 0.25, True),
    "horn": (4.2, "ivory", 0.3, True),
    "claw": (3.6, "ivory", 0.25, True),
    "flesh": (4.0, "fibre", 0.4, False),
    "meat": (4.0, "fibre", 0.4, False),
    "skin": (4.4, "skin", 0.35, False),
    "sick": (4.3, "skin", 0.35, False),
    "cloth": (4.6, "cloth", 0.35, False),
    "robe": (4.2, "cloth", 0.35, False),
    "hair": (3.8, "hair", 0.2, False),
    "fur": (4.0, "hair", 0.2, False),
    "porcelain": (5.2, "porcelain", 0.2, True),
    "pod": (4.5, "pod", 0.3, False),
    "bark": (4.0, "bark", 0.3, True),
    "wood": (5.0, "bark", 0.25, True),
    "iron": (4.0, "metal", 0.3, True),
    "brass": (4.4, "metal", 0.25, True),
    "leather": (4.0, "skin", 0.35, True),
    "rope": (4.3, "rope", 0.2, False),
    "wax": (5.0, "smooth", 0.2, False),
    "void": (2.6, "smooth", 0.5, False),
    "glass": (5.5, "smooth", 0.1, False),
    "bruise": (4.0, "smooth", 0.35, False),
    "rust": (4.0, "smooth", 0.35, False),
    "blood": (4.0, "smooth", 0.35, False),
    "linen": (4.6, "skin", 0.3, False),
    "velvet": (4.2, "cloth", 0.3, False),
    "silk": (4.4, "cloth", 0.3, False),
    "tape": (4.6, "smooth", 0.2, True),
    "satin": (4.7, "cloth", 0.25, False),
    "mirror": (5.0, "smooth", 0.15, True),
    "silver": (4.6, "metal", 0.2, True),
}

BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0 - 0.47
SIDES = ("front", "back", "left", "right")
LIGHT = np.array([0.42, 0.0, -0.9]) / np.linalg.norm([0.42, 0.0, -0.9])


# ------------------------------------------------------------------------------------------------ noise

def _hash3(ix, iy, iz, seed):
    n = (ix * 374761393 + iy * 668265263 + iz * 1103515245 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def noise3(p, seed, scale):
    g = p / scale
    f0 = np.floor(g)
    f = g - f0
    f = f * f * (3 - 2 * f)
    i = f0.astype(np.int64)
    out = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                h = _hash3(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                out = out + h * w
    return out


def fbm(p, seed, scale, octaves=3):
    total, amp, norm = 0.0, 1.0, 0.0
    for o in range(octaves):
        total = total + amp * noise3(p, seed + o * 31, scale / (2 ** o))
        norm += amp
        amp *= 0.55
    return total / norm


def texel_hash(p, seed):
    q = np.floor(p * 1.0001 + 1e-3).astype(np.int64)
    return _hash3(q[:, 0], q[:, 1], q[:, 2], seed)


# ------------------------------------------------------------------------------------------------ texels

def _face_points(name, cube, w, h):
    """Local centre point, local normal and the 'around' coordinate of every texel of a face (row-major)."""
    (x0, y0, z0), (sx, sy, sz) = cube.origin, cube.size
    x1, y1, z1 = x0 + sx, y0 + sy, z0 + sz
    jj, ii = np.mgrid[0:h, 0:w]
    a = ((ii + 0.5) / w).ravel()
    b = ((jj + 0.5) / h).ravel()
    if name == "front":
        pts = np.stack([x0 + a * sx, y0 + b * sy, np.full_like(a, z0)], 1)
        n, around = (0, 0, -1), a * sx
    elif name == "back":
        pts = np.stack([x1 - a * sx, y0 + b * sy, np.full_like(a, z1)], 1)
        n, around = (0, 0, 1), sx + sz + a * sx
    elif name == "right":
        pts = np.stack([np.full_like(a, x0), y0 + b * sy, z1 - a * sz], 1)
        n, around = (-1, 0, 0), 2 * sx + sz + a * sz
    elif name == "left":
        pts = np.stack([np.full_like(a, x1), y0 + b * sy, z0 + a * sz], 1)
        n, around = (1, 0, 0), sx + a * sz
    elif name == "top":
        pts = np.stack([x0 + a * sx, np.full_like(a, y0), z1 - b * sz], 1)
        n, around = (0, -1, 0), a * sx
    else:
        pts = np.stack([x0 + a * sx, np.full_like(a, y1), z1 - b * sz], 1)
        n, around = (0, 1, 0), a * sx
    return pts, np.tile(np.array(n, float), (len(a), 1)), around


class Face:
    """One face being painted in 2D after the 3D pass: shade (ramp steps), material per texel, colour
    overrides, alpha and glow."""

    def __init__(self, cube, name, u, v, w, h, shade, rng, local):
        self.cube, self.name, self.u, self.v, self.w, self.h = cube, name, u, v, w, h
        self.shade = shade
        self.base_mat = cube.face_mats.get(name, cube.mat)
        self.mat = [[self.base_mat] * w for _ in range(h)]
        self.colour: dict = {}
        self.alpha = np.full((h, w), 255, dtype=np.int32)
        self.glow: dict = {}
        self.rng = rng
        self.local = local          # (h, w, 3) local texel centres

    def inside(self, i, j):
        return 0 <= i < self.w and 0 <= j < self.h

    def add(self, i, j, amount):
        if self.inside(i, j):
            self.shade[j, i] += amount

    def set(self, i, j, rgb):
        if self.inside(i, j):
            self.colour[(i, j)] = rgb

    def stain(self, i, j, mat, delta=0.0):
        """Repaint a texel in another material, keeping its light and shade."""
        if self.inside(i, j):
            self.shade[j, i] += MATERIALS[mat][0] - MATERIALS[self.mat[j][i]][0] + delta
            self.mat[j][i] = mat

    def lit(self, i, j, rgba):
        if self.inside(i, j):
            self.glow[(i, j)] = rgba

    def walk(self, count, length, amount, glow=None, pair=0.0, mat=None):
        """Short wandering lines: cracks, veins, scars. 'pair' lights the texel beside each step (a crack's
        lit lip); 'mat' stains the line in another material."""
        for _ in range(count):
            i, j = self.rng.randrange(max(1, self.w)), self.rng.randrange(max(1, self.h))
            di, dj = self.rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1)])
            for _ in range(self.rng.randint(*length)):
                if mat:
                    self.stain(i, j, mat, amount)
                else:
                    self.add(i, j, amount)
                if pair:
                    self.add(i + 1, j + 1, pair)
                if glow:
                    self.lit(i, j, glow)
                if self.rng.random() < 0.4:
                    di, dj = self.rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1)])
                i, j = i + di, j + dj


# ------------------------------------------------------------------------------------------------ 3D pass

def _ambient_occlusion(model, P, N, own):
    """Share of short probes from each texel (along its normal, fanned out) that end inside another part
    or under the ground."""
    tf, owner = transforms(model), owners(model)
    boxes = []
    for k, c in enumerate(model.cubes()):
        R, t = tf[id(owner[id(c)])]
        o = np.array(c.origin)
        s = np.maximum(np.array(c.size), 0.35)                     # cards still cast a little
        o = o - (s - np.array(c.size)) / 2
        boxes.append((k, np.array(R), np.array(t), o, o + s))
    up = np.where(np.abs(N[:, 1:2]) > 0.9, np.array([[1.0, 0, 0]]), np.array([[0, 1.0, 0]]))
    t1 = np.cross(N, up)
    t1 /= np.linalg.norm(t1, axis=1, keepdims=True)
    t2 = np.cross(N, t1)
    occluded = np.zeros(len(P))
    probes = [(N, 1.3, 0.16)]
    for tv in (t1, -t1, t2, -t2):
        probes.append((N * 0.75 + tv * 0.66, 1.6, 0.11))
        probes.append((N * 0.6 + tv * 0.8, 3.2, 0.06))
    probes.append((N, 3.4, 0.12))
    for d, dist, weight in probes:
        d = d / np.linalg.norm(d, axis=1, keepdims=True)
        q = P + d * dist
        hit = q[:, 1] > 24.0
        for k, R, t, lo, hi in boxes:
            local = (q - t) @ R                                     # R^T (q - t), row-wise
            inside = np.all((local > lo) & (local < hi), axis=1) & (own != k)
            hit |= inside
        occluded += weight * hit
    return occluded


def _shade_3d(model, records):
    tf, owner = transforms(model), owners(model)
    cubes = list(model.cubes())
    P, N, L, A, own, M = [], [], [], [], [], []
    for (k, name, u, v, w, h) in records:
        c = cubes[k]
        M.append(np.full(w * h, c.face_mats.get(name, c.mat), dtype=object))
        R, t = tf[id(owner[id(c)])]
        R = np.array(R)
        pts, nrm, around = _face_points(name, c, w, h)
        P.append(pts @ R.T + np.array(t))
        N.append(nrm @ R.T)
        L.append(pts)
        A.append(around)
        own.append(np.full(len(pts), k))
    P, N, L, A, own, M = (np.concatenate(x) for x in (P, N, L, A, own, M))
    miny = P[:, 1].min()
    height = np.clip((24.0 - P[:, 1]) / max(1.0, 24.0 - miny), 0, 1)
    v = np.zeros(len(P))
    v += 1.3 * (height - 0.5)
    upness = -N[:, 1]
    v += 0.75 * np.clip(upness, 0, 1) - 1.5 * np.clip(-upness, 0, 1)
    v += 0.4 * (N[:, 0] * LIGHT[0] + N[:, 2] * LIGHT[2])
    v -= 3.2 * _ambient_occlusion(model, P, N, own)
    return P, N, L, A, own, M, v


def _patterns(model, P, N, L, A, own, mats, v, seed):
    cubes = list(model.cubes())
    out = v.copy()
    lh = np.zeros(len(P))         # 0 at a cube's top, 1 at its bottom (local)
    along = np.zeros(len(P))
    across = np.zeros(len(P))
    for k, c in enumerate(cubes):
        m = own == k
        (x0, y0, z0), (sx, sy, sz) = c.origin, c.size
        lh[m] = (L[m, 1] - y0) / max(sy, 1e-3)
        axis = int(np.argmax([sx, sy, sz]))
        along[m] = L[m, axis]
        if axis == 1:
            across[m] = A[m]
        elif axis == 0:
            across[m] = L[m, 1] + 0.7 * L[m, 2]
        else:
            across[m] = L[m, 1] + 0.7 * L[m, 0]
        out[m] += c.shade
    out += np.array([MATERIALS[x][0] for x in mats])
    lo = fbm(P, seed + 1, 3.2, 2)        # clusters a few texels across: the main 'hand-placed' texture
    big = fbm(P, seed + 3, 7.5, 2)       # broad mottling
    hi = fbm(P, seed + 2, 1.3, 1)
    rnd = texel_hash(P * 1.0, seed + 4)
    side = np.abs(N[:, 1]) < 0.5
    # every block gets its own light: lit at the top of its sides, shadowed at the foot
    out += np.where(side, -1.1 * (lh - 0.45), 0.0)
    for mat, (base, pat, _, _) in MATERIALS.items():
        m = mats == mat
        if not m.any():
            continue
        if pat == "bone":
            out[m] += 0.9 * (lo[m] - 0.5) + 0.6 * (big[m] - 0.5) - 0.9 * lh[m] ** 3
            out[m] -= 1.5 * (rnd[m] < 0.025)
        elif pat == "ivory":
            out[m] += 0.3 * np.sin(along[m] * 2.2) + 0.4 * (lo[m] - 0.5) - 0.5 * lh[m]
        elif pat == "fibre":
            band = np.sin(across[m] * 1.7 + 4.5 * big[m])
            out[m] += 1.05 * band + 0.45 * (lo[m] - 0.5)
            out[m] -= 0.7 * (band < -0.8)
            out[m] += 1.1 * ((band > 0.9) & (rnd[m] < 0.2))
        elif pat == "skin":
            out[m] += 0.7 * (big[m] - 0.5) + 0.7 * (lo[m] - 0.5)
            out[m] -= 0.6 * (rnd[m] < 0.02)
        elif pat == "cloth":
            fold = np.sin(across[m] * 0.9 + 4.0 * big[m])
            out[m] += 0.95 * fold + 0.35 * (lo[m] - 0.5) - 0.8 * np.clip(lh[m] - 0.75, 0, 1) * 4
        elif pat == "hair":
            col = _hash3(np.floor(across[m] * 1.0).astype(np.int64), np.int64(7), np.int64(3), seed)
            out[m] += 1.5 * (col - 0.5) + 0.4 * np.sin(L[m, 1] * 0.7 + col * 6.0) + 0.8 * np.exp(-((lh[m] - 0.18) / 0.12) ** 2)
        elif pat == "porcelain":
            out[m] += 0.3 * (big[m] - 0.5) + 0.9 * np.clip(1 - lh[m] / 0.3, 0, 1) - 1.8 * np.clip((lh[m] - 0.55) / 0.45, 0, 1) ** 2
        elif pat == "pod":
            out[m] += 0.8 * (lo[m] - 0.5) + 0.9 * (big[m] - 0.5) + 0.7 * np.clip(-N[m, 1], 0, 1)
        elif pat == "bark":
            grain = np.sin(across[m] * 1.9 + 3.2 * fbm(np.stack([P[m, 0], P[m, 1] * 0.25, P[m, 2]], 1), seed + 9, 2.5, 2))
            out[m] += 1.0 * grain + 0.3 * (hi[m] - 0.5)
        elif pat == "metal":
            out[m] += 0.5 * (lo[m] - 0.5) + 0.2 * np.sin(along[m] * 3.1)
        elif pat == "rope":
            out[m] += 1.1 * np.sin((along[m] + across[m] * 0.8) * 2.4)
        elif pat == "smooth":
            out[m] += 0.25 * (lo[m] - 0.5)
    return out, lh


# ------------------------------------------------------------------------------------------------ 2D pass

def _bevel(f: Face):
    base, pat, _, hard = MATERIALS[f.base_mat]
    w, h = f.w, f.h
    if f.name in SIDES and min(w, h) >= 3:
        k = 1.0 if hard else 0.55
        f.shade[0, :] += 0.85 * k
        f.shade[h - 1, :] -= 0.8 * k
        f.shade[:, 0] += 0.25 * k
        f.shade[:, w - 1] -= 0.3 * k
    elif f.name == "top" and min(w, h) >= 3:
        k = 1.0 if hard else 0.5
        f.shade[0, :] += 0.4 * k
        f.shade[:, 0] += 0.4 * k
        f.shade[h - 1, :] += 0.25 * k
        f.shade[:, w - 1] += 0.25 * k


def _details(f: Face):
    """Hand-drawn details per material: cracks, veins, stains, seams."""
    m, area, side = f.base_mat, f.w * f.h, f.name in SIDES
    if m == "bone" and area >= 12:
        f.walk(max(0, area // 40), (2, 5), -2.0, pair=0.6)
        if side and f.rng.random() < 0.3:   # an old bloodstain where it met flesh
            for i in range(f.w):
                for j in range(f.h - 1 - f.rng.randint(0, 2), f.h):
                    if f.rng.random() < 0.7:
                        f.stain(i, j, "blood", -0.5)
    elif m in ("flesh", "meat"):
        f.walk(max(0, area // 35), (3, 8), -1.4)
        if area > 30 and f.rng.random() < 0.5:
            f.walk(1, (3, 6), 0.0, mat="blood")
    elif m in ("skin", "sick"):
        f.walk(max(1, area // 40), (4, 9), -1.1)                       # veins
        if m == "sick" and f.rng.random() < 0.3:
            f.walk(1, (4, 9), -1.8, glow=(150, 36, 18, 120))           # a few smoulder
        if area > 40 and f.rng.random() < 0.2:                          # bruising
            ci, cj = f.rng.randrange(f.w), f.rng.randrange(f.h)
            r = f.rng.uniform(1.2, 2.4)
            for j in range(f.h):
                for i in range(f.w):
                    if (i - ci) ** 2 + (j - cj) ** 2 < r * r and f.rng.random() < 0.85:
                        f.stain(i, j, "bruise", -0.3)
        if side and area > 60 and f.rng.random() < 0.18:                # a stitched seam
            vertical = f.h > f.w
            span = f.w if vertical else f.h
            k = f.rng.randrange(2, span - 2) if span > 4 else 1
            for s in range(1, (f.h if vertical else f.w) - 1):
                i, j = (k, s) if vertical else (s, k)
                f.stain(i, j, "blood", -0.6)
                if s % 2 == 0:
                    for d in (-1, 1):
                        ii, jj = (i + d, j) if vertical else (i, j + d)
                        f.stain(ii, jj, "rope", -1.2)
    elif m in ("cloth", "robe"):
        if area > 40 and f.rng.random() < 0.5:
            f.walk(1, (4, 10), -1.0)
        if m == "robe" and f.rng.random() < 0.5:
            f.walk(2, (3, 7), 0.0, mat="blood")
    elif m == "porcelain":
        f.walk(max(1, area // 30), (2, 6), -2.6)
    elif m == "iron" and area >= 6:
        for _ in range(max(1, area // 10)):
            ci, cj = f.rng.randrange(f.w), f.rng.randrange(f.h)
            for di, dj in ((0, 0), (1, 0), (0, 1)):
                if f.rng.random() < 0.8:
                    f.stain(ci + di, cj + dj, "rust", 0.2)
    elif m == "pod":
        f.walk(max(0, area // 45), (3, 7), -1.3)
    elif m == "bark" and area >= 12 and f.rng.random() < 0.4:
        ci, cj = f.rng.randrange(1, max(2, f.w - 1)), f.rng.randrange(1, max(2, f.h - 1))
        f.add(ci, cj, -2.4)
        for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            f.add(ci + di, cj + dj, 0.8)


def _lace(f: Face):
    """Small holes in a diamond pattern, placed by local position so both sides of a card agree."""
    if not f.cube.lace or f.name not in SIDES:
        return
    first = 0 if f.cube.lace == "all" else int(f.h * 0.6)      # lace edging only near the hem
    for j in range(first, f.h):
        for i in range(f.w):
            p = f.local[j, i]
            a = int(math.floor((p[0] if f.name in ("front", "back") else p[2]) + 1e-3))
            b = int(math.floor(p[1] + 1e-3))
            if (a + b) % 4 == 0 and (a - b) % 4 == 0 or (a + b) % 4 == 2 and (a - b) % 4 == 2:
                f.alpha[j, i] = 0
            elif (a + b) % 2 == 0:
                f.shade[j, i] -= 0.6


def _fray_back(f: Face, seed):
    """The trailing (+z) edge of a flat card: feathers. Row 0 of a top or bottom face is the z1 edge."""
    c = f.cube
    if not c.fray_back or f.name not in ("top", "bottom"):
        return
    cols = np.floor(f.local[0, :, 0] * 1.0001 + 1e-3).astype(np.int64)
    for i, col in enumerate(cols):
        r = _hash3(np.int64(col), np.int64(17), np.int64(c.seed), seed)
        r2 = _hash3(np.int64(col // 2), np.int64(19), np.int64(c.seed), seed)
        cut = int(round(c.fray_back * (0.5 * r + 0.5 * r2)))
        for j in range(min(cut, f.h)):
            f.alpha[j, i] = 0
        if cut < f.h:
            f.shade[cut, i] -= 0.6
        for j in range(f.h):                        # feather shafts
            if col % 2 == 0:
                f.shade[j, i] += 0.5


def _fray(f: Face, seed):
    """Ragged edges, cut the same way on both sides of a card (the cut follows the local position)."""
    c = f.cube
    _lace(f)
    _fray_back(f, seed)
    if not (c.fray or c.fray_top) or f.name not in SIDES:
        return
    horiz = f.local[0, :, 0] if f.name in ("front", "back") else f.local[0, :, 2]
    cols = np.floor(horiz * 1.0001 + 1e-3).astype(np.int64)
    for i, col in enumerate(cols):
        for edge, depth in (("bottom", c.fray), ("top", c.fray_top)):
            if not depth:
                continue
            r = _hash3(np.int64(col), np.int64(5 if edge == "bottom" else 9), np.int64(c.seed), seed)
            r2 = _hash3(np.int64(col // 2), np.int64(13), np.int64(c.seed), seed)
            cut = int(round(depth * (0.55 * r + 0.45 * r2) ** 1.2))
            if r > 0.93:
                cut = depth + 1                     # a strand torn right up
            rows = range(f.h - cut, f.h) if edge == "bottom" else range(0, cut)
            for j in rows:
                if 0 <= j < f.h:
                    f.alpha[j, i] = 0
            tip = f.h - cut - 1 if edge == "bottom" else cut     # a darker, frayed tip by the cut
            if 0 <= tip < f.h:
                f.shade[tip, i] -= 0.7


# ------------------------------------------------------------------------------------------------ decals

def eyes_at(w):
    a = max(1, round(w * 0.24))
    return a, w - 1 - a


def decal(f: Face, name: str):
    w, h, rng = f.w, f.h, f.rng
    if name == "mask":                 # the Lamplighter's porcelain face: hollow eyes, one lit, a stitched slit
        a, b = eyes_at(w)
        ey = max(1, round(h * 0.34))
        for c in (a, b):
            for j in (ey - 1, ey, ey + 1):
                f.stain(c, j, "void", -0.5 if j == ey - 1 else 0)
            f.add(c - 1, ey - 1, -1.2)
            f.add(c + 1, ey - 1, -1.2)
            f.add(c, ey - 2, -1.4)                   # brow shadow
            f.add(c, ey + 2, 0.8)                    # the cheek catches light
        f.set(b, ey, (196, 236, 255))
        f.lit(b, ey, (150, 210, 255, 255))
        f.lit(b, ey + 1, (60, 110, 160, 200))
        for k in range(1, h - ey - 1):               # a black tear run from the dark eye
            f.stain(a, ey + 1 + k, "void", 1.5 - k * 0.2)
        cx = b + 1                                    # cracks from the lit eye
        for k in range(4):
            f.add(cx + (k % 2), ey - 1 - k, -2.6)
        f.add(cx + 1, ey + 2, -2.4)
        gy = round(h * 0.76)
        for i in range(1, w - 1):                     # the slit mouth and its stitches
            f.stain(i, gy, "void", 0.5)
            if i % 2 == 1:
                f.stain(i, gy - 1, "rope", -1.0)
                f.stain(i, gy + 1, "rope", -1.0)
    elif name == "flame":              # lantern glass: the flame burns in the middle
        cx, cy = (w - 1) / 2, (h - 1) * 0.6
        for j in range(h):
            for i in range(w):
                d = math.hypot((i - cx) / max(1, w / 2), (j - cy) / max(1, h / 2))
                f.shade[j, i] = 8.5 - 4.0 * d
                k = max(0.0, 1.0 - d * 0.8)
                f.lit(i, j, (int(255 * (0.55 + 0.45 * k)), int(150 + 90 * k), int(50 + 120 * k * k), 255))
    elif name == "ember":              # a wick's flame
        for j in range(h):
            for i in range(w):
                f.shade[j, i] = 8.0
                f.lit(i, j, (255, 200 + 40 * (j == h - 1), 120, 255))
    elif name == "ribcage":            # ribs over a dark cavity
        for j in range(h):
            for i in range(w):
                f.stain(i, j, "void", 1.0)
        for j in range(1, h - 1, 2):
            for i in range(w):
                if abs(i - (w - 1) / 2) > 0.6:
                    f.stain(i, j, "bone", 0.4 - abs(i - (w - 1) / 2) * 0.25)
        if w % 2:
            for j in range(h):
                f.stain(w // 2, j, "bone", -0.2)
    elif name == "socket":             # a skull's eye: a black hollow with a red pinprick
        for j in range(h):
            for i in range(w):
                f.stain(i, j, "void", 0)
        f.set(w // 2, h // 2, (255, 70, 40))
        f.lit(w // 2, h // 2, (255, 60, 30, 255))
        if w > 1:
            f.lit(min(w - 1, w // 2 + 1), h // 2, (120, 20, 10, 255))
    elif name == "nostrils":
        mid = w // 2
        for i in ((mid - 1, mid) if w % 2 == 0 else (mid - 1, mid + 1)):
            f.stain(i, 1, "void", 0)
            f.stain(i, 2, "void", 0.5)
    elif name == "eye":                # an eye opened in the hide: lids, white, iris, pupil, a wet glint
        top, bot = 0, h - 1
        for j in range(h):
            for i in range(w):
                if j == top:
                    f.stain(i, j, "meat", -1.6)
                elif j == bot and h >= 3:
                    f.stain(i, j, "meat", -0.4)
                elif i in (0, w - 1):
                    f.stain(i, j, "meat", -0.9)
                else:
                    f.set(i, j, (212, 202, 170))
        rows = [j for j in range(1, h - (1 if h >= 3 else 0))] or [min(1, h - 1)]
        iris = rng.choice([(140, 190, 206), (206, 150, 60), (170, 40, 36)])
        ci = (w - 1) // 2
        for j in rows:
            f.set(ci, j, iris)
            if w >= 4:
                f.set(ci + 1, j, iris)
        pj = rows[len(rows) // 2]
        f.set(ci + (1 if w >= 4 and rng.random() < 0.5 else 0), pj, (8, 4, 6))
        f.lit(ci, pj, (40, 30, 24, 255))
        if w >= 3:
            f.set(max(1, ci - 1), rows[0], (250, 250, 238))
            f.lit(max(1, ci - 1), rows[0], (110, 110, 100, 255))
    elif name == "hood_face":          # inside the hood: an arch of nothing, two eyes, a ring of teeth
        cx = (w - 1) / 2
        for j in range(h):
            half = (w / 2 - 1.3) * min(1.0, 0.45 + 0.28 * j)
            for i in range(w):
                d = abs(i - cx)
                if j >= 1 and d <= half:
                    f.stain(i, j, "void", 1.4 - 0.35 * j + 0.3 * d)
                elif j >= 1 and d <= half + 1.2:
                    f.add(i, j, -1.6)                                   # the hood's inner fold, in shadow
        ey = max(2, round(h * 0.42))
        a, b = round(cx - 1.4), round(cx + 1.4)
        for c in (a, b):
            f.set(c, ey, (255, 86, 60))
            f.lit(c, ey, (255, 66, 40, 255))
            f.lit(c, ey + 1, (90, 10, 8, 255))
        f.set(int(cx), ey - 1, (150, 30, 30))
        f.lit(int(cx), ey - 1, (120, 20, 14, 255))
        ty = h - 2
        for i in range(int(cx - 2), int(cx + 3)):
            f.stain(i, ty, "ivory", 0.9 if (i - int(cx)) % 2 == 0 else -2.0)
            if (i - int(cx)) % 2 == 0:
                f.stain(i, ty - 1, "ivory", -0.4)
    elif name == "matron_face":        # sunken eyes weeping black, a slack open mouth
        a, b = eyes_at(w)
        ey = max(1, round(h * 0.4))
        for c in (a, b):
            f.add(c, ey - 1, -1.8)
            f.stain(c, ey, "void", 0.5)
            f.set(c, ey, (232, 220, 196))
            f.lit(c, ey, (90, 80, 60, 255))
            for k in range(1, h - ey):
                f.stain(c, ey + k, "void", 2.0 - 0.25 * k)
        f.add(a - 1, ey + 1, 1.0)
        f.add(b + 1, ey + 1, 1.0)                    # cheekbones
        my = min(h - 2, ey + 2)
        for i in range(w // 2 - 1, w // 2 + 1 + (w % 2)):
            for j in (my, my + 1):
                f.stain(i, j, "void", 0.8)
        f.stain(w // 2 - 1, my, "ivory", 0.0)
        f.stain(w // 2 + (w % 2), my, "ivory", 0.0)
    elif name == "pits":               # lotus pits: clusters of small holes, rims swollen, a few lit from inside
        n_clusters = max(1, (w * h) // 40)
        holes = []
        for _ in range(n_clusters):
            if w < 4 or h < 4:
                break
            cx, cy = rng.randrange(1, w - 1), rng.randrange(1, h - 1)
            lit = rng.random() < 0.25
            for _ in range(rng.randint(3, 7)):
                i = cx + rng.choice((-2, 0, 2)) + rng.choice((0, 1))
                j = cy + rng.choice((-2, 0, 2))
                if 0 < i < w - 2 and 0 < j < h - 1 and all(abs(i - a) + abs(j - b) >= 3 for a, b, _ in holes):
                    holes.append((i, j, lit))
            for j in range(max(0, cy - 3), min(h, cy + 4)):
                for i in range(max(0, cx - 3), min(w, cx + 4)):
                    f.add(i, j, 0.35)                              # the swelling around a cluster
        big = min(w, h) >= 7
        for i, j, lit in holes:
            cells = [(i, j), (i + 1, j)] if big and (i + j) % 3 else [(i, j)]
            for (a, b) in cells:
                f.stain(a, b, "void", 1.2)
                f.add(a, b - 1, -1.0)
                f.add(a, b + 1, 1.3)
                if lit:
                    f.lit(a, b, (150, 40, 20, 255))
                    f.set(a, b, (120, 32, 22))
            f.add(cells[0][0] - 1, j, -0.3)
            f.add(cells[-1][0] + 1, j, 0.4)
    elif name == "maw":                # the Gorged's belly: a wet red throat going down to black
        cx, cy = (w - 1) / 2, (h - 1) / 2 + 0.5
        rx, ry = w * 0.34, h * 0.4
        for j in range(h):
            for i in range(w):
                d = ((i - cx) / rx) ** 2 + ((j - cy) / ry) ** 2
                if d < 1.0:
                    if d < 0.35:
                        f.stain(i, j, "void", 1.5 * d)
                    else:
                        f.stain(i, j, "meat", -3.5 + 3.5 * d)
                    if d < 0.2:
                        f.lit(i, j, (90, 8, 6, 255))
                elif d < 1.45:
                    f.stain(i, j, "meat", 0.6 + (1.45 - d) * 1.2)       # swollen lips
                elif d < 1.7:
                    f.add(i, j, -0.8)
    elif name == "gorged_face":        # small eyes under a heavy brow, slit nostrils, a stitched cheek
        a, b = eyes_at(w)
        ey = max(2, round(h * 0.42))
        for i in range(w):
            f.add(i, ey - 1, -1.5)
            f.add(i, ey - 2, 0.6)
        for c in (a, b):
            f.stain(c, ey, "void", 0.4)
            f.set(c, ey, (255, 96, 60))
            f.lit(c, ey, (255, 70, 40, 255))
        f.stain(w // 2, ey + 2, "void", 0.3)
        if w % 2 == 0:
            f.stain(w // 2 - 1, ey + 2, "void", 0.3)
        for k in range(3):
            f.stain(b + 1 - k, ey + 3, "blood", -0.4)
            f.stain(b + 1 - k, ey + 2 + (k % 2) * 2, "rope", -1.0)
    elif name == "pecs":
        mid = w // 2
        for j in range(h):
            f.add(mid, j, -1.3)
            if w % 2 == 0:
                f.add(mid - 1, j, -0.7)
        py = round(h * 0.4)
        for i in range(w):
            if abs(i - mid) > 1:
                f.add(i, py, -1.6)
                f.add(i, py - 1, 0.8)
                f.add(i, py - 2, 0.4)
        for j in range(py + 2, h, 3):
            for i in range(mid - 3, mid + 3):
                f.add(i, j, -0.9)
    elif name == "chain":              # links along a bar
        horizontal = w >= h
        n = w if horizontal else h
        for k in range(n):
            phase = k % 3
            for s in range(h if horizontal else w):
                i, j = (k, s) if horizontal else (s, k)
                if phase == 2:
                    f.add(i, j, -2.6)
                elif phase == 0:
                    f.add(i, j, 1.0)
    elif name == "broodling_mouth":
        mid = w // 2
        for j in range(h):
            f.stain(mid, j, "void", 0)
            if w % 2 == 0:
                f.stain(mid - 1, j, "void", 0)
            if j % 2 == 0:
                f.stain(mid - 1 if w % 2 else mid - 2, j, "ivory", 0.5)
                f.stain(mid + 1, j, "ivory", 0.5)
    elif name == "glow":               # the whole face glows (eyes on stalks, embers)
        for j in range(h):
            for i in range(w):
                f.shade[j, i] = 7.0
                f.set(i, j, (255, 92, 64))
                f.lit(i, j, (255, 70, 46, 255))
    elif name == "glow_pale":
        for j in range(h):
            for i in range(w):
                f.set(i, j, (200, 236, 255))
                f.lit(i, j, (170, 220, 255, 255))
    elif name == "skullface":          # a tiny carved skull
        for i in range(w):
            f.stain(i, 0, "void", 0.5) if i in eyes_at(w) else None
        for i in range(w):
            if h > 1 and i % 2 == 0:
                f.stain(i, h - 1, "void", 0.8)
    elif name == "skull_kite":         # a small skull: deep sockets with a red glint, a nasal hollow
        a, b = eyes_at(w)
        ey = max(1, round(h * 0.38))
        for c in (a, b):
            for j in (ey, ey + 1):
                f.stain(c, j, "void", 0.3)
            f.add(c, ey - 1, -1.0)
        f.set(a, ey, (255, 60, 40))
        f.lit(a, ey, (255, 50, 30, 255))
        f.set(b, ey, (255, 60, 40))
        f.lit(b, ey, (255, 50, 30, 255))
        f.stain(w // 2, ey + 2, "void", 0.6)
    elif name == "sewn_eyes":          # eyelids stitched shut
        a, b = eyes_at(w)
        ey = max(1, round(h * 0.42))
        for c in (a, b):
            for i in (c - 1, c, c + 1):
                f.add(i, ey - 1, -1.2)
                f.stain(i, ey, "blood", -0.8)
            f.stain(c, ey - 1, "rope", -0.6)
            f.stain(c, ey + 1, "rope", -0.6)
            f.add(c, ey + 2, 0.7)
    elif name == "throat":             # inside the mouth: red going down to a glowing throat
        cx, cy = (w - 1) / 2, (h - 1) / 2
        for j in range(h):
            for i in range(w):
                d = math.hypot((i - cx) / max(1, w / 2), (j - cy) / max(1, h / 2))
                if d < 0.55:
                    f.set(i, j, (255, 120, 60) if d < 0.3 else (200, 50, 30))
                    f.lit(i, j, (255, 90, 40, 255) if d < 0.3 else (150, 30, 14, 255))
                else:
                    f.stain(i, j, "meat", -1.0 - d)
    elif name == "mirror":             # cracked glass: a sheen, a bright streak, cracks from one point
        for j in range(h):
            for i in range(w):
                streak = abs((i - j * 0.6) - w * 0.25) < 0.8
                f.shade[j, i] = 5.0 + (1.6 if streak else 0.0) - 1.6 * (j / max(1, h - 1)) ** 2 + 0.4 * (i / max(1, w - 1))
                f.lit(i, j, (60, 80, 110, 255) if not streak else (120, 150, 190, 255))
        ci, cj = int(w * 0.65), int(h * 0.4)
        for di, dj in ((1, 0), (-1, -1), (0, 1), (-1, 1), (1, -1)):
            i, j = ci, cj
            for _ in range(max(w, h)):
                f.stain(i, j, "satin", 0.0)
                f.add(i + 1, j, 0.8)
                i += di
                j += dj
                if not f.inside(i, j):
                    break
                if rng.random() < 0.3:
                    i += rng.choice((-1, 0, 1)) if di == 0 else 0
    elif name == "pins":               # pin heads stuck in: red, pearl, black, brass, each with a shadow
        heads = [(200, 30, 36), (240, 236, 226), (20, 18, 22), (214, 172, 70)]
        for _ in range(max(1, (w * h) // 32)):
            i, j = rng.randrange(w), rng.randrange(h)
            f.set(i, j, rng.choice(heads))
            f.add(i + 1, j + 1, -1.2)
    elif name == "tape_marks":         # inch marks on the measuring tape
        long = f.h >= f.w
        n = f.h if long else f.w
        for k in range(n):
            if k % 2 == 0:
                i, j = (0, k) if long else (k, 0)
                f.stain(i, j, "satin", 1.0)
                if k % 6 == 0:
                    f.stain(i + (0 if not long else 1), j + (1 if not long else 0), "blood", 1.0)
    elif name == "crawler_face":       # a stretched face with no eyes, all mouth
        a, b = eyes_at(w)
        for c in (a, b):
            f.add(c, 1, -1.6)
            f.add(c, 2, -0.8)
            f.add(c, 3, 0.8)
        mt = max(3, round(h * 0.55))
        for j in range(mt, h):
            for i in range(0, w):
                f.stain(i, j, "void", 0.8 if j == mt else 0.0)
        for i in range(w):
            if i % 2 == 0:
                f.stain(i, mt, "ivory", 0.6)
            if i % 2 == 1 and mt + 1 < h:
                f.stain(i, h - 1, "ivory", 0.2)
    elif name == "pleats":             # a pleated ruff
        for i in range(w):
            for j in range(h):
                f.add(i, j, 1.0 if i % 2 == 0 else -1.0)
    elif name == "button_eye":         # a big black button sewn on
        for j in range(h):
            for i in range(w):
                f.stain(i, j, "satin", 0.5)
        if w >= 2 and h >= 2:
            f.stain(w // 2 - (1 if w % 2 == 0 else 0), h // 2, "void", 0)
            f.stain(w // 2, h // 2 - (1 if h % 2 == 0 else 0), "void", 0)
        f.lit(0, 0, (60, 60, 70, 255))
    elif name == "buckle":
        for j in range(h):
            for i in range(w):
                if 0 < i < w - 1 and 0 < j < h - 1:
                    f.stain(i, j, "leather", -0.5)
        f.add(w // 2, h // 2, 2.0)


# ------------------------------------------------------------------------------------------------ paint

def paint(model: Model, out_base: str, out_glow: str):
    tw, th = model.tex
    seed = zlib.crc32(model.name.encode()) & 0xFFFF
    cubes = list(model.cubes())
    records = []
    for k, c in enumerate(cubes):
        for name, (u, v, w, h) in faces(c).items():
            if w > 0 and h > 0:
                records.append((k, name, u, v, w, h))
    P, N, L, A, own, M, v = _shade_3d(model, records)
    v, lh = _patterns(model, P, N, L, A, own, M, v, seed)

    base = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    glow = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    bp, gp = base.load(), glow.load()
    at = 0
    for (k, name, u, vv, w, h) in records:
        c = cubes[k]
        n = w * h
        shade = v[at:at + n].reshape(h, w).copy()
        local = L[at:at + n].reshape(h, w, 3)
        at += n
        rng = random.Random(seed * 7919 + k * 131 + zlib.crc32(name.encode()) % 997 + c.seed)
        f = Face(c, name, u, vv, w, h, shade, rng, local)
        _bevel(f)
        _details(f)
        for target, dname in c.decals.items():
            if target == name or (target == "sides" and name in SIDES) or target == "all":
                decal(f, dname)
        _fray(f, seed)
        for j in range(h):
            for i in range(w):
                x, y = u + i, vv + j
                rgb = f.colour.get((i, j))
                if rgb is None:
                    mat = f.mat[j][i]
                    d = MATERIALS[mat][2]
                    idx = int(round(f.shade[j, i] + BAYER[y % 4, x % 4] * d * 1.2))
                    rgb = RAMPS[mat][max(0, min(STEPS - 1, idx))]
                bp[x, y] = (*rgb, int(f.alpha[j, i]))
        for (i, j), (r, g, b, a) in f.glow.items():
            if f.alpha[j, i] > 0:
                k2 = a / 255.0                  # premultiplied: the game adds these colours as they are
                gp[u + i, vv + j] = (int(r * k2), int(g * k2), int(b * k2), 255)
    base.save(out_base)
    glow.save(out_glow)

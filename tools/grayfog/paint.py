"""Paints the space above the gray fog's original textures (no source art): the night sky (a starry
nebula over a sea of teal fog, equirectangular), the fog puffs (billowy, lit from above), the drifting
ember (a soft glowing orb), and the screen vignette.  Run from the repo root: python3 tools/grayfog/paint.py
"""
import math
import os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "beyonder", "textures")
rng = np.random.default_rng(7)


def lattice(seed, n=64):
    return np.random.default_rng(seed).random((n, n, n)).astype(np.float32)


def noise3(p, g, freq):
    """Value noise on a wrapping lattice at 3D points p (..., 3)."""
    n = g.shape[0]
    q = p * freq
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    i0 = i % n
    i1 = (i + 1) % n
    def at(a, b, c):
        return g[a[..., 0], b[..., 1], c[..., 2]]
    x0, y0, z0 = i0, i0, i0
    x1, y1, z1 = i1, i1, i1
    c000 = g[x0[..., 0], y0[..., 1], z0[..., 2]]; c100 = g[x1[..., 0], y0[..., 1], z0[..., 2]]
    c010 = g[x0[..., 0], y1[..., 1], z0[..., 2]]; c110 = g[x1[..., 0], y1[..., 1], z0[..., 2]]
    c001 = g[x0[..., 0], y0[..., 1], z1[..., 2]]; c101 = g[x1[..., 0], y0[..., 1], z1[..., 2]]
    c011 = g[x0[..., 0], y1[..., 1], z1[..., 2]]; c111 = g[x1[..., 0], y1[..., 1], z1[..., 2]]
    fx, fy, fz = f[..., 0], f[..., 1], f[..., 2]
    x00 = c000 + (c100 - c000) * fx; x10 = c010 + (c110 - c010) * fx
    x01 = c001 + (c101 - c001) * fx; x11 = c011 + (c111 - c011) * fx
    y0_ = x00 + (x10 - x00) * fy; y1_ = x01 + (x11 - x01) * fy
    return y0_ + (y1_ - y0_) * fz


def fbm(p, seed, base, octaves=6, gain=0.5):
    total = np.zeros(p.shape[:-1], np.float32)
    amp, norm = 1.0, 0.0
    for o in range(octaves):
        total += noise3(p + o * 7.31, lattice(seed + o), base * (2 ** o)) * amp
        norm += amp
        amp *= gain
    return total / norm


def ramp(t, stops):
    """Colour ramp: stops = [(pos, (r, g, b)), ...] over t in 0..1."""
    t = np.clip(t, 0, 1)
    out = np.zeros(t.shape + (3,), np.float32)
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        m = (t >= p0) & (t <= p1)
        k = ((t - p0) / max(1e-6, p1 - p0))[..., None]
        out = np.where(m[..., None], np.array(c0) + (np.array(c1) - np.array(c0)) * k, out)
    return out


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def sky(w=2048, h=1024):
    u = (np.arange(w) + 0.5) / w
    v = (np.arange(h) + 0.5) / h
    lon = (u * 2 * math.pi)[None, :]
    lat = (math.pi / 2 - v * math.pi)[:, None]
    d = np.stack([np.cos(lat) * np.cos(lon), np.sin(lat) * np.ones_like(lon), np.cos(lat) * np.sin(lon)], -1).astype(np.float32)
    elev = np.sin(lat) * np.ones_like(lon)  # 1 up, -1 down
    # the night: deep navy-teal, lighter towards the horizon where the fog glows
    night = ramp(1 - np.clip(elev, 0, 1), [(0, (4, 10, 20)), (0.6, (8, 22, 34)), (1.0, (22, 58, 70))])
    # nebula: domain-warped clouds in teal, blue, violet and rose, strongest in a tilted band
    warp = np.stack([fbm(d, 11, 1.6, 4), fbm(d + 3.1, 12, 1.6, 4), fbm(d + 6.7, 13, 1.6, 4)], -1)
    q = d + (warp - 0.5) * 0.9
    cloud = fbm(q, 21, 1.4, 7)
    detail = fbm(q * 2.3, 31, 2.0, 6)
    hue = fbm(d, 41, 0.9, 3)
    band = np.exp(-((d[..., 1] * 0.8 + d[..., 0] * 0.5 - 0.45) ** 2) / 0.45)
    dens = smooth(0.38, 0.76, cloud) * (0.45 + 0.55 * band) * smooth(0.0, 0.3, elev)
    dens *= 0.55 + 0.7 * detail
    neb = ramp(hue, [(0.0, (30, 200, 175)), (0.3, (40, 150, 210)), (0.5, (70, 105, 225)), (0.7, (140, 80, 210)), (0.88, (225, 90, 170)), (1.0, (240, 125, 160))])
    dust = smooth(0.55, 0.7, fbm(q * 1.7, 51, 1.8, 5)) * band
    img = night + neb * (dens ** 1.25)[..., None] * 1.15
    img *= (1 - 0.65 * dust)[..., None]
    glow = smooth(0.6, 0.95, cloud) * band * smooth(0.0, 0.3, elev)
    img += np.array([120, 200, 230]) * (glow ** 2)[..., None] * 0.35
    # stars, thicker where the nebula is
    stars = np.zeros((h, w), np.float32)
    count = 9000
    ys = rng.integers(0, h // 2 + 40, count)
    xs = rng.integers(0, w, count)
    keep = rng.random(count) < (0.25 + 0.75 * np.clip(dens[ys, xs] * 3, 0, 1))
    ys, xs = ys[keep], xs[keep]
    bright = rng.random(len(ys)) ** 3
    for y, x, b in zip(ys, xs, bright):
        s = 160 + 95 * b
        stars[y, x] = max(stars[y, x], s)
        if b > 0.55:
            for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
                yy, xx = y + dy, (x + dx) % w
                if 0 <= yy < h:
                    stars[yy, xx] = max(stars[yy, xx], s * 0.45)
    tint = ramp(fbm(d, 61, 3.0, 2), [(0, (190, 210, 255)), (0.5, (255, 255, 255)), (1, (255, 205, 225))]) / 255.0
    img += stars[..., None] * tint * smooth(-0.02, 0.15, elev)[..., None]
    # below the horizon: the sea of fog, teal and billowing, darkening towards the depths
    sea = fbm(d * 1.0, 71, 2.2, 6)
    seaCol = ramp(sea, [(0, (8, 24, 32)), (0.5, (18, 52, 62)), (1, (52, 120, 132))])
    seaMix = smooth(0.08, -0.12, elev)[..., None]
    deep = smooth(-0.2, -0.9, elev)[..., None]
    seaCol = seaCol * (1 - 0.6 * deep)
    img = img * (1 - seaMix) + seaCol * seaMix
    # a luminous haze just above the horizon
    img += np.array([30, 95, 105]) * (np.exp(-((elev - 0.03) ** 2) / 0.02))[..., None] * 0.35
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(os.path.join(ROOT, "environment", "gray_fog_sky.png"))


def puffs(count=8, s=128):
    yy, xx = np.mgrid[0:s, 0:s].astype(np.float32)
    u, v = (xx + 0.5) / s, (yy + 0.5) / s
    for k in range(count):
        r = np.random.default_rng(100 + k)
        clear = np.ones((s, s), np.float32)
        for _ in range(r.integers(5, 9)):  # billows: lobes heaped up from a flatter base, blended softly
            cx, cy = 0.5 + r.uniform(-0.15, 0.15), 0.54 + r.uniform(-0.15, 0.08)
            rad = r.uniform(0.17, 0.27)
            lobe = np.exp(-(((u - cx) ** 2 + ((v - cy) * 1.1) ** 2) / (rad ** 2)) * 1.2)
            clear *= 1 - 0.85 * lobe
        body = 1 - clear
        p = np.stack([u * 3.0 + k * 1.7, v * 3.0, np.full_like(u, k * 0.37)], -1)
        n1 = fbm(p, 200 + k, 1.3, 5)
        n2 = fbm(p * 2.0, 300 + k, 1.6, 4)
        a = body * (0.55 + 0.75 * n1) - 0.18 + (n2 - 0.5) * 0.25
        a = np.clip(a / 0.7, 0, 1)
        edge = np.clip((0.5 - np.hypot(u - 0.5, v - 0.5)) * 7.0, 0, 1)
        a = (a ** 1.3) * edge
        # lit from above: bright crowns, shadowed undersides, a little inner shading
        shade = 0.62 + 0.38 * np.clip(1.15 - v * 1.25, 0, 1) + (n1 - 0.5) * 0.25
        shade = np.clip(shade, 0.4, 1.0)
        rgb = (np.stack([shade, shade, shade], -1) * 255).astype(np.uint8)
        out = np.dstack([rgb, (a * 255).astype(np.uint8)])
        Image.fromarray(out, "RGBA").save(os.path.join(ROOT, "particle", f"mist_{k}.png"))


def ember(s=64):
    yy, xx = np.mgrid[0:s, 0:s].astype(np.float32)
    d = np.hypot((xx + 0.5) / s - 0.5, (yy + 0.5) / s - 0.5) * 2
    core = np.exp(-(d ** 2) / 0.08)
    disc = smooth(1.0, 0.72, d) * 0.55
    ring = np.exp(-((d - 0.82) ** 2) / 0.004) * 0.25
    a = np.clip(core * 0.9 + disc + ring, 0, 1) * smooth(1.0, 0.92, d)
    white = np.clip(0.75 + 0.25 * core, 0, 1)
    rgb = (np.stack([white, white, white], -1) * 255).astype(np.uint8)
    Image.fromarray(np.dstack([rgb, (a * 255).astype(np.uint8)]), "RGBA").save(os.path.join(ROOT, "particle", "fog_ember.png"))


def vignette(s=256):
    yy, xx = np.mgrid[0:s, 0:s].astype(np.float32)
    d = np.hypot((xx + 0.5) / s - 0.5, ((yy + 0.5) / s - 0.5) * 1.1) * 2
    a = smooth(0.45, 1.35, d) * 0.85
    out = np.zeros((s, s, 4), np.uint8)
    out[..., 0:3] = (4, 12, 18)
    out[..., 3] = (a * 255).astype(np.uint8)
    Image.fromarray(out, "RGBA").save(os.path.join(ROOT, "gui", "gray_fog_vignette.png"))


def veil(name, base, alpha_base, alpha_over, glint, seed):
    """A veiled figure's skin: a translucent shape of tinted mist, faceless."""
    r = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:64, 0:64]
    p = np.stack([xx / 16.0, yy / 16.0, np.full(xx.shape, seed * 0.1)], -1).astype(np.float32)
    n = fbm(p, 400 + seed, 1.0, 4)
    rgb = np.clip(np.array(base)[None, None, :] * (0.75 + 0.5 * n[..., None]), 0, 255)
    a = np.zeros((64, 64), np.float32)
    def region(x0, y0, x1, y1, alpha, holes):
        sub = alpha * (0.8 + 0.4 * n[y0:y1, x0:x1])
        if holes:
            sub = np.where(r.random(sub.shape) < 0.25, 0, sub)
        a[y0:y1, x0:x1] = sub
    for box in [(0, 0, 32, 16), (0, 16, 56, 32), (16, 48, 48, 64)]:
        region(*box, alpha_base, False)
    for box in [(32, 0, 64, 16), (0, 32, 56, 48), (0, 48, 16, 64), (48, 48, 64, 64)]:
        region(*box, alpha_over, True)
    rgb[8:16, 8:16] = np.clip(rgb[8:16, 8:16] * 1.15, 0, 255)  # a featureless glow where the face would be
    for _ in range(22):
        y, x = r.integers(0, 64), r.integers(0, 64)
        if a[y, x] > 0:
            rgb[y, x] = glint
    out = np.dstack([rgb.astype(np.uint8), np.clip(a, 0, 255).astype(np.uint8)])
    Image.fromarray(out, "RGBA").save(os.path.join(ROOT, "entity", name))


if __name__ == "__main__":
    veil("veiled.png", (52, 118, 130), 175, 90, (170, 240, 250), 7)
    veil("veiled_fool.png", (12, 30, 38), 232, 160, (200, 60, 60), 9)
    os.makedirs(os.path.join(ROOT, "environment"), exist_ok=True)
    os.makedirs(os.path.join(ROOT, "gui"), exist_ok=True)
    puffs()
    ember()
    vignette()
    sky()
    print("painted")

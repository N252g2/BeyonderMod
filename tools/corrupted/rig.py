"""The building blocks for the Corrupted's models: parts with pivots and rotations, cubes with materials.

Units are Minecraft model pixels (1/16 of a block), y pointing down, the ground at y = 24 of the root.
A part's pivot is given relative to its parent's pivot (as in Minecraft); its cubes relative to its own
pivot. Sizes may be fractional: the generator rounds the texture box up and shrinks the cube back with a
CubeDeformation, so every texel stays whole.

Besides plain cubes there are a few shapes that read better than a box:
  blob()   three crossed boxes that together look rounded (pods, bellies, skulls)
  plane()  a flat card with no thickness, for rags, coat tails, hair and fur (both sides drawn)
"""
from __future__ import annotations

import math
from dataclasses import dataclass, field


@dataclass
class Cube:
    origin: tuple[float, float, float]
    size: tuple[float, float, float]
    mat: str
    decals: dict = field(default_factory=dict)   # face name ("front", "sides", "all", ...) -> decal name
    fray: int = 0                                # ragged bottom edge, up to this many texels
    fray_top: int = 0                            # ragged top edge (collars, fur standing up)
    fray_back: int = 0                           # ragged back edge of a flat (x-z) card: wing and tail feathers
    lace: object = False                         # small holes: True near the hem, "all" everywhere (a veil)
    seed: int = 0
    shade: float = 0.0                           # nudges the whole cube lighter or darker on its ramp
    face_mats: dict = field(default_factory=dict)  # a different material on some faces (a coat's lining)
    # filled in by the packer
    uv: tuple[int, int] = (0, 0)

    def box(self) -> tuple[int, int, int]:
        return tuple(int(math.ceil(s - 1e-6)) for s in self.size)


@dataclass
class Part:
    name: str
    pivot: tuple[float, float, float]
    rot: tuple[float, float, float] = (0.0, 0.0, 0.0)   # degrees, applied x then y then z (Minecraft's ZYX)
    cubes: list[Cube] = field(default_factory=list)
    children: list["Part"] = field(default_factory=list)

    def cube(self, origin, size, mat, **kw) -> "Part":
        self.cubes.append(Cube(tuple(map(float, origin)), tuple(map(float, size)), mat, **kw))
        return self

    def plane(self, origin, size, mat, **kw) -> "Part":
        """A card: one of the sizes is 0. Frayed cards make rags, hair and fur."""
        return self.cube(origin, size, mat, **kw)

    def blob(self, centre, radius, mat, **kw) -> "Part":
        """A rounded lump: three crossed boxes, each long on a different axis (never sharing a face)."""
        cx, cy, cz = centre
        rx, ry, rz = radius
        for fx, fy, fz in ((1.0, 0.72, 0.8), (0.8, 1.0, 0.72), (0.72, 0.8, 1.0)):
            self.cube((cx - rx * fx, cy - ry * fy, cz - rz * fz), (2 * rx * fx, 2 * ry * fy, 2 * rz * fz), mat, **kw)
        return self

    def child(self, name, pivot, rot=(0, 0, 0)) -> "Part":
        p = Part(name, tuple(map(float, pivot)), tuple(map(float, rot)))
        self.children.append(p)
        return p

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()


@dataclass
class Model:
    name: str
    tex: tuple[int, int]
    root: Part = field(default_factory=lambda: Part("root", (0.0, 24.0, 0.0)))

    def part(self, name, pivot, rot=(0, 0, 0)) -> Part:
        return self.root.child(name, pivot, rot)

    def find(self, name) -> Part:
        for p in self.root.walk():
            if p.name == name:
                return p
        raise KeyError(name)

    def parts(self):
        return [p for p in self.root.walk() if p is not self.root]

    def cubes(self):
        for p in self.root.walk():
            yield from p.cubes


def rotation(rx, ry, rz):
    """Minecraft's part rotation (x first, then y, then z) as a 3x3 matrix."""
    rx, ry, rz = (math.radians(a) for a in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    Y = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    Z = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return matmul(Z, matmul(Y, X))


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def matvec(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def transforms(model: Model) -> dict:
    """Every part's rest-pose transform, local -> model space: {id(part): (R, t)} with world = R @ p + t."""
    out = {}

    def walk(part, R, t):
        out[id(part)] = (R, t)
        for ch in part.children:
            walk(ch, matmul(R, rotation(*ch.rot)), [a + b for a, b in zip(matvec(R, ch.pivot), t)])

    walk(model.root, [[1, 0, 0], [0, 1, 0], [0, 0, 1]], list(model.root.pivot))
    return out


def aim(parent_R, target, step=2):
    """The (x, 0, z) rotation that points a part's +y (its length) along a model-space direction, given
    its parent's model-space rotation."""
    n = math.sqrt(sum(c * c for c in target))
    t = [c / n for c in target]
    best = None
    for a in range(-180, 180, step):
        for b in range(-180, 180, step):
            d = matvec(matmul(parent_R, rotation(a, 0, b)), (0, 1, 0))
            score = sum(x * y for x, y in zip(d, t))
            if best is None or score > best[0]:
                best = (score, a, b)
    return (best[1], 0, best[2])


def owners(model: Model) -> dict:
    """id(cube) -> the part it belongs to."""
    return {id(c): p for p in model.root.walk() for c in p.cubes}


def faces(cube: Cube) -> dict[str, tuple[int, int, int, int]]:
    """Minecraft's box UV: each face's rectangle (u, v, width, height) in the texture."""
    u, v = cube.uv
    w, h, d = cube.box()
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),          # -X (the model's right, seen from the front)
        "front": (u + d, v + d, w, h),       # -Z: where the creature faces
        "left": (u + d + w, v + d, d, h),    # +X
        "back": (u + 2 * d + w, v + d, w, h),
    }


def pack(model: Model) -> None:
    """Places every cube's texture box on the sheet, tallest first, in shelves. If they don't fit, the
    sheet grows (height first, then width), always in powers of two."""
    tw, th = model.tex
    cubes = sorted(model.cubes(), key=lambda c: (-(c.box()[2] + c.box()[1]), -(c.box()[0] + c.box()[2])))
    while True:
        x = y = shelf = 0
        ok = True
        for c in cubes:
            w, h, d = c.box()
            bw, bh = max(1, 2 * (d + w)), max(1, d + h)
            if x + bw > tw:
                x, y, shelf = 0, y + shelf + 1, 0
            if y + bh > th or bw > tw:
                ok = False
                break
            c.uv = (x, y)
            x += bw + 1
            shelf = max(shelf, bh)
        if ok:
            model.tex = (tw, th)
            return
        if th < tw:
            th *= 2
        else:
            tw *= 2

"""The Corrupted, built cube by cube. Original designs (the references only set the mood and the blocky,
many-part style). Names of the parts that the game animates must stay as they are; see
client/corrupted/CorruptedModels.java.

    hollow_lamplighter  a stilt-tall lamplighter in a rag coat, a lantern burning where its heart was
    ossuary_hound       a skinless hound wearing its bones outside, horned, ribbed, tail like a blade
    flayed_penitent     a hunched penitent in a robe of its own skin, every fold opening an eye
    brood_matron        a pale woman rooted in a mound of pitted pods that hatch her brood
    broodling           one of her pods, risen on six legs
    gorged              a hunched glutton whose belly has become a mouth
"""
import math

import random

from rig import Model, Part, aim, matmul, rotation

# --------------------------------------------------------------------------------------------- helpers


def finger(parent: Part, name, pivot, rot, length, thick, mat="flesh", claw=1.4, claw_mat="claw"):
    f = parent.child(name, pivot, rot)
    f.cube((-thick / 2, 0, -thick / 2), (thick, length, thick), mat)
    if claw:
        f.cube((-thick / 2 + 0.05, length - 0.2, -thick / 2 - 0.25), (thick - 0.1, claw, thick + 0.1), claw_mat)
    return f


def claws(part: Part, xs, y, z_front, length=1.3, w=0.6, h=0.9, mat="claw"):
    for x in xs:
        part.cube((x - w / 2, y, z_front - length), (w, h, length), mat)


def teeth(part: Part, a0, a1, y, fixed, n, length=1.2, size=0.55, up=False, along="x", mat="ivory"):
    """A row of n teeth from a0 to a1 along x (at z = fixed) or along z (at x = fixed), hanging down from y
    (or standing up from it)."""
    for k in range(n):
        t = k / (n - 1) if n > 1 else 0.5
        a = a0 + (a1 - a0) * t
        ln = length * (0.75 + 0.5 * ((k * 7919) % 11) / 10)
        y0 = y - ln if up else y
        if along == "x":
            part.cube((a - size / 2, y0, fixed - size / 2), (size, ln, size), mat)
        else:
            part.cube((fixed - size / 2, y0, a - size / 2), (size, ln, size), mat)


def tuft(parent: Part, name, pivot, rot, w, h, mat="fur", up=True, depth=3, seed=0):
    """Fur or hair: two crossed frayed cards."""
    t = parent.child(name, pivot, rot)
    if up:
        t.plane((-w / 2, -h, 0), (w, h, 0), mat, fray_top=depth, seed=seed)
        t.plane((0, -h, -w / 2), (0, h, w), mat, fray_top=depth, seed=seed + 1)
    else:
        t.plane((-w / 2, 0, 0), (w, h, 0), mat, fray=depth, seed=seed)
        t.plane((0, 0, -w / 2), (0, h, w), mat, fray=depth, seed=seed + 1)
    return t


def spike(parent: Part, name, pivot, rot, base, length, mat="bone", tip="ivory"):
    s = parent.child(name, pivot, rot)
    s.cube((-base / 2, -length * 0.6, -base / 2), (base, length * 0.6, base), mat)
    s.cube((-base * 0.3, -length, -base * 0.3), (base * 0.6, length * 0.42, base * 0.6), tip)
    return s


# ------------------------------------------------------------------------------------- Hollow Lamplighter


def lamplighter() -> Model:
    m = Model("hollow_lamplighter", (256, 256))
    hips = m.part("hips", (0, -22, 0))
    hips.cube((-4.2, -2, -2.6), (8.4, 4, 5.2), "cloth")
    hips.cube((-4.5, -0.6, -2.9), (9, 1.3, 5.8), "leather")
    hips.cube((-1.0, -0.9, -3.25), (2, 1.9, 0.5), "brass", decals={"front": "buckle"})
    keys = hips.child("keys", (-3.6, 0.7, -2.5), (0, 0, 4))
    keys.cube((-0.6, 0, -0.2), (1.2, 1.2, 0.4), "iron")
    keys.cube((-0.2, 1.2, -0.2), (0.4, 2.5, 0.4), "iron")
    keys.cube((-0.3, 3.7, -0.3), (0.6, 2.2, 0.6), "brass")
    keys.cube((-0.3, 5.2, -1.0), (0.6, 0.6, 0.8), "brass")
    for side, x, s in (("l", 2.2, 1), ("r", -2.2, -1)):
        leg = hips.child(f"leg_{side}", (x, 1.5, 0))
        leg.cube((-1.6, -0.5, -1.6), (3.2, 11, 3.2), "cloth", fray=1)
        leg.cube((-0.9, 9.7, -2.05), (1.8, 1.6, 0.8), "bone")              # a kneecap through the cloth
        shin = leg.child(f"shin_{side}", (0, 10.5, 0))
        shin.cube((-1.1, 0, -1.1), (2.2, 8.6, 2.2), "cloth")
        shin.cube((-1.35, 2, -1.35), (2.7, 0.9, 2.7), "leather")
        shin.cube((-1.35, 5, -1.35), (2.7, 0.9, 2.7), "leather")
        foot = shin.child(f"foot_{side}", (0, 8.5, 0))
        foot.cube((-1.4, 0, -3.4), (2.8, 1.5, 4.6), "leather")
        foot.cube((-0.9, 0.4, -4.7), (1.8, 1.1, 1.3), "leather")
    # the coat's skirts: torn tails behind, flaps at the sides and the front
    for name, pivot, rot, origin, size, fray, seed, inner in (
            ("coat_back", (0, 0.5, 2.65), (8, 0, 0), (-4.6, 0, 0), (9.2, 15, 0), 5, 1, "front"),
            ("coat_tail_l", (2.4, 0.5, 2.9), (13, 0, -5), (-2, 0, 0), (4.2, 18.5, 0), 6, 2, "front"),
            ("coat_tail_r", (-2.4, 0.5, 2.9), (12, 0, 5), (-2.2, 0, 0), (4.2, 17, 0), 6, 3, "front"),
            ("coat_l", (4.45, 0.5, 0), (0, 0, -6), (0, 0, -2.8), (0, 14, 5.6), 4, 4, "right"),
            ("coat_r", (-4.45, 0.5, 0), (0, 0, 6), (0, 0, -2.8), (0, 14, 5.6), 4, 5, "left"),
            ("coat_front_l", (2.6, 0.5, -2.75), (-5, 0, -4), (-1.6, 0, 0), (3.4, 13, 0), 4, 6, "back"),
            ("coat_front_r", (-2.6, 0.5, -2.75), (-5, 0, 4), (-1.8, 0, 0), (3.4, 12, 0), 4, 7, "back")):
        hips.child(name, pivot, rot).plane(origin, size, "cloth", fray=fray, seed=seed, face_mats={inner: "robe"})

    torso = hips.child("torso", (0, -2, 0), (16, 0, 0))
    torso.cube((-2.6, -5.5, -1.6), (5.2, 5.6, 3.2), "flesh")
    torso.cube((-4.6, -15, 0.9), (9.2, 15, 1.7), "cloth")
    torso.cube((3.2, -15, -2.4), (1.5, 14, 3.4), "cloth")
    torso.cube((-4.7, -15, -2.4), (1.5, 14, 3.4), "cloth")
    torso.cube((-3.2, -14, -2.2), (6.4, 8.5, 3.2), "flesh", decals={"front": "ribcage"})
    for y in (-13, -11.6, -10.2, -8.8):
        torso.cube((1.2, y, -2.75), (2.2, 0.7, 0.7), "bone")
        torso.cube((-3.4, y, -2.75), (2.2, 0.7, 0.7), "bone")
    torso.cube((-0.6, -14.3, -2.7), (1.2, 1.7, 0.6), "bone")
    torso.cube((2.0, -15.2, -2.95), (1.6, 11, 0.9), "cloth")
    torso.cube((-3.6, -15.2, -2.95), (1.6, 11, 0.9), "cloth")
    for y in (-12.5, -10, -7.5):
        torso.cube((2.45, y, -3.2), (0.7, 0.7, 0.3), "brass")
    torso.cube((3.0, -16.2, -2.6), (2.8, 2.4, 5.2), "cloth")
    torso.cube((-5.8, -16.2, -2.6), (2.8, 2.4, 5.2), "cloth")
    torso.child("collar", (0, -15.6, 0.9), (-14, 0, 0)).plane((-5, -6.5, 0.8), (10, 6.5, 0), "cloth", fray_top=3, seed=8)
    torso.child("collar_l", (4.6, -15.6, -0.2), (0, -25, -14)).plane((0, -6, -2.6), (0, 6, 3.8), "cloth", fray_top=2, seed=9)
    torso.child("collar_r", (-4.6, -15.6, -0.2), (0, 25, 14)).plane((0, -6, -2.6), (0, 6, 3.8), "cloth", fray_top=2, seed=10)
    lantern = torso.child("lantern", (0, -10.2, -1.2))
    lantern.cube((-1.8, 1.9, -1.8), (3.6, 0.6, 3.6), "brass")
    lantern.cube((-1.8, -2.6, -1.8), (3.6, 0.6, 3.6), "brass")
    for bx in (-1.7, 1.2):
        for bz in (-1.7, 1.2):
            lantern.cube((bx, -2, bz), (0.5, 3.9, 0.5), "brass")
    lantern.cube((-1.2, -2, -1.2), (2.4, 3.9, 2.4), "glass", decals={"all": "flame"})
    lantern.cube((-0.4, -3.3, -0.4), (0.8, 0.7, 0.8), "brass")

    neck = torso.child("neck", (0, -15, -0.4), (-14, 0, 0))
    neck.cube((-1.1, -4.2, -1.1), (2.2, 4.6, 2.2), "flesh")
    neck.cube((-0.6, -3.8, 1.0), (1.2, 1, 0.7), "bone")
    neck.cube((-0.6, -2.0, 1.0), (1.2, 1, 0.7), "bone")
    head = neck.child("head", (0, -4, 0), (-2, 0, 0))
    head.cube((-3.7, -8.8, -1.2), (7.4, 9.2, 5.2), "cloth")
    head.cube((-3.2, -8.3, -2.55), (6.4, 8.6, 1.5), "porcelain", decals={"front": "mask"})
    head.cube((-3.0, -6.7, -2.95), (6.0, 0.8, 0.5), "porcelain")
    head.cube((-0.5, -5.6, -2.95), (1.0, 2.4, 0.5), "porcelain")
    head.plane((3.75, -8, -1.2), (0, 10.5, 5), "cloth", fray=3, seed=11)
    head.plane((-3.75, -8, -1.2), (0, 10.5, 5), "cloth", fray=3, seed=12)
    head.child("cowl", (0, 0, 4.0), (12, 0, 0)).plane((-3.6, 0, 0), (7.2, 7, 0), "cloth", fray=3, seed=13)
    hat = head.child("hat", (0, -8.8, 0.2), (-6, 0, 7))
    hat.cube((-5.2, -0.8, -5.2), (10.4, 0.8, 10.4), "cloth")
    hat.cube((-3.4, -7.2, -3.4), (6.8, 6.4, 6.8), "cloth")
    hat.cube((-3.6, -2.3, -3.6), (7.2, 1.5, 7.2), "robe")
    hat.cube((-0.9, -2.5, -3.9), (1.8, 1.9, 0.4), "brass", decals={"front": "buckle"})
    hat.child("hat_top", (0, -7.2, 0), (4, 0, -10)).cube((-3.3, -4.2, -3.3), (6.6, 4.2, 6.6), "cloth")
    candle = hat.child("candle", (3.4, -0.8, -2.6))
    candle.cube((-0.65, -2.8, -0.65), (1.3, 2.8, 1.3), "wax")
    candle.cube((-0.9, -0.6, -0.9), (1.8, 0.6, 1.8), "wax")
    candle.cube((-0.35, -3.9, -0.35), (0.7, 1.1, 0.7), "glass", decals={"all": "ember"})

    for side, x, sgn in (("l", 4.6, 1), ("r", -4.6, -1)):
        arm = torso.child(f"arm_{side}", (x, -14.6, 0), (-12, 0, -7 * sgn))
        arm.cube((-1.3, -0.6, -1.3), (2.6, 11.2, 2.6), "cloth", fray=2, seed=20 + sgn)
        arm.cube((-1.4, 8.0, 0.75), (2.8, 2, 0.7), "leather")
        fore = arm.child(f"fore_{side}", (0, 10.6, 0), (-12, 0, 0))
        fore.cube((-0.8, -0.5, -0.8), (1.6, 10.5, 1.6), "flesh")
        fore.cube((-1.0, 8.8, -1.0), (2, 1.2, 2), "bone")
        hand = fore.child(f"hand_{side}", (0, 10, 0))
        hand.cube((-1.1, 0, -1.3), (2.2, 2.2, 2.6), "flesh")
        curl = -18 if side == "l" else -75
        for k, fx in enumerate((-0.8, -0.27, 0.27, 0.8)):
            finger(hand, f"finger_{side}_{k}", (fx * sgn, 2.0, -0.6), (curl - k * 3, 0, (k - 1.5) * 5 * sgn), 4.2 - abs(k - 1.5) * 0.4, 0.56)
        finger(hand, f"thumb_{side}", (1.0 * sgn, 1.0, -1.0), (-30, 0, -35 * sgn), 2.8, 0.6)
    pole = m.find("hand_r").child("pole", (0, 2.2, -1.6), (8, 0, -16))
    pole.cube((-0.5, -40, -0.5), (1, 50, 1), "wood")
    pole.cube((-0.65, 8.6, -0.65), (1.3, 1.4, 1.3), "brass")
    pole.cube((-0.65, -41.5, -0.65), (1.3, 1.6, 1.3), "brass")
    pole.cube((-0.45, -41.2, -4.2), (0.9, 0.9, 3.7), "brass")
    lamp = pole.child("pole_lamp", (0, -40.3, -3.7))
    lamp.cube((-0.2, 0, -0.2), (0.4, 1.6, 0.4), "iron")
    lamp.cube((-1.1, 1.6, -1.1), (2.2, 0.5, 2.2), "brass")
    lamp.cube((-0.8, 2.1, -0.8), (1.6, 2.2, 1.6), "glass", decals={"all": "flame"})
    lamp.cube((-1.1, 4.3, -1.1), (2.2, 0.5, 2.2), "brass")
    for bx in (-1.0, 0.65):
        for bz in (-1.0, 0.65):
            lamp.cube((bx, 2.1, bz), (0.35, 2.2, 0.35), "brass")
    return m


# ------------------------------------------------------------------------------------------ Ossuary Hound


def hound() -> Model:
    m = Model("ossuary_hound", (256, 128))
    body = m.part("body", (0, -15, 1))
    body.cube((-4, -4.5, -9.5), (8, 8.5, 9.5), "flesh")
    body.cube((-3, -3.5, 0), (6, 5.5, 8.5), "flesh")
    body.cube((-3.6, -4, 8), (7.2, 7, 5.5), "flesh")
    for k in range(5):
        z = -8.8 + 2.1 * k
        hgt = 6.8 - 0.35 * k
        body.cube((3.9, -4.3, z), (0.8, hgt, 1.1), "bone")
        body.cube((-4.7, -4.3, z), (0.8, hgt, 1.1), "bone")
        body.cube((-4.4, -5.0, z), (8.8, 0.8, 1.1), "bone")
    for z in (1.5, 3.8):
        body.cube((2.9, -3.7, z), (0.8, 4.2, 1.0), "bone")
        body.cube((-3.7, -3.7, z), (0.8, 4.2, 1.0), "bone")
    for k in range(9):
        z = -9.2 + 2.5 * k
        hgt = 3.2 - 0.22 * k
        body.cube((-0.7, -5.0 - hgt, z), (1.4, hgt, 1.3), "bone")
    body.cube((3.8, -5.2, -9.2), (1.8, 4.6, 5.6), "bone")
    body.cube((-5.6, -5.2, -9.2), (1.8, 4.6, 5.6), "bone")
    body.cube((-4, -4.8, 8.2), (8, 1.6, 5.2), "bone")
    body.cube((3.4, -3.6, 9), (1.2, 3, 3), "bone")
    body.cube((-4.6, -3.6, 9), (1.2, 3, 3), "bone")
    tuft(body, "mane_0", (0, -4.5, -8.6), (-35, 0, 0), 9, 5, depth=3, seed=1)
    tuft(body, "mane_1", (3.0, -3.2, -6), (-20, 0, -35), 5, 4.5, depth=3, seed=3)
    tuft(body, "mane_2", (-3.0, -3.2, -6), (-20, 0, 35), 5, 4.5, depth=3, seed=5)
    tuft(body, "flank_l", (3.7, 0.5, 9.5), (0, 0, -15), 4, 5, up=False, depth=3, seed=7)
    tuft(body, "flank_r", (-3.7, 0.5, 9.5), (0, 0, 15), 4, 5, up=False, depth=3, seed=9)

    neck = body.child("neck", (0, -2.5, -9.5), (-28, 0, 0))
    neck.cube((-2.4, -2.6, -6.5), (4.8, 5, 7), "flesh")
    for k in range(3):
        neck.cube((-0.6, -4.2, -6 + k * 2.1), (1.2, 1.7, 1.2), "bone")
    tuft(neck, "mane_3", (0, -2.5, -3), (-10, 0, 0), 6, 4, depth=3, seed=11)
    head = neck.child("head", (0, -0.3, -6.2), (28, 0, 0))
    head.cube((-3, -3.2, -6), (6, 5.6, 6.2), "bone")
    head.cube((-2.4, -4.0, -5.4), (4.8, 0.8, 5), "bone")
    head.cube((-2.0, -1.8, -12.2), (4, 3.2, 6.3), "bone", decals={"front": "nostrils"})
    head.cube((-3.3, -3.0, -6.4), (6.6, 1.2, 1.4), "bone")
    head.cube((2.4, -0.6, -6.6), (1, 2, 3.2), "bone")
    head.cube((-3.4, -0.6, -6.6), (1, 2, 3.2), "bone")
    head.cube((-2.6, -1.7, -6.3), (1.6, 1.3, 0.4), "void", decals={"front": "socket"})
    head.cube((1.0, -1.7, -6.3), (1.6, 1.3, 0.4), "void", decals={"front": "socket"})
    teeth(head, -11.6, -6.8, 1.4, 1.65, 5, length=1.1, along="z")
    teeth(head, -11.6, -6.8, 1.4, -1.65, 5, length=1.1, along="z")
    teeth(head, -1.3, 1.3, 1.4, -11.85, 4, length=1.2)
    jaw = head.child("jaw", (0, 1.5, -5.4))
    jaw.cube((-1.8, 0, -6.6), (3.6, 1.3, 7.2), "bone")
    jaw.cube((-0.9, -0.3, -5.8), (1.8, 0.4, 5.2), "meat")
    teeth(jaw, -6.2, -1.6, 0, 1.4, 4, length=1.0, up=True, along="z")
    teeth(jaw, -6.2, -1.6, 0, -1.4, 4, length=1.0, up=True, along="z")
    for side, x, sgn in (("l", 2.4, 1), ("r", -2.4, -1)):
        horn = head.child(f"horn_{side}", (x, -3.3, -3), (35, 18 * sgn, 12 * sgn))
        horn.cube((-0.9, -3.6, -0.9), (1.8, 3.7, 1.8), "horn")
        mid = horn.child(f"horn_{side}_mid", (0, -3.5, 0), (-38, 0, 0))
        mid.cube((-0.7, -3.5, -0.7), (1.4, 3.6, 1.4), "horn")
        mid.child(f"horn_{side}_tip", (0, -3.4, 0), (-38, 0, 0)).cube((-0.45, -3.3, -0.45), (0.9, 3.4, 0.9), "horn")

    for side, x, sgn in (("l", 3.0, 1), ("r", -3.0, -1)):
        leg = body.child(f"front_{side}", (x, 1.5, -6.5))
        leg.cube((-1.7, -1.5, -1.9), (3.4, 7.5, 3.8), "flesh")
        leg.cube((-0.6, 4.3, 1.5), (1.2, 1.3, 1.6), "bone")
        leg.plane((0, 0.5, 1.9), (0, 5.5, 2.6), "fur", fray=3, seed=13 + sgn)
        lower = leg.child(f"front_lower_{side}", (0, 6, 0))
        lower.cube((-0.95, 0, -0.95), (1.9, 5.6, 1.9), "bone")
        paw = lower.child(f"front_paw_{side}", (0, 5.5, 0))
        paw.cube((-1.5, 0, -2.4), (3, 2, 3.6), "flesh")
        claws(paw, (-1.05, 0, 1.05), 0.8, -2.4, length=1.4)
        back = body.child(f"hind_{side}", (x, 0.5, 9.5), (-25, 0, 0))
        back.cube((-1.9, -1.5, -2.3), (3.8, 7.4, 4.6), "flesh")
        back.cube((-1.2 if sgn > 0 else -0.8, 0.5, -2.5), (2, 3, 0.6), "bone")
        shin = back.child(f"hind_shin_{side}", (0, 5.5, 0), (55, 0, 0))
        shin.cube((-0.95, 0, -0.95), (1.9, 5.4, 1.9), "bone")
        foot = shin.child(f"hind_foot_{side}", (0, 5.2, 0), (-30, 0, 0))
        foot.cube((-1, 0, -1), (2, 3.5, 2), "flesh")
        hpaw = foot.child(f"hind_paw_{side}", (0, 3.4, 0))
        hpaw.cube((-1.4, 0, -2.4), (2.8, 1.6, 3.4), "flesh")
        claws(hpaw, (-0.95, 0, 0.95), 0.5, -2.4, length=1.3)

    tail = body.child("tail", (0, -2.5, 13), (-35, 0, 0))
    tail.cube((-1.1, -1.1, 0), (2.2, 2.2, 4.2), "bone")
    tail.cube((-0.4, -2.4, 1.2), (0.8, 1.3, 1.6), "bone")
    t2 = tail.child("tail_mid", (0, 0, 4), (18, 0, 0))
    t2.cube((-0.8, -0.8, -0.3), (1.6, 1.6, 0.6), "flesh")
    t2.cube((-0.9, -0.9, 0.3), (1.8, 1.8, 3.7), "bone")
    t2.cube((-0.35, -2.0, 1.2), (0.7, 1.1, 1.4), "bone")
    t3 = t2.child("tail_end", (0, 0, 4), (15, 0, 0))
    t3.cube((-0.7, -0.7, 0), (1.4, 1.4, 3.8), "bone")
    t3.child("tail_tip", (0, 0, 3.8), (10, 0, 0)).cube((-0.3, -1.4, 0), (0.6, 2.6, 4.2), "bone")
    return m


# ---------------------------------------------------------------------------------------- Flayed Penitent


def penitent() -> Model:
    m = Model("flayed_penitent", (256, 256))
    hips = m.part("hips", (0, -17, 0))
    hips.cube((-4.4, -1.5, -2.9), (8.8, 4.5, 5.8), "robe")
    hips.cube((-4.7, 0.6, -3.2), (9.4, 1.2, 6.4), "rope")
    cord = hips.child("cord", (-2.6, 1.8, -3.3), (-4, 0, 3))
    cord.cube((-0.3, 0, -0.3), (0.6, 6, 0.6), "rope")
    cord.cube((-0.55, 1.4, -0.55), (1.1, 1.1, 1.1), "bone")
    cord.cube((-0.55, 3.4, -0.55), (1.1, 1.1, 1.1), "bone")
    cord.cube((-0.9, 6, -0.9), (1.8, 1.8, 1.8), "bone", decals={"front": "skullface"})
    hips.cube((-4.2, 2.5, -2.7), (8.4, 13.5, 5.4), "robe", fray=3)
    front = hips.child("skirt_front", (0, 2.8, -2.95), (-5, 0, 0))
    front.plane((-3.8, 0, 0), (7.6, 14.2, 0), "robe", fray=5, seed=1)
    for (x, y) in ((-2.8, 2.4), (0.6, 7.0), (-1.6, 10.6)):
        front.cube((x, y, -0.8), (3, 2.2, 0.8), "meat", decals={"front": "eye"})
    back = hips.child("skirt_back", (0, 2.8, 2.95), (7, 0, 0))
    back.plane((-4.2, 0, 0), (8.4, 14.2, 0), "robe", fray=6, seed=2)
    for (x, y) in ((0.4, 3.5), (-2.8, 8.4)):
        back.cube((x, y, 0), (3, 2.2, 0.8), "meat", decals={"back": "eye"})
    for side, x, sgn in (("l", 4.35, 1), ("r", -4.35, -1)):
        panel = hips.child(f"skirt_{side}", (x, 2.8, 0), (0, 0, -7 * sgn))
        panel.plane((0, 0, -2.6), (0, 14, 5.2), "robe", fray=5, seed=3 + sgn)
        panel.cube((0 if sgn > 0 else -0.8, 5, -1.5), (0.8, 2.2, 3), "meat", decals={"left" if sgn > 0 else "right": "eye"})
        leg = hips.child(f"leg_{side}", (2.0 * sgn, 3, 0))
        leg.cube((-1.3, 0, -1.3), (2.6, 13, 2.6), "meat")
        leg.cube((-1.5, 12.6, -3), (3, 1.4, 4.2), "meat")
        claws(leg, (-0.9, 0, 0.9), 13.1, -3.0, length=1.0, h=0.8)

    torso = hips.child("torso", (0, -1, 0), (14, 0, 0))
    torso.cube((-3.2, -4.5, -2.0), (6.4, 4.6, 4.0), "meat")
    torso.cube((-4, -11.5, -2.6), (8, 7.2, 5.2), "meat")
    for y in (-10.6, -9.2, -7.8, -6.4):
        torso.cube((0.7, y, -3.0), (3.1, 0.7, 0.6), "bone")
        torso.cube((-3.8, y, -3.0), (3.1, 0.7, 0.6), "bone")
    torso.cube((-0.5, -10.8, -3.0), (1, 5.2, 0.6), "bone")
    for k in range(5):
        torso.cube((-0.5, -11 + 2.2 * k, 2.5), (1, 1.2, 1.9 - 0.12 * k), "bone")
    torso.child("chain", (0, -8.5, -3.3), (0, 0, 32)).cube((-6.5, -0.35, -0.35), (13, 0.7, 0.7), "iron", decals={"sides": "chain"})
    mantle = torso.child("mantle", (0, -11.5, 0))
    mantle.cube((-5.3, -0.6, -3.2), (10.6, 3.2, 6.4), "skin", fray=2)
    cape = mantle.child("cape", (0, 2, 3.25), (9, 0, 0))
    cape.plane((-4.9, 0, 0), (9.8, 17, 0), "skin", fray=6, seed=6)
    for (x, y) in ((-2.6, 4.0), (1.0, 8.0), (-1.2, 12.0)):
        cape.cube((x, y, 0), (3, 2.2, 0.8), "skin", decals={"back": "eye"})

    hood = torso.child("hood", (0, -12.4, -0.4))
    hood.cube((-4, -8.2, -3.4), (8, 8.6, 7.2), "skin", decals={"front": "hood_face"})
    hood.cube((2.9, -7.8, -5.2), (1.3, 8.0, 1.9), "skin")
    hood.cube((-4.2, -7.8, -5.2), (1.3, 8.0, 1.9), "skin")
    hood.cube((-4.3, -8.7, -5.6), (8.6, 1.5, 2.4), "skin")
    hood.cube((-4.4, -0.4, -3.8), (8.8, 2, 7.6), "skin", fray=2)
    hood.child("hood_drape", (0, -1, 3.7), (14, 0, 0)).plane((-3.8, 0, 0), (7.6, 7, 0), "skin", fray=3, seed=7)
    tip = hood.child("hood_tip", (0, -7.4, 1.4), (-55, 0, 0))
    tip.cube((-2.6, -4.2, -2.4), (5.2, 4.4, 4.8), "skin")
    end = tip.child("hood_end", (0, -3.9, 0), (-38, 0, 0))
    end.cube((-1.8, -4.2, -1.7), (3.6, 4.4, 3.4), "skin")
    point = end.child("hood_point", (0, -3.9, 0), (-41, 0, 0))
    point.cube((-1.1, -4.2, -1.0), (2.2, 4.4, 2), "skin")
    point.child("hood_last", (0, -3.9, 0), (-30, 0, 0)).cube((-0.6, -3.2, -0.6), (1.2, 3.4, 1.2), "skin")

    for side, x, sgn in (("l", 4.9, 1), ("r", -4.9, -1)):
        arm = torso.child(f"arm_{side}", (x, -9.8, 0), (-12, 0, -10 * sgn))
        arm.cube((-1.35, -0.8, -1.35), (2.7, 9.6, 2.7), "meat")
        arm.cube((-0.6, -2.5, -0.6), (1.2, 1.9, 1.2), "bone")
        arm.cube((-1.5, 5, -1.5), (3, 1, 3), "skin", shade=-1.4)
        fore = arm.child(f"fore_{side}", (0, 8.6, 0), (-24 if side == "l" else -30, 0, 0))
        fore.cube((-1.15, 0, -1.15), (2.3, 7.4, 2.3), "meat")
        fore.cube((-1.35, 1, -1.35), (2.7, 0.9, 2.7), "skin", shade=-1.4)
        fore.cube((-1.35, 4, -1.35), (2.7, 0.9, 2.7), "skin", shade=-1.4)
        fore.cube((-1.5, 5.8, -1.5), (3, 1.4, 3), "iron")
    fl = m.find("fore_l")
    fl.child("wrist_chain", (0, 7.0, 1.4), (8, 0, 0)).cube((-0.25, 0, -0.25), (0.5, 6, 0.5), "iron", decals={"sides": "chain"})
    hook = fl.child("hook", (0, 7.2, 0))
    hook.cube((-0.65, 0, -0.65), (1.3, 2.4, 1.3), "iron")
    hook.cube((-0.5, 2.2, -0.5), (1, 6.2, 1), "iron")
    bend = hook.child("hook_bend", (0, 8.2, 0), (-65, 0, 0))
    bend.cube((-0.5, 0, -0.5), (1, 3.8, 1), "iron")
    htip = bend.child("hook_tip", (0, 3.6, 0), (-70, 0, 0))
    htip.cube((-0.4, 0, -0.4), (0.8, 3, 0.8), "iron")
    htip.cube((-0.3, 1.6, -1.1), (0.6, 0.6, 0.8), "iron")
    grip = m.find("fore_r").child("grip", (0, 7.2, 0))
    grip.cube((-0.7, -1.5, -0.7), (1.4, 4, 1.4), "bone")
    grip.cube((-0.85, -0.5, -0.85), (1.7, 2, 1.7), "skin")
    grip.cube((-0.8, 2.5, -0.8), (1.6, 1.2, 1.6), "bone")
    blade = grip.child("blade", (0, -1.5, 0), (-144, 0, 0))
    blade.cube((-0.6, 0, -0.7), (1.2, 12, 1.4), "bone")
    blade.cube((-0.75, 4, -0.85), (1.5, 1.6, 1.7), "skin")
    b2 = blade.child("blade_mid", (0, 12, 0), (68, 0, 0))
    b2.cube((-0.5, -0.4, -1.6), (1, 9, 3.2), "bone")
    for y in (2.0, 5.0):
        b2.cube((-0.35, y, 1.6), (0.7, 0.9, 1.0), "ivory")
    b3 = b2.child("blade_tip", (0, 8.6, 0), (54, 0, 0))
    b3.cube((-0.4, 0, -1.2), (0.8, 7, 2.4), "bone")
    b3.cube((-0.35, 2.5, 1.2), (0.7, 0.8, 0.8), "ivory")
    b3.cube((-0.3, 7, -0.6), (0.6, 3, 1.2), "claw")
    return m


# ------------------------------------------------------------------------------------------- Brood Matron


def matron() -> Model:
    m = Model("brood_matron", (256, 256))
    base = m.part("base", (0, 0, 0))
    base.blob((0, -5.5, 0), (8, 5.5, 7.5), "pod", decals={"sides": "pits"}, shade=-0.4)
    base.blob((0, -12.5, 0), (5, 4.5, 4.6), "pod", decals={"sides": "pits"}, shade=-0.2)
    rng = random.Random(7)
    for k in range(18):
        h = (k % 6) / 6 + rng.uniform(0, 0.12)
        th = math.radians(k * 137.5 + rng.uniform(-15, 15))
        rad = 8.6 * (1 - h * 0.55)
        size = 4.2 - 2.4 * h + rng.uniform(-0.5, 0.5)
        pivot = (rad * math.sin(th), -2.6 - h * 13.5, rad * math.cos(th) * 0.9)
        rot = (rng.uniform(-20, 20), rng.uniform(-40, 40), rng.uniform(-20, 20))
        r = (size * rng.uniform(0.85, 1.1), size * rng.uniform(0.7, 0.9), size * rng.uniform(0.85, 1.05))
        base.child(f"pod_{k}", pivot, rot).blob((0, 0, 0), r, "pod", decals={"sides": "pits", "top": "pits"}, seed=k,
                                                  shade=rng.uniform(-0.5, 0.5))
    for k, yaw in enumerate((22, 78, 145, 200, 262, 318)):
        a = math.radians(yaw)
        root = base.child(f"root_{k}", (9.5 * math.sin(a), -0.9, 9.5 * math.cos(a)), (8, yaw, 0))
        root.cube((-0.95, -0.95, 0), (1.9, 1.9, 5.2), "bark")
        end = root.child(f"root_{k}_end", (0, 0, 5), (-12, 15 if k % 2 else -15, 0))
        end.cube((-0.6, -0.6, 0), (1.2, 1.2, 4.6), "bark")
        end.cube((-0.3, -0.3, 4.4), (0.6, 0.6, 2.2), "bark")

    torso = base.child("torso", (0, -19, 0))
    torso.cube((-2.4, -6.5, -1.7), (4.8, 7, 3.4), "skin")
    for k, (pivot, rot, origin, size) in enumerate((((0, -4.5, -1.75), (-42, 0, 0), (-3.2, 0, 0), (6.4, 10, 0)),
                                                     ((0, -4.5, 1.75), (42, 0, 0), (-3.2, 0, 0), (6.4, 10.5, 0)),
                                                     ((2.45, -4.5, 0), (0, 0, -44), (0, 0, -2.6), (0, 9.5, 5.2)),
                                                     ((-2.45, -4.5, 0), (0, 0, 44), (0, 0, -2.6), (0, 10, 5.2)))):
        torso.child(f"veil_{k}", pivot, rot).plane(origin, size, "skin", fray=4, seed=30 + k)
    torso.cube((-3.3, -12.5, -2.2), (6.6, 6.5, 4.4), "skin", decals={"left": "pits"})
    for y in (-11.6, -10.4, -9.2, -8.0):
        torso.cube((-3.1, y, -2.5), (6.2, 0.55, 0.4), "skin", shade=1.0)
    torso.cube((-3.2, -12.9, -2.55), (2.8, 0.6, 0.6), "skin", shade=1.0)
    torso.cube((0.4, -12.9, -2.55), (2.8, 0.6, 0.6), "skin", shade=1.0)
    torso.cube((3.0, -12.9, -1.4), (1.4, 1.4, 2.8), "skin")
    torso.cube((-4.4, -12.9, -1.4), (1.4, 1.4, 2.8), "skin")
    torso.cube((-0.9, -15.6, -0.9), (1.8, 3.3, 1.8), "skin")
    head = torso.child("head", (0, -15.3, 0), (6, 0, 5))
    head.cube((-2.7, -6.4, -2.7), (5.4, 6.4, 5.4), "skin", decals={"front": "matron_face"})
    head.cube((-2.9, -6.85, -2.9), (5.8, 1.4, 5.8), "hair")
    head.plane((-2.9, -6.6, -2.95), (5.8, 2.6, 0), "hair", fray=2, seed=1)
    head.child("hair_back", (0, -6, 2.95), (6, 0, 0)).plane((-3, 0, 0), (6, 15, 0), "hair", fray=5, seed=2)
    head.child("hair_l", (2.95, -6, 0), (0, 0, -4)).plane((0, 0, -2.7), (0, 13, 5.6), "hair", fray=5, seed=3)
    head.child("hair_r", (-2.95, -6, 0), (0, 0, 4)).plane((0, 0, -2.7), (0, 13, 5.6), "hair", fray=5, seed=4)
    for k in range(7):
        a = math.radians(k * 360 / 7 + 10)
        x, z = 2.2 * math.sin(a), 2.2 * math.cos(a)
        twig = head.child(f"twig_{k}", (x, -6.6, z), (22 * math.cos(a), 0, -22 * math.sin(a)))
        twig.cube((-0.35, -6 + (k % 3), -0.35), (0.7, 6 - (k % 3), 0.7), "bark")
        twig.child(f"twig_{k}_b", (0, -3.2, 0), (0, 0, 40 if k % 2 else -40)).cube((-0.25, -2.6, -0.25), (0.5, 2.6, 0.5), "bark")
    for k, (pivot, rot) in enumerate((((3.4, -11.8, 0), (-15, 0, -100)), ((-3.4, -11.8, 0), (-15, 0, 100)),
                                      ((3.0, -8.4, 0.4), (25, 0, -68)), ((-3.0, -8.4, 0.4), (25, 0, 68)))):
        sgn = 1 if pivot[0] > 0 else -1
        arm = torso.child(f"arm_{k}", pivot, rot)
        arm.cube((-0.8, 0, -0.8), (1.6, 9.5, 1.6), "bark")
        arm.cube((-1.0, 8.6, -1.0), (2, 1.4, 2), "bark")
        if k < 2:
            arm.blob((0, 5.5, 1.5), (1.1, 1.5, 1.1), "pod")
        elbow = arm.child(f"elbow_{k}", (0, 9.2, 0), (25, 0, 22 * sgn))
        elbow.cube((-0.6, 0, -0.6), (1.2, 8.5, 1.2), "bark")
        hand = elbow.child(f"hand_{k}", (0, 8.4, 0))
        for j in range(3):
            finger(hand, f"finger_{k}_{j}", (0, 0, 0), (-20 + j * 20, 0, (j - 1) * 22), 3.6, 0.5, mat="bark", claw=1.2)
    return m


# ---------------------------------------------------------------------------------------------- Broodling


def broodling() -> Model:
    m = Model("broodling", (128, 64))
    body = m.part("body", (0, -3.6, 1))
    body.blob((0, -0.6, 1.6), (3.4, 2.9, 3.6), "pod", decals={"sides": "pits", "top": "pits"})
    body.cube((-2.7, -3.9, -0.6), (5.4, 0.9, 2.6), "bone")
    body.cube((-2.4, -3.7, 1.9), (4.8, 0.9, 2.4), "bone")
    body.cube((-1.8, -3.3, 4.2), (3.6, 0.8, 1.4), "bone")
    body.cube((-0.35, -5.1, 0.2), (0.7, 1.4, 0.7), "claw")
    body.cube((-0.35, -4.9, 2.6), (0.7, 1.2, 0.7), "claw")
    head = body.child("head", (0, 0.4, -1.8))
    head.blob((0, 0, -1.6), (2.2, 1.8, 2.0), "pod")
    head.cube((-1.9, -2.1, -3.3), (3.8, 0.8, 3.0), "bone")
    head.cube((-1.2, -0.5, -3.75), (2.4, 2.0, 0.3), "pod", decals={"front": "broodling_mouth"})
    for (x, y, sz) in ((-1.5, -1.4, 0.6), (0.9, -1.4, 0.6), (-0.3, -1.9, 0.5), (1.5, -0.8, 0.45), (-2.0, -0.8, 0.45)):
        head.cube((x, y, -3.8), (sz, sz, 0.4), "void", decals={"front": "glow"})
    for side, x, sgn in (("l", 0.8, 1), ("r", -0.8, -1)):
        head.child(f"mandible_{side}", (x, 1.3, -3.4), (0, -20 * sgn, 0)).cube((-0.35, -0.3, -2.0), (0.7, 0.8, 2.0), "claw")
    identity = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
    for k, (z, splay) in enumerate(((-1.6, -0.75), (0.2, 0.0), (2.0, 0.75))):
        for side, sgn in (("l", 1), ("r", -1)):
            n = f"{k}{side}"
            rot = aim(identity, (0.85 * sgn, -0.5, splay))
            leg = body.child(f"leg_{n}", (2.4 * sgn, 0.0, z), rot)
            leg.cube((-0.45, 0, -0.45), (0.9, 3.6, 0.9), "claw")
            frot = aim(rotation(*rot), (0.3 * sgn, 0.95, splay * 0.4))
            foot = leg.child(f"foot_{n}", (0, 3.5, 0), frot)
            foot.cube((-0.35, 0, -0.35), (0.7, 4.4, 0.7), "claw")
            foot.cube((-0.2, 4.3, -0.2), (0.4, 1.1, 0.4), "bone")
    return m


# ------------------------------------------------------------------------------------------------- Gorged


def gorged() -> Model:
    m = Model("gorged", (256, 256))
    hips = m.part("hips", (0, -16.5, 2))
    hips.cube((-6.2, -3, -4.2), (12.4, 6, 8.4), "sick")
    hips.cube((-6.5, 0.8, -4.5), (13, 1.4, 9), "rope")
    hips.child("loin", (0, 2.3, -4.6), (-6, 0, 0)).plane((-4, 0, 0), (8, 9, 0), "robe", fray=4, seed=1)
    hips.child("loin_back", (0, 2.3, 4.6), (8, 0, 0)).plane((-4.5, 0, 0), (9, 7, 0), "robe", fray=3, seed=2)
    bh = hips.child("belt_hook", (5, 2, -4.6), (0, 0, -5))
    bh.cube((-0.2, 0, -0.2), (0.4, 3, 0.4), "iron", decals={"sides": "chain"})
    bh.cube((-0.4, 3, -0.4), (0.8, 3, 0.8), "iron")
    bh.cube((-0.35, 5.4, -1.5), (0.7, 0.7, 1.2), "iron")
    for side, x, sgn in (("l", 4, 1), ("r", -4, -1)):
        leg = hips.child(f"leg_{side}", (x, 2, 0), (0, 0, -4 * sgn))
        leg.cube((-3.1, -0.5, -3.1), (6.2, 9, 6.2), "sick")
        leg.cube((-3.3, 6.6, -3.6), (6.6, 1.8, 1.4), "sick")
        shin = leg.child(f"shin_{side}", (0, 7.5, 0))
        shin.cube((-2.6, 0, -2.6), (5.2, 5, 5.2), "sick")
        shin.cube((-2.8, 4, -2.8), (5.6, 1, 5.6), "sick", shade=-0.6)
        shin.cube((-3, 4.8, -4.8), (6, 2.2, 7.4), "sick")
        for tx in (-1.9, 0, 1.9):
            shin.cube((tx - 0.8, 5.6, -6.1), (1.6, 1.4, 1.4), "sick")
        claws(shin, (-1.9, 0, 1.9), 6.2, -6.0, length=0.9, w=1.0, h=0.8)

    belly = hips.child("belly", (0, -3, -4.5))
    belly.blob((0, 0, -1), (8.5, 8, 6.6), "sick")
    belly.cube((-4.5, -4.2, -7.75), (9, 9, 0.3), "sick", decals={"front": "maw"})
    for k in range(12):
        th = 2 * math.pi * k / 12 + 0.2
        px, py = 3.0 * math.cos(th), 0.6 + 3.5 * math.sin(th)
        belly.child(f"maw_tooth_{k}", (px, py, -7.9), (0, 0, math.degrees(th) + 90)).cube(
            (-0.35, -0.2, -0.35), (0.7, 1.4 + 0.4 * ((k * 5) % 3) / 2, 0.7), "ivory")
    tongue = belly.child("tongue", (0, 3.4, -7.7), (70, 0, 0))
    tongue.cube((-1.4, 0, -0.6), (2.8, 4.5, 1.2), "meat")
    tongue.child("tongue_tip", (0, 4.5, 0), (25, 0, 0)).cube((-1.1, 0, -0.5), (2.2, 4, 1), "meat")
    belly.blob((0, 6.2, -3.5), (6.5, 1.6, 4.2), "sick", shade=-0.4)

    chest = hips.child("chest", (0, -2, 0.5), (28, 0, 0))
    chest.blob((0, -7, 0), (7.8, 7.2, 4.8), "sick", decals={"front": "pecs"})
    chest.blob((0, -11.5, 4.2), (6.6, 5.2, 4.0), "sick", shade=0.3)
    chest.cube((-4, -16, -4.5), (8, 3, 6), "sick")
    for k, (pivot, rot, base_, ln) in enumerate((((0, -15, 3), (-55, 0, 0), 1.8, 5.5), ((-3, -13.5, 5.2), (-62, 0, 15), 1.6, 4.6),
                                                 ((3.2, -13, 5.2), (-60, 0, -14), 1.6, 4.8), ((0, -11, 7.4), (-72, 0, 0), 1.5, 4.2),
                                                 ((-1.8, -8.5, 7.6), (-80, 0, 8), 1.3, 3.4))):
        spike(chest, f"spine_{k}", pivot, rot, base_, ln)
    for k in range(3):
        chest.cube((7.9, -10.5 + k * 2.4, -3.2), (0.8, 0.8, 6), "bone")
        chest.cube((-8.7, -10.5 + k * 2.4, -3.2), (0.8, 0.8, 6), "bone")
    hook = chest.child("back_hook", (4, -7, 7.6), (30, 0, 0))
    hook.cube((-0.4, -1, -0.4), (0.8, 2.6, 0.8), "iron")
    hook.cube((-0.35, -1.2, -1.6), (0.7, 0.7, 1.4), "iron")
    hook.cube((-0.2, 1.6, -0.2), (0.4, 6, 0.4), "iron", decals={"sides": "chain"})

    head = chest.child("head", (0, -14.5, -4.6), (-35, 0, 0))
    head.cube((-3.3, -6.4, -4.2), (6.6, 6.8, 6.4), "sick", decals={"front": "gorged_face"})
    head.cube((-3.5, -4.3, -4.8), (7, 1.2, 1.4), "sick")
    teeth(head, -2.5, 2.5, 0.3, -3.8, 6, length=1.3)
    head.child("hair_back", (0, -5.6, 2.25), (10, 0, 0)).plane((-2.6, 0, 0), (5.2, 8, 0), "hair", fray=5, seed=3)
    head.child("hair_l", (3.35, -4.5, 0.2), (0, 0, -8)).plane((0, 0, -1.6), (0, 6, 3.2), "hair", fray=4, seed=4)
    head.child("hair_r", (-3.35, -4.5, 0.2), (0, 0, 8)).plane((0, 0, -1.6), (0, 5, 3.2), "hair", fray=4, seed=5)
    jaw = head.child("jaw", (0, 0.3, -0.6))
    jaw.cube((-3, 0, -4.2), (6, 2.2, 5), "sick")
    teeth(jaw, -2.2, 2.2, 0.1, -3.5, 5, length=1.1, up=True)

    for side, x, sgn in (("l", 8.6, 1), ("r", -8.6, -1)):
        arm = chest.child(f"arm_{side}", (x, -11.5, 0), (-30, 0, -12 * sgn))
        arm.blob((0, 0, 0), (3.7, 3.2, 3.7), "sick")
        arm.cube((-3, -0.5, -3), (6, 11, 6), "sick")
        arm.blob((0, 5.5, -0.6), (3.3, 3.6, 3.4), "sick", shade=0.2)
        arm.cube((-0.9, -5, -0.9), (1.8, 3, 1.8), "bone")
        arm.cube((-0.5, -6.8, -0.5), (1, 2, 1), "ivory")
        fore = arm.child(f"fore_{side}", (0, 10, 0), (-18, 0, 0))
        fore.cube((-3.1, 0, -3.1), (6.2, 10.5, 6.2), "sick")
        fore.blob((0, 3.5, 0), (3.6, 3.6, 3.6), "sick", shade=0.2)
        fore.cube((-3.8, 7.6, -3.8), (7.6, 2.4, 7.6), "iron")
        ch = fore.child(f"chain_{side}", (0, 10, 3.8), (10, 0, 0))
        ch.cube((-0.25, 0, -0.25), (0.5, 7, 0.5), "iron", decals={"sides": "chain"})
        ch.cube((-0.5, 7, -0.5), (1, 1, 1), "iron")
        fist = fore.child(f"fist_{side}", (0, 10.5, 0))
        fist.cube((-3, 0, -3.2), (6, 4, 6.4), "sick")
        for j, fx in enumerate((-1.9, 0, 1.9)):
            finger(fist, f"finger_{side}_{j}", (fx, 3.8, -2.2), (-25, 0, 0), 4.2, 1.8, mat="sick", claw=1.6)
        finger(fist, f"thumb_{side}", (2.8 * sgn, 1.5, -1.5), (-20, 0, -30 * sgn), 3.2, 1.6, mat="sick", claw=1.3)
    return m


# ------------------------------------------------------------------------------------------ Carrion Kite


def kite() -> Model:
    m = Model("carrion_kite", (256, 128))
    body = m.part("body", (0, -8.4, 0))
    body.cube((-3.5, -3, -5), (7, 6, 10), "hair", shade=0.6)
    body.cube((-2.8, -0.5, -5.4), (5.6, 4, 4.5), "skin", shade=-0.3)
    for k in range(4):
        body.cube((-0.5, -3.9, -3.6 + 2.4 * k), (1, 1.1, 1.6), "bone")
    tuft(body, "ruff", (0, -2.5, -4.4), (-25, 0, 0), 7, 4, mat="hair", depth=3, seed=1)
    neck = body.child("neck", (0, -1, -5), (-45, 0, 0))
    neck.cube((-1.2, -1.2, -5.4), (2.4, 2.4, 5.6), "skin")
    neck.cube((-0.4, -1.9, -4.6), (0.8, 0.8, 4), "bone")
    nm = neck.child("neck_mid", (0, 0, -5.2), (25, 0, 0))
    nm.cube((-1, -1, -5), (2, 2, 5.2), "skin")
    head = nm.child("head", (0, 0, -5), (30, 0, 0))
    head.cube((-2.2, -2.6, -4.2), (4.4, 4.4, 4.4), "bone", decals={"front": "skull_kite"})
    head.cube((-1.6, -3.1, -3.8), (3.2, 0.6, 3.6), "bone")
    head.cube((-0.9, -0.6, -8.4), (1.8, 1.6, 4.4), "claw")
    head.cube((-0.6, 0.6, -8.6), (1.2, 1.1, 0.8), "claw")
    head.child("jaw", (0, 1.2, -3.6)).cube((-0.8, 0, -4.4), (1.6, 0.7, 4.4), "claw")
    for side, sgn in (("l", 1), ("r", -1)):
        x0 = (lambda n: 0.0 if sgn > 0 else -n)
        w = body.child(f"wing_{side}", (3.3 * sgn, -2.4, -1.5), (0, 0, -8 * sgn))
        w.cube((x0(9), -0.7, -0.7), (9, 1.4, 1.4), "bone")
        w.plane((x0(9), 0, 0.5), (9, 0, 6), "hair", fray_back=3, seed=10 + sgn, shade=1.4)
        mid = w.child(f"wing_{side}_mid", (9 * sgn, 0, 0), (0, -14 * sgn, 0))
        mid.cube((x0(8), -0.5, -0.5), (8, 1, 1), "bone")
        mid.plane((x0(8), 0, 0.4), (8, 0, 8), "hair", fray_back=4, seed=20 + sgn, shade=1.2)
        tip = mid.child(f"wing_{side}_tip", (8 * sgn, 0, 0), (0, -18 * sgn, 0))
        tip.cube((x0(7), -0.35, -0.35), (7, 0.7, 0.7), "bone")
        tip.plane((x0(7.5), 0, 0.3), (7.5, 0, 10), "hair", fray_back=5, seed=30 + sgn, shade=1.0)
        tip.cube((x0(1.2) + 6.4 * sgn if sgn > 0 else -7.6, -0.35, -0.9), (1.2, 0.7, 1.2), "claw")
    tail = body.child("tail", (0, -1.5, 5), (-10, 0, 0))
    tail.plane((-3, 0, 0), (6, 0, 9), "hair", fray_back=4, seed=40)
    tail.plane((-1.5, 0.2, 0), (3, 0, 12), "hair", fray_back=3, seed=41)
    for side, x in (("l", 1.6), ("r", -1.6)):
        leg = body.child(f"leg_{side}", (x, 2.5, 1))
        leg.cube((-0.55, 0, -0.55), (1.1, 5, 1.1), "skin")
        leg.cube((-1.3, 5, -2), (2.6, 0.9, 2.4), "skin")
        claws(leg, (-0.9, 0, 0.9), 5.2, -2, length=1.2, w=0.5, h=0.7)
        leg.cube((-0.25, 5.2, 0.3), (0.5, 0.7, 1.2), "claw")
    return m


# -------------------------------------------------------------------------------------------- The Fitted


def fitted() -> Model:
    m = Model("the_fitted", (256, 256))
    identity = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
    stand = m.part("stand", (0, -12.5, 0))
    stand.cube((-1.3, -2, -1.3), (2.6, 3, 2.6), "brass")
    stand.cube((-0.7, -9.5, -0.7), (1.4, 8, 1.4), "wood")
    stand.cube((-1.1, -6, -1.1), (2.2, 0.9, 2.2), "brass")
    for k, yaw in enumerate((0, 120, 240)):
        a = math.radians(yaw)
        rot = aim(identity, (0.8 * math.sin(a), 0.6, 0.8 * math.cos(a)))
        leg = stand.child(f"leg_{k}", (0, 0.5, 0), rot)
        leg.cube((-0.6, 0, -0.6), (1.2, 6, 1.2), "wood")
        krot = aim(rotation(*rot), (0.25 * math.sin(a), 0.97, 0.25 * math.cos(a)))
        knee = leg.child(f"knee_{k}", (0, 6, 0), krot)
        knee.cube((-0.75, -0.4, -0.75), (1.5, 1.2, 1.5), "brass")
        knee.cube((-0.5, 0, -0.5), (1, 8.2, 1), "wood")
        knee.cube((-0.8, 7.6, -0.8), (1.6, 0.9, 1.6), "brass")
    torso = stand.child("torso", (0, -9.5, 0))
    torso.cube((-3.6, -1.2, -2.4), (7.2, 2, 4.8), "linen")
    torso.cube((-3, -4.5, -2), (6, 3.4, 4), "linen")
    torso.cube((-3.8, -9.5, -2.6), (7.6, 5.2, 5.2), "linen", decals={"front": "pins", "left": "pins"})
    torso.cube((-4.4, -10.6, -2), (8.8, 1.6, 4), "linen")
    torso.cube((-0.15, -9.5, -2.7), (0.3, 8.5, 0.2), "rope")
    torso.cube((-1.2, -11.6, -1.2), (2.4, 1, 2.4), "brass")
    for (x, y, z) in ((2.2, -7.5, -2.75), (-1.8, -6.0, -2.75), (1.0, -3.0, -2.2), (-2.6, -8.6, -2.75)):
        torso.cube((x, y, z - 0.6), (0.25, 0.25, 0.8), "iron")
    for k, (pivot, rot, origin, size, fray) in enumerate((((0, 0.6, -2.45), (-8, 0, 0), (-3.4, 0, 0), (6.8, 8.5, 0), 4),
                                                           ((0, 0.6, 2.45), (10, 0, 0), (-3.6, 0, 0), (7.2, 10, 0), 5),
                                                           ((3.6, 0.6, 0), (0, 0, -10), (0, 0, -2.3), (0, 9, 4.6), 4),
                                                           ((-3.6, 0.6, 0), (0, 0, 10), (0, 0, -2.3), (0, 6.5, 4.6), 3))):
        torso.child(f"skirt_{k}", pivot, rot).plane(origin, size, "silk", fray=fray, seed=50 + k,
                                                     decals={"front": "pins"} if k == 0 else {})
    tape = torso.child("tape", (0, -10.7, 0))
    tape.cube((-2.6, -0.25, -1.7), (5.2, 0.25, 3.4), "tape")
    tape.cube((1.7, 0, -2.75), (1.1, 9, 0.2), "tape", decals={"front": "tape_marks"})
    tape.cube((-2.8, 0, -2.75), (1.1, 7, 0.2), "tape", decals={"front": "tape_marks"})
    neck = torso.child("neck", (0, -11.6, 0))
    neck.cube((-0.5, -2.4, -0.5), (1, 2.6, 1), "wood")
    head = neck.child("head", (0, -2.4, 0), (0, 0, 8))
    head.cube((-2.4, -0.7, -2.4), (4.8, 0.8, 4.8), "brass")
    head.blob((0, -2.8, 0), (3, 2.3, 3), "velvet", decals={"sides": "pins", "top": "pins"})
    head.cube((-2.2, -3.6, -3.15), (1.8, 1.8, 0.4), "satin", decals={"front": "button_eye"})
    head.cube((0.9, -3.0, -3.05), (0.9, 0.9, 0.3), "ivory")
    for (x, z, h_) in ((-1.4, -0.6, 2.4), (0.8, 1.2, 2.0), (1.6, -1.4, 1.8), (-0.2, 0.4, 2.8)):
        head.cube((x, -5.2 - h_, z), (0.25, h_, 0.25), "iron")
        head.cube((x - 0.2, -5.6 - h_, z - 0.2), (0.65, 0.65, 0.65), "blood" if x < 0 else "ivory")
    for (y, z) in ((-2.6, -1.0), (-3.6, 1.2)):
        head.cube((3.0, y, z), (2.2, 0.25, 0.25), "iron")
        head.cube((-5.2, y + 0.6, -z), (2.2, 0.25, 0.25), "iron")
    for side, x, sgn in (("l", 4.6, 1), ("r", -4.6, -1)):
        arm = torso.child(f"arm_{side}", (x, -9.6, 0), (-10, 0, -8 * sgn))
        arm.cube((-1.1, -1.1, -1.1), (2.2, 2.2, 2.2), "brass")
        arm.cube((-0.6, 0.8, -0.6), (1.2, 8, 1.2), "wood")
        fore = arm.child(f"fore_{side}", (0, 9, 0), (-25, 0, 0))
        fore.cube((-0.9, -0.9, -0.9), (1.8, 1.8, 1.8), "brass")
        fore.cube((-0.5, 0.6, -0.5), (1, 8, 1), "wood")
        hand = fore.child(f"hand_{side}", (0, 8.6, 0))
        hand.cube((-0.8, -0.2, -0.8), (1.6, 1.6, 1.6), "brass")
    hl = m.find("hand_l")
    for k, (z, rz) in enumerate(((0.0, 14), (0.0, -14))):
        blade = hl.child(f"blade_{'ab'[k]}", (0, 1.2, 0), (0, 0, rz))
        blade.cube((-0.9, -0.2, -0.9), (1.8, 1.4, 0.3), "brass")
        blade.cube((-0.3, 1.2, -0.7), (0.6, 9, 1.4), "iron")
        blade.cube((-0.2, 10.2, -0.4), (0.4, 1.4, 0.8), "iron", shade=1.0)
    hr = m.find("hand_r")
    for k in range(4):
        needle = hr.child(f"needle_{k}", (0, 1.2, 0), (-10 + k * 7, 0, (k - 1.5) * 9))
        needle.cube((-0.15, 0, -0.15), (0.3, 7.5 - abs(k - 1.5), 0.3), "iron", shade=0.8)
    return m


# ------------------------------------------------------------------------------------------------ Cantor


def cantor() -> Model:
    m = Model("cantor", (256, 256))
    hips = m.part("hips", (0, -16, 0))
    hips.cube((-3.6, -1.5, -2.4), (7.2, 3, 4.8), "cloth")
    hips.cube((-3.8, 1, -2.6), (7.6, 14.6, 5.2), "cloth", fray=2)
    for k, (pivot, rot, origin, size, fray) in enumerate((((0, 1, -2.7), (-6, 0, 0), (-3.9, 0, 0), (7.8, 14.6, 0), 3),
                                                           ((0, 1, 2.7), (7, 0, 0), (-3.9, 0, 0), (7.8, 15, 0), 4),
                                                           ((3.9, 1, 0), (0, 0, -7), (0, 0, -2.6), (0, 14.4, 5.2), 3),
                                                           ((-3.9, 1, 0), (0, 0, 7), (0, 0, -2.6), (0, 14.4, 5.2), 3))):
        hips.child(f"cassock_{k}", pivot, rot).plane(origin, size, "cloth", fray=fray, seed=60 + k)
    for k, (pivot, rot, origin, size) in enumerate((((0, -1, -3.0), (-10, 0, 0), (-4.2, 0, 0), (8.4, 10, 0)),
                                                     ((0, -1, 3.0), (12, 0, 0), (-4.2, 0, 0), (8.4, 11, 0)),
                                                     ((4.2, -1, 0), (0, 0, -12), (0, 0, -2.9), (0, 9.5, 5.8)),
                                                     ((-4.2, -1, 0), (0, 0, 12), (0, 0, -2.9), (0, 9.5, 5.8)))):
        hips.child(f"surplice_{k}", pivot, rot).plane(origin, size, "linen", fray=3, lace=True, seed=70 + k)
    for side, x in (("l", 1.6), ("r", -1.6)):
        leg = hips.child(f"leg_{side}", (x, 1.5, 0))
        leg.cube((-1, 0, -1), (2, 13.5, 2), "cloth")
        leg.cube((-1.2, 13.5, -2.8), (2.4, 1, 3.6), "leather")
    torso = hips.child("torso", (0, -1.5, 0), (6, 0, 0))
    torso.cube((-3.2, -11, -2.2), (6.4, 11, 4.4), "cloth")
    torso.cube((-3.6, -11.3, -2.5), (7.2, 8, 5), "linen", lace=True, fray=2)
    ruff = torso.child("ruff", (0, -11, 0))
    ruff.cube((-4.5, -1.2, -3.2), (9, 1.2, 6.4), "linen", decals={"sides": "pleats"})
    ruff.cube((-4, -2.2, -2.8), (8, 1, 5.6), "linen", shade=0.4, decals={"sides": "pleats"})
    neck = torso.child("neck", (0, -11.8, -0.2), (-10, 0, 0))
    neck.cube((-1, -5, -1), (2, 5.4, 2), "skin")
    nm = neck.child("neck_mid", (0, -5, 0), (-12, 0, 0))
    nm.cube((-0.9, -5, -0.9), (1.8, 5.2, 1.8), "skin")
    nm.cube((-0.45, -4.6, 0.7), (0.9, 4.2, 0.6), "bone")
    head = nm.child("head", (0, -5, 0), (-38, 0, 0))
    head.cube((-2.4, -5.4, -2.6), (4.8, 5.4, 5), "skin", decals={"front": "sewn_eyes"})
    head.cube((-1.7, -0.2, -2.3), (3.4, 3.2, 3.2), "meat", decals={"front": "throat", "bottom": "throat"})
    teeth(head, -1.9, 1.9, 0.0, -2.4, 6, length=1.0)
    head.plane((-2.5, -5.2, 2.45), (5, 7, 0), "hair", fray=4, seed=80)
    jaw = head.child("jaw", (0, 0.2, -0.4), (72, 0, 0))
    jaw.cube((-2.1, -0.2, -6.2), (4.2, 1.3, 6.4), "skin")
    teeth(jaw, -1.8, 1.8, -0.2, -5.8, 5, length=1.0, up=True)
    jaw.cube((-1.6, -0.5, -5.4), (3.2, 0.4, 4.4), "meat", decals={"top": "throat"})
    for side, x, sgn in (("l", 3.8, 1), ("r", -3.8, -1)):
        arm = torso.child(f"arm_{side}", (x, -10, 0), (-10, 0, -6 * sgn))
        arm.cube((-1.3, -0.6, -1.3), (2.6, 9.4, 2.6), "linen", fray=2, lace=True, seed=90 + sgn)
        arm.cube((-0.8, -0.4, -0.8), (1.6, 8.6, 1.6), "cloth")
        fore = arm.child(f"fore_{side}", (0, 8.8, 0), (-30, 0, 0))
        fore.cube((-0.7, 0, -0.7), (1.4, 8, 1.4), "skin")
        hand = fore.child(f"hand_{side}", (0, 8, 0))
        hand.cube((-0.9, 0, -1.1), (1.8, 2, 2.2), "skin")
        for k, fx in enumerate((-0.55, 0, 0.55)):
            finger(hand, f"finger_{side}_{k}", (fx, 1.9, -0.6), (-25 - k * 6, 0, (k - 1) * 6), 3.2, 0.45, mat="skin", claw=0.9)
    book = m.find("hand_r").child("hymnal", (0, 1.8, 0.6), (10, 0, 0))
    book.cube((-0.2, 0, -0.2), (0.4, 2.8, 0.4), "iron", decals={"sides": "chain"})
    book.cube((-1.7, 2.8, -0.7), (3.4, 4.4, 1.4), "leather")
    book.cube((-1.5, 3.0, -0.55), (3.2, 4.0, 1.1), "linen")
    book.cube((-0.5, 4.2, -0.8), (1, 1.6, 0.2), "brass")
    return m


# ---------------------------------------------------------------------------------------- Gloam Crawler


def crawler() -> Model:
    m = Model("gloam_crawler", (256, 128))
    identity = [[1, 0, 0], [0, 1, 0], [0, 0, 1]]
    head = m.part("head", (0, -5.6, -12))
    head.blob((0, -0.2, -2), (2.6, 2.2, 2.6), "skin")
    head.cube((-2.3, -1.6, -4.7), (4.6, 3.6, 0.3), "skin", decals={"front": "crawler_face"})
    jaw = head.child("jaw", (0, 1.6, -2.2))
    jaw.cube((-2, 0, -2.6), (4, 1, 2.8), "skin")
    teeth(jaw, -1.7, 1.7, 0, -2.4, 6, length=0.9, up=True)
    for side, sgn in (("l", 1), ("r", -1)):
        f1 = head.child(f"feeler_{side}", (1.2 * sgn, -1.8, -3.6), (-35, 0, -25 * sgn))
        f1.cube((-0.3, -4, -0.3), (0.6, 4.2, 0.6), "skin")
        f2 = f1.child(f"feeler_{side}_tip", (0, -4, 0), (-30, 0, 0))
        f2.cube((-0.25, -3.6, -0.25), (0.5, 3.8, 0.5), "skin")
        f2.cube((-0.2, -4.6, -0.3), (0.4, 1.2, 0.5), "claw")
    prev, step = head, 0.6
    for k in range(6):
        w = 3.0 - k * 0.22
        seg = prev.child(f"seg_{k}", (0, 0, step))
        seg.cube((-w, -2.1, 0), (2 * w, 3.9, 4.6), "flesh")
        seg.cube((-w - 0.2, -2.6, 0.5), (2 * w + 0.4, 0.8, 3.4), "bone")
        seg.cube((-0.5, -3.4, 1.4), (1, 1, 1.6), "bone")
        for sx in (1, -1):
            seg.cube((w if sx > 0 else -w - 0.6, -1.8, 1.2), (0.6, 3, 0.8), "bone")
            seg.cube((w if sx > 0 else -w - 0.6, -1.8, 2.8), (0.6, 2.6, 0.8), "bone")
        for side, sgn in (("l", 1), ("r", -1)):
            n = f"{k}{side}"
            splay = (k - 2.5) * 0.12
            rot = aim(identity, (0.75 * sgn, -0.55, splay))
            arm = seg.child(f"arm_{n}", (w * sgn, 0.6, 2.3), rot)
            arm.cube((-0.5, 0, -0.5), (1, 4.6, 1), "sick")
            frot = aim(rotation(*rot), (0.25 * sgn, 0.97, splay * 0.5))
            fore = arm.child(f"fore_{n}", (0, 4.5, 0), frot)
            fore.cube((-0.45, 0, -0.45), (0.9, 7.2, 0.9), "sick")
            fore.cube((-0.8, 7.0, -1.0), (1.6, 0.6, 1.8), "sick")
            claws(fore, (-0.5, 0.0, 0.5), 7.0, -1.0, length=0.9, w=0.35, h=0.5)
        prev, step = seg, 4.4
    tail = prev.child("tail", (0, -0.4, 4.4), (8, 0, 0))
    tail.cube((-1.2, -1.2, 0), (2.4, 2.4, 4), "flesh")
    tail.child("tail_tip", (0, 0, 4), (10, 0, 0)).cube((-0.5, -0.6, 0), (1, 1.2, 5), "bone")
    return m


# ------------------------------------------------------------------------------------------ Mirror Widow


def widow() -> Model:
    m = Model("mirror_widow", (256, 256))
    skirt = m.part("skirt", (0, -16, 0))
    for k, (r, y, d) in enumerate(((3.6, 0, 3.0), (4.6, 4, 4.0), (5.6, 8, 5.0), (6.4, 12, 5.8))):
        skirt.cube((-r, y, -d), (2 * r, 4, 2 * d), "satin", fray=2 if k == 3 else 0, shade=0.2 * k)
        if k < 3:
            skirt.cube((-r - 0.5, y + 3.2, -d - 0.5), (2 * r + 1, 1.2, 2 * d + 1), "cloth", lace="all", fray=1)
    skirt.blob((0, 3.5, 4.6), (4, 3, 2.4), "satin", shade=0.3)
    torso = skirt.child("torso", (0, -0.5, 0), (4, 0, 0))
    torso.cube((-2.2, -5, -1.6), (4.4, 5.2, 3.2), "satin")
    torso.cube((-3, -10, -2), (6, 5.2, 4), "satin")
    torso.cube((-0.8, -8.6, -2.35), (1.6, 1.6, 0.4), "silver")
    torso.cube((-2.4, -0.6, -1.8), (4.8, 0.7, 3.6), "silver")
    for y in (-6.6, -5.2, -3.8, -2.4):
        torso.cube((-0.3, y, -2.15 if y < -5 else -1.75), (0.6, 0.6, 0.3), "silver")
    chat = torso.child("chatelaine", (1.6, -0.2, -1.8), (0, 0, -4))
    chat.cube((-0.2, 0, -0.2), (0.4, 5, 0.4), "iron", decals={"sides": "chain"})
    chat.cube((-0.7, 5, -0.4), (1.4, 1.8, 0.4), "silver")
    chat.cube((-0.5, 5.2, -0.5), (1.0, 1.4, 0.2), "mirror")
    torso.cube((-0.3, -8.1, -2.5), (0.6, 0.6, 0.2), "mirror")
    for x in (2.2, -4.8):
        torso.cube((x, -10.4, -1.8), (2.6, 3, 3.6), "satin", shade=0.5)
    torso.cube((-1.6, -12, -1.6), (3.2, 2, 3.2), "linen", lace="all", fray_top=1, shade=-0.6)
    torso.cube((-0.9, -13, -0.9), (1.8, 3.2, 1.8), "skin")
    head = torso.child("head", (0, -13, 0))
    head.cube((-2.8, -7, -0.6), (5.6, 7, 1.2), "silver")
    head.cube((-2.2, -6.4, -0.75), (4.4, 5.8, 0.2), "mirror", decals={"front": "mirror"})
    head.cube((-0.6, -8, -0.4), (1.2, 1, 0.8), "silver")
    for x in (2.8, -3.4):
        head.cube((x, -5, -0.3), (0.6, 2, 0.6), "silver")
    head.cube((-2.6, -8.6, -1.4), (5.2, 1.4, 3.4), "satin")
    head.cube((-1.6, -9.6, -0.8), (3.2, 1.0, 2.2), "satin", shade=0.4)
    head.plane((-3.2, -8, -1.65), (6.4, 3.4, 0), "cloth", lace="all", fray=2, seed=95)
    head.plane((3.2, -8, -1.6), (0, 8, 3.4), "cloth", lace=True, fray=3, seed=96)
    head.plane((-3.2, -8, -1.6), (0, 8, 3.4), "cloth", lace=True, fray=3, seed=97)
    head.child("veil_back", (0, -8, 1.9), (8, 0, 0)).plane((-3.2, 0, 0), (6.4, 15, 0), "cloth", lace=True, fray=4, seed=98)
    for side, x, sgn in (("l", 3.6, 1), ("r", -3.6, -1)):
        arm = torso.child(f"arm_{side}", (x, -9.4, 0), (-8, 0, -5 * sgn))
        arm.cube((-1, -0.3, -1), (2, 9, 2), "satin")
        fore = arm.child(f"fore_{side}", (0, 9, 0), (-20, 0, 0))
        fore.cube((-1.1, -0.2, -1.1), (2.2, 1.2, 2.2), "linen", lace="all", shade=-0.6)
        fore.cube((-0.8, 0, -0.8), (1.6, 8, 1.6), "satin", shade=-0.4)
        hand = fore.child(f"hand_{side}", (0, 8, 0))
        hand.cube((-0.9, 0, -1.1), (1.8, 1.8, 2.2), "satin", shade=-0.4)
        for k, fx in enumerate((-0.6, -0.2, 0.2, 0.6)):
            finger(hand, f"finger_{side}_{k}", (fx, 1.7, -0.7), (-30 - k * 4, 0, (k - 1.5) * 5), 3.6 - abs(k - 1.5) * 0.3,
                   0.4, mat="satin", claw=0)
        shard = hand.child(f"shard_{side}", (0, 1.4, -1.6), (-70, 0, 0))
        shard.cube((-0.2, -1.2, -1.2), (0.4, 6.4, 2.4), "mirror", decals={"sides": "mirror"})
        shard.cube((-0.15, 5.2, -0.6), (0.3, 1.6, 1.2), "mirror")
    return m


ALL = [lamplighter, hound, penitent, matron, broodling, gorged, kite, fitted, cantor, crawler, widow]

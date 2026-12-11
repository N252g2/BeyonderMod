#!/usr/bin/env python3
"""Face previews: builds a few characters' skins the way the game does (tools/gen_skin_parts.py),
hands them to FaceHarness.java, which paints every face anim.FacePainter can draw on each, and lays
the results out as a sheet of enlarged heads (front and three-quarter, with the hair's outer layer).

    javac -d /tmp/anim/cls src/main/java/io/github/n252g2/beyonder/anim/*.java tools/anim/FaceHarness.java
    python3 tools/anim/faces.py /tmp/anim/faces
"""
import json
import os
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import gen_skin_parts as G  # noqa: E402

KINDS = {"base": 0, "face": 1, "brows": 2, "facial": 3, "hair": 4}
# skin, eyes, brows, hair, hair colour, facial hair, build, clothes, eye shape
SAMPLES = [(1, 1, 0, 0, 1, 0, 0, 0, 0), (3, 4, 2, 2, 0, 4, 0, 2, 4), (0, 2, 1, 5, 6, 0, 1, 3, 2),
           (6, 5, 0, 4, 0, 1, 0, 1, 3), (2, 3, 3, 7, 4, 2, 1, 4, 1)]
FACES = [  # (label, eyes, gaze, brows, mouth, flush, glow)
    ("plain", 0, 0, 0, 0, 0, 0), ("blink", 1, 0, 0, 0, 0, 0), ("shut", 2, 0, 0, 0, 0, 0),
    ("look right", 0, 1, 0, 0, 0, 0), ("look left", 0, 2, 0, 0, 0, 0), ("smile", 0, 0, 0, 1, 0, 0),
    ("smirk", 0, 0, 0, 2, 0, 0), ("happy", 3, 0, 1, 1, 0, 0), ("talk", 0, 0, 0, 3, 0, 0),
    ("shout", 5, 0, 2, 4, 0, 0), ("fight", 5, 0, 2, 5, 0, 0), ("pain", 4, 0, 3, 5, 0, 0),
    ("worried", 6, 0, 3, 6, 0, 0), ("surprise", 7, 0, 1, 4, 0, 0), ("yawn", 2, 0, 1, 4, 0, 0),
    ("winded", 1, 0, 0, 4, 1, 0), ("tired", 1, 0, 0, 6, 0, 0), ("spirit vision", 0, 0, 0, 0, 0, 1),
]


def build(app, out):
    pal = G.palettes(app)
    skin_i, eyes_i, brows_i, hair_i, hc_i, fh_i, build_i, cloth_i, eye_i = app
    parts = [("base_slim" if build_i else "base_wide", "base"), (f"face_{eye_i}", "face")]
    if brows_i != 3:
        parts.append((f"brows_{brows_i}", "brows"))
    if fh_i:
        parts.append((f"facial_{fh_i}", "facial"))
    parts.append((f"hair_{hair_i}", "hair"))
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    lay = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    o, l = img.load(), lay.load()
    for name, kind in parts:
        p = Image.open(os.path.join(G.OUT, name + ".png")).convert("RGBA").load()
        for y in range(64):
            for x in range(64):
                m, s, _, a = p[x, y]
                if a:
                    o[x, y] = pal[m][s] + (255,)
                    l[x, y] = (KINDS[kind], m, s, 255)
    img.save(out + "_skin.png")
    lay.save(out + "_layer.png")
    rgb = lambda c: (255 << 24) | (c[0] << 16) | (c[1] << 8) | c[2]
    mix = lambda a, b, t: tuple(int(x * (1 - t) + y * t) for x, y in zip(a, b))
    colors = [rgb(pal[G.SKIN][3]), rgb(pal[G.SKIN][4]), rgb(pal[G.SKIN][2]), rgb(pal[G.LASH][1]), rgb(pal[G.WHITE][4]),
              rgb(pal[G.LIP][3]), rgb(pal[G.LIP][1]), rgb((58, 22, 30)), rgb((232, 226, 210)), rgb((214, 92, 92)),
              rgb(mix(pal[G.IRIS][5], (255, 244, 216), 0.35))]
    json.dump(colors, open(out + "_colors.json", "w"))


def head(skin, scale):
    """The head's front with its outer layer, enlarged."""
    front = skin.crop((8, 8, 16, 16))
    hat = skin.crop((40, 8, 48, 16))
    front.alpha_composite(hat)
    return front.resize((8 * scale, 8 * scale), Image.NEAREST)


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    codes = []
    for label, e, g, b, m, f, gl in FACES:
        codes.append(e | g << 3 | b << 5 | m << 7 | (f << 10) | (gl << 11))
    for i, app in enumerate(SAMPLES):
        build(app, os.path.join(out, f"s{i}"))
    subprocess.run(["java", "-cp", "/tmp/anim/cls", "FaceHarness", out, str(len(SAMPLES))] + [str(c) for c in codes], check=True)
    scale = 10
    cell = 8 * scale + 10
    sheet = Image.new("RGB", (120 + cell * len(SAMPLES), 30 + cell * len(FACES)), (34, 30, 36))
    d = ImageDraw.Draw(sheet)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
    for r, (label, *_), in zip(range(len(FACES)), FACES):
        d.text((8, 30 + r * cell + 32), label, fill=(230, 220, 200), font=font)
        for i in range(len(SAMPLES)):
            skin = Image.open(os.path.join(out, f"s{i}_face{codes[r]}.png")).convert("RGBA")
            sheet.paste(head(skin, scale), (120 + i * cell, 30 + r * cell))
    sheet.save(os.path.join(out, "faces.png"))
    print("faces.png")


if __name__ == "__main__":
    main()

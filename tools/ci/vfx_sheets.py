"""CI: turns the VFX self-test's frames into one animated GIF per effect and a contact sheet.

Usage: python3 tools/ci/vfx_sheets.py <screenshots dir> <out dir> <label>
Frames are named vfx_<NN>_<effect>_<frame>.png; the effect plays in the middle of the picture, so
each frame is cropped round the centre and scaled down. Title, loading and menu screen frames are kept whole, and also
saved full size, since the whole screen is the picture.
"""
import glob
import os
import re
import sys

from PIL import Image, ImageDraw


def main():
    src, out, label = sys.argv[1], sys.argv[2], sys.argv[3]
    os.makedirs(out, exist_ok=True)
    effects = {}
    for path in sorted(glob.glob(os.path.join(src, "vfx_*.png"))):
        m = re.match(r"vfx_(\d+)_(.+)_(\d)\.png", os.path.basename(path))
        if m:
            effects.setdefault((int(m.group(1)), m.group(2)), []).append(path)
    tiles = []
    for (index, name), frames in sorted(effects.items()):
        imgs = []
        whole = name.startswith(("title", "loading", "menus"))
        for f in sorted(frames):
            im = Image.open(f).convert("RGB")
            w, h = im.size
            if whole:
                im.save(os.path.join(out, f"{index:02d}_{name}_{len(imgs)}.png"))
                imgs.append(im.resize((960, 540), Image.LANCZOS))
                continue
            cw, ch = int(w * 0.62), int(h * 0.62)
            box = ((w - cw) // 2, (h - ch) // 2 - int(h * 0.04), (w + cw) // 2, (h + ch) // 2 - int(h * 0.04))
            imgs.append(im.crop(box).resize((480, 270), Image.LANCZOS))
        if not imgs:
            continue
        imgs[0].save(os.path.join(out, f"{index:02d}_{name}.gif"), save_all=True, append_images=imgs[1:] + imgs[-1:],
                     duration=[160] * (len(imgs) - 1) + [500, 500], loop=0)
        tiles.append((name, imgs[min(1, len(imgs) - 1)].resize((480, 270), Image.LANCZOS)))
    cols = 6
    rows = (len(tiles) + cols - 1) // cols
    tw, th = 320, 180
    sheet = Image.new("RGB", (cols * tw, rows * (th + 18) + 30), (16, 16, 20))
    d = ImageDraw.Draw(sheet)
    d.text((8, 8), f"Beyonder VFX ({label})", fill=(230, 230, 230))
    for i, (name, im) in enumerate(tiles):
        x, y = (i % cols) * tw, 30 + (i // cols) * (th + 18)
        sheet.paste(im.resize((tw, th), Image.LANCZOS), (x, y))
        d.text((x + 4, y + th + 2), name, fill=(220, 220, 220))
    sheet.save(os.path.join(out, "sheet.png"))
    print(f"{len(tiles)} effects in {out}")


if __name__ == "__main__":
    main()

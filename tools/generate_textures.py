"""Draws Firma Salting's textures (original pixel art). Run from the repo root: python -P tools/generate_textures.py"""
import os
import random
from PIL import Image, ImageDraw

T = os.path.join("src", "main", "resources", "assets", "firmasalting", "textures")
rng = random.Random(22)


def save(im, *path):
    p = os.path.join(T, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


# ------------------------------------------------------------------ block: coarse salt surface
salt = Image.new("RGBA", (16, 16))
SALT = [(0xf4, 0xf2, 0xee, 255), (0xe8, 0xe6, 0xe1, 255), (0xfc, 0xfc, 0xfa, 255), (0xd6, 0xd3, 0xcd, 255), (0xc6, 0xc2, 0xbb, 255)]
for y in range(16):
    for x in range(16):
        r = rng.random()
        c = SALT[0] if r < 0.4 else SALT[1] if r < 0.68 else SALT[2] if r < 0.86 else SALT[3] if r < 0.96 else SALT[4]
        salt.putpixel((x, y), c)
save(salt, "block", "salt_layer.png")

# ------------------------------------------------------------------ block: twisted withy band
band = Image.new("RGBA", (16, 16))
BAND = [(0x4a, 0x35, 0x20, 255), (0x5e, 0x44, 0x29, 255), (0x72, 0x56, 0x36, 255), (0x86, 0x69, 0x45, 255)]
for y in range(16):
    for x in range(16):
        band.putpixel((x, y), BAND[(x + y) % 4] if (x + y) % 4 != 0 else BAND[0])
save(band, "block", "tub_band.png")

# ------------------------------------------------------------------ gui
W, H = 256, 256
gui = Image.new("RGBA", (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(gui)
BG, HI, SH, OUT = (0xc6, 0xc6, 0xc6, 255), (0xff, 0xff, 0xff, 255), (0x55, 0x55, 0x55, 255), (0x00, 0x00, 0x00, 255)


def panel(x0, y0, w, h):
    x1, y1 = x0 + w - 1, y0 + h - 1
    d.rectangle([x0 + 1, y0 + 1, x1 - 1, y1 - 1], fill=BG)
    d.line([x0 + 2, y0, x1 - 3, y0], fill=OUT); d.line([x0 + 3, y1, x1 - 2, y1], fill=OUT)
    d.line([x0, y0 + 2, x0, y1 - 3], fill=OUT); d.line([x1, y0 + 3, x1, y1 - 2], fill=OUT)
    for p in [(x0 + 1, y0 + 1), (x1 - 2, y0 + 1), (x1 - 1, y0 + 2), (x0 + 1, y1 - 2), (x0 + 2, y1 - 1), (x1 - 1, y1 - 1)]:
        gui.putpixel(p, OUT)
    d.rectangle([x0 + 2, y0 + 1, x1 - 3, y0 + 2], fill=HI); d.rectangle([x0 + 1, y0 + 2, x0 + 2, y1 - 3], fill=HI)
    d.rectangle([x0 + 3, y1 - 2, x1 - 2, y1 - 1], fill=SH); d.rectangle([x1 - 2, y0 + 3, x1 - 1, y1 - 3], fill=SH)
    gui.putpixel((x0 + 3, y0 + 3), HI)
    gui.putpixel((x1 - 3, y1 - 3), SH)


def slot(x, y):
    """An 18 x 18 slot frame whose inner 16 x 16 starts at (x, y)."""
    d.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(0x8b, 0x8b, 0x8b, 255))
    d.line([x - 1, y - 1, x + 15, y - 1], fill=(0x37, 0x37, 0x37, 255))
    d.line([x - 1, y - 1, x - 1, y + 15], fill=(0x37, 0x37, 0x37, 255))
    d.line([x, y + 16, x + 16, y + 16], fill=HI)
    d.line([x + 16, y, x + 16, y + 16], fill=HI)


panel(0, 0, 176, 166)
# the tub well behind the food slots: a darker wooden surround
WOOD_D, WOOD_M, WOOD_L = (0x6b, 0x4e, 0x2e, 255), (0x8c, 0x6a, 0x41, 255), (0xa6, 0x82, 0x55, 255)
d.rectangle([21, 13, 21 + 63, 13 + 45], fill=WOOD_M)
for yy in range(13, 59, 4):
    d.line([21, yy, 84, yy], fill=WOOD_D)
d.rectangle([21, 13, 84, 58], outline=WOOD_D)
for r in range(2):
    for c in range(3):
        slot(26 + c * 18, 18 + r * 18)
slot(98, 27)
# faint salt pile in the empty salt slot
for (px, py, col) in [(103, 37, 0xa8), (104, 36, 0xb4), (105, 36, 0xb4), (106, 36, 0xb4), (107, 37, 0xa8), (102, 38, 0xa0),
                      (103, 38, 0xb0), (104, 37, 0xbc), (105, 35, 0xbc), (106, 37, 0xbc), (107, 38, 0xb0), (108, 38, 0xa0),
                      (101, 39, 0x9c), (102, 39, 0xa8), (103, 39, 0xb0), (104, 39, 0xb0), (105, 39, 0xb0), (106, 39, 0xb0),
                      (107, 39, 0xb0), (108, 39, 0xa8), (109, 39, 0x9c)]:
    gui.putpixel((px, py), (col, col, col, 255))
for r in range(3):
    for c in range(9):
        slot(8 + c * 18, 84 + r * 18)
for c in range(9):
    slot(8 + c * 18, 142)

# lid drawn over the food slots while sealed, at (0, 166), 58 x 40
LX, LY = 0, 166
d.rectangle([LX, LY, LX + 57, LY + 39], fill=WOOD_M)
for i, yy in enumerate(range(LY, LY + 40, 5)):
    d.line([LX, yy, LX + 57, yy], fill=WOOD_D)
    d.line([LX, yy + 1, LX + 57, yy + 1], fill=WOOD_L)
d.rectangle([LX, LY, LX + 57, LY + 39], outline=WOOD_D)
d.rectangle([LX + 24, LY + 15, LX + 33, LY + 23], fill=WOOD_D)
d.rectangle([LX + 25, LY + 16, LX + 32, LY + 21], fill=WOOD_L)
save(gui, "gui", "salting_tub.png")
print("ok")

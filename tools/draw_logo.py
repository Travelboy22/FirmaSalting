"""Draws the 400x400 logo (100x100 art scaled 4x, nearest neighbour). Original art: a wooden salting tub heaped
with salt, a fish laid on top. Run: python -P tools/draw_logo.py -> src/main/resources/firmasalting_logo.png"""
import os
import random
from PIL import Image, ImageDraw

N = 100
rng = random.Random(7)
im = Image.new("RGBA", (N, N))
d = ImageDraw.Draw(im)
# terracotta background with a soft lighter centre
for y in range(N):
    for x in range(N):
        dist = ((x - 50) ** 2 + (y - 46) ** 2) ** 0.5 / 70
        t = min(1.0, dist)
        im.putpixel((x, y), (int(196 - 70 * t), int(98 - 40 * t), int(62 - 25 * t), 255))

WOOD = [(0x5a, 0x3e, 0x22), (0x7a, 0x56, 0x30), (0x9a, 0x70, 0x40), (0xb4, 0x88, 0x52)]
BAND = (0x3a, 0x2a, 0x18)
# tub body: a trapezoid, wider at the top, staves as vertical strips
top_y, bot_y = 44, 86
for y in range(top_y, bot_y + 1):
    t = (y - top_y) / (bot_y - top_y)
    half = int(38 - 6 * t)
    for x in range(50 - half, 50 + half):
        stave = (x - (50 - half)) * 9 // (2 * half)
        c = WOOD[1 + stave % 3]
        if (x - (50 - half)) % max(1, (2 * half) // 9) == 0:
            c = WOOD[0]
        # shading towards the sides
        edge = abs(x - 50) / half
        if edge > 0.82:
            c = tuple(int(v * 0.78) for v in c)
        im.putpixel((x, y), c + (255,))
# bands
for by in (52, 74):
    t = (by - top_y) / (bot_y - top_y)
    half = int(38 - 6 * t)
    d.rectangle([50 - half, by, 50 + half - 1, by + 2], fill=BAND)
    d.line([50 - half, by, 50 + half - 1, by], fill=(0x5a, 0x44, 0x2a))
# rim: an ellipse opening at the top, filled with heaped salt
d.ellipse([11, 36, 88, 52], fill=WOOD[0])
d.ellipse([14, 38, 85, 50], fill=(0xe9, 0xe6, 0xe0))
# salt heap rising above the rim
for y in range(24, 46):
    for x in range(16, 84):
        h = 44 - 16 * max(0.0, 1 - ((x - 50) / 34) ** 2) ** 0.8
        if y >= h:
            r = rng.random()
            c = (0xf6, 0xf4, 0xf0) if r < 0.5 else (0xe4, 0xe1, 0xdb) if r < 0.85 else (0xcc, 0xc8, 0xc0)
            if x > 58 and r < 0.6:
                c = (0xd8, 0xd4, 0xcc)
            im.putpixel((x, y), c + (255,))
# a fish laid across the salt
FISH_D, FISH_M, FISH_L = (0x4c, 0x5d, 0x6b), (0x7f, 0x95, 0xa4), (0xbf, 0xcd, 0xd4)
for x in range(26, 66):
    t = (x - 26) / 40
    half = int(7 * (1 - (2 * t - 0.8) ** 2)) if 0 <= t <= 1 else 0
    cy = 30 + int(3 * t)
    for y in range(cy - half, cy + half + 1):
        c = FISH_M if y < cy + half // 2 else FISH_L
        if y == cy - half:
            c = FISH_D
        im.putpixel((x, y), c + (255,))
# tail
for i in range(9):
    d.line([66 + i, 33 - i // 2 - 2, 66 + i, 33 + i // 2 + 2], fill=FISH_D)
# eye and gill
im.putpixel((31, 29), (0x15, 0x15, 0x15, 255))
im.putpixel((32, 29), (0x15, 0x15, 0x15, 255))
d.line([36, 25, 37, 34], fill=FISH_D)
# salt grains scattered on the fish
for _ in range(26):
    x, y = rng.randint(28, 64), rng.randint(25, 36)
    if im.getpixel((x, y))[:3] in (FISH_M, FISH_L):
        im.putpixel((x, y), (0xf8, 0xf8, 0xf6, 255))
# ground shadow
d.ellipse([16, 84, 84, 92], fill=(0x5a, 0x28, 0x18, 255))
for y in range(top_y + 40, bot_y + 1):
    t = (y - top_y) / (bot_y - top_y)
    half = int(38 - 6 * t)
    for x in range(50 - half, 50 + half):
        stave = (x - (50 - half)) * 9 // (2 * half)
        c = WOOD[stave % 3]
        if abs(x - 50) / half > 0.82:
            c = tuple(int(v * 0.78) for v in c)
        im.putpixel((x, y), c + (255,))
out = im.resize((400, 400), Image.NEAREST)
out.save(os.path.join("src", "main", "resources", "firmasalting_logo.png"))
os.makedirs("build", exist_ok=True)
out.save(os.path.join("build", "logo.png"))
im.resize((64, 64), Image.LANCZOS).save(os.path.join("build", "logo64.png"))
print("ok")

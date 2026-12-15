"""Fuel ore overlay, Crude Fuel, Block of Fuel and the Fuel Hatch: flat colours with hand-placed detail, no noise."""
from PIL import Image
import os
B = "src/main/resources/assets/motorworks/textures"
os.makedirs(f"{B}/block", exist_ok=True)
OIL = (34, 26, 20); OIL2 = (58, 42, 28); AMB = (214, 128, 30); AMB_HI = (246, 186, 70); AMB_LO = (150, 80, 20)

def px(im, pts, c):
    for x, y in pts:
        im.putpixel((x, y), c + (255,))

# ore overlay: oily clusters with an amber gleam, in vanilla ore-cluster positions
ov = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
clusters = [(2, 2), (9, 1), (12, 6), (4, 8), (10, 11), (1, 12)]
for cx, cy in clusters:
    px(ov, [(cx, cy), (cx + 1, cy), (cx, cy + 1), (cx + 1, cy + 1), (cx + 2, cy + 1)], OIL)
    px(ov, [(cx + 1, cy)], AMB)
    px(ov, [(cx, cy)], AMB_HI)
    px(ov, [(cx + 2, cy + 1)], OIL2)
ov.save(f"{B}/block/fossil_fuel_ore_overlay.png")

# block of fuel: dark, glossy, with amber seams like vanilla storage blocks
fb = Image.new("RGBA", (16, 16), OIL2 + (255,))
for i in range(16):
    px(fb, [(i, 0), (0, i)], (78, 58, 38)); px(fb, [(i, 15), (15, i)], OIL)
for y in range(1, 15):
    for x in range(1, 15):
        if (x + y) % 6 == 0:
            fb.putpixel((x, y), AMB_LO + (255,))
        if (x + y) % 6 == 1 and x < 8 and y < 8:
            fb.putpixel((x, y), AMB + (255,))
px(fb, [(3, 3), (4, 3), (3, 4)], AMB_HI)
fb.save(f"{B}/block/fuel_block.png")

# crude fuel item: an oily lump with an amber sheen
cf = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
shape = ["......####......", "....########....", "...##########...", "..############..", "..############..",
         ".##############.", ".##############.", ".##############.", ".##############.", "..############..",
         "..############..", "...##########...", "....########....", "......####......"]
for y, row in enumerate(shape):
    for x, ch in enumerate(row):
        if ch == "#":
            cf.putpixel((x, y + 1), (OIL if (x + y) % 5 else OIL2) + (255,))
px(cf, [(5, 3), (6, 3), (4, 4), (5, 4), (4, 5)], AMB)
px(cf, [(5, 4), (6, 4)], AMB_HI)
px(cf, [(9, 9), (10, 8), (11, 9), (10, 10)], AMB_LO)
for y, row in enumerate(shape):                       # soft dark rim on the lower right
    for x, ch in enumerate(row):
        if ch == "#" and (x + 1 >= 16 or row[x + 1] == ".") and y > 6:
            cf.putpixel((x, y + 1), (22, 16, 12, 255))
os.makedirs(f"{B}/item", exist_ok=True)
cf.save(f"{B}/item/fossil_fuel.png")

# fuel hatch: steel tread plate with a yellow-striped fill cap and bolts
ST = (150, 152, 158); ST_HI = (190, 192, 198); ST_LO = (104, 106, 114)
h = Image.new("RGBA", (16, 16), ST + (255,))
for i in range(16):
    px(h, [(i, 0), (0, i)], ST_HI); px(h, [(i, 15), (15, i)], ST_LO)
for y in range(2, 14, 3):                            # tread bumps
    for x in range(2 + (y // 3) % 2 * 2, 14, 4):
        px(h, [(x, y)], ST_HI); px(h, [(x + 1, y + 1)], ST_LO)
for x in range(4, 12):
    for y in range(4, 12):
        h.putpixel((x, y), ((232, 196, 40) if (x + y) % 4 < 2 else (40, 40, 44)) + (255,))
for x in range(5, 11):
    for y in range(5, 11):
        h.putpixel((x, y), (96, 98, 106, 255))
px(h, [(5, 5), (6, 5), (5, 6)], ST)
px(h, [(7, 7), (8, 7), (7, 8), (8, 8)], (60, 62, 68))
px(h, [(1, 1), (14, 1), (1, 14), (14, 14)], (70, 72, 78))
h.save(f"{B}/block/fuel_hatch.png")
print("ok")

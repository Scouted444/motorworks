"""Vanilla-style 16x16 block textures for the Gas Pump: flat colour fields, one-pixel bevels and seams, no noise."""
from PIL import Image
import os, sys
OUT = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/motorworks/textures/block"
os.makedirs(OUT, exist_ok=True)

RED = (178, 44, 38); RED_HI = (204, 62, 52); RED_LO = (138, 32, 30); RED_SEAM = (116, 26, 26)
WHITE = (232, 230, 224); WHITE_LO = (200, 198, 192); WHITE_HI = (246, 245, 240)
STEEL = (170, 172, 178); STEEL_HI = (206, 208, 212); STEEL_LO = (122, 124, 132)
DARK = (34, 36, 42); DARK_HI = (58, 62, 70); GLASS = (20, 30, 34); GLASS_HI = (40, 62, 66)
AMBER = (232, 166, 60); LIME = (110, 190, 70); YEL = (240, 200, 60)

def img(fill):
    return Image.new("RGBA", (16, 16), fill + (255,))

def r(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), c + (255,))

def bevel(im, x0, y0, x1, y1, hi, lo):
    r(im, x0, y0, x1, y0, hi); r(im, x0, y0, x0, y1, hi)
    r(im, x0, y1, x1, y1, lo); r(im, x1, y0, x1, y1, lo)

# side panels: red sheet metal with a seam and corner rivets
side = img(RED)
bevel(side, 0, 0, 15, 15, RED_HI, RED_LO)
r(side, 0, 7, 15, 7, RED_SEAM); r(side, 0, 8, 15, 8, RED_HI)
for x, y in [(4, 3), (11, 3), (4, 12), (11, 12)]:
    r(side, x, y, x, y, STEEL_HI)
side.save(f"{OUT}/gas_pump_side.png")

# lower front: a service door with a handle and a little warning label
front = img(RED)
bevel(front, 0, 0, 15, 15, RED_HI, RED_LO)
r(front, 3, 2, 12, 13, RED_LO)
r(front, 4, 3, 11, 12, RED)
bevel(front, 4, 3, 11, 12, RED_HI, RED_SEAM)
r(front, 10, 7, 10, 8, STEEL_HI)
r(front, 5, 4, 7, 5, YEL); r(front, 6, 4, 6, 4, DARK)
front.save(f"{OUT}/gas_pump_front.png")

# upper front (face is 12 x 7, uv x 2..13, y 0..6): bezel, dark screen, three grade buttons, red below
screen = img(RED)
r(screen, 2, 0, 13, 6, DARK)
r(screen, 3, 1, 12, 4, GLASS)
r(screen, 3, 1, 12, 1, GLASS_HI); r(screen, 3, 1, 3, 4, GLASS_HI)
r(screen, 3, 5, 12, 6, DARK_HI)
r(screen, 4, 5, 5, 5, AMBER); r(screen, 7, 5, 8, 5, LIME); r(screen, 10, 5, 11, 5, RED_HI)
r(screen, 2, 7, 13, 7, RED_SEAM)
bevel(screen, 0, 0, 15, 15, RED_HI, RED_LO)
r(screen, 2, 0, 13, 0, DARK_HI)
screen.save(f"{OUT}/gas_pump_screen.png")

# head sign (faces 12-14 x 6, uv y 0..5): white box with a red stripe
head = img(WHITE)
r(head, 0, 0, 15, 0, WHITE_HI)
r(head, 0, 2, 15, 3, RED)
r(head, 0, 2, 15, 2, RED_HI)
r(head, 0, 4, 15, 4, WHITE_LO)
r(head, 0, 5, 15, 5, WHITE_LO)
for x in (1, 14):
    r(head, x, 0, x, 5, WHITE_LO)
head.save(f"{OUT}/gas_pump_head.png")

# top and underside of the head: brushed steel plate
top = img(STEEL)
bevel(top, 0, 0, 15, 15, STEEL_HI, STEEL_LO)
bevel(top, 3, 3, 12, 12, STEEL_LO, STEEL_HI)
top.save(f"{OUT}/gas_pump_top.png")

# nozzle: black rubber grip with a steel band
noz = img(DARK)
r(noz, 0, 0, 15, 0, DARK_HI); r(noz, 0, 0, 0, 15, DARK_HI)
r(noz, 0, 6, 15, 7, STEEL); r(noz, 0, 6, 15, 6, STEEL_HI)
noz.save(f"{OUT}/gas_pump_nozzle.png")
print("ok")

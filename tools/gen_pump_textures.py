"""Vanilla-style 16x16 textures for the Gas Pump and its nozzle: flat colour, one-pixel bevels, no noise."""
from PIL import Image
import os, sys
OUT = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/motorworks/textures/block"
os.makedirs(OUT, exist_ok=True)
RED = (196, 40, 36); RED_HI = (222, 62, 54); RED_LO = (150, 28, 28)
WH = (234, 232, 226); WH_HI = (248, 247, 243); WH_LO = (204, 202, 196); WH_LO2 = (184, 182, 176)
GR = (116, 118, 124); GR_HI = (156, 158, 164); GR_LO = (80, 82, 88)
BLK = (18, 20, 24); GLASS = (150, 178, 190); GLASS_HI = (214, 232, 238); GLASS_LO = (120, 146, 158)
DK = (58, 60, 66); DK_HI = (84, 86, 94); DK_LO = (40, 42, 46)
STEEL = (176, 178, 184); STEEL_HI = (214, 216, 220); STEEL_LO = (128, 130, 138)

def img(c): return Image.new("RGBA", (16, 16), c + (255,))
def r(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1): im.putpixel((x, y), c + (255,))
def bevel(im, x0, y0, x1, y1, hi, lo):
    r(im, x0, y0, x1, y0, hi); r(im, x0, y0, x0, y1, hi); r(im, x0, y1, x1, y1, lo); r(im, x1, y0, x1, y1, lo)

# white cabinet sides and back
side = img(WH)
r(side, 0, 0, 0, 15, WH_HI); r(side, 15, 0, 15, 15, WH_LO)      # no top/bottom edge, so the two halves join seamlessly
side.save(f"{OUT}/gas_pump_side.png")
top = img(WH); bevel(top, 0, 0, 15, 15, WH_HI, WH_LO); bevel(top, 3, 4, 12, 11, WH_LO, WH_HI)
top.save(f"{OUT}/gas_pump_top.png")

# lower red panel (uv x 2..13, y 0..14 = model y 16..1): the fuel window
low = img(RED); r(low, 2, 0, 2, 14, RED_HI); r(low, 13, 0, 13, 14, RED_LO); r(low, 2, 14, 13, 14, RED_LO)
r(low, 3, 3, 12, 12, GR); bevel(low, 3, 3, 12, 12, GR_HI, GR_LO)
r(low, 4, 4, 11, 11, GLASS)
r(low, 4, 4, 11, 4, GLASS_LO); r(low, 4, 4, 4, 11, GLASS_LO)
for (x, y) in [(5, 9), (6, 8), (7, 7), (8, 6), (9, 5), (7, 9), (8, 8), (9, 7), (10, 6), (11, 5)]:
    r(low, x, y, x, y, GLASS_HI)
low.save(f"{OUT}/gas_pump_front.png")

# upper red panel (uv x 2..13, y 2..15 = model y 14..1): screen with a grey bezel
up = img(RED); r(up, 2, 2, 13, 2, RED_HI); r(up, 2, 2, 2, 15, RED_HI); r(up, 13, 2, 13, 15, RED_LO)
r(up, 3, 5, 12, 12, GR); bevel(up, 3, 5, 12, 12, GR_HI, GR_LO)
r(up, 4, 6, 11, 11, BLK)
r(up, 2, 4, 13, 4, RED_LO)                      # line under the brand band
up.save(f"{OUT}/gas_pump_screen.png")

# base plinth and holster bracket
base = img(DK); bevel(base, 0, 0, 15, 15, DK_HI, DK_LO); base.save(f"{OUT}/gas_pump_base.png")
steel = img(STEEL); bevel(steel, 0, 0, 15, 15, STEEL_HI, STEEL_LO); steel.save(f"{OUT}/gas_pump_steel.png")

# nozzle: glossy red grip, rubber, metal spout
red = img(RED); bevel(red, 0, 0, 15, 15, RED_HI, RED_LO); red.save(f"{OUT}/fuel_nozzle_red.png")
print("ok")

# ---- v2 (the tall cabinet with a real glass fuel window)
GL_A = 70
glass = Image.new("RGBA", (16, 16), (196, 222, 232, GL_A))
for (x, y) in [(2, 5), (3, 4), (4, 3), (5, 2), (6, 1), (3, 6), (4, 5), (5, 4), (6, 3), (7, 2), (8, 1),
               (5, 7), (6, 6), (7, 5), (8, 4), (9, 3)]:
    glass.putpixel((x, y), (255, 255, 255, 170))
for (x, y) in [(10, 12), (11, 11), (12, 10), (11, 13), (12, 12), (13, 11)]:
    glass.putpixel((x, y), (255, 255, 255, 110))
glass.save(f"{OUT}/gas_pump_glass.png")
inner = img((150, 152, 158)); bevel(inner, 0, 0, 15, 15, (170, 172, 178), (118, 120, 128)); inner.save(f"{OUT}/gas_pump_inner.png")
frame = img(GR); bevel(frame, 0, 0, 15, 15, GR_HI, GR_LO); frame.save(f"{OUT}/gas_pump_frame.png")
redp = img(RED); redp.save(f"{OUT}/gas_pump_red.png")
whp = img(WH); whp.save(f"{OUT}/gas_pump_white.png")
# screen face (uv 0..9 x 0..7): grey bezel, black glass
scr = img(GR); bevel(scr, 0, 0, 7, 5, GR_HI, GR_LO)
r(scr, 1, 1, 6, 4, BLK); r(scr, 1, 1, 6, 1, (30, 34, 38))
scr.save(f"{OUT}/gas_pump_display.png")
holster = img((70, 72, 78)); bevel(holster, 0, 0, 15, 15, (96, 98, 106), (48, 50, 56)); holster.save(f"{OUT}/gas_pump_holster.png")
print("v2 ok")

"""16x16 item icons for the fuel system: flat colours, soft one-step shading, no noise."""
from PIL import Image
import sys, os

OUT = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/motorworks/textures/item"

def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))

def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), c + (255,))

def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)

def gas_can():
    im = canvas()
    red = (196, 44, 40)
    rect(im, 3, 4, 12, 14, red)
    rect(im, 3, 4, 3, 14, shade(red, 1.2)); rect(im, 12, 4, 12, 14, shade(red, 0.7)); rect(im, 3, 14, 12, 14, shade(red, 0.7))
    rect(im, 5, 2, 10, 3, (60, 62, 68))        # handle
    im.putpixel((6, 3), (0, 0, 0, 0)); im.putpixel((7, 3), (0, 0, 0, 0)); im.putpixel((8, 3), (0, 0, 0, 0)); im.putpixel((9, 3), (0, 0, 0, 0))
    rect(im, 11, 1, 12, 3, (190, 194, 202))    # spout
    rect(im, 13, 1, 13, 1, (190, 194, 202))
    rect(im, 5, 7, 10, 11, shade(red, 0.82))   # stamped panel
    rect(im, 6, 8, 9, 10, (232, 166, 60))      # label
    return im

def fuel_tank():
    im = canvas()
    w = (220, 222, 226)
    rect(im, 3, 2, 12, 13, w)
    rect(im, 2, 3, 13, 12, w)
    rect(im, 2, 3, 2, 12, shade(w, 1.05)); rect(im, 13, 3, 13, 12, shade(w, 0.72)); rect(im, 3, 13, 12, 13, shade(w, 0.72))
    rect(im, 2, 5, 13, 5, (120, 124, 132)); rect(im, 2, 10, 13, 10, (120, 124, 132))   # bands
    rect(im, 7, 6, 8, 9, (40, 42, 48)); rect(im, 7, 8, 8, 9, (232, 166, 60))           # sight gauge
    rect(im, 2, 14, 4, 14, (70, 72, 80)); rect(im, 11, 14, 13, 14, (70, 72, 80))       # skids
    rect(im, 6, 1, 9, 1, (150, 154, 162))                                              # hatch
    return im

def gas_pump():
    im = canvas()
    red = (196, 44, 40)
    rect(im, 4, 1, 11, 3, (232, 232, 228)); rect(im, 4, 2, 11, 2, red)                 # head
    rect(im, 5, 4, 10, 13, red)
    rect(im, 5, 4, 5, 13, shade(red, 1.2)); rect(im, 10, 4, 10, 13, shade(red, 0.7))
    rect(im, 6, 5, 9, 7, (40, 42, 48)); rect(im, 7, 6, 8, 6, (232, 166, 60))           # screen
    rect(im, 6, 9, 9, 12, shade(red, 0.8))                                             # door
    rect(im, 4, 14, 11, 14, (110, 112, 118))                                           # plinth
    rect(im, 11, 7, 12, 9, (40, 42, 48)); rect(im, 12, 10, 12, 11, (40, 42, 48))       # nozzle + hose
    return im

def fuel_line_tool():
    im = canvas()
    wood = (150, 100, 60)
    for i in range(7):                                                                 # handle, diagonal
        rect(im, 2 + i, 13 - i, 3 + i, 13 - i, wood)
        im.putpixel((2 + i, 14 - i), shade(wood, 0.7) + (255,))
    cu = (214, 120, 70)
    rect(im, 9, 3, 12, 6, cu)                                                          # copper crimp head
    rect(im, 9, 6, 12, 6, shade(cu, 0.7)); rect(im, 9, 3, 12, 3, shade(cu, 1.15))
    rect(im, 12, 1, 13, 3, (232, 166, 60))                                             # fuel line coming off it
    rect(im, 14, 1, 14, 1, (232, 166, 60))
    return im

os.makedirs(OUT, exist_ok=True)
for name, fn in [("gas_can", gas_can), ("fuel_tank", fuel_tank), ("gas_pump", gas_pump), ("fuel_line_tool", fuel_line_tool)]:
    fn().save(os.path.join(OUT, name + ".png"))
print("ok")

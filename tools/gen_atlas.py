#!/usr/bin/env python3
"""
Draws textures/entity/car_atlas.png, the pixel-art atlas the built-in cars are textured from.

Layout: 16 x 16 tiles of 16 x 16 texels (256 x 256). A material's tile sits at its code from Gfx.java
(column = code & 15, row = code >> 4). Paint is tile 0, drawn in light greys and tinted with the dye colour in game.
Rows 8-15 repeat rows 0-7 as "top" tiles: Gfx uses them for the first 16 pixels below a face's upper edge, so a
panel can have a highlight along its top edge without the line repeating further down.

Faces are mapped one texel per model pixel, so every pattern here is drawn at the car's own pixel scale, and most
repeat every 2, 4 or 8 texels so that even a 3-pixel lamp shows a whole motif. No random noise: every pixel is placed
by a rule, the way vanilla block textures use a few hand-picked shades per material.

Run from the project root:  python3 tools/gen_atlas.py
"""
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets",
                   "motorworks", "textures", "entity", "car_atlas.png")

atlas = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
TILES = {}


def tile(code, top=None):
    """Registers fn(x, y) -> (r, g, b[, a]) for a material code. top(x, y) may return None to fall back to the body."""
    def deco(fn):
        TILES[code] = (fn, top)
        return fn
    return deco


def c(*v):
    return tuple(v) if len(v) == 4 else (v[0], v[1], v[2], 255)


def grey(v, a=255):
    return (v, v, v, a)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


def top_line(light, second=None):
    """Top-variant helper: a highlight on row 0 (and optionally a softer one on row 1)."""
    def f(x, y):
        if y == 0:
            return light
        if y == 1 and second is not None:
            return second
        return None
    return f


# ------------------------------------------------------------------ paint (tinted)
# One clean shade with a few faint metallic flecks (scattered, never in lines), and a soft three-step highlight
# along each panel's top edge where the light catches it.
PAINT_BASE, PAINT_FLAKE, PAINT_HI = 224, 230, 255
FLAKES = {(2, 3), (9, 1), (13, 6), (5, 10), (11, 13), (0, 8), (7, 6), (14, 11), (3, 14), (10, 9)}


def paint(x, y):
    return grey(PAINT_FLAKE) if (x, y) in FLAKES else grey(PAINT_BASE)


TILES[0] = (paint, lambda x, y: grey((PAINT_HI, 240, 232)[y]) if y < 3 else None)

# ------------------------------------------------------------------ row 1 materials (16..31)
GLASS_C = (128, 176, 205)


@tile(16)
def glass(x, y):
    # Plain see-through tint.
    # One faint diagonal glint; the rest is a plain light tint.
    if (x - y) % 16 == 3:
        return c(150, 192, 216, 112)
    return c(*GLASS_C, 104)


@tile(17)
def tire(x, y):
    # Tread: chunky blocks with angled grooves, period 8 round the wheel.
    g = (y + (x if x < 8 else 15 - x) // 2) % 8
    if g == 0:
        return c(12, 12, 13)
    if g == 1:
        return c(42, 42, 45)
    if x in (7, 8):
        return c(18, 18, 20)
    return c(30, 30, 33)


@tile(18)
def rim(x, y):
    # Machined alloy: bright face with a darker lip every 4 texels.
    if x % 4 == 3:
        return c(170, 174, 180)
    if x % 4 == 0:
        return c(232, 235, 240)
    return c(208, 212, 218)


def cells(x, y, hi, mid, lo, gap, period=4):
    """Lamp cells: a bright core, a mid ring, a dark gap line between cells."""
    cx, cy = x % period, y % period
    if cx == period - 1 or cy == period - 1:
        return gap
    if (cx, cy) in ((1, 1), (1, 0), (0, 1)) and period == 4:
        return hi if (cx, cy) == (1, 1) else mid
    return lo if (cx, cy) == (0, 0) and period == 4 else mid


@tile(19)
def headlight(x, y):
    # Projector cells: white-hot centre, warm ring, chrome divider.
    cx, cy = x % 4, y % 4
    if cx == 3 or cy == 3:
        return c(196, 200, 206)
    if (cx, cy) == (1, 1):
        return c(255, 255, 248)
    if cx == 1 or cy == 1:
        return c(255, 246, 196)
    return c(236, 222, 160)


@tile(20)
def taillight(x, y):
    # LED grid: bright dot, red body, dark red separators.
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return c(128, 12, 16)
    if (cx, cy) == (0, 0):
        return c(255, 96, 80)
    return c(206, 26, 26)


@tile(21, top_line(c(60, 60, 66)))
def trim(x, y):
    # Satin black plastic: flat, a faint lighter row every 8 texels like a moulded ridge.
    return c(38, 38, 43) if y % 8 == 4 else c(34, 34, 38)


@tile(22, top_line(c(250, 252, 255), c(230, 234, 240)))
def chrome(x, y):
    # Polished chrome: horizontal reflection bands (sky above, ground below), like vanilla iron.
    ramp = [214, 206, 198, 188, 176, 164, 150, 156, 170, 184, 196, 204, 196, 186, 176, 168]
    v = ramp[y]
    return c(v, v + 3, v + 8)


@tile(23)
def interior(x, y):
    # Smooth cabin plastic with a fine moulded grain every fourth row.
    return c(63, 63, 69) if y % 4 == 0 else c(58, 58, 64)


def quilt(x, y, base, hi, lo, stitch):
    """Seat upholstery: 4-texel tall pleats with a light top and a stitched seam underneath."""
    r = y % 4
    if r == 3:
        return stitch if x % 2 == 0 else lo
    if r == 0:
        return hi
    return base


@tile(24)
def seat(x, y):
    # Fabric seat: 4-texel vertical pleats (lit edge, cloth, cloth, seam) crossed by a stitched band every 8 rows.
    if y % 8 == 7:
        return c(112, 108, 104) if x % 2 == 0 else c(52, 50, 54)
    col = x % 4
    if col == 3:
        return c(48, 46, 50)
    if col == 0:
        return c(88, 86, 90)
    return c(74, 72, 76) if (x + y) % 2 else c(71, 69, 73)


@tile(25)
def amber(x, y):
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return c(170, 84, 6)
    if (cx, cy) == (0, 0):
        return c(255, 214, 120)
    return c(255, 150, 20)


@tile(26)
def plate(x, y):
    # Number plate: a blue band along the top, the rest clean white (the registration is drawn on in real text).
    if y == 0:
        return c(40, 62, 132)
    return c(236, 236, 230) if y % 8 else c(226, 226, 220)


@tile(27, top_line(c(150, 150, 156)))
def exhaust(x, y):
    return c(92, 92, 98) if y % 4 else c(108, 106, 104)


@tile(28)
def under(x, y):
    return c(18, 18, 20) if (x // 4 + y // 4) % 2 else c(14, 14, 16)


@tile(29)
def liner(x, y):
    # Bed liner ribs running fore-aft: highlight, face, face, shadow.
    return [c(70, 62, 58), c(52, 46, 42), c(52, 46, 42), c(34, 30, 28)][x % 4]


@tile(30, top_line(c(100, 102, 110)))
def dash(x, y):
    return c(84, 86, 94) if y % 4 == 0 else c(80, 82, 90)


@tile(31)
def steer(x, y):
    # Grip: wrapped rows.
    return c(34, 34, 36) if y % 2 == 0 else c(20, 20, 22)


# ------------------------------------------------------------------ row 4: interior (64..71)
@tile(64)
def headliner(x, y):
    # Fine woven cloth: a one-texel weave, light and soft.
    return c(180, 176, 166) if (x + y) % 2 else c(174, 170, 160)


@tile(65)
def carpet(x, y):
    # Loop pile: small 2x2 tufts in two shades, with a lighter loop catching the light every fourth texel.
    if x % 4 == 1 and y % 4 == 1:
        return c(86, 84, 90)
    return c(74, 72, 78) if (x // 2 + y // 2) % 2 else c(65, 63, 69)


@tile(66, top_line(c(126, 122, 118), c(118, 114, 110)))
def doorcard(x, y):
    # Door card: plain upper panel, an armrest band, a stitched lower pocket.
    if y in (5, 6):
        return c(124, 120, 114) if y == 5 else c(80, 76, 72)
    if y == 10:
        return c(140, 134, 126) if x % 2 == 0 else c(96, 92, 88)
    if y > 10:
        return c(92, 88, 84)
    return c(104, 100, 96)


@tile(67)
def leather(x, y):
    # Stitched leather pleats: a lit top, smooth hide, a stitched seam at the bottom of each 4-texel pleat.
    r = y % 4
    if r == 3:
        return c(188, 164, 132) if x % 2 == 0 else c(100, 80, 62)
    if r == 0:
        return c(156, 128, 102)
    return c(138, 112, 88)


@tile(68, top_line(c(78, 78, 86)))
def dashpad(x, y):
    # Soft-touch dash top: smooth.
    return c(58, 58, 64)


@tile(69)
def wood(x, y):
    # Vanilla-plank-like grain: two board rows with darker grain lines.
    r = y % 8
    if r == 7:
        return c(84, 56, 34)
    if (r == 2 and x % 7 not in (0, 1)) or (r == 5 and (x + 3) % 9 not in (0, 1, 2)):
        return c(104, 70, 44)
    return c(126, 88, 56) if r < 4 else c(118, 82, 52)


@tile(70, top_line(c(222, 226, 232)))
def silver(x, y):
    return [c(180, 185, 192), c(172, 177, 184), c(166, 171, 178), c(172, 177, 184)][y % 4]


@tile(71)
def gauge(x, y):
    # Instrument face: dark blue, white tick marks round a 4-texel dial, an orange needle pixel.
    cx, cy = x % 4, y % 4
    if (cx, cy) in ((0, 0), (3, 0), (0, 3), (3, 3)):
        return c(18, 22, 32)
    if (cx, cy) == (1, 1):
        return c(255, 140, 30)
    if cy == 0 or cx == 0:
        return c(190, 210, 230)
    return c(26, 32, 44)


# ------------------------------------------------------------------ row 5: details (80..95)
@tile(80, top_line(c(236, 80, 72)))
def caliper(x, y):
    return c(196, 36, 36) if y % 4 else c(214, 52, 48)


@tile(81)
def lens(x, y):
    d = (x - y) % 8
    if d == 1:
        return c(252, 254, 255)
    return c(222, 228, 234) if (x + y) % 2 else c(212, 220, 228)


@tile(82)
def drl(x, y):
    # LED strip: a row of bright points.
    return c(255, 255, 255) if x % 2 == 0 else c(226, 238, 250)


@tile(83)
def carbon(x, y):
    # 2x2 twill weave.
    pat = [[1, 1, 0, 0], [0, 1, 1, 0], [0, 0, 1, 1], [1, 0, 0, 1]]
    return c(50, 52, 56) if pat[y % 4][x % 4] else c(30, 31, 34)


@tile(84)
def sidewall(x, y):
    # Tyre sidewall: dark rubber with a raised ring and a run of raised "lettering".
    if y % 8 == 3 and x % 6 not in (4, 5) and (x * 3 + y) % 4:
        return c(70, 70, 74)
    if y % 8 == 6:
        return c(52, 52, 56)
    return c(38, 38, 42)


@tile(85)
def grille(x, y):
    # Horizontal slats with a lit top edge, deep gaps, and a vertical support every 8 texels.
    if x % 8 == 0:
        return c(46, 46, 50)
    return [c(64, 64, 70), c(36, 36, 40), c(14, 14, 16), c(6, 6, 8)][y % 4]


@tile(86)
def tail_dark(x, y):
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return c(70, 8, 10)
    return c(112, 14, 18) if (cx, cy) != (0, 0) else c(150, 30, 34)


@tile(87)
def reverse(x, y):
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return c(176, 178, 182)
    return c(255, 255, 255) if (cx, cy) == (0, 0) else c(232, 232, 234)


@tile(88, top_line(c(54, 56, 62)))
def gloss_black(x, y):
    return c(16, 16, 19) if (x, y) in FLAKES else c(12, 12, 14)


@tile(89)
def badge(x, y):
    return c(240, 242, 246) if (x + y) % 3 == 0 else c(206, 210, 216)


@tile(90)
def mirror(x, y):
    # Reflection: sky at the top fading to a dark horizon line, ground below.
    sky = [c(196, 220, 240), c(180, 206, 232), c(164, 192, 222), c(150, 180, 212), c(120, 140, 150), c(84, 96, 80)]
    return sky[min(y % 8, 5)]


@tile(91)
def plate_text(x, y):
    return c(40, 52, 96)


@tile(92)
def disc(x, y):
    # Cross-drilled brake disc.
    if (x % 4, y % 4) == (1, 1):
        return c(70, 70, 74)
    if (x + y) % 8 == 0:
        return c(176, 178, 182)
    return c(150, 152, 156)


@tile(93)
def red_lens(x, y):
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return c(110, 10, 14)
    return c(220, 50, 46) if (cx, cy) == (0, 0) else c(176, 22, 26)


@tile(94)
def wiper(x, y):
    return c(30, 30, 32) if y % 2 else c(18, 18, 20)


@tile(95)
def mesh(x, y):
    # Honeycomb-ish diamond mesh.
    a, b = (x + y) % 4, (x - y) % 4
    if a == 0 or b == 0:
        return c(62, 62, 68)
    return c(14, 14, 16)



# ------------------------------------------------------------------ row 6: liveries and special lamps (96..)
@tile(96)
def checker(x, y):
    # Taxi band: 2x2 black and white squares.
    return c(236, 236, 230) if ((x // 2) + (y // 2)) % 2 == 0 else c(24, 24, 26)


TAXI = ["###.###.#.#.###",
        ".#..#.#.#.#..#.",
        ".#..###..#...#.",
        ".#..#.#.#.#..#.",
        ".#..#.#.#.#.###"]


@tile(97)
def taxi_sign(x, y):
    # Roof sign: the word TAXI in dark letters on a lit yellow panel.
    if y < 5 and x < 15 and TAXI[y][x] == "#":
        return c(34, 30, 24)
    return c(255, 214, 64) if y < 5 else c(240, 196, 50)


@tile(98, top_line(c(255, 255, 255)))
def white(x, y):
    # Livery white (police doors): clean, with the same faint flecks as paint.
    return c(240, 241, 243) if (x, y) in FLAKES else c(234, 236, 238)


def bar_cells(x, y, hi, mid, lo):
    cx, cy = x % 3, y % 3
    if cx == 2 or cy == 2:
        return lo
    return hi if (cx, cy) == (0, 0) else mid


@tile(99)
def bar_red(x, y):
    return bar_cells(x, y, c(255, 150, 140), c(240, 40, 36), c(150, 14, 18))


@tile(100)
def bar_blue(x, y):
    return bar_cells(x, y, c(170, 210, 255), c(40, 110, 255), c(16, 40, 140))


@tile(101)
def bar_off(x, y):
    # Unlit light-bar lens: smoked, so the two colours only show when they flash.
    return bar_cells(x, y, c(96, 98, 108), c(62, 64, 72), c(38, 40, 46))


@tile(102)
def tread(x, y):
    # Diamond tread plate.
    if (x % 4, y % 4) in ((1, 0), (2, 1), (1, 2), (0, 1)):
        return c(214, 218, 224) if (x % 4, y % 4) in ((1, 0), (0, 1)) else c(120, 124, 130)
    return c(164, 168, 174)


# ------------------------------------------------------------------ model years, neon, screen (103..)
@tile(103)
def neon_glow(x, y):
    # Neon pool of light: white, alpha falling off from the centre (tinted with the neon colour in game).
    import math
    d = math.hypot((x - 7.5) / 8.0, (y - 7.5) / 8.0)
    a = max(0.0, 1.0 - d) ** 1.6
    return c(255, 255, 255, int(200 * a))


@tile(104)
def round_lamp(x, y):
    # Classic sealed-beam lamp: chrome bezel ring, warm glass, bright centre, every 4 texels.
    cx, cy = x % 4, y % 4
    if cx == 3 or cy == 3:
        return c(210, 212, 216)
    if (cx, cy) == (1, 1):
        return c(255, 252, 230)
    if (cx, cy) in ((0, 0), (2, 0), (0, 2), (2, 2)):
        return c(226, 210, 150)
    return c(250, 238, 186)


@tile(105)
def led_lamp(x, y):
    # Modern LED headlamp: a slim cold-white light line over dark projector cells.
    if y % 4 == 1:
        return c(250, 252, 255)
    if y % 4 in (2, 3) and x % 4 in (1, 2):
        return c(170, 196, 235) if y % 4 == 2 else c(110, 130, 170)
    return c(22, 24, 30)


@tile(106)
def led_tail(x, y):
    # Modern tail light bar: a continuous bright red line over smoked lens.
    if y % 3 == 0:
        return c(255, 60, 52)
    return c(120, 16, 20) if x % 2 else c(96, 12, 16)


@tile(107)
def screen(x, y):
    # Touchscreen showing a map: dark background, grey roads, a blue route and a position arrow.
    road = (y in (4, 11)) or (x in (5, 12))
    route = (y == 11 and x <= 12) or (x == 12 and y <= 11)
    if (x, y) in ((4, 10), (5, 11), (4, 12), (3, 11)):
        return c(255, 255, 255)
    if route:
        return c(60, 150, 255)
    if road:
        return c(120, 128, 140)
    if (x + y * 3) % 11 == 0:
        return c(40, 70, 60)
    return c(18, 24, 34)


@tile(109)
def head_unit(x, y):
    # Radio / CD head unit: dark face, teal display, CD slot, silver knobs.
    if y in (5, 6) and 4 <= x <= 11:
        return c(40, 200, 180)
    if y == 9 and 3 <= x <= 12:
        return c(8, 8, 10)
    if (x, y) in ((1, 6), (14, 6), (1, 5), (14, 5)):
        return c(200, 202, 208)
    if y in (12, 13) and x % 3 == 1:
        return c(120, 124, 132)
    return c(30, 30, 34)


@tile(110)
def screen_dark(x, y):
    # A display that's switched on but empty (live content is drawn over it).
    return c(10, 14, 22)


@tile(112)
def vinyl(x, y):
    # 70s padded vinyl roof: dark, with faint stitched seams running front to back.
    if x in (0, 8):
        return c(26, 24, 22)
    if x in (1, 9) and y % 2 == 0:
        return c(70, 66, 60)
    return c(46, 43, 40)


@tile(113)
def radio_dial(x, y):
    # 70s AM/FM radio: brushed chrome face with a wide dial window and two big knobs.
    if 3 <= x <= 12 and 4 <= y <= 8:
        return c(233, 220, 176)
    if (x in (1, 14)) and y in (5, 6, 7):
        return c(232, 232, 236)
    if (x in (1, 14)) and y in (4, 8):
        return c(150, 152, 158)
    if y in (11, 12) and 4 <= x <= 11 and x % 2 == 0:
        return c(30, 30, 34)
    return c(196, 198, 204) if y % 2 else c(176, 178, 186)


@tile(114)
def amber_lit(x, y):
    # An indicator mid-flash: bright amber with a hot centre.
    if 5 <= x <= 10 and 5 <= y <= 10:
        return c(255, 236, 160)
    return c(255, 176, 40) if (x + y) % 4 else c(255, 200, 90)


@tile(115)
def floor_mat(x, y):
    # Rubber floor mat: raised ribs (lit top, face, groove) running across, with a smooth heel pad strip.
    if 6 <= x <= 9 and y % 8 in (2, 3, 4, 5):
        return c(40, 40, 44)
    r = y % 3
    if r == 0:
        return c(54, 54, 60)
    if r == 1:
        return c(36, 36, 40)
    return c(22, 22, 25)


def plate_style(bg, band, alt):
    def f(x, y):
        if y == 0:
            return band
        return bg if y % 8 else alt
    return f


TILES[116] = (plate_style(c(242, 200, 30), c(242, 200, 30), c(232, 190, 26)), None)    # yellow
TILES[117] = (plate_style(c(26, 26, 28), c(26, 26, 28), c(34, 34, 36)), None)         # black
TILES[118] = (plate_style(c(32, 72, 168), c(24, 56, 136), c(30, 66, 158)), None)       # blue
TILES[119] = (plate_style(c(236, 236, 230), c(46, 138, 58), c(226, 226, 220)), None)   # green


@tile(120)
def bus_seat(x, y):
    # Green vinyl bus bench: smooth, a stitched seam every 8 rows, a lit top edge.
    if y % 8 == 7:
        return c(44, 92, 58)
    if y % 8 == 0:
        return c(84, 146, 98)
    return c(66, 124, 80)


@tile(121)
def sign_board(x, y):
    # Yellow sign board (lettered in real text by the renderer), with a thin black edge band.
    if y in (0, 15):
        return c(30, 30, 30)
    return c(248, 202, 40)


@tile(122, top_line(c(240, 242, 246)))
def grille_vertical(x, y):
    # Chrome uprights over a dark opening, one bar every two pixels.
    return c(206, 210, 216) if x % 2 == 0 else c(22, 22, 26)


@tile(123, top_line(c(240, 242, 246)))
def grille_horizontal(x, y):
    # Chrome slats, one every two pixels.
    return c(200, 204, 212) if y % 2 == 0 else c(20, 20, 24)


@tile(124, top_line(c(240, 242, 246)))
def grille_eggcrate(x, y):
    # A chrome lattice of three-pixel squares.
    return c(196, 200, 208) if x % 3 == 0 or y % 3 == 0 else c(24, 24, 28)


@tile(125, top_line(c(255, 255, 255)))
def lamp_plain(x, y):
    # A clear headlamp lens with a faint fluting, for lamps of any shape.
    return c(236, 242, 248) if x % 3 else c(212, 224, 236)


@tile(126, top_line(c(238, 74, 66)))
def tail_plain(x, y):
    # A red lens, ribbed, for tail lamps of any shape.
    return c(204, 30, 30) if y % 3 else c(168, 20, 22)


@tile(127, top_line(c(56, 58, 62)))
def grille_dark(x, y):
    # Black honeycomb: the big modern grilles.
    return c(16, 16, 19) if (x + (y // 2) * 2) % 4 else c(48, 50, 56)


# ------------------------------------------------------------------ write
for code, (fn, top) in TILES.items():
    col, row = code & 15, code >> 4
    for y in range(16):
        for x in range(16):
            body = fn(x, y)
            atlas.putpixel((col * 16 + x, row * 16 + y), body)
            t = top(x, y) if top else None
            atlas.putpixel((col * 16 + x, (row + 8) * 16 + y), t if t is not None else body)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
atlas.save(OUT)
print("wrote", os.path.normpath(OUT), len(TILES), "tiles")

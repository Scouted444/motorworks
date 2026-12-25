"""Draws the block textures the way vanilla's are drawn: 16x16, a handful of shades per material, light and dark laid down in short
dashes and chips (never single-pixel speckle), lit from the top left, with shadows a little cooler than the lights."""
from PIL import Image, ImageDraw
import os, random
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/motorworks/textures/block')
IT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/motorworks/textures/item')
def hx(s): s = s.lstrip('#'); return tuple(int(s[i:i+2], 16) for i in range(0, len(s), 2)) + ((255,) if len(s) == 6 else ())
def new(c='#00000000', n=16, h=None): return Image.new('RGBA', (n, h or n), hx(c) if isinstance(c, str) else c)
def save(im, name, folder=None): im.save(os.path.join(folder or OUT, name + '.png'))
def rect(im, x0, y0, x1, y1, c): ImageDraw.Draw(im).rectangle([x0, y0, x1, y1], fill=hx(c))   # inclusive
def px(im, pts, c):
    for x, y in pts: im.putpixel((x % im.width, y % im.height), hx(c))
def tone(c, f):
    """A shade of c. Darker ones lean blue and lighter ones lean yellow, like vanilla's."""
    r, g, b = hx(c)[:3]; k = (1 - f) * min(1, (r + g + b) / 390)
    return '#%02x%02x%02x' % tuple(max(0, min(255, round(v))) for v in (r * f - 10 * k, g * f - 4 * k, b * f + 12 * k))

# ---------------------------------------------------------------- surfaces: 16x16 maps of shade steps, -3 (darkest) .. 3 (lightest)
def blank(): return [[0] * 16 for _ in range(16)]
def chips(seed, n, lens=(2, 5), hi=1, lo=-1, turn=False, deep=0.3, g=None):
    """Short dashes with their shadow underneath, spread evenly and wrapping round the edges: vanilla's stone."""
    R = random.Random(seed); g = g or blank(); spots = []
    for _ in range(n):
        best = max(((R.randrange(16), R.randrange(16)) for _ in range(14)),
                   key=lambda p: min([min(abs(p[0] - q[0]), 16 - abs(p[0] - q[0])) + 2.2 * min(abs(p[1] - q[1]), 16 - abs(p[1] - q[1])) for q in spots] or [99]))
        spots.append(best); x, y = best; L = R.randint(*lens); up = R.random() < 0.55
        def put(a, b, v): 
            if turn: a, b = b, a
            g[b % 16][a % 16] = v
        if up: [put(x + i, y, hi + (R.random() < deep and 0 < i < L - 1)) for i in range(L)]
        o = R.choice((0, 1)); [put(x + i + o, y + (1 if up else 0), lo - (R.random() < deep and i == 1)) for i in range(max(2, L - (1 if up else 0)))]
    return g
def sheen(seed, w=6, amount=1):
    """Broad diagonal bands with stepped, broken edges: vanilla's copper and coal blocks."""
    R = random.Random(seed); g = blank(); cut = [R.choice((0, 0, 1, 1, 2)) for _ in range(8)]
    for y in range(16):
        for x in range(16):
            k = (x + y + cut[y // 2]) % 16
            g[y][x] = amount if k < 3 else -amount if 8 <= k < 11 else 0
    return g
def streaks(seed, rows, turn=False):
    """Long level streaks: vanilla's iron block. rows: shade of each row."""
    R = random.Random(seed); g = blank()
    for i, v in enumerate(rows):
        a, L = R.randrange(16), R.randint(3, 6)
        for j in range(16):
            q = v + (1 if (j - a) % 16 < L else 0) if v <= 0 else v - (1 if (j - a) % 16 < L else 0)
            if turn: g[j][i] = q
            else: g[i][j] = q
    return g
def lay(g, c, step=0.075):
    im = new()
    for y in range(16):
        for x in range(16): im.putpixel((x, y), hx(tone(c, 1 + g[y][x] * step)))
    return im
def lip(g, top=2, bottom=-2, left=None, right=None):
    """A bevel. Parts cut from the sheet only want the level edges; whole blocks can have all four."""
    for i in range(16):
        if left is not None: g[i][0] = left
        if right is not None: g[i][15] = right
    for i in range(16):
        if top is not None: g[0][i] = top
        if bottom is not None: g[15][i] = bottom
    if left is not None and right is not None: g[0][15] = 0; g[15][0] = 0
    return g

# ---------------------------------------------------------------- roads
ROAD = '#3f4045'
def road(): return chips(11, 22, (2, 5), deep=0)
def asphalt(): return lay(road(), ROAD, 0.11)
WHITE, YEL = '#dcdcd3', '#dda92e'
def marking(k):
    im = asphalt(); g = road(); on = {}
    def P(x0, y0, x1, y1, c):
        for x in range(max(0, x0), min(15, x1) + 1):
            for y in range(max(0, y0), min(15, y1) + 1): on[x, y] = c
    if k == 'white_line': P(7, 0, 8, 15, WHITE)
    if k == 'white_dash': P(7, 4, 8, 11, WHITE)
    if k == 'yellow_line': P(7, 0, 8, 15, YEL)
    if k == 'yellow_dash': P(7, 4, 8, 11, YEL)
    if k == 'double_yellow': P(5, 0, 6, 15, YEL); P(9, 0, 10, 15, YEL)
    if k == 'edge_line': P(1, 0, 2, 15, WHITE)
    if k == 'corner': P(7, 0, 8, 8, WHITE); P(7, 7, 15, 8, WHITE)
    if k == 'junction': P(7, 0, 8, 15, WHITE); P(7, 7, 15, 8, WHITE)
    if k == 'crossing': [P(x, 0, x + 3, 15, WHITE) for x in (2, 10)]
    if k == 'stop_line': P(0, 6, 15, 10, WHITE)
    if k == 'arrow_ahead': P(7, 5, 8, 15, WHITE); [P(8 - i - 1, i + 1, 8 + i, i + 1, WHITE) for i in range(4)]
    if k in ('arrow_left', 'arrow_right'):
        P(7, 6, 8, 15, WHITE); P(5, 6, 8, 7, WHITE)
        for i in range(4): P(2 + i, 6 - i, 2 + i, 7 + i, WHITE)
        if k == 'arrow_right': on = {(15 - x, y): c for (x, y), c in on.items()}
    if k in ('keep_clear', 'cross'):
        c = YEL if k == 'keep_clear' else WHITE; r = range(16) if k == 'keep_clear' else range(2, 14)
        for i in r:
            for t in range(2): on[i, (i + t) % 16] = c; on[i, (15 - i + t) % 16] = c
    # the paint follows the stones under it, and has worn thin over the darkest
    for (x, y), c in on.items():
        v = g[y][x]; im.putpixel((x, y), hx(tone(c, 0.80 if v <= -2 else 0.89 if v == -1 else 1.05 if v > 0 else 1.0)))
    return im

def stripes(a, b, w=4):
    im = new(); 
    for x in range(16):
        for y in range(16):
            k = (x + y) % (2 * w); c = a if k < w else b; e = k % w
            im.putpixel((x, y), hx(tone(c, 1.09 if e == 0 else 0.90 if e == w - 1 else 1.0)))
    return im
def bars(a, b, w=4):
    im = new(); g = chips(5, 12, (2, 4), turn=True)
    for x in range(16):
        for y in range(16): c = a if x // w % 2 == 0 else b; im.putpixel((x, y), hx(tone(c, 1 + 0.05 * g[y][x] + (0.06 if y == 0 else -0.10 if y == 15 else 0))))
    return im

# ---------------------------------------------------------------- signs: 16 pixels like everything else, drawn by hand
def mask(s):
    W = dict(oct=[8, 10, 12, 14] + [16] * 8 + [14, 12, 10, 8], round=[6, 10, 12, 14, 14] + [16] * 6 + [14, 14, 12, 10, 6], square=[16] * 16,
             diamond=[2, 4, 6, 8, 10, 12, 14, 16, 16, 14, 12, 10, 8, 6, 4, 2], tri=[0, 16, 16, 14, 14, 12, 12, 10, 10, 8, 8, 6, 6, 4, 4, 2])[s]
    return {(x, y) for y in range(16) for x in range(8 - W[y] // 2, 8 + W[y] // 2)}
def inset(m, n=1):
    for _ in range(n): m = {(x, y) for x, y in m if all(q in m for q in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)))}
    return m
SR, SW, SB, SY, SK = '#b3312c', '#e4e4dc', '#34509c', '#e0a92c', '#25252b'
DIG = {'3': '1110 0001 0110 0001 0001 1110', '5': '1111 1000 1110 0001 0001 1110', '7': '1111 0001 0010 0010 0100 0100', '9': '0110 1001 1001 0111 0001 0110', '0': '0110 1001 1001 1001 1001 0110'}
ART = dict(
    stop=(1, 5, SW, ['11 111 111 111', '10  1  1 1 1 1', '11  1  1 1 111', ' 1  1  1 1 1  ', '11  1  111 1  ']),
    no_entry=(3, 6, SW, ['1111111111'] * 4),
    one_way=(4, 2, SW, ['   11   ', '  1111  ', ' 111111 ', '11111111', '   11   ', '   11   ', '   11   ', '   11   ', '   11   ', '   11   ', '   11   ']),
    parking=(5, 3, SW, ['11111 ', '111111', '11  11', '11  11', '111111', '11111 ', '11    ', '11    ', '11    ', '11    ']),
    roundabout=(3, 3, SW, ['  1111  1 ', ' 111111 1 ', '11    1111', '11   1111 ', '          ', '1111    11', ' 11     11', '1111   11 ', '1 111111  ', '   1111   ']),
    crossing=(5, 3, SK, ['  11  ', '  11  ', ' 111  ', '11111 ', '1 11 1', '  11  ', ' 1111 ', ' 1  1 ', '11  11']),
    bend_left=(3, 4, SK, ['  1      ', ' 11      ', '11111111 ', '11111111 ', ' 11   11 ', '  1   11 ', '      11 ', '      11 ']),
    bump=(3, 6, SK, ['   1111   ', '  111111  ', ' 11111111 ', '1111111111']),
    fuel=(3, 3, SW, ['111111 1  ', '1    1 11 ', '1    1  11', '111111   1', '1111111  1', '111111 1 1', '111111 1 1', '111111 1 1', '111111 111', '11111111  '][:9] + ['11111111  ']))
SIGNS = ['stop', 'yield', 'limit_30', 'limit_50', 'limit_70', 'limit_90', 'no_entry', 'one_way', 'parking', 'no_parking', 'roundabout', 'crossing',
         'bend_left', 'bend_right', 'bump', 'fuel']
SHAPE = dict(stop='oct', yield_='tri', no_entry='round', limit_30='round', limit_50='round', limit_70='round', limit_90='round', no_parking='round', roundabout='round',
             one_way='square', parking='square', fuel='square', crossing='diamond', bend_left='diamond', bend_right='diamond', bump='diamond')
def sign(name):
    s = SHAPE.get(name, SHAPE.get(name + '_')); m = mask(s); C = {}
    def fill(q, c): C.update({p: c for p in q})
    rim, face, wide = {'stop': (SR, SR, 1), 'yield': (SR, SW, 2), 'no_entry': (SR, SR, 1), 'no_parking': (SR, SB, 2)}.get(name, (SR, SW, 2) if name[:5] == 'limit' else (SK, SY, 1) if s == 'diamond' else (SW, SB, 1))
    fill(m, rim); fill(inset(m, wide), face)
    if name[:5] == 'limit':
        for ch, x in zip(name[-2:], (3, 9)): fill([(x + i, 5 + j) for j, r in enumerate(DIG[ch].split()) for i, b in enumerate(r) if b == '1'], SK)
    if name == 'no_parking': fill([(i + t, i) for i in range(2, 14) for t in (0, 1) if (i + t, i) in m], SR)
    art = ART.get('bend_left' if name == 'bend_right' else name)
    if art:
        x, y, c, rows = art; pts = [(x + i, y + j) for j, r in enumerate(rows) for i, b in enumerate(r) if b == '1']
        fill([(15 - a, b) for a, b in pts] if name == 'bend_right' else pts, c)
    g = sheen(3); im = new()
    for (x, y), c in C.items():
        lit = (x, y - 1) not in m or (x - 1, y) not in m and y < 8; dim = (x, y + 1) not in m or (x + 1, y) not in m and y >= 8
        im.putpixel((x, y), hx(tone(c, (1.12 if lit else 0.80 if dim else 1.0) + (0.045 * g[y][x] if c != SK else 0))))
    return im
def sign_back(s):
    m = mask(s); g = streaks(9, [0, 0, -1, 0, 1, 0, 0, -1, 0, 0, 1, 0, -1, 0, 0, 0]); im = new()
    for x, y in m: im.putpixel((x, y), hx(tone('#8b9096', (1.14 if (x, y - 1) not in m else 0.78 if (x, y + 1) not in m else 1) + 0.05 * g[y][x])))
    return im

def frames(ims, name, times):
    w = ims[0].width; im = Image.new('RGBA', (w, w * len(ims)))
    for i, f in enumerate(ims): im.paste(f, (0, i * w))
    save(im, name); open(os.path.join(OUT, name + '.png.mcmeta'), 'w').write('{"animation":{"frames":[%s]}}' % ','.join('{"index":%d,"time":%d}' % (i, t) for i, t in enumerate(times)))

def lens(c, lit):
    """Four pixels across, repeated over the sheet, so a lamp is as coarse as the block it sits in."""
    im = new(); M4 = ['1221', '2432', '2321', '1211'] if lit else ['1111', '1210', '1110', '1000']
    T4 = {'1': 0.86, '2': 1.05, '3': 1.3, '4': 1.55} if lit else {'0': 0.24, '1': 0.32, '2': 0.52}
    for y in range(16):
        for x in range(16):
            r, g, b = hx(c)[:3]; f = T4[M4[y % 4][x % 4]]; w = max(0, f - 1) * 150
            im.putpixel((x, y), tuple(min(255, int(v * min(f, 1.1) + w)) for v in (r, g, b)) + (255,))
    return im
def glow(edge, mid, hot):
    im = new(mid); g = chips(8, 12, (3, 6), deep=0)
    for y in range(16):
        for x in range(16):
            if g[y][x] > 0: im.putpixel((x, y), hx(hot))
            if g[y][x] < 0: im.putpixel((x, y), hx(edge))
    return im
def drawing(im, x, y, rows, pal):
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch in pal: im.putpixel((x + i, y + j), hx(pal[ch]))
    return im

IRON = [0, 1, 0, -1, 0, 0, 1, 0, -1, 0, 0, 1, 0, 0, -1, 0]
def make():
    os.makedirs(OUT, exist_ok=True)
    save(asphalt(), 'asphalt')
    for m in MARKS[1:]: save(marking(m), 'asphalt_' + m)
    # paving: four slabs, each lit along its top and left and worn differently
    g = chips(21, 20, (2, 4), deep=0.1); base = [[(0, 0.5), (-0.5, 0)][y // 8][x // 8] for y in range(16) for x in range(16)]
    for y in range(16):
        for x in range(16):
            a, b = x % 8, y % 8; v = g[y][x] + base[y * 16 + x]
            if b == 0 or a == 0: v = 2 if (a, b) != (7, 0) and (a, b) != (0, 7) else 0
            if b == 7 or a == 7: v = -3.4 if (a, b) not in ((7, 0), (0, 7)) else -2
            g[y][x] = v
    save(lay(g, '#9c9c99', 0.07), 'paving')
    save(lay(lip(chips(22, 16, (3, 6), deep=0.1), 2, -2), '#b4b4ae', 0.06), 'kerbstone')
    # manhole and drain, set in asphalt
    im = asphalt(); m = mask('round'); m = inset(m, 1); inner = inset(m, 1); I = '#74777c'
    for x, y in m:
        lit = (x - 1, y) not in m or (x, y - 1) not in m; im.putpixel((x, y), hx(tone(I, 0.42 if (x, y) not in inner else 1)))
    core = inset(inner, 1)
    for x, y in inner: im.putpixel((x, y), hx(tone(I, 1.22 if (x, y) not in core and (x + y) < 15 else 0.80 if (x, y) not in core else 1.0)))
    for x, y in core:
        a, b = (x - 3) % 3, (y - 3) % 3
        im.putpixel((x, y), hx(tone(I, 0.62 if a == 2 or b == 2 else 1.16 if (a, b) == (0, 0) else 0.92 if (a, b) == (1, 1) else 1.04)))
    save(im, 'manhole')
    im = asphalt(); rect(im, 1, 2, 14, 13, tone(I, 0.42)); rect(im, 1, 2, 14, 12, tone(I, 0.80)); rect(im, 1, 2, 14, 2, tone(I, 1.24)); rect(im, 1, 2, 1, 11, tone(I, 1.14)); rect(im, 2, 3, 13, 11, tone(I, 0.98))
    for x in range(3, 13, 2): rect(im, x, 4, x, 10, '#141418'); px(im, [(x + 1, 4), (x + 1, 5), (x + 1, 8)], tone(I, 1.14)); px(im, [(x + 1, 10)], tone(I, 0.8))
    save(im, 'storm_drain')
    # materials the parts are cut from
    metal = lambda seed: lip(streaks(seed, IRON)); paint = lambda seed: lip(sheen(seed)); soft = lambda seed: lip(chips(seed, 15, (2, 4), deep=0.1), 1.6, -1.6)
    for k, c, g, st in (('steel', '#92979d', metal(1), .07), ('steel_dark', '#565a60', metal(2), .085), ('white_metal', '#d6d8d8', metal(3), .045), ('pole', '#71767d', streaks(4, IRON, True), .09),
                        ('orange', '#dc6420', paint(5), .07), ('cone_white', '#e2e1d8', paint(6), .045), ('yellow', '#dfa827', paint(7), .065), ('drum_blue', '#39599f', paint(8), .085),
                        ('chest_red', '#a82f2b', paint(9), .085), ('teal', '#2f9c90', paint(10), .08),
                        ('rubber', '#2b2b30', soft(12), .12), ('black_metal', '#2c2d33', soft(13), .12), ('dark_plastic', '#232429', soft(14), .12), ('concrete', '#aeada5', soft(15), .055), ('cd_player_case', '#33343b', soft(16), .11)):
        save(lay(g, c, st), k)
    save(lay(chips(17, 19, (3, 6), deep=0.1), '#a5a49d', 0.05), 'barrier_grey')
    # tyres
    g = blank()
    for y in range(16):
        for x in range(16): k = (x + (y // 2 % 2) * 2) % 4; g[y][x] = (-3 if y % 4 == 3 else 1.5 if y % 4 == 0 else 0) if k < 3 else -3
    save(lay(g, '#303036', 0.13), 'tyre_tread')
    im = lay(chips(18, 14, (2, 4), deep=0), '#2d2d33', 0.10); m = inset(mask('round'), 2); e = m - inset(m, 1)
    for x, y in e: im.putpixel((x, y), hx('#45454d' if x + y < 15 else '#1d1d22'))
    save(im, 'tyre_side')
    save(stripes('#e2e1d8', '#d65c1e'), 'barricade'); hz = stripes('#dfa827', '#2c2c32'); save(hz, 'hazard'); save(hz.transpose(Image.ROTATE_90), 'hazard_flat')
    save(bars('#d9a226', '#2c2c32'), 'bump_stripes'); save(bars('#b3312c', '#e2e1d8'), 'gate_stripes')
    frames([lens('#f0a010', True), lens('#f0a010', False)], 'amber_flash', [12, 12])
    save(glow('#e4931c', '#f0a324', '#fbb940'), 'reflector'); save(glow('#f6dca0', '#fff2cc', '#fffdf2'), 'lamp_on'); save(lay(chips(8, 12, (3, 6), deep=0), '#bfc0b6', 0.06), 'lamp_off')
    for n, c in (('red', '#e02a20'), ('amber', '#f0a010'), ('green', '#20c050')): save(lens(c, True), 'signal_' + n); save(lens(c, False), 'signal_' + n + '_off')
    for s in SIGNS: save(sign(s), 'sign_' + s)
    for s in ('oct', 'tri', 'round', 'diamond', 'square'): save(sign_back(s), 'sign_back_' + s)
    # garage: checkered tiles with a bevel each
    im = new(); g = chips(31, 18, (2, 4), deep=0)
    for y in range(16):
        for x in range(16):
            a, b = x % 8, y % 8; light = (x // 8 + y // 8) % 2 == 0; v = g[y][x] * 0.7
            if b == 0 or a == 0: v = 1.8
            if b == 7 or a == 7: v = -2.4
            if (a, b) in ((7, 0), (0, 7)): v = 0
            im.putpixel((x, y), hx(tone('#cfcfca' if light else '#46484f', 1 + v * (0.05 if light else 0.10))))
    save(im, 'garage_floor')
    g = blank()
    for j in range(4):                                                          # short raised bars, turned alternately, each with its shadow; no edge, so floors run on
        for i in range(4):
            up = (i + j) % 2
            for k in range(3):
                x, y = i * 4 + (2 - k if up else k), j * 4 + k + 1
                g[y % 16][x] = 3 if k == 0 or not up else 2.4
                if g[(y + 1) % 16][x] <= 0: g[(y + 1) % 16][x] = -2.2
    save(lay(g, '#84888e', 0.085), 'diamond_plate')
    # corrugated sheet: ribs with a broken shine, and the lap of the next sheet with its bolts
    g = blank(); R = random.Random(33); shine = [R.randrange(3) for _ in range(4)]
    for x in range(16):
        for y in range(16):
            k = x % 4; g[y][x] = (1.6, 0.4, -0.6, -2)[k] + (0.8 if k == 0 and (y + shine[x // 4] * 5) % 13 < 5 else 0) + (-0.6 if k == 2 and (y + shine[x // 4] * 4) % 11 < 4 else 0)
            if y == 13: g[y][x] -= 1.6
            if y == 14: g[y][x] += 0.7
    for x in (1, 9): g[15][x] = -3; g[14][x] = 3
    save(lay(g, '#979ca1', 0.085), 'corrugated_metal')
    # garage door: two pressed panels a block
    def door():
        g = streaks(34, [0, 0, 1, 0, 0, -1, 0, 0] * 2)
        for y in range(16):
            for x in range(16):
                b = y % 8
                if b == 0: g[y][x] = 1.8
                if b == 7: g[y][x] = -4
                if b == 6: g[y][x] = -1.6
        for y0 in (0, 8):                                                       # the pressing: a shallow recessed frame
            for x in range(2, 14): g[y0 + 2][x] = -1.6; g[y0 + 4][x] = 1.6
            g[y0 + 3][2] = -1.6; g[y0 + 3][13] = 1.6
        return lay(g, '#d2d4d3', 0.05)
    save(door(), 'garage_door'); im = door()
    for x in (2, 9): rect(im, x - 1, 9, x + 4, 13, '#8a8e90'); rect(im, x - 1, 9, x + 4, 9, '#6c7074'); rect(im, x, 10, x + 3, 12, '#3f5a6b'); px(im, [(x, 10), (x + 1, 10), (x, 11)], '#86a8b8'); px(im, [(x + 3, 12), (x + 2, 12)], '#2f4553')
    save(im, 'garage_door_window')
    # tool chest: four drawers with bar handles
    im = lay(paint(9), '#a82f2b', .085); r = '#a82f2b'
    for y, h in ((1, 3), (4, 3), (7, 3), (10, 5)):
        rect(im, 1, y, 14, y + h - 1, r); rect(im, 1, y, 14, y, tone(r, 1.2)); rect(im, 1, y, 1, y + h - 2, tone(r, 1.12)); rect(im, 1, y + h - 1, 14, y + h - 1, tone(r, 0.62)); px(im, [(14, y + i) for i in range(1, h - 1)], tone(r, 0.8))
        rect(im, 4, y + 1, 11, y + 1, '#c9ccce'); px(im, [(4, y + 1), (5, y + 1), (8, y + 1)], '#eceeee'); px(im, [(11, y + 1)], '#8b8f93')
    px(im, [(3, 13), (4, 13), (10, 12), (11, 12), (12, 12)], tone(r, 0.9)); save(im, 'tool_chest_front')
    g = soft(19); lip(g, 1.5, -1.5, 1.5, -1.5); save(lay(g, '#303137', .12), 'rubber_mat')
    # drum: the label is cut from the middle, four pixels by six
    im = lay(paint(8), '#39599f', .085); drawing(im, 6, 5, [' o  ', ' oo ', 'oyo ', 'oyoo', 'oood', ' dd '], dict(o='#e09a24', y='#ffd468', d='#b06a18')); save(im, 'drum_label')
    im = lay(sheen(20), '#4366ad', .07); drawing(im, 3, 4, ['kkk', 'kkd', 'kdd'], dict(k='#33343b', d='#1f2025')); drawing(im, 10, 9, ['ll', 'ld'], dict(l='#b4b8bc', d='#74787e')); save(im, 'drum_top')
    # charger: the panel is eight pixels by nine
    im = new('#d6d8d8'); rect(im, 0, 0, 7, 5, '#8a8e90'); rect(im, 1, 1, 6, 4, '#1c2b31'); drawing(im, 1, 1, ['ccccc ', 'ctt cc', 'ctt cc', 'ccccc '], dict(t='#2f9c90', c='#7fd8c8')); drawing(im, 2, 6, ['  y ', ' yyo', ' y  '], dict(y='#e8b83a', o='#b8801c')); save(im, 'charger_screen')
    # boombox CD player: front is fifteen by ten, lid eight by five
    for n, c, e in (('off', '#26433f', '#1c302e'), ('on', '#5ce8cf', '#2fb8a2')):
        im = lay(soft(16), '#33343b', .11); rect(im, 0, 0, 14, 0, '#4b4c55'); rect(im, 0, 9, 14, 9, '#1e1f24')
        for x in (0, 10): drawing(im, x, 3, [' lll ', 'lkkkd', 'lkwkd', 'lkkkd', ' ddd '], dict(l='#7d818a', d='#4a4d55', k='#17181c', w='#8b8f98'))
        rect(im, 5, 2, 9, 3, '#17181c'); rect(im, 6, 2, 8, 3, c); px(im, [(8, 3), (7, 3)], e); px(im, [(5, 6), (7, 6), (9, 6)], '#b4b8bc'); px(im, [(6, 6), (8, 6)], '#6c7076'); rect(im, 6, 8, 8, 8, '#1e1f24'); save(im, 'cd_player_front_' + n)
    im = lay(soft(16), '#33343b', .11); drawing(im, 0, 0, ['  bbbb  ', ' bwllcb ', ' bllkcb ', ' bcccdb ', '  bbbb  '], dict(b='#3a6072', w='#e8f4f6', l='#9cc4d0', c='#78a4b4', d='#5b8698', k='#25252b')); save(im, 'cd_player_lid')
    items()

MARKS = ['plain', 'white_line', 'white_dash', 'yellow_line', 'yellow_dash', 'double_yellow', 'edge_line', 'corner', 'junction',
         'crossing', 'stop_line', 'arrow_ahead', 'arrow_left', 'arrow_right', 'keep_clear', 'cross']

def items():
    from PIL import Image
    # road paint roller: handle, frame, white roller with a yellow stripe
    im = new(); d = ImageDraw.Draw(im); rect(im, 2, 2, 11, 5, '#ecebe6'); rect(im, 2, 5, 11, 5, '#c9c8c2'); rect(im, 2, 2, 4, 5, '#e2b53a'); rect(im, 2, 5, 4, 5, '#c0952a'); rect(im, 12, 3, 13, 3, '#8f959d'); rect(im, 13, 4, 13, 7, '#8f959d'); rect(im, 7, 8, 13, 8, '#8f959d'); rect(im, 7, 9, 7, 9, '#6f757d'); rect(im, 6, 10, 8, 14, '#c4281e'); rect(im, 6, 10, 6, 14, '#dc4a3c'); rect(im, 8, 10, 8, 14, '#94201a'); save(im, 'road_paint_roller', IT)
    # repair kit: a small red case with a wrench on it
    im = new(); rect(im, 1, 5, 14, 13, '#b8262a'); rect(im, 1, 5, 14, 5, '#d8484a'); rect(im, 1, 13, 14, 13, '#7e1a1d'); rect(im, 5, 2, 10, 2, '#53585f'); rect(im, 5, 3, 5, 4, '#53585f'); rect(im, 10, 3, 10, 4, '#53585f'); rect(im, 1, 8, 14, 8, '#8c1e21'); rect(im, 3, 7, 4, 9, '#d5d8dc'); rect(im, 11, 7, 12, 9, '#d5d8dc')
    px(im, [(6, 11), (7, 10), (8, 9), (9, 8)], '#eef0f2'); px(im, [(5, 11), (6, 12), (9, 7), (10, 8)], '#cfd3d8'); save(im, 'repair_kit', IT)

if __name__ == '__main__': make()

"""Draws the block textures: flat, clean 16x16 (signs 32x32), a few shades each, no noise."""
from PIL import Image, ImageDraw
import os
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/motorworks/textures/block')
IT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/motorworks/textures/item')
def hx(s): s = s.lstrip('#'); return tuple(int(s[i:i+2], 16) for i in range(0, len(s), 2)) + ((255,) if len(s) == 6 else ())
def new(c='#00000000', n=16, h=None): return Image.new('RGBA', (n, h or n), hx(c) if isinstance(c, str) else c)
def save(im, name, folder=None): im.save(os.path.join(folder or OUT, name + '.png'))
def rect(im, x0, y0, x1, y1, c): ImageDraw.Draw(im).rectangle([x0, y0, x1, y1], fill=hx(c))   # inclusive
def px(im, pts, c):
    for x, y in pts: im.putpixel((x % im.width, y % im.height), hx(c))
def shade(c, f): r, g, b = hx(c)[:3]; return '#%02x%02x%02x' % tuple(max(0, min(255, int(v * f))) for v in (r, g, b))

# ---------------------------------------------------------------- roads
def asphalt():
    im = new('#3a3b40')
    # a few flat stones showing in the tar, in small groups like vanilla's own stone textures
    px(im, [(1,2),(2,2),(9,1),(5,6),(13,5),(14,5),(3,11),(8,9),(9,9),(12,13),(6,14)], '#414248')
    px(im, [(6,2),(11,3),(2,7),(10,6),(15,9),(5,10),(13,10),(1,14),(9,13),(8,4)], '#35363b')
    return im
WHITE, YEL = '#dfe0dc', '#e2b53a'
def paint(im, x0, y0, x1, y1, c, worn=True):
    rect(im, x0, y0, x1, y1, c)
    w = shade(c, 0.9)
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            if (x * 7 + y * 13) % 19 == 0: im.putpixel((x, y), hx(w))
    return im
MARKS = ['plain', 'white_line', 'white_dash', 'yellow_line', 'yellow_dash', 'double_yellow', 'edge_line', 'corner', 'junction',
         'crossing', 'stop_line', 'arrow_ahead', 'arrow_left', 'arrow_right', 'keep_clear', 'cross']
def marking(k):
    im = asphalt(); P = lambda *a: paint(im, *a)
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
        if k == 'arrow_right': im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if k == 'keep_clear':
        for i in range(16):
            for t in range(2): im.putpixel((i, (i + t) % 16), hx(YEL)); im.putpixel((i, (15 - i + t) % 16), hx(YEL))
    if k == 'cross': 
        for i in range(2, 14):
            for t in range(2): im.putpixel((i, min(15, i + t)), hx(WHITE)); im.putpixel((i, min(15, 15 - i + t)), hx(WHITE))
    return im

def ribs(base, n=4, hi=1.12, lo=0.82, vertical=True):
    im = new(base)
    for i in range(16):
        k = i % n; c = shade(base, hi) if k == 0 else shade(base, lo) if k == n - 1 else base
        rect(im, *((i, 0, i, 15) if vertical else (0, i, 15, i)), c)
    return im
def plate(base, bevel=True):
    im = new(base); rect(im, 0, 0, 15, 0, shade(base, 1.12)); rect(im, 0, 15, 15, 15, shade(base, 0.82)); return im
def stripes(a, b, w=4, slope=1):
    im = new(a)
    for x in range(16):
        for y in range(16):
            if ((x + slope * y) // w) % 2: im.putpixel((x, y), hx(b))
    return im

def glyph(d, s, x, y, c, k=1):
    F = {'0':'01110 10001 10001 10001 10001 10001 01110','1':'00100 01100 00100 00100 00100 00100 01110','3':'11110 00001 00001 01110 00001 00001 11110',
         '5':'11111 10000 11110 00001 00001 10001 01110','7':'11111 00001 00010 00100 00100 01000 01000','9':'01110 10001 10001 01111 00001 00001 01110',
         'S':'01111 10000 10000 01110 00001 00001 11110','T':'11111 00100 00100 00100 00100 00100 00100','O':'01110 10001 10001 10001 10001 10001 01110',
         'P':'11110 10001 10001 11110 10000 10000 10000','E':'11111 10000 10000 11110 10000 10000 11111','N':'10001 11001 10101 10011 10001 10001 10001'}
    for ch in s:
        for j, row in enumerate(F[ch].split()):
            for i, b in enumerate(row):
                if b == '1': d.rectangle([x + i * k, y + j * k, x + i * k + k - 1, y + j * k + k - 1], fill=hx(c))
        x += 6 * k

SIGNS = ['stop', 'yield', 'limit_30', 'limit_50', 'limit_70', 'limit_90', 'no_entry', 'one_way', 'parking', 'no_parking', 'roundabout', 'crossing',
         'bend_left', 'bend_right', 'bump', 'fuel']
SHAPE = dict(stop='oct', yield_='tri', no_entry='round', limit_30='round', limit_50='round', limit_70='round', limit_90='round', no_parking='round', roundabout='round',
             one_way='square', parking='square', fuel='square', crossing='diamond', bend_left='diamond', bend_right='diamond', bump='diamond')
def shape_pts(s, i=0):
    a, b = i, 31 - i; m = 15.5
    if s == 'oct': k = 9 + i * 0.4; return [(k, a), (31 - k, a), (b, k), (b, 31 - k), (31 - k, b), (k, b), (a, 31 - k), (a, k)]
    if s == 'tri': return [(a + i * 0.9, a + 1), (b - i * 0.9, a + 1), (m + 0.5, b - 1 - i * 1.0), (m - 0.5, b - 1 - i * 1.0)]
    if s == 'round': import math; r = 15.5 - i; return [(m + r * math.cos(math.pi * (t + .5) / 8), m + r * math.sin(math.pi * (t + .5) / 8)) for t in range(16)]
    if s == 'diamond': return [(m, a), (b, m), (m, b), (a, m)]
    return [(a, a), (b, a), (b, b), (a, b)]
def sign(name):
    s = SHAPE.get(name, SHAPE.get(name + '_')); im = new(n=32); d = ImageDraw.Draw(im)
    poly = lambda i, c: d.polygon(shape_pts(s, i), fill=hx(c))
    if name == 'stop': poly(0, '#e8e8e4'); poly(1.6, '#c0282c'); 
    if name == 'stop':
        for ch, x in zip('STOP', (4, 10, 16, 22)): glyph(d, ch, x + 0, 12, '#f0f0ec')
    if name == 'yield': poly(0, '#c0282c'); poly(4, '#f0f0ec')
    if name.startswith('limit'): poly(0, '#c0282c'); poly(3.6, '#f0f0ec'); [glyph(d, c, x, 9, '#1c1d20', 2) for c, x in zip(name[-2:], (5, 17))]
    if name == 'no_entry': poly(0, '#e8e8e4'); poly(1.3, '#c0282c'); d.rectangle([6, 13, 25, 18], fill=hx('#f0f0ec'))
    if name == 'one_way': poly(0, '#e8e8e4'); poly(1.5, '#2456a8'); d.rectangle([14, 13, 17, 26], fill=hx('#f0f0ec')); d.polygon([(15.5, 4), (24, 14), (7, 14)], fill=hx('#f0f0ec'))
    if name == 'parking': poly(0, '#e8e8e4'); poly(1.5, '#2456a8'); glyph(d, 'P', 8, 5, '#f0f0ec', 3)
    if name == 'no_parking':
        poly(0, '#c0282c'); poly(3.6, '#2456a8'); [d.line([(5 + t, 6), (25 + t, 26)], fill=hx('#c0282c'), width=2) for t in (0, 1)]
    if name == 'roundabout':
        poly(0, '#e8e8e4'); poly(1.3, '#2456a8'); import math
        for k in range(3):
            t = math.radians(120 * k - 90); c = lambda r, o: (15.5 + r * math.cos(t + o), 15.5 + r * math.sin(t + o))
            d.line([c(8, o * 0.2) for o in range(0, 7)], fill=hx('#f0f0ec'), width=3); d.polygon([c(4.2, 1.25), c(12, 1.25), c(8, 1.9)], fill=hx('#f0f0ec'))
    if s == 'diamond': poly(0, '#1c1d20'); poly(1.6, '#e8b830')
    K = hx('#1c1d20')
    if name == 'crossing':
        d.rectangle([14, 6, 17, 9], fill=K); d.rectangle([13, 10, 17, 16], fill=K); d.line([(14, 16), (11, 23)], fill=K, width=2); d.line([(16, 16), (20, 23)], fill=K, width=2)
        d.line([(13, 11), (10, 15)], fill=K, width=2); d.line([(17, 11), (21, 14)], fill=K, width=2)
    if name in ('bend_left', 'bend_right'):
        d.rectangle([16, 14, 19, 24], fill=K); d.rectangle([11, 12, 19, 15], fill=K); d.polygon([(11, 8), (11, 19), (6, 13.5)], fill=K)
        if name == 'bend_right': im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if name == 'bump': d.rectangle([7, 18, 24, 19], fill=K); d.polygon([(10, 18), (13, 14), (18, 14), (21, 18)], fill=K)
    if name == 'fuel':
        poly(0, '#e8e8e4'); poly(1.5, '#2456a8'); W = hx('#f0f0ec'); d.rectangle([8, 6, 18, 25], fill=W); d.rectangle([10, 8, 16, 13], fill=hx('#2456a8'))
        d.line([(19, 15), (22, 15), (22, 23), (25, 23), (25, 12), (22, 8)], fill=W, width=2)
    return im
def sign_back(s):
    im = new(n=32); d = ImageDraw.Draw(im); d.polygon(shape_pts(s), fill=hx('#7d8288')); d.polygon(shape_pts(s, 1.5), fill=hx('#8d9298')); return im

def frames(ims, name, times):
    w = ims[0].width; im = Image.new('RGBA', (w, w * len(ims)))
    for i, f in enumerate(ims): im.paste(f, (0, i * w))
    save(im, name); open(os.path.join(OUT, name + '.png.mcmeta'), 'w').write('{"animation":{"frames":[%s]}}' % ','.join('{"index":%d,"time":%d}' % (i, t) for i, t in enumerate(times)))

def lens(c, lit):
    im = new(shade(c, 1.0 if lit else 0.32)); 
    if lit: rect(im, 5, 5, 10, 10, shade(c, 1.35)); rect(im, 6, 6, 9, 9, '#fffbe8' if c != '#e02a20' else '#ff9a80')
    else: rect(im, 5, 5, 8, 6, shade(c, 0.5))
    return im

def make():
    os.makedirs(OUT, exist_ok=True)
    save(asphalt(), 'asphalt')
    for m in MARKS[1:]: save(marking(m), 'asphalt_' + m)
    # paving: four slabs with fine joints
    im = new('#9a9b98'); rect(im, 0, 0, 15, 0, '#7f807d'); rect(im, 0, 8, 15, 8, '#7f807d'); rect(im, 0, 0, 0, 15, '#7f807d'); rect(im, 8, 0, 8, 15, '#7f807d')
    for x, y in ((1, 1), (9, 1), (1, 9), (9, 9)): rect(im, x, y, x + 6, y, '#a8a9a6'); rect(im, x, y, x, y + 6, '#a8a9a6')
    rect(im, 9, 9, 15, 15, '#959692'); rect(im, 9, 9, 15, 9, '#a3a4a0'); rect(im, 9, 9, 9, 15, '#a3a4a0'); save(im, 'paving')
    im = new('#b9bab5'); rect(im, 0, 0, 15, 1, '#c8c9c4'); rect(im, 0, 0, 0, 15, '#a3a49f'); save(im, 'kerbstone')
    # manhole and drain, set in asphalt
    im = asphalt(); d = ImageDraw.Draw(im); d.polygon([(4, 1), (11, 1), (14, 4), (14, 11), (11, 14), (4, 14), (1, 11), (1, 4)], fill=hx('#23242a')); d.polygon([(5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5)], fill=hx('#5c5f66'))
    for x in range(3, 13, 3):
        for y in range(3, 13, 3): rect(im, x, y, x + 1, y + 1, '#70747c')
    px(im, [(7, 3), (8, 3), (7, 12), (8, 12)], '#23242a'); save(im, 'manhole')
    im = asphalt(); rect(im, 1, 3, 14, 12, '#5c5f66'); rect(im, 1, 3, 14, 3, '#70747c'); [rect(im, x, 5, x, 10, '#17181c') for x in range(3, 14, 2)]; save(im, 'storm_drain')
    # solids
    solid = dict(rubber='#26272b', orange='#e8671c', cone_white='#ecebe6', steel='#8f959d', steel_dark='#53585f', pole='#6f757d', black_metal='#24262b', concrete='#b4b3ac',
                 yellow='#e8b41e', drum_blue='#2f62a8', chest_red='#b8262a', white_metal='#dcdee0', teal='#28b8a6', dark_plastic='#1d1f24')
    for k, c in solid.items(): save(plate(c), k)
    save(new('#a9a8a2'), 'barrier_grey')
    im = new('#2c2d31'); 
    for y in range(0, 16, 4): rect(im, 0, y, 15, y, '#37383d'); rect(im, 0, y + 3, 15, y + 3, '#1c1d20'); px(im, [(x, y + 1) for x in range((y // 4 % 2) * 2, 16, 4)], '#1c1d20')
    save(im, 'tyre_tread')
    im = new('#2c2d31'); d = ImageDraw.Draw(im); d.polygon([(5, 1), (10, 1), (14, 5), (14, 10), (10, 14), (5, 14), (1, 10), (1, 5)], outline=hx('#3b3c42')); save(im, 'tyre_side')
    save(stripes('#ecebe6', '#e8671c', 4), 'barricade'); save(stripes('#e8b41e', '#26272b', 4), 'hazard')
    im = stripes('#e8b41e', '#26272b', 4); save(im.transpose(Image.ROTATE_90), 'hazard_flat')
    im = new('#26272b'); [rect(im, x, 0, x + 3, 15, '#e0ad1e') for x in (0, 8)]; save(im, 'bump_stripes')
    im = new('#c4281e'); [rect(im, x, 0, x + 3, 15, '#ecebe6') for x in (0, 8)]; save(im, 'gate_stripes')
    # flashing amber lamp (its own little animation), and reflectors
    frames([lens('#f0a010', True), lens('#f0a010', False)], 'amber_flash', [12, 12])
    im = new('#f0a010'); rect(im, 0, 0, 15, 1, '#ffd060'); save(im, 'reflector')
    im = new('#e8e6da'); rect(im, 0, 0, 15, 15, '#fff6d8'); rect(im, 1, 1, 14, 14, '#fffdf0'); save(im, 'lamp_on')
    im = new('#b8bab4'); rect(im, 1, 1, 14, 14, '#cfd1cb'); save(im, 'lamp_off')
    for n, c in (('red', '#e02a20'), ('amber', '#f0a010'), ('green', '#20c050')): save(lens(c, True), 'signal_' + n); save(lens(c, False), 'signal_' + n + '_off')
    for s in SIGNS: save(sign(s), 'sign_' + s)
    for s in ('oct', 'tri', 'round', 'diamond', 'square'): save(sign_back(s), 'sign_back_' + s)
    # garage
    im = new('#cfd1d2'); 
    for x, y, c in ((0, 0, '#d4d6d7'), (8, 8, '#d4d6d7'), (8, 0, '#3f434a'), (0, 8, '#3f434a')): rect(im, x, y, x + 7, y + 7, c); rect(im, x, y, x + 7, y, shade(c, 1.07)); rect(im, x, y, x, y + 7, shade(c, 1.07))
    save(im, 'garage_floor')
    im = new('#7d8289')
    for x, y, f in ((2, 2, 1), (10, 2, 0), (6, 6, 0), (14, 6, 1), (2, 10, 0), (10, 10, 1), (6, 14, 1), (14, 14, 0)):
        pts = [(x - 1, y + 1), (x, y), (x + 1, y - 1)] if f else [(x - 1, y - 1), (x, y), (x + 1, y + 1)]
        px(im, pts, '#a6abb2'); px(im, [(a + 1, b) for a, b in pts], '#666b72')
    save(im, 'diamond_plate')
    save(ribs('#9aa0a6'), 'corrugated_metal')
    im = new('#dcdedf'); [ (rect(im, 0, y, 15, y, '#eceeef'), rect(im, 0, y + 6, 15, y + 7, '#b9bcbe')) for y in (0, 8)]; save(im, 'garage_door')
    im2 = im.copy(); [ (rect(im2, x, 9, x + 5, 13, '#8f9497'), rect(im2, x + 1, 10, x + 4, 12, '#3b5568'), px(im2, [(x + 1, 10), (x + 2, 10)], '#6f93a8')) for x in (1, 9)]; save(im2, 'garage_door_window')
    im = new('#b8262a'); rect(im, 0, 0, 15, 0, '#d03a3c'); 
    for y, h in ((1, 2), (4, 2), (7, 3), (11, 4)): rect(im, 1, y, 14, y + h - 1, '#c42e31'); rect(im, 1, y, 14, y, '#d8484a'); rect(im, 4, y + 1, 11, y + 1, '#d5d8dc'); rect(im, 1, y + h, 14, y + h, '#7e1a1d')
    save(im, 'tool_chest_front')
    im = new('#26282d'); rect(im, 1, 1, 14, 14, '#2f3238'); save(im, 'rubber_mat')
    im = new('#2f62a8'); rect(im, 0, 0, 15, 0, '#3e74bd'); d = ImageDraw.Draw(im); d.polygon([(8, 4), (11, 9), (10, 12), (6, 12), (5, 9)], fill=hx('#f0b020')); px(im, [(7, 9), (7, 10)], '#fbe08a'); save(im, 'drum_label')
    im = new('#3a6cb2'); rect(im, 3, 4, 5, 6, '#26272b'); rect(im, 10, 9, 11, 10, '#8f959d'); save(im, 'drum_top')
    im = new('#dcdee0'); rect(im, 2, 2, 13, 9, '#1b2a33'); rect(im, 3, 3, 12, 3, '#28b8a6'); rect(im, 3, 5, 8, 5, '#6fd8ca'); rect(im, 3, 7, 10, 7, '#6fd8ca'); rect(im, 5, 11, 10, 14, '#28b8a6'); px(im, [(8, 11), (7, 12), (8, 12), (7, 13)], '#f4fffd'); save(im, 'charger_screen')
    # boombox CD player
    im = new('#2b2d33'); rect(im, 0, 0, 15, 0, '#3b3e45'); rect(im, 0, 15, 15, 15, '#1c1d21')
    for cx in (3, 12):
        for x in range(cx - 3, cx + 4):
            for y in range(6, 13):
                r = (x - cx) ** 2 + (y - 9) ** 2
                if x in range(16) and r <= 10: im.putpixel((x, y), hx('#565a63' if r > 6 else '#15161a' if r > 1 else '#8b909a'))
    for n, c in (('off', '#1f3a38'), ('on', '#39e0c8')):
        q = im.copy(); rect(q, 6, 5, 9, 7, '#101214'); rect(q, 6, 6, 9, 6, c); px(q, [(6, 9), (7, 9), (8, 9), (9, 9)], '#a9aeb8'); px(q, [(6, 11), (8, 11)], '#c4c8d0'); save(q, 'cd_player_front_' + n)
    im = new('#2b2d33'); d = ImageDraw.Draw(im); d.polygon([(5, 3), (10, 3), (13, 6), (13, 9), (10, 12), (5, 12), (2, 9), (2, 6)], fill=hx('#3e6f86')); d.polygon([(6, 4), (9, 4), (12, 7), (12, 8), (9, 11), (6, 11), (3, 8), (3, 7)], fill=hx('#8fb6c8')); rect(im, 7, 7, 8, 8, '#26282d'); px(im, [(5, 5), (6, 5), (6, 6)], '#e6f4fa'); save(im, 'cd_player_lid')
    save(plate('#2b2d33'), 'cd_player_case')
    items()

def items():
    from PIL import Image
    # road paint roller: handle, frame, white roller with a yellow stripe
    im = new(); d = ImageDraw.Draw(im); rect(im, 2, 2, 11, 5, '#ecebe6'); rect(im, 2, 5, 11, 5, '#c9c8c2'); rect(im, 2, 2, 4, 5, '#e2b53a'); rect(im, 2, 5, 4, 5, '#c0952a'); rect(im, 12, 3, 13, 3, '#8f959d'); rect(im, 13, 4, 13, 7, '#8f959d'); rect(im, 7, 8, 13, 8, '#8f959d'); rect(im, 7, 9, 7, 9, '#6f757d'); rect(im, 6, 10, 8, 14, '#c4281e'); rect(im, 6, 10, 6, 14, '#dc4a3c'); rect(im, 8, 10, 8, 14, '#94201a'); save(im, 'road_paint_roller', IT)
    # repair kit: a small red case with a wrench on it
    im = new(); rect(im, 1, 5, 14, 13, '#b8262a'); rect(im, 1, 5, 14, 5, '#d8484a'); rect(im, 1, 13, 14, 13, '#7e1a1d'); rect(im, 5, 2, 10, 2, '#53585f'); rect(im, 5, 3, 5, 4, '#53585f'); rect(im, 10, 3, 10, 4, '#53585f'); rect(im, 1, 8, 14, 8, '#8c1e21'); rect(im, 3, 7, 4, 9, '#d5d8dc'); rect(im, 11, 7, 12, 9, '#d5d8dc')
    px(im, [(6, 11), (7, 10), (8, 9), (9, 8)], '#eef0f2'); px(im, [(5, 11), (6, 12), (9, 7), (10, 8)], '#cfd3d8'); save(im, 'repair_kit', IT)

if __name__ == '__main__': make()

"""Generates everything about the roadside and garage blocks except their Java: meshes, block states, item models, drops,
recipes, tags and names. Run it after changing anything here:  python3 tools/blocks.py"""
import json, os, math
from meshkit import Mesh
import textures
from textures import MARKS, SIGNS, SHAPE
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources')
A = R + '/assets/motorworks'; D = R + '/data/motorworks'
T = lambda n: 'motorworks:block/' + n
M = {}; STATES = {}; ITEMS = {}; NAMES = {}; RECIPES = {}; DROPS = {}; PICK = []; AXE = []; TAGS = {}; HELP = {}
def write(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=1 if 'meshes' not in p else None, separators=(',', ': ') if 'meshes' not in p else (',', ':'))
def mesh(name, particle): m = Mesh(T(particle)); M[name] = m; return m
FACE = dict(north=0, east=90, south=180, west=270)
def ref(m, y=0): return dict(model='motorworks:mesh/' + m, **({'y': y} if y else {}))
def variants(id, fn, **props):
    """fn(props) -> mesh name or (mesh, y). props: name -> values."""
    out = {}
    def go(keys, cur):
        if not keys:
            v = fn(cur); v = v if isinstance(v, tuple) else (v, 0)
            out[','.join('%s=%s' % (k, cur[k]) for k in sorted(cur))] = ref(*v); return
        for x in props[keys[0]]: go(keys[1:], {**cur, keys[0]: x})
    go(list(props), {}); STATES[id] = dict(variants=out)
def item(id, m, scale=1.0, dy=None, yaw=225):
    if dy is None:                                      # centre it in the slot
        ys = [q[1][i * 5 + 1] for q in M[m].quads for i in range(4)]; dy = -((min(ys) + max(ys)) / 2 - 8) * scale * 0.625
        if abs(dy) < 1 and scale == 1.0: dy = 0
    ITEMS[id] = dict(mesh=m, scale=scale, y=round(dy, 2), yaw=yaw)
def add(id, name, recipe=None, count=1, tool='pickaxe', drop=True, help=None):
    NAMES[id] = name; (PICK if tool == 'pickaxe' else AXE).append(id) if tool else None
    if drop: DROPS[id] = drop
    if recipe: RECIPES[id] = (recipe, count)
    if help: HELP[id] = help
# recipe shorthands: ingredients are tags where other mods make the same thing
I = {'I': '#c:iron_ingots', 'N': 'minecraft:iron_nugget', 'R': 'minecraft:redstone', 'G': 'minecraft:glass_pane', 'S': 'minecraft:smooth_stone', 'C': 'minecraft:gravel',
     'F': 'motorworks:fossil_fuel', 'L': 'minecraft:glowstone_dust', 'W': 'minecraft:white_dye', 'Y': 'minecraft:yellow_dye', 'O': 'minecraft:orange_dye', 'D': 'minecraft:red_dye',
     'B': 'minecraft:blue_dye', 'K': 'minecraft:black_dye', 'P': '#minecraft:planks', 'H': 'minecraft:chest', 'T': 'minecraft:stone', 'A': 'motorworks:asphalt', 'Q': 'minecraft:quartz',
     'X': 'minecraft:piston', 'Z': 'minecraft:copper_ingot', 'V': 'minecraft:dried_kelp', 'J': 'minecraft:white_concrete', 'E': 'minecraft:gray_concrete', 'M': 'minecraft:bucket', 'U': 'minecraft:iron_block'}

FULL = lambda m, tex, **k: M[m].box((0, 0, 0), (16, 16, 16), T(tex), **{a: T(b) for a, b in k.items()})
def cube(id, name, tex, recipe=None, count=1, **faces):
    mesh(id, tex); FULL(id, tex, **faces); STATES[id] = dict(variants={'': ref(id)}); item(id, id); add(id, name, recipe, count)
def slab(id, name, tex, base, count=6):
    a = mesh(id, tex); a.box((0, 0, 0), (16, 8, 16), T(tex)); b = mesh(id + '_top', tex); b.box((0, 8, 0), (16, 16, 16), T(tex))
    STATES[id] = dict(variants={'type=bottom': ref(id), 'type=top': ref(id + '_top'), 'type=double': ref(base)}); item(id, id); add(id, name, None, drop='slab')
    RECIPES[id] = (['###'], count, {'#': 'motorworks:' + base})
def stairs(id, name, tex, base):
    s = mesh(id, tex); i = mesh(id + '_inner', tex); o = mesh(id + '_outer', tex)
    for m in (s, i, o): m.box((0, 0, 0), (16, 8, 16), T(tex))
    s.box((8, 8, 0), (16, 16, 16), T(tex), skip='d'); i.box((8, 8, 0), (16, 16, 16), T(tex), skip='d'); i.box((0, 8, 8), (8, 16, 16), T(tex), skip='de'); o.box((8, 8, 8), (16, 16, 16), T(tex), skip='d')
    v = {}
    for f, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
        for half in ('bottom', 'top'):
            for sh in ('straight', 'inner_right', 'inner_left', 'outer_right', 'outer_left'):
                mm = id + ('_inner' if 'inner' in sh else '_outer' if 'outer' in sh else ''); yy = y; e = {}
                if half == 'top': e['x'] = 180
                if (half == 'bottom' and 'left' in sh) or (half == 'top' and 'right' in sh): yy += 270 if half == 'bottom' else 90
                yy %= 360; r = ref(mm); r.update(e); 
                if yy: r['y'] = yy
                v['facing=%s,half=%s,shape=%s' % (f, half, sh)] = r
    STATES[id] = dict(variants=v); item(id, id, yaw=135); add(id, name); RECIPES[id] = (['#  ', '## ', '###'], 4, {'#': 'motorworks:' + base})

def pole(m, y0, y1, tex='pole', r=1.3): m.ring(8, 8, r, r, y0, y1, T(tex), n=8, u=1)
def octa(m, r0, r1, y0, y1, tex, top=None, cx=8, cz=8, n=8, **k):
    m.ring(cx, cz, r0, r1, y0, y1, T(tex), n=n, **k)
    if top: m.disc(cx, cz, r1, y1, T(top), n=n)

def build():
    # ============================================================ roads
    m = mesh('asphalt', 'asphalt'); FULL('asphalt', 'asphalt')
    for k in MARKS[1:]: mesh('asphalt_' + k, 'asphalt'); M['asphalt_' + k].box((0, 0, 0), (16, 16, 16), T('asphalt'), u=T('asphalt_' + k), fit='u')
    variants('asphalt', lambda p: ('asphalt' + ('' if p['marking'] == 0 else '_' + MARKS[p['marking']]), FACE[p['facing']] if p['marking'] else 0), facing=list(FACE), marking=list(range(16)))
    item('asphalt', 'asphalt'); add('asphalt', 'Asphalt', ['CCC', 'CFC', 'CCC'], 8, help='Good grip for driving. Paint lines on it with a Road Paint Roller')
    slab('asphalt_slab', 'Asphalt Slab', 'asphalt', 'asphalt'); stairs('asphalt_stairs', 'Asphalt Stairs', 'asphalt', 'asphalt')
    def ramp(name, h0, h1):                       # rises towards north
        m = mesh(name, 'asphalt'); t = T('asphalt')
        m.quad(t, [(0, h1, 0), (0, h0, 16), (16, h0, 16), (16, h1, 0)], [(0, 0), (0, 16), (16, 16), (16, 0)])
        m.quad(t, [(0, 0, 16), (0, 0, 0), (16, 0, 0), (16, 0, 16)], cull='down')
        m.quad(t, [(16, h1, 0), (16, 0, 0), (0, 0, 0), (0, h1, 0)], cull='north' if h1 == 16 else None)
        if h0 > 0: m.quad(t, [(0, h0, 16), (0, 0, 16), (16, 0, 16), (16, h0, 16)])
        m.quad(t, [(16, h0, 16), (16, 0, 16), (16, 0, 0), (16, h1, 0)]); m.quad(t, [(0, h1, 0), (0, 0, 0), (0, 0, 16), (0, h0, 16)])
        return m
    for i in range(2): ramp('asphalt_ramp_%d' % i, i * 8, i * 8 + 8)
    for i in range(4): ramp('gentle_asphalt_ramp_%d' % i, i * 4, i * 4 + 4)
    ramp('ramp_item', 0, 12); ramp('gentle_ramp_item', 0, 5)
    variants('asphalt_ramp', lambda p: ('asphalt_ramp_%d' % p['part'], FACE[p['facing']]), facing=list(FACE), part=[0, 1]); item('asphalt_ramp', 'ramp_item', yaw=135)
    variants('gentle_asphalt_ramp', lambda p: ('gentle_asphalt_ramp_%d' % p['part'], FACE[p['facing']]), facing=list(FACE), part=[0, 1, 2, 3]); item('gentle_asphalt_ramp', 'gentle_ramp_item', yaw=135)
    add('asphalt_ramp', 'Asphalt Ramp', help='Climbs one block over two: place them in a row and they join up'); RECIPES['asphalt_ramp'] = (['  A', ' AA'], 6)
    add('gentle_asphalt_ramp', 'Gentle Asphalt Ramp', help='Climbs one block over four: place them in a row and they join up'); RECIPES['gentle_asphalt_ramp'] = (['  A', 'AAA'], 8)
    cube('paving', 'Paving Slabs', 'paving', ['SS', 'SS'], 8); slab('paving_slab', 'Paving Slab Kerb Height', 'paving', 'paving'); NAMES['paving_slab'] = 'Half Paving Slabs'
    b = mesh('kerb_base', 'paving'); b.box((0, 0, 0), (16, 8, 16), T('paving'))
    e = mesh('kerb_edge', 'kerbstone'); e.box((-0.02, 0, -0.02), (16.02, 8.04, 3), T('kerbstone'), skip='d')
    both = mesh('kerb_item', 'paving'); both.add(b).add(e)
    STATES['kerb'] = dict(multipart=[dict(apply=ref('kerb_base'))] + [dict(when={f: 'true'}, apply=ref('kerb_edge', y)) for f, y in FACE.items()])
    item('kerb', 'kerb_item'); add('kerb', 'Kerb'); RECIPES['kerb'] = (['SSS', 'TTT'], 8); HELP['kerb'] = 'Kerbstones run along whichever sides face the road'
    cube('manhole', 'Manhole Cover', 'asphalt', None, u='manhole'); RECIPES['manhole'] = (['I', 'A'], 1)
    cube('storm_drain', 'Storm Drain', 'asphalt', None, u='storm_drain'); RECIPES['storm_drain'] = (['B', 'A'], 1, {'B': 'minecraft:iron_bars', 'A': 'motorworks:asphalt'})
    m = mesh('speed_bump', 'bump_stripes'); m.prism([(13, 0), (10, 2.6), (6, 2.6), (3, 0)], 0, 16, T('bump_stripes'), ends=T('rubber'), closed=False); m.quad(T('rubber'), [(0, 0, 13), (0, 0, 3), (16, 0, 3), (16, 0, 13)])
    variants('speed_bump', lambda p: ('speed_bump', 0 if p['axis'] == 'x' else 90), axis=['x', 'z']); item('speed_bump', 'speed_bump'); add('speed_bump', 'Speed Bump', ['YKY'], 6)
    m = mesh('wheel_stop', 'concrete'); 
    for x0, x1, t in ((1, 4, 'yellow'), (4, 12, 'concrete'), (12, 15, 'yellow')): m.prism([(11, 0), (10, 3.2), (6, 3.2), (5, 0)], x0, x1, T(t), ends=T(t), closed=False)
    variants('wheel_stop', lambda p: ('wheel_stop', 0 if p['axis'] == 'x' else 90), axis=['x', 'z']); item('wheel_stop', 'wheel_stop'); add('wheel_stop', 'Wheel Stop', ['YSY'], 4)
    m = mesh('road_reflector', 'reflector'); m.prism([(10, 0), (9, 1.3), (7, 1.3), (6, 0)], 6, 10, [T('reflector'), T('cone_white'), T('reflector')], ends=T('cone_white'), closed=False)
    variants('road_reflector', lambda p: ('road_reflector', 0 if p['axis'] == 'x' else 90), axis=['x', 'z']); item('road_reflector', 'road_reflector', 2.2); add('road_reflector', "Cat's Eye", ['GLG', ' N '], 8)

    # ============================================================ roadside
    m = mesh('traffic_cone', 'orange'); m.box((2.5, 0, 2.5), (13.5, 1.2, 13.5), T('rubber')); r = lambda y: 3.7 + (0.9 - 3.7) * (y - 1.2) / 12.6
    for y0, y1, t in ((1.2, 5, 'orange'), (5, 7.6, 'cone_white'), (7.6, 9.4, 'orange'), (9.4, 11.2, 'cone_white'), (11.2, 13.8, 'orange')): m.ring(8, 8, r(y0), r(y1), y0, y1, T(t))
    m.disc(8, 8, r(13.8), 13.8, T('rubber')); STATES['traffic_cone'] = dict(variants={'': ref('traffic_cone')}); item('traffic_cone', 'traffic_cone', 1.1); add('traffic_cone', 'Traffic Cone', ['O', 'W', 'V'], 4, tool=None, help='Cars knock it flying')
    m = mesh('traffic_barrel', 'orange'); octa(m, 6.3, 6.3, 0, 1.6, 'rubber', 'rubber'); r = lambda y: 5.2 - 0.05 * y
    for i, t in enumerate(('orange', 'cone_white', 'orange', 'cone_white', 'orange')): m.ring(8, 8, r(1.6 + i * 2.6), r(4.2 + i * 2.6), 1.6 + i * 2.6, 4.2 + i * 2.6, T(t))
    m.disc(8, 8, r(14.6), 14.6, T('orange')); m.box((5.5, 14.6, 7.3), (10.5, 15.8, 8.7), T('rubber'), skip='d')
    STATES['traffic_barrel'] = dict(variants={'': ref('traffic_barrel')}); item('traffic_barrel', 'traffic_barrel'); add('traffic_barrel', 'Traffic Barrel', ['OWO', 'VVV'], 2, tool=None, help='Cars knock it flying')
    prof = [(6.5, 0), (6.5, 2.5), (3.6, 6), (2.4, 16), (-2.4, 16), (-3.6, 6), (-6.5, 2.5), (-6.5, 0)]
    c = mesh('jersey_barrier_post', 'barrier_grey'); t = T('barrier_grey')
    for (a, y0), (b, y1) in zip(prof[:3], prof[1:4]):                                      # the middle: the same slope on all four sides
        for k in range(4):
            q = [(8 - a, y0, 8 + a), (8 + a, y0, 8 + a), (8 + b, y1, 8 + b), (8 - b, y1, 8 + b)]
            for _ in range(k): q = [(16 - z, y, x) for x, y, z in q]
            c.quad(t, q)
    c.quad(t, [(5.6, 16, 5.6), (5.6, 16, 10.4), (10.4, 16, 10.4), (10.4, 16, 5.6)])
    s = mesh('jersey_barrier_arm', 'barrier_grey'); s.prism([(8 + a, y) for a, y in prof], 0, 8, t, ends=t, axis='z', closed=False)
    i = mesh('jersey_barrier_item', 'barrier_grey'); i.prism([(8 + a, y) for a, y in prof], 0, 16, t, ends=t, axis='z', closed=False)
    def connecting(id, always=True):            # (a straight run is all arms; the middle piece is for corners and junctions)
        turn = dict(OR=[{'north': 'true', 'east': 'true'}, {'east': 'true', 'south': 'true'}, {'south': 'true', 'west': 'true'}, {'west': 'true', 'north': 'true'}])
        STATES[id] = dict(multipart=[dict(apply=ref(id + '_post')) if always else dict(when=turn, apply=ref(id + '_post'))] + [dict(when={f: 'true'}, apply=ref(id + '_arm', y)) for f, y in FACE.items()])
    connecting('jersey_barrier', False); item('jersey_barrier', 'jersey_barrier_item', yaw=300); add('jersey_barrier', 'Concrete Barrier', [' J ', 'JJJ'], 6, help='Joins up in lines, corners and junctions')
    p = mesh('guardrail_post', 'steel'); p.box((6.8, 0, 6.8), (9.2, 11, 9.2), T('steel_dark'))
    W = [(1.0, 5.5), (2.2, 6.8), (2.2, 7.6), (1.0, 8.7), (2.2, 9.8), (2.2, 10.6), (1.0, 12), (-1.0, 12), (-2.2, 10.6), (-2.2, 9.8), (-1.0, 8.7), (-2.2, 7.6), (-2.2, 6.8), (-1.0, 5.5)]
    a = mesh('guardrail_arm', 'steel'); g = mesh('guardrail_item', 'steel'); g.box((2, 0, 7), (4, 11, 9), T('steel_dark')); g.box((12, 0, 7), (14, 11, 9), T('steel_dark'))
    a.prism([(8 + x, y) for x, y in W], 0, 9, T('steel'), axis='z'); g.prism([(8 + x, y) for x, y in W], 0, 16, T('steel'), axis='x')
    connecting('guardrail'); item('guardrail', 'guardrail_item', yaw=200); add('guardrail', 'Guard Rail', ['III', 'N N'], 8, help='Joins up in lines and corners')
    m = mesh('road_barricade', 'barricade')
    for x in (2.2, 12.6): m.box((x, 0, 4), (x + 1.2, 0.8, 12), T('rubber')); m.box((x, 0.8, 7.4), (x + 1.2, 13, 8.6), T('steel'))
    for y in (9, 4): m.box((0.3, y, 6.6), (15.7, y + 3.4, 7.4), T('barricade'), u=T('cone_white'), d=T('cone_white'), e=T('cone_white'), w=T('cone_white'))
    for x in (2.8, 13.2): octa(m, 1.4, 1.4, 13.2, 15.6, 'amber_flash', 'amber_flash', cx=x, cz=7.6, v=(4, 12), u=2); m.box((x - 1, 12.6, 6.8), (x + 1, 13.2, 8.4), T('rubber'))
    variants('road_barricade', lambda p: ('road_barricade', FACE[p['facing']]), facing=list(FACE)); item('road_barricade', 'road_barricade', yaw=205); add('road_barricade', 'Road Barricade', ['LNL', 'OWO', 'P P'], 2, tool='axe', help='Cars knock it flying')
    for n, h in (('bollard', 14), ('bollard_down', 1.2)):
        m = mesh(n, 'steel'); octa(m, 3.4, 3.4, 0, 0.8, 'steel_dark', 'steel_dark')
        if h > 2: m.ring(8, 8, 2.4, 2.4, 0.8, 9, T('steel')); m.ring(8, 8, 2.45, 2.45, 9, 11.4, T('reflector')); m.ring(8, 8, 2.4, 2.4, 11.4, 13, T('steel')); m.ring(8, 8, 2.4, 1.5, 13, 14, T('steel')); m.disc(8, 8, 1.5, 14, T('steel'))
        else: m.ring(8, 8, 2.4, 2.4, 0.8, 1.2, T('steel')); m.disc(8, 8, 2.4, 1.2, T('steel'))
    variants('bollard', lambda p: 'bollard_down' if p['lowered'] == 'true' else 'bollard', lowered=['true', 'false']); item('bollard', 'bollard'); add('bollard', 'Bollard', ['I', 'L', 'X'], 2, help='A redstone signal lowers it into the ground')
    # street lamp: base, pole, pole, arm and head
    m = mesh('lamp_base', 'pole'); octa(m, 3.4, 3.0, 0, 3, 'steel_dark', 'steel_dark'); m.ring(8, 8, 1.6, 1.4, 3, 16, T('pole'), u=1)
    m = mesh('lamp_pole', 'pole'); pole(m, 0, 16, r=1.4)
    for n in ('off', 'on'):
        m = mesh('lamp_head_' + n, 'pole'); pole(m, 0, 11, r=1.4); m.box((6.8, 10.5, -3), (9.2, 12.4, 9.4), T('pole'))
        m.box((5.4, 10.2, -9), (10.6, 12.6, -1), T('steel_dark'), skip='d'); m.box((5.4, 10.2, -9), (10.6, 10.2, -1), T('steel_dark'), skip='nsewu'); m.box((6, 9.6, -8.4), (10, 10.2, -1.6), T('lamp_' + n), skip='u', shade=n == 'off')
    variants('street_lamp', lambda p: ('lamp_base' if p['part'] == 0 else 'lamp_pole' if p['part'] < 3 else 'lamp_head_' + ('on' if p['lit'] == 'true' else 'off'), FACE[p['facing']]), facing=list(FACE), part=[0, 1, 2, 3], lit=['true', 'false'])
    i = mesh('street_lamp_item', 'pole')
    for k, n in enumerate(('lamp_base', 'lamp_pole', 'lamp_pole', 'lamp_head_on')): x = Mesh(''); x.add(M[n]); x.moved(0, 16 * k, 0); i.add(x)
    item('street_lamp', 'street_lamp_item', 0.36, yaw=315); add('street_lamp', 'Street Lamp', ['LII', ' I ', ' I '], 2, help='Comes on by itself at dusk. Four blocks tall')
    # traffic light: base, pole, head
    m = mesh('light_base', 'black_metal'); octa(m, 3.4, 3.0, 0, 2.4, 'black_metal', 'black_metal'); pole(m, 2.4, 16, 'black_metal', 1.5)
    m = mesh('light_pole', 'black_metal'); pole(m, 0, 16, 'black_metal', 1.5)
    for sig in range(5):                                # 0 red 1 green 2 amber 3 red+amber 4 dark
        on = [{'red'}, {'green'}, {'amber'}, {'red', 'amber'}, set()][sig]
        m = mesh('light_head_%d' % sig, 'black_metal'); pole(m, 0, 15, 'black_metal', 1.5); m.box((4.6, 0.6, 2.6), (11.4, 15.9, 6.6), T('black_metal'))
        m.box((3.8, 0, 6.6), (12.2, 16, 7), T('yellow'))
        for k, c in enumerate(('red', 'amber', 'green')):
            y = 10.9 - k * 5.0; m.box((6, y, 2.3), (10, y + 4, 2.6), T('signal_%s%s' % (c, '' if c in on else '_off')), skip='s', cut={'n': (0, 0, 4, 4)}, shade=c not in on)
            m.box((5.6, y + 4, 0.8), (10.4, y + 4.5, 2.6), T('black_metal')); m.box((5.5, y + 1.6, 1.2), (6, y + 4, 2.6), T('black_metal')); m.box((10, y + 1.6, 1.2), (10.5, y + 4, 2.6), T('black_metal'))
    variants('traffic_light', lambda p: (('light_base', 'light_pole', 'light_head_%d' % p['signal'])[p['part']], FACE[p['facing']]), facing=list(FACE), part=[0, 1, 2], signal=[0, 1, 2, 3, 4])
    i = mesh('traffic_light_item', 'black_metal')
    for k, n in enumerate(('light_pole', 'light_head_1')): x = Mesh(''); x.add(M[n]); i.add(x.moved(0, 16 * k, 0))
    item('traffic_light', 'traffic_light_item', 0.72, yaw=200); add('traffic_light', 'Traffic Light', ['DRI', 'YRI', 'GRI'], 2, help='Every light in the world keeps the same time, so crossroads work by themselves. Redstone makes it flash amber'); RECIPES['traffic_light'] = (['DRI', 'YRI', 'NRI'], 2, {'D': 'minecraft:red_dye', 'Y': 'minecraft:yellow_dye', 'N': 'minecraft:green_dye', 'R': 'minecraft:redstone', 'I': '#c:iron_ingots'})
    # road sign: post, then the plate
    m = mesh('sign_post', 'steel'); pole(m, 0, 16, 'steel', 0.9)
    for s in SIGNS:
        m = mesh('sign_' + s, 'steel'); pole(m, 0, 13, 'steel', 0.9); sh = SHAPE.get(s, SHAPE.get(s + '_')); uv = [(0, 0), (0, 16), (16, 16), (16, 0)]
        m.quad(T('sign_' + s), [(15.4, 15.8, 6.6), (15.4, 1, 6.6), (0.6, 1, 6.6), (0.6, 15.8, 6.6)], uv); m.quad(T('sign_back_' + sh), [(0.6, 15.8, 6.75), (0.6, 1, 6.75), (15.4, 1, 6.75), (15.4, 15.8, 6.75)], uv)
    variants('road_sign', lambda p: ('sign_post' if p['part'] == 0 else 'sign_' + SIGNS[p['sign']], FACE[p['facing']]), facing=list(FACE), part=[0, 1], sign=list(range(16)))
    item('road_sign', 'sign_stop', yaw=180); add('road_sign', 'Road Sign', ['WID', ' N ', ' N '], 3, help='Right-click it to change what it says: 16 signs')
    # boom gate: the post is a block, the arm is drawn by its own renderer
    m = mesh('boom_gate', 'yellow'); m.box((4, 0, 4), (12, 13, 12), T('yellow'), u=T('black_metal')); m.box((3.6, 0, 3.6), (12.4, 3, 12.4), T('hazard')); m.box((5, 13, 6), (11, 15.5, 11), T('black_metal'))
    i = mesh('boom_gate_item', 'yellow'); i.add(m); i.box((-14, 12, 4.4), (8, 14, 5.6), T('gate_stripes')); mesh('empty', 'yellow')
    variants('boom_gate', lambda p: ('boom_gate' if p['part'] == 0 else 'empty', FACE[p['facing']]), facing=list(FACE), part=[0, 1, 2, 3, 4], open=['true', 'false'])
    item('boom_gate', 'boom_gate_item', 0.62, yaw=200); add('boom_gate', 'Boom Gate', ['DWD', 'R  ', 'I  '], help='Opens by hand, by redstone, or when a car nearby honks')

    # ============================================================ garage
    cube('garage_floor', 'Garage Floor Tiles', 'garage_floor', ['JE', 'EJ'], 4)
    cube('diamond_plate', 'Diamond Plate', 'diamond_plate', ['NNN', 'NIN', 'NNN'], 8); slab('diamond_plate_slab', 'Diamond Plate Slab', 'diamond_plate', 'diamond_plate')
    cube('corrugated_metal', 'Corrugated Metal', 'corrugated_metal', ['I I', 'I I', 'I I'], 16, u='steel', d='steel'); slab('corrugated_metal_slab', 'Corrugated Metal Slab', 'corrugated_metal', 'corrugated_metal')
    for top in (0, 1):
        m = mesh('garage_door_closed_%d' % top, 'garage_door'); m.box((0, 0, 7), (16, 16, 9), T('garage_door'), n=T('garage_door_window' if top else 'garage_door'), s=T('garage_door_window' if top else 'garage_door'))
        if top: m.box((0, 11.5, 9), (16, 16, 14), T('steel_dark'))
    m = mesh('garage_door_open_1', 'garage_door'); m.box((0, 11.5, 7), (16, 16, 14), T('steel_dark')); m.box((0, 10.8, 7.4), (16, 11.5, 8.6), T('garage_door'))
    variants('garage_door', lambda p: ('empty' if p['open'] == 'true' and p['top'] == 'false' else 'garage_door_%s_%d' % ('open' if p['open'] == 'true' else 'closed', p['top'] == 'true'), FACE[p['facing']]), facing=list(FACE), open=['true', 'false'], top=['true', 'false'])
    item('garage_door', 'garage_door_closed_1', yaw=205); add('garage_door', 'Garage Door', ['III', 'IGI', 'III'], 9, help='Stack them into a door up to 9 wide and 6 tall: the whole door rolls up together'); RECIPES['garage_door'] = (['III', 'GGG', 'III'], 9)
    m = mesh('tool_chest', 'chest_red'); m.box((0.5, 2, 2), (15.5, 15.4, 15), T('chest_red'), n=T('tool_chest_front'), u=T('rubber_mat'), fit='nu'); m.box((0.2, 15.0, 1.7), (15.8, 15.8, 15.3), T('steel_dark')); m.box((0.8, 15.8, 2.4), (15.2, 15.9, 14.6), T('rubber_mat'), skip='d')
    for x in (1.2, 12.8):
        for z in (3, 12): m.box((x, 0, z), (x + 2, 2, z + 2), T('rubber'))
    variants('tool_chest', lambda p: ('tool_chest', FACE[p['facing']]), facing=list(FACE)); item('tool_chest', 'tool_chest', yaw=205); add('tool_chest', 'Tool Chest', ['III', 'DHD', 'III'], help='27 slots. Hoppers and pipes work with it')
    def tyre(m, y, r=7.4):
        m.ring(8, 8, r, r, y + 0.5, y + 3.5, T('tyre_tread'), u=5.6, v=(4, 8)); m.ring(8, 8, r - 0.7, r, y, y + 0.5, T('tyre_side'), u=5, v=(1, 1.5)); m.ring(8, 8, r, r - 0.7, y + 3.5, y + 4, T('tyre_side'), u=5, v=(1, 1.5))
        for k in range(8):
            a, b = (math.pi / 4 * (k + .5), math.pi / 4 * (k + 1.5)); P = lambda q, rr, yy: (8 + math.cos(q) * rr, yy, 8 + math.sin(q) * rr)
            m.quad(T('tyre_side'), [P(a, r - .7, y + 4), P(b, r - .7, y + 4), P(b, 3.8, y + 4), P(a, 3.8, y + 4)][::-1]); m.quad(T('rubber'), [P(a, 3.8, y + 4), P(b, 3.8, y + 4), P(b, 3.8, y), P(a, 3.8, y)][::-1], [(0, 2), (3, 2), (3, 6), (0, 6)][::-1])
        m.disc(8, 8, r - .7, y, T('tyre_side'), up=False)
    for n in range(1, 5):
        m = mesh('tyre_stack_%d' % n, 'tyre_tread')
        for k in range(n): tyre(m, k * 4)
    variants('tyre_stack', lambda p: 'tyre_stack_%d' % p['tyres'], tyres=[1, 2, 3, 4]); item('tyre_stack', 'tyre_stack_1'); add('tyre_stack', 'Spare Tyre', ['VVV', 'VIV', 'VVV'], 4, tool=None, drop='tyres', help='Stacks four high. A wall of them softens a crash')
    m = mesh('oil_drum', 'drum_blue')
    for y0, y1, r in ((0, .8, 6.7), (.8, 4, 6.3), (4, 4.8, 6.7), (4.8, 11.2, 6.3), (11.2, 12, 6.7), (12, 15.2, 6.3), (15.2, 16, 6.7)):
        m.ring(8, 8, r, r, y0, y1, T('drum_blue'))
        if r > 6.5: m.disc(8, 8, r, y1, T('drum_blue') if y1 < 16 else T('drum_top')); m.disc(8, 8, r, y0, T('drum_blue'), up=False)
    m.quad(T('drum_label'), [(10.3, 11, 2.13), (10.3, 5, 2.13), (5.7, 5, 2.13), (5.7, 11, 2.13)], [(6, 5), (6, 11), (10, 11), (10, 5)])
    variants('oil_drum', lambda p: ('oil_drum', FACE[p['facing']]), facing=list(FACE)); item('oil_drum', 'oil_drum', yaw=205); add('oil_drum', 'Fuel Drum', ['IBI', 'I I', 'III'], drop='drum', help='Holds 200 L of fuel and keeps it when broken. Pipes from other mods work with it')
    for n in ('off', 'on'):
        m = mesh('shop_light_' + n, 'white_metal'); m.box((0.5, 14, 5.5), (15.5, 16, 10.5), T('white_metal')); m.box((1, 13.2, 6), (15, 14, 7.6), T('lamp_' + n), shade=n == 'off'); m.box((1, 13.2, 8.4), (15, 14, 10), T('lamp_' + n), shade=n == 'off')
    variants('shop_light', lambda p: ('shop_light_' + ('on' if p['lit'] == 'true' else 'off'), 0 if p['axis'] == 'x' else 90), axis=['x', 'z'], lit=['true', 'false']); item('shop_light', 'shop_light_on'); add('shop_light', 'Workshop Light', ['III', 'LGL'], 4, help='Hangs from the ceiling. A redstone signal switches it off')
    for n in ('off', 'on'):
        m = mesh('charger_lower_' + n, 'white_metal'); m.box((2.6, 0, 3.6), (13.4, 1.4, 12.4), T('steel_dark')); m.box((3.4, 1.4, 4.4), (12.6, 16, 11.6), T('white_metal')); m.box((3.38, 5, 4.38), (12.62, 6.4, 11.62), T('teal' if n == 'on' else 'steel'), skip='ud', shade=n == 'off')
        m = mesh('charger_upper_' + n, 'white_metal'); m.box((3.4, 0, 4.4), (12.6, 12.5, 11.6), T('white_metal')); m.quad(T('charger_screen'), [(12, 11.6, 4.36), (12, 2.4, 4.36), (4, 2.4, 4.36), (4, 11.6, 4.36)], [(0, 0), (0, 9), (8, 9), (8, 0)], shade=n == 'off')
        m.box((3, 12.5, 4), (13, 13.8, 12), T('teal' if n == 'on' else 'steel_dark')); m.box((12.6, 3, 6.5), (13.8, 8, 9.5), T('dark_plastic'))
    variants('ev_charger', lambda p: ('charger_%s_%s' % (('lower', 'upper')[p['part']], 'on' if p['charging'] == 'true' else 'off'), FACE[p['facing']]), charging=['true', 'false'], facing=list(FACE), part=[0, 1])
    i = mesh('ev_charger_item', 'white_metal'); i.add(M['charger_lower_on']); x = Mesh(''); x.add(M['charger_upper_on']); i.add(x.moved(0, 16, 0))
    item('ev_charger', 'ev_charger_item', 0.66, yaw=205); add('ev_charger', 'EV Charger', ['IGI', 'ZRZ', 'IRI'], help='Right-click it to plug in the electric car beside it. Faster when another mod feeds it energy')
    m = mesh('car_lift', 'steel_dark'); m.box((1, 0, 1), (15, 2, 15), T('steel_dark')); m.box((3, 2, 3), (13, 2.6, 13), T('hazard_flat'), skip='d')
    i = mesh('car_lift_item', 'steel_dark'); i.box((-8, 0, 0), (24, 2, 16), T('steel_dark')); 
    for z in (1, 11): i.box((-8, 11, z), (24, 13, z + 4), T('yellow'), u=T('diamond_plate'))
    for s in (1, -1): 
        for z in (4.5, 10.5): i.prism([(z, 0), (z + 1, 0)], 0, 1, T('steel'), closed=False) if False else None
    for x0, x1 in ((-4, 20), (20, -4)): i.quad(T('steel'), [(x0, 2, 5), (x0 + 2, 2, 5), (x1 + 2, 11, 5), (x1, 11, 5)][::1 if x0 > x1 else 1]); i.quad(T('steel'), [(x0, 2, 5), (x0 + 2, 2, 5), (x1 + 2, 11, 5), (x1, 11, 5)][::-1])
    STATES['car_lift'] = dict(variants={'raised=true': ref('car_lift'), 'raised=false': ref('car_lift')}); item('car_lift', 'car_lift_item', 0.6); add('car_lift', 'Car Lift', ['UXU', 'IRI'], help='Park over it and right-click it (or give it redstone): lifts the car and repairs it')
    m = mesh('turntable', 'steel_dark'); m.box((2, 0, 2), (14, 1.2, 14), T('steel_dark'))
    i = mesh('turntable_item', 'diamond_plate'); octa(i, 15, 15, 0, 2, 'steel', 'diamond_plate', n=12); octa(i, 15.2, 15.2, 0.6, 1.2, 'lamp_on', n=12)
    STATES['turntable'] = dict(variants={'powered=true': ref('turntable'), 'powered=false': ref('turntable')}); item('turntable', 'turntable_item', 0.55); add('turntable', 'Showroom Turntable', ['NNN', 'IRI'], help='Slowly turns the car parked on it. A redstone signal stops it')
    # the CD player, now a proper boombox
    for n in ('off', 'on'):
        m = mesh('cd_player_' + n, 'cd_player_case'); m.box((0.5, 0.6, 5), (15.5, 11, 11.5), T('cd_player_case'), n=T('cd_player_front_' + n), cut={'n': (0, 0, 15, 10)}); m.box((4, 11, 5.6), (12, 11.6, 11), T('cd_player_case'), u=T('cd_player_lid'), cut={'u': (0, 0, 8, 5)})
        for x in (1.4, 12.6): m.box((x, 0, 6), (x + 2, 0.6, 10.5), T('rubber'))
        for x in (0.9, 14.1): m.box((x, 11, 7.6), (x + 1, 14.6, 8.8), T('steel'))
        m.box((0.9, 14, 7.6), (15.1, 15, 8.8), T('rubber'))
    variants('cd_player', lambda p: ('cd_player_' + ('on' if p['playing'] == 'true' else 'off'), FACE[p['facing']]), facing=list(FACE), playing=['true', 'false']); item('cd_player', 'cd_player_off', yaw=205)

MISC_NAMES = {'item.motorworks.road_paint_roller': 'Road Paint Roller', 'item.motorworks.repair_kit': 'Repair Kit', 'itemGroup.motorworks.blocks': 'Motorworks: Roads & Garage',
    'key.motorworks.manual': 'Manual / automatic gearbox', 'key.motorworks.gear_up': 'Gear up', 'key.motorworks.gear_down': 'Gear down',
    'subtitles.motorworks.crash': 'Car crashes', 'subtitles.motorworks.skid': 'Tyres squeal', 'subtitles.motorworks.ratchet': 'Ratchet clicks',
    'gamerule.carDamage': 'Cars take damage in crashes', 'gamerule.carsUseFuel': 'Cars use fuel', 'gamerule.carsSmashBlocks': 'Cars smash through leaves, glass and cones',
    'container.motorworks.tool_chest': 'Tool Chest', 'config.motorworks.title': 'Motorworks'}

def recipe(res, spec):
    rows, count = spec[0], spec[1]; key = spec[2] if len(spec) > 2 else {c: I[c] for r in rows for c in r if c != ' '}
    common = {'iron_ingot': 'iron_ingots', 'copper_ingot': 'copper_ingots', 'glass_pane': 'glass_panes'}     # any mod's will do
    def ing(s):
        n = s.split(':')[1]; n = n + 's' if n.endswith('_dye') else common.get(n)
        return {'tag': s[1:]} if s.startswith('#') else {'tag': 'c:' + n} if n and s.startswith('minecraft:') else {'item': s}
    return dict(type='minecraft:crafting_shaped', category='building', pattern=rows, key={k: ing(v) for k, v in key.items()}, result=dict(item='motorworks:' + res, count=count))

def out():
    for d in ('meshes',): 
        for f in os.listdir(A + '/' + d) if os.path.isdir(A + '/' + d) else []: os.remove(A + '/' + d + '/' + f)
    for n, m in M.items(): write(A + '/meshes/%s.json' % n, m.dump())
    write(A + '/meshes/_items.json', ITEMS)
    for n, s in STATES.items(): write(A + '/blockstates/%s.json' % n, s)
    for n in ('road_paint_roller', 'repair_kit'): write(A + '/models/item/%s.json' % n, dict(parent='minecraft:item/handheld' if 'roller' in n else 'minecraft:item/generated', textures=dict(layer0='motorworks:item/' + n)))
    RECIPES['road_paint_roller'] = ([' WY', ' N ', ' S '], 1, {'W': 'minecraft:white_wool', 'Y': 'minecraft:yellow_dye', 'N': 'minecraft:iron_nugget', 'S': 'minecraft:stick'})
    RECIPES['repair_kit'] = (['NIN', 'DHD', 'III'], 2, {'N': 'minecraft:iron_nugget', 'I': '#c:iron_ingots', 'D': 'minecraft:red_dye', 'H': 'minecraft:slime_ball'})
    write(D + '/recipes/repair_kit_from_leather.json', recipe('repair_kit', (['NIN', 'DHD', 'III'], 2, {'N': 'minecraft:iron_nugget', 'I': '#c:iron_ingots', 'D': 'minecraft:red_dye', 'H': 'minecraft:leather'})))
    for n, r in RECIPES.items(): write(D + '/recipes/%s.json' % n, recipe(n, r))
    for n, kind in DROPS.items():
        e = dict(type='minecraft:item', name='motorworks:' + n); pool = dict(rolls=1, entries=[e], conditions=[dict(condition='minecraft:survives_explosion')])
        setc = lambda prop, v, c: dict(function='minecraft:set_count', count=c, conditions=[dict(condition='minecraft:block_state_property', block='motorworks:' + n, properties={prop: v})])
        if kind == 'slab': e['functions'] = [setc('type', 'double', 2)]
        if kind == 'tyres': e['functions'] = [setc('tyres', str(k), k) for k in (2, 3, 4)]
        if kind == 'drum': e['functions'] = [dict(function='minecraft:copy_nbt', source='block_entity', ops=[dict(source='Fuel', target='Fuel', op='replace')])]
        if n in ('street_lamp', 'traffic_light', 'road_sign', 'ev_charger', 'boom_gate'): pool['conditions'].append(dict(condition='minecraft:block_state_property', block='motorworks:' + n, properties=dict(part='0')))
        write(D + '/loot_tables/blocks/%s.json' % n, dict(type='minecraft:block', pools=[pool]))
    old = json.load(open(R + '/data/minecraft/tags/blocks/mineable/pickaxe.json'))['values']; keep = [v for v in old if v.split(':')[1] not in PICK]
    write(R + '/data/minecraft/tags/blocks/mineable/pickaxe.json', dict(replace=False, values=keep + ['motorworks:' + n for n in PICK if n != 'cd_player']))
    write(R + '/data/minecraft/tags/blocks/mineable/axe.json', dict(replace=False, values=['motorworks:cd_player'] + ['motorworks:' + n for n in AXE]))
    for k in ('blocks', 'items'):
        write(R + '/data/minecraft/tags/%s/slabs.json' % k, dict(replace=False, values=['motorworks:' + n for n in NAMES if n.endswith('_slab')])); write(R + '/data/minecraft/tags/%s/stairs.json' % k, dict(replace=False, values=['motorworks:asphalt_stairs']))
    L = json.load(open(A + '/lang/en_us.json')); 
    for n, t in NAMES.items(): L['block.motorworks.' + n] = t
    for n, t in HELP.items(): L['block.motorworks.%s.tooltip' % n] = t
    L.update(MISC_NAMES); json.dump(L, open(A + '/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    for n in ITEMS:
        p = A + '/models/item/%s.json' % n
        if os.path.exists(p): os.remove(p)                   # (item models for meshes come from the mesh loader)
    print(len(M), 'meshes', sum(len(m.quads) for m in M.values()), 'quads,', len(NAMES), 'blocks')

if __name__ == '__main__': textures.make(); build(); out()

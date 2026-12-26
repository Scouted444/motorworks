"""Blocks: Java meshes and box models become flat Bedrock planes (Bedrock blocks can't use loose polygons)."""
import math
from common import *
TEX = {}                                                                                 # short name -> picture
# the Java models borrow a few of the game's own textures; packs can't, so these are our own plain stand-ins
PLAIN = {'iron_block': (216, 216, 218), 'red_concrete': (143, 34, 34), 'black_concrete': (14, 16, 20), 'anvil': (72, 72, 74), 'stone': (125, 125, 125), 'deepslate': (80, 80, 83), 'deepslate_top': (84, 84, 87), 'glass': (200, 225, 232)}
def plain(r, g, b):
    a = np.zeros((16, 16, 4), np.uint8); a[..., :3] = (r, g, b); a[..., 3] = 255
    if min(r, g, b) > 200: a[3::4, :, :3] = np.array([r, g, b]) - 14; a[0, :, :3] = 255 if r == g else (r, g, b)
    return Image.fromarray(a)
def tex(n):
    n = n.split(':')[-1].replace('block/', '')
    if n in PLAIN: TEX.setdefault(n, plain(*PLAIN[n]))
    if n not in TEX:
        im = Image.open(f'{A}/textures/block/{n}.png').convert('RGBA'); TEX[n] = im.crop((0, 0, im.width, im.width)) if im.height > im.width else im
    return TEX[n]
def mesh(n):
    j = json.load(open(f'{A}/meshes/{n}.json')); return [(q[0], np.array(q[1], float).reshape(4, 5), q[2], q[3]) for q in j['quads']]
def boxes(n):
    """a vanilla-style box model as the same list of faces"""
    j = json.load(open(f'{A}/models/block/{n}.json')); T = dict(j.get('textures', {})); out = []
    if 'parent' in j and j['parent'].startswith('motorworks:'):
        p = json.load(open(f'{A}/models/block/{j["parent"].split("/")[-1]}.json')); T = {**p.get('textures', {}), **T}; j['elements'] = j.get('elements', p.get('elements', []))
    def t(k):
        while k.startswith('#'): k = T[k[1:]]
        return k
    for e in j['elements']:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        C = {'north': ((x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)), 'south': ((x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)), 'west': ((x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)),
             'east': ((x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)), 'up': ((x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)), 'down': ((x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1))}
        D = {'north': (16-x1, 16-y1, 16-x0, 16-y0), 'south': (x0, 16-y1, x1, 16-y0), 'west': (z0, 16-y1, z1, 16-y0), 'east': (16-z1, 16-y1, 16-z0, 16-y0), 'up': (x0, z0, x1, z1), 'down': (x0, 16-z1, x1, 16-z0)}
        for f, d in e['faces'].items():
            u0, v0, u1, v1 = d.get('uv', D[f]); uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]; r = d.get('rotation', 0)//90; uv = [uv[(i-r) % 4] for i in range(4)]; P = np.array(C[f], float)
            if e.get('rotation'):
                R = e['rotation']; o = np.array(R['origin'], float); a = math.radians(R['angle']); c, s = math.cos(a), math.sin(a)
                M = {'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[R['axis']]; P = (P-o) @ np.array(M).T+o
            out.append((t(d['texture']), np.concatenate([P, np.array(uv, float)], 1), 1, None))
    return out
def turned(quads, deg):
    """a Java blockstate's y turn"""
    a = math.radians(-deg); c, s = round(math.cos(a)), round(math.sin(a)); M = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]]); o = np.array([8, 8, 8]); return [(t, np.concatenate([(q[:, :3]-o) @ M.T+o, q[:, 3:]], 1), sh, None) for t, q, sh, _ in quads]
class Sheet:
    """packs each face's own little picture"""
    def __init__(s, w=128): s.w = w; s.x = s.y = s.h = 0; s.im = np.zeros((1024, w, 4), np.uint8); s.seen = {}
    def put(s, p):
        k = p.tobytes()+bytes(p.shape[:2])
        if k in s.seen: return s.seen[k]
        h, w = p.shape[:2]
        if s.x+w+2 > s.w: s.x = 0; s.y += s.h; s.h = 0
        q = np.pad(p, ((1, 1), (1, 1), (0, 0)), 'edge'); s.im[s.y:s.y+h+2, s.x:s.x+w+2] = q; r = s.seen[k] = (s.x+1, s.y+1); s.x += w+2; s.h = max(s.h, h+2); return r
    def size(s):
        n = 16
        while n < s.y+s.h: n *= 2
        return n
def bake(P, src):
    """the face laid flat: picture, its frame, corner"""
    p, uv = P[:, :3], P[:, 3:]; n = np.cross(p[2]-p[0], p[3]-p[1]); L = np.linalg.norm(n)
    if L < 1e-4: return None
    n /= L; e = [p[(i+1) % 4]-p[i] for i in range(4)]; k = max(range(4), key=lambda i: np.linalg.norm(e[i])); U = e[k]/np.linalg.norm(e[k])
    best = None
    for i in range(4):                                                                   # the way round that keeps the picture upright
        V = np.cross(U, n); g = np.linalg.lstsq(np.c_[(p-p[0]) @ U, (p-p[0]) @ V, np.ones(4)], uv[:, 0], rcond=None)[0][0]
        if best is None or g > best[0]: best = (g, U)
        U = np.cross(n, U)
    U = best[1]; V = np.cross(U, n); a = p @ U; b = p @ V; a0, a1, b0, b1 = a.min(), a.max(), b.min(), b.max(); w, h = a1-a0, b1-b0
    if w < 1e-3 or h < 1e-3: return None
    rect = all(min(abs(x-a0), abs(x-a1)) < .02 for x in a) and all(min(abs(y-b0), abs(y-b1)) < .02 for y in b); S = 1 if rect else 2
    tw, th = max(1, math.ceil(w*S-.01)), max(1, math.ceil(h*S-.01)); im = np.zeros((th, tw, 4), np.uint8); q = np.c_[(a-a0)/w*tw, (b-b0)/h*th]; s = np.array(src); H, W = s.shape[:2]
    X, Y = np.meshgrid(np.arange(tw)+.5, np.arange(th)+.5); pts = np.c_[X.ravel(), Y.ravel()]; done = np.zeros(len(pts), bool); out = np.zeros((len(pts), 4), np.uint8)
    for tri in ((0, 1, 2), (0, 2, 3)):
        T = np.array([q[i] for i in tri]); M = np.c_[T, np.ones(3)]
        if abs(np.linalg.det(M)) < 1e-6: continue
        l = np.c_[pts, np.ones(len(pts))] @ np.linalg.inv(M); ok = (l > -.02).all(1) & ~done; t = np.clip(l[ok] @ uv[list(tri)], .01, 15.99); out[ok] = s[(t[:, 1]*H/16).astype(int), (t[:, 0]*W/16).astype(int)]; done |= ok
    if not done.any(): return None
    return out.reshape(th, tw, 4), w, h, U, V, n, (a0+a1)/2*U+(b0+b1)/2*V+(p[0] @ n)*n
GEO = {}; TERRAIN = {}
def euler(R):
    b = math.asin(max(-1, min(1, -R[2, 0])))
    if abs(R[2, 0]) < .9999: a = math.atan2(R[2, 1], R[2, 2]); c = math.atan2(R[1, 0], R[0, 0])
    else: a = 0; c = math.atan2(-R[0, 1], R[1, 1])
    return [round(-math.degrees(a), 3)+0., round(-math.degrees(b), 3)+0., round(math.degrees(c), 3)+0.]
def planes(name, groups):
    """groups: bone -> faces. Makes geometry.motorworks.<name> and its texture."""
    sh = Sheet(); bones = []
    for bn, quads in groups.items():
        cubes = []
        for t, P, _, _ in quads:
            r = bake(P, tex(t))
            if r is None: continue
            im, w, h, U, V, n, c = r; x, y = sh.put(im); c = c+n*.001; o = [8-c[0], c[1], c[2]-8]; R = -np.stack([U, V, n], 1)
            cu = {'origin': [round(o[0]-w/2, 3), round(o[1]-h/2, 3), round(o[2], 3)], 'size': [round(w, 3), round(h, 3), 0], 'uv': {'north': {'uv': [x, y], 'uv_size': [im.shape[1], im.shape[0]]}}}; e = euler(R)
            if any(abs(q) > .01 for q in e): cu['pivot'] = [round(q, 3) for q in o]; cu['rotation'] = e
            cubes.append(cu)
        bones.append({'name': bn, 'pivot': [0, 0, 0], 'cubes': cubes})
    H = sh.size(); GEO[name] = {'format_version': '1.21.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.{NS}.block.{name}', 'texture_width': 128, 'texture_height': H, 'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, .5, 0]}, 'bones': bones}]}
    TERRAIN[f'mw_{name}'] = Image.fromarray(sh.im[:H]); return f'geometry.{NS}.block.{name}'
BLOCKS = {}; NAMES = {}; ICONS = {}
def flat(n):
    n = n.split(':')[-1].split('/')[-1]; k = f'mw_{n}'; TERRAIN.setdefault(k, tex(n)); return k
SND = dict(stone='stone', metal='metal', soft='cloth', wood='wood')
def block(i, geo=None, tx=None, faces=None, sound='stone', hard=1.6, states=None, traits=None, perms=(), light=0, box=None, comp=None, solid=None, group='construction', vis=None, hidden=False):
    full = geo is None; m = {}
    if full:
        for f, t in ({'*': tx} if isinstance(tx, str) else {('*' if k == 'side' else k): v for k, v in tx.items()}).items(): m[f] = {'texture': t, 'render_method': 'opaque'}
    else: m['*'] = {'texture': 'mw_' + geo.split('.')[-1], 'render_method': 'alpha_test_single_sided', 'ambient_occlusion': 0.0}
    c = {'minecraft:geometry': 'minecraft:geometry.full_block' if full else ({'identifier': geo, 'bone_visibility': vis} if vis else geo), 'minecraft:material_instances': m, 'minecraft:destructible_by_mining': {'seconds_to_destroy': hard}, 'minecraft:destructible_by_explosion': {'explosion_resistance': 6}, 'minecraft:display_name': LANG.get(f'block.{NS}.{i}', i)}
    if not full: c['minecraft:light_dampening'] = 0
    if light: c['minecraft:light_emission'] = light
    if box is not None:
        c['minecraft:selection_box'] = sel(box) if box else True; c['minecraft:collision_box'] = col(box) if solid is not False else False
    c.update(comp or {}); d = {'identifier': f'{NS}:{i}', 'menu_category': {'category': 'construction', 'group': f'{NS}:itemGroup.name.{group}'} if not hidden else {'category': 'none'}}
    if states: d['states'] = {f'{NS}:{k}': v for k, v in states.items()}
    if traits: d['traits'] = traits
    b = {'format_version': '1.26.0', 'minecraft:block': {'description': d, 'components': c}}
    if perms: b['minecraft:block']['permutations'] = [{'condition': q, 'components': x} for q, x in perms]
    BLOCKS[i] = b; SOUNDS[f'{NS}:{i}'] = {'sound': SND[sound]}
SOUNDS = {}
def sel(b):
    b = b if isinstance(b[0], (list, tuple)) else [b]; lo = [math.floor(min(q[k] for q in b)*2)/2 for k in range(3)]; hi = [min(16, math.ceil(max(q[k+3] for q in b)*2)/2) for k in range(3)]; return {'origin': [8-hi[0], lo[1], lo[2]-8], 'size': [hi[k]-lo[k] for k in range(3)]}
def col(b):
    if not isinstance(b[0], (list, tuple)): s = sel(b); return s
    return [{'min': [16-q[3], q[1], q[2]], 'max': [16-q[0], q[4], q[5]]} for q in b]
def facing(off=180): return {'minecraft:placement_direction': {'enabled_states': ['minecraft:cardinal_direction'], 'y_rotation_offset': off}}
def turns(extra=None): return [(f"q.block_state('minecraft:cardinal_direction') == '{d}'", {'minecraft:transformation': {'rotation': [0, a, 0]}}) for d, a in (('north', 0), ('west', 90), ('south', 180), ('east', -90))]
st = lambda n: f"q.block_state('{NS}:{n}')"
def shape(i, src, **k): block(i, geo=planes(i, {'all': mesh(src)}), **k)
def build():
    # ---- roads
    marks = ['white_line', 'white_dash', 'yellow_line', 'yellow_dash', 'double_yellow']
    J = json.load(open(f'{A}/blockstates/asphalt.json'))['variants']; order = [J[f'facing=north,marking={n}']['model'].split('/')[-1] for n in range(sum(k.startswith('facing=north') for k in J))]
    top = {}
    for n, m in enumerate(order): top[n] = next(q[0] for q in mesh(m) if q[1][:, 1].min() > 15.9).split('/')[-1]
    a = flat('asphalt'); block('asphalt', tx=a, states={'marking': list(range(len(order)))}, traits=facing(0), group='roads', perms=[(f"{st('marking')} == {n}", {'minecraft:material_instances': {'*': {'texture': a, 'render_method': 'opaque'}, 'up': {'texture': flat(t), 'render_method': 'opaque'}}}) for n, t in top.items() if n]+turns())
    for n, t, g, s in (('paving', 'paving', 'roads', 'stone'), ('garage_floor', 'garage_floor', 'garage', 'stone'), ('diamond_plate', 'diamond_plate', 'garage', 'metal'), ('corrugated_metal', 'corrugated_metal', 'garage', 'metal')):
        ts = {q[3]: q[0].split('/')[-1] for q in mesh(t)}; block(n, tx={'*': flat(ts.get('north') or list(ts.values())[0]), 'up': flat(ts.get('up') or list(ts.values())[0]), 'down': flat(ts.get('down') or list(ts.values())[0])}, group=g, sound=s, hard=2)
    for n in ('manhole', 'storm_drain'): block(n, tx={'*': a, 'up': flat(next(q[0] for q in mesh(n) if q[1][:, 1].min() > 15.9))}, group='roads')
    for n in ('asphalt', 'paving', 'diamond_plate', 'corrugated_metal'):
        s = 'metal' if n in ('diamond_plate', 'corrugated_metal') else 'stone'; g = planes(n+'_slab', {'low': mesh(n+'_slab'), 'high': mesh(n+'_slab_top')}); h = "q.block_state('minecraft:vertical_half')"
        block(n+'_slab', geo=g, vis={'low': f"{h} == 'bottom'", 'high': f"{h} == 'top'"}, box=[0, 0, 0, 16, 8, 16], group='roads' if s == 'stone' else 'garage', sound=s, traits={'minecraft:placement_position': {'enabled_states': ['minecraft:vertical_half']}}, perms=[(f"{h} == 'top'", {'minecraft:selection_box': sel([0, 8, 0, 16, 16, 16]), 'minecraft:collision_box': sel([0, 8, 0, 16, 16, 16])})])
    block('asphalt_stairs', geo=planes('asphalt_stairs', {'all': turned(mesh('asphalt_stairs'), 270)}), box=[[0, 0, 0, 16, 8, 16], [0, 8, 0, 16, 16, 8]], traits=facing(0), perms=turns(), group='roads')
    for n, k in (('asphalt_ramp', 2), ('gentle_asphalt_ramp', 4)):
        g = planes(n, {f's{i}': mesh(f'{n}_{i}') for i in range(k)}); up = lambda i, z: (i+(16-z)/16)*16/k
        block(n, geo=g, vis={f's{i}': f"{st('step')} == {i}" for i in range(k)}, box=[0, 0, 0, 16, 16, 16], states={'step': list(range(k))}, traits=facing(0), comp={f'{NS}:ramp': {'steps': k}}, group='roads', perms=[(f"{st('step')} == {i}", {'minecraft:collision_box': col([[0, 0, z, 16, max(.5, round(up(i, z+2), 2)), z+4] for z in (0, 4, 8, 12)]), 'minecraft:selection_box': sel([0, 0, 0, 16, max(1, up(i, 0)), 16])}) for i in range(k)]+turns())
    links = ['north', 'east', 'south', 'west']
    def linked(n, base, arm, bx, **k):
        g = planes(n, {'base': mesh(base), **{f'arm_{d}': turned(mesh(arm), 90*q) for q, d in enumerate(links)}}); block(n, geo=g, vis={f'arm_{d}': st(d) for d in links}, states={d: [False, True] for d in links}, box=bx, comp={f'{NS}:linked': {}}, **k)
    linked('kerb', 'kerb_base', 'kerb_edge', [0, 0, 0, 16, 16, 16], group='roads'); linked('guardrail', 'guardrail_post', 'guardrail_arm', [5, 0, 5, 11, 14, 11], group='roadside', sound='metal'); linked('jersey_barrier', 'jersey_barrier_post', 'jersey_barrier_arm', [4, 0, 4, 12, 16, 12], group='roadside', hard=3)
    for n, b in (('guardrail', (6.8, 9.2, 14)), ('jersey_barrier', (4, 12, 16))):
        pr = []
        for q in range(16):
            on = [bool(q >> i & 1) for i in range(4)]; x0, x1, z0, z1 = (0 if on[3] else b[0], 16 if on[1] else b[1], 0 if on[0] else b[0], 16 if on[2] else b[1]); bs = [[x0, 0, b[0], x1, b[2], b[1]]]+([[b[0], 0, z0, b[1], b[2], z1]] if on[0] or on[2] else [])
            pr.append((' && '.join(f"{st(d)} == {str(on[i]).lower()}" for i, d in enumerate(links)), {'minecraft:collision_box': col(bs), 'minecraft:selection_box': sel([x0, 0, z0, x1, b[2], z1])}))
        BLOCKS[n]['minecraft:block']['permutations'] = [{'condition': c, 'components': x} for c, x in pr]
    shape('speed_bump', 'speed_bump', box=[0, 0, 3, 16, 2.6, 13], traits=facing(0), perms=turns(), sound='soft', hard=.3, group='roads'); shape('wheel_stop', 'wheel_stop', box=[1, 0, 5, 15, 3.2, 11], traits=facing(0), perms=turns(), group='roads')
    shape('road_reflector', 'road_reflector', box=[6, 0, 6, 10, 1.3, 10], solid=False, light=4, traits=facing(0), perms=turns(), sound='soft', hard=.3, group='roads')
    # ---- roadside
    shape('traffic_cone', 'traffic_cone', box=[3, 0, 3, 13, 13.8, 13], sound='soft', hard=.2, group='roadside'); shape('traffic_barrel', 'traffic_barrel', box=[2, 0, 2, 14, 15.8, 14], sound='soft', hard=.3, group='roadside')
    shape('road_barricade', 'road_barricade', box=[0, 0, 4, 16, 15.6, 12], light=5, traits=facing(), perms=turns(), sound='wood', hard=.5, group='roadside')
    g = planes('bollard', {'up': mesh('bollard'), 'down': mesh('bollard_down')}); block('bollard', geo=g, vis={'up': f'!{st("lowered")}', 'down': st('lowered')}, states={'lowered': [False, True]}, box=[5, 0, 5, 11, 16, 11], comp={f'{NS}:tap': {'state': 'lowered'}}, sound='metal', group='roadside', perms=[(st('lowered'), {'minecraft:collision_box': False, 'minecraft:selection_box': sel([4, 0, 4, 12, 1, 12])})])
    tall = lambda n: {f'{NS}:tall': {'parts': n}}
    g = planes('street_lamp', {'p0': mesh('lamp_base'), 'p1': mesh('lamp_pole'), 'p2': mesh('lamp_head_on')}); block('street_lamp', geo=g, vis={'p0': f"{st('part')} == 0", 'p1': f"{st('part')} == 1 || {st('part')} == 2", 'p2': f"{st('part')} == 3"}, states={'part': [0, 1, 2, 3]}, box=[6, 0, 6, 10, 16, 10], comp=tall(4), traits=facing(), sound='metal', group='roadside', perms=[(f"{st('part')} == 3", {'minecraft:light_emission': 15})]+turns())
    g = planes('traffic_light', {'p0': mesh('light_base'), 'p1': mesh('light_pole'), **{f'l{i}': mesh(f'light_head_{i}') for i in range(5)}}); block('traffic_light', geo=g, vis={'p0': f"{st('part')} == 0", 'p1': f"{st('part')} == 1", **{f'l{i}': f"{st('part')} == 2 && {st('signal')} == {i}" for i in range(5)}}, states={'part': [0, 1, 2], 'signal': [0, 1, 2, 3, 4]}, box=[5, 0, 5, 11, 16, 11], comp={**tall(3), f'{NS}:signal': {}, 'minecraft:tick': {'interval_range': [10, 10], 'looping': True}}, traits=facing(), sound='metal', group='roadside', perms=[(f"{st('part')} == 2", {'minecraft:light_emission': 7})]+turns())
    signs = json.load(open(f'{A}/blockstates/road_sign.json'))['variants']; sg = [signs[f'facing=north,part=1,sign={n}']['model'].split('/')[-1] for n in range(sum(k.startswith('facing=north,part=1') for k in signs))]
    split = lambda n: list(range(n)) if n <= 16 else None
    g = planes('road_sign', {'p0': mesh('sign_post'), **{f's{i}': mesh(m) for i, m in enumerate(sg)}}); block('road_sign', geo=g, vis={'p0': f"{st('part')} == 0", **{f's{i}': f"{st('part')} == 1 && {st('sign')} == {i}" for i in range(len(sg))}}, states={'part': [0, 1], 'sign': split(len(sg))}, box=[6, 0, 6, 10, 16, 10], comp={**tall(2), f'{NS}:tap': {'state': 'sign'}}, traits=facing(), perms=turns(), sound='metal', hard=1, group='roadside')
    # ---- garage
    shape('shop_light', 'shop_light_on', box=[0.5, 13.2, 5.5, 15.5, 16, 10.5], light=15, traits=facing(90), perms=turns(), sound='metal', hard=.6, group='garage')
    g = planes('garage_door', {'c0': mesh('garage_door_closed_0'), 'c1': mesh('garage_door_closed_1'), 'o1': mesh('garage_door_open_1')}); block('garage_door', geo=g, vis={'c0': f"!{st('open')} && !{st('top')}", 'c1': f"!{st('open')} && {st('top')}", 'o1': f"{st('open')} && {st('top')}"}, states={'open': [False, True], 'top': [False, True]}, box=[0, 0, 7, 16, 16, 9], comp={f'{NS}:garage_door': {}}, traits=facing(), sound='metal', group='garage', perms=[(st('open'), {'minecraft:collision_box': False}), (f"{st('open')} && {st('top')}", {'minecraft:selection_box': sel([0, 11, 5, 16, 16, 16])})]+turns())
    shape('tool_chest', 'tool_chest', box=[0, 0, 1, 16, 16, 15], traits=facing(), perms=turns(), sound='metal', group='garage')
    shape('oil_drum', 'oil_drum', box=[2, 0, 2, 14, 16, 14], sound='metal', group='garage')
    g = planes('tyre_stack', {f't{i}': mesh(f'tyre_stack_{i}') for i in range(1, 5)}); block('tyre_stack', geo=g, vis={f't{i}': f"{st('tyres')} == {i}" for i in range(1, 5)}, states={'tyres': [1, 2, 3, 4]}, box=[1, 0, 1, 15, 4, 15], comp={f'{NS}:tyres': {}}, sound='soft', hard=.4, group='garage', perms=[(f"{st('tyres')} == {i}", {'minecraft:collision_box': sel([1, 0, 1, 15, 4*i, 15]), 'minecraft:selection_box': sel([1, 0, 1, 15, 4*i, 15])}) for i in range(2, 5)])
    # ---- fuel
    for n, up in (('gas_pump', 'gas_pump_upper'), ('plain_gas_pump', 'gas_pump_upper')):
        lo = n+'_lower'; bs = json.load(open(f'{A}/blockstates/{n}.json'))['variants']; k0 = next(v for k, v in bs.items() if 'facing=south' in k and 'upper=false' in k and 'fueling=false' in k); k1 = next(v for k, v in bs.items() if 'facing=south' in k and 'upper=true' in k and 'fueling=false' in k)
        g = planes(n, {'p0': turned(boxes(k0['model'].split('/')[-1]), 180), 'p1': turned(boxes(k1['model'].split('/')[-1]), 180)}); block(n, geo=g, vis={'p0': f"{st('part')} == 0", 'p1': f"{st('part')} == 1"}, states={'part': [0, 1]}, box=[1, 0, 2, 15, 16, 14], comp={**tall(2), f'{NS}:pump': {}}, traits=facing(), perms=turns(), sound='metal', group='fuel')
    g = planes('ev_charger', {'p0': mesh('charger_lower_off'), 'p1': mesh('charger_upper_on')}); block('ev_charger', geo=g, vis={'p0': f"{st('part')} == 0", 'p1': f"{st('part')} == 1"}, states={'part': [0, 1]}, box=[3, 0, 4, 13, 16, 12], light=3, comp={**tall(2), f'{NS}:pump': {'electric': True}}, traits=facing(), perms=turns(), sound='metal', group='fuel')
    block('fuel_block', tx=flat('fuel_block'), group='fuel', hard=2)

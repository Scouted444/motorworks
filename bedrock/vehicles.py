"""Vehicles: one texture per paint colour (shared by all), and a model, client entity, server entity and item each."""
import lzma, math
from common import *
J = json.load(open(HERE + '/data/vehicles.json')); RAW = lzma.open(HERE + '/data/models.xz').read(); SLOTS = J['slots']; VEH = {v['id']: v for v in J['vehicles']}
TW, TH = 256, 512; ROWS = 26; PLATE_Y = ROWS*16                                          # below the tiles: number plates and sign lettering
PAINT = (0, 128)                                                                        # atlas tiles that take the body colour
def tones(c):
    r = [(c >> 16) & 255, (c >> 8) & 255, c & 255]
    return {'paint': r, 'dark': [int(x*.62) for x in r], 'light': [int(min(255., x*1.18+12)) for x in r]}
class Atlas:
    def __init__(s): s.keys = {}
    def slot(s, cell, rgb, color, glow):
        if cell in PAINT:
            for n, t in tones(COLORS[color]).items():
                if max(abs(a-b) for a, b in zip(t, rgb)) <= 1: rgb = n; break
        k = (cell, rgb if isinstance(rgb, str) else tuple(rgb), glow); return s.keys.setdefault(k, len(s.keys))
    def write(s, dirs):
        assert len(s.keys) <= ROWS*16, len(s.keys)
        src = np.array(Image.open(A + '/textures/entity/car_atlas.png').convert('RGBA')).astype(float)
        import random; rnd = random.Random(7)
        for c, rgb in enumerate(COLORS):
            t = tones(rgb); im = np.zeros((TH, TW, 4), np.uint8)
            for (cell, col, glow), i in s.keys.items():
                q = src[cell//16*16:cell//16*16+16, cell % 16*16:cell % 16*16+16].copy(); q[..., :3] *= np.array(t[col] if isinstance(col, str) else col)/255
                if glow: q[..., 3] = np.where(q[..., 3] > 20, 3, 0)                       # nearly clear = fully lit, for the emissive material
                im[i//16*16:i//16*16+16, i % 16*16:i % 16*16+16] = q.round().clip(0, 255)
            plate = ''.join(rnd.choice('ABCDEFGHJKLMNPRSTVWXYZ') for _ in range(3)) + '-' + ''.join(rnd.choice('0123456789') for _ in range(3))
            im[PLATE_Y:PLATE_Y+12, 0:48] = lettering(plate, (24, 26, 40), 48, 12); im[PLATE_Y+16:PLATE_Y+28, 0:64] = lettering('SCHOOL BUS', (20, 20, 20), 64, 12)
            for d in dirs: save(f'{d}/textures/entity/motorworks/paint_{c}.png', Image.fromarray(im))
ATLAS = Atlas()
# what a face's lamp number means: (bone suffix, uses the lit tile)
LAMPS = {0: ('', 0), 1: ('_on_', 1), 2: (('_h0_', 0), ('_h1_', 1)), 3: (('_t0_', 0), ('_t1_', 1)), 4: (('_r0_', 0), ('_r1_', 1)), 5: (('_a0_', 0), ('_a1_', 1)), 6: (('_b0_', 0), ('_b1_', 1)), 7: ('_h0_', 0), 8: ('_p1_', 0), 9: ('_h1_', 1)}
def bed(p): return [round(float(p[0])*16, 3), round(float(p[1])*16, 3), round(-float(p[2])*16, 3)]
def tilt(a):
    """bone turn that points its z axis along a (Java space)"""
    return [round(-math.degrees(math.asin(max(-1, min(1, a[1])))), 4), round(-math.degrees(math.atan2(a[0], a[2])), 4), 0]
def turn(rot):
    rx, ry, rz = np.radians(rot); c, s = math.cos, math.sin
    X = np.array([[1, 0, 0], [0, c(rx), -s(rx)], [0, s(rx), c(rx)]]); Y = np.array([[c(-ry), 0, s(-ry)], [0, 1, 0], [-s(-ry), 0, c(-ry)]]); Z = np.array([[c(-rz), -s(-rz), 0], [s(-rz), c(-rz), 0], [0, 0, 1]]); return Z @ Y @ X
class Mesh:
    def __init__(s): s.p, s.n, s.u, s.f = {}, {}, {}, []
    def quad(s, P, N, U):
        ix = lambda d, k: d.setdefault(k, len(d))
        s.f.append([[ix(s.p, tuple(bed(p))), ix(s.n, (round(float(n[0]), 2)+0., round(float(n[1]), 2)+0., round(-float(n[2]), 2)+0.)), ix(s.u, (round(float(u[0]), 5), round(1-float(u[1]), 5)))] for p, n, u in zip(P, N, U)])
    def out(s): return dict(normalized_uvs=True, positions=[list(k) for k in s.p], normals=[list(k) for k in s.n], uvs=[list(k) for k in s.u], polys=s.f)
def geometry(v):
    n = v['n']; r = np.frombuffer(RAW, '<i2', n*37, v['at']).reshape(37, n).T.astype(float)
    P = r[:, :12].reshape(n, 4, 3)/4096; N = r[:, 12:24].reshape(n, 4, 3)/127; U = np.clip(r[:, 24:32].reshape(n, 4, 2)/4096, .008, .992)     # (a hair inside the tile)
    slot, lslot, part, lamp, glass = r[:, 32:37].astype(int).T; parts = v['parts']; whole = v.get('bike') or v.get('straddle') or v.get('boat')
    bones = [dict(name='root', pivot=[0, 0, 0]), dict(name='body', parent='root', pivot=[0, 7.2, 0])]; names = ['body']; local = [None]; info = dict(wheels=[], doors=[], steer=1.0, r=v.get('f_wheelRadius', .33), prop=False)
    for k, p in enumerate(parts[1:], 1):
        piv = bed(p['pivot']); kind = p['kind']; up = names[p['parent']] if p['parent'] else 'body' if whole or kind not in ('wheel', 'steer') else 'root'; loc = None
        if kind == 'wheel':
            nm = 'wheel_%d' % len(info['wheels']); info['wheels'].append(nm); bones.append(dict(name=nm, parent=up, pivot=piv))
        elif kind == 'steer' and abs(p['axis'][1]) > .999: nm = 'hub_%d' % sum(b['name'].startswith('hub_') for b in bones); bones.append(dict(name=nm, parent='root', pivot=piv))
        elif kind in ('steer', 'extra', 'prop'):
            ax = [0, 0, 1] if kind == 'prop' else p['axis']; nm = {'steer': 'fork' if p.get('angle', 0) > 0 else 'swheel', 'extra': 'boom' if v.get('f_sail') else 'stand', 'prop': 'prop'}[kind]
            rot = tilt(ax); bones.append(dict(name=nm + '_t', parent='body', pivot=piv, rotation=rot)); bones.append(dict(name=nm, parent=nm + '_t', pivot=piv)); loc = (turn(rot).T, np.array(p['pivot']))
            if kind == 'prop': info['prop'] = True
        else:
            nm = p['name']; bones.append(dict(name=nm, parent='body', pivot=piv)); info['doors'].append((nm, kind, p))
        names.append(nm); local.append(loc)
        # a wheel on a tilted fork is drawn in the fork's own upright space
        if kind == 'wheel' and p['parent'] and local[p['parent']]:
            local[k] = local[p['parent']]; M, o = local[k]; bones[-1]['pivot'] = bed(M @ (np.array(p['pivot'])-o)+o); info['forkwheel'] = nm
    mesh = {}
    for q in range(n):
        base = names[part[q]]; l = LAMPS[int(lamp[q])]; L = l if isinstance(l[0], tuple) else (l,); pp, nn = P[q], N[q]
        if local[part[q]]: M, o = local[part[q]]; pp = (pp-o) @ M.T+o; nn = nn @ M.T
        for suf, on in L:
            s = SLOTS[int(lslot[q]) if on else int(slot[q])]; i = ATLAS.slot(s[0], s[1:], v['color'], bool(on)); u = np.stack([(i % 16+U[q][:, 0])*16/TW, (i//16+U[q][:, 1])*16/TH], 1)
            mesh.setdefault((base, '_gl_' if glass[q] and not suf else suf), Mesh()).quad(pp, nn, u)
    for kind, y in (('plates', 0), ('signs', 16)):
        for b in v.get(kind, []):
            V = np.array(b['v']); d = b['dir']; x0, y0 = V[:, 0].min(), V[:, 1].min(); x1, y1 = V[:, 0].max(), V[:, 1].max(); z = V[:, 2].mean()+d*.004; w, h = x1-x0, y1-y0; tw, th = (48, 12) if kind == 'plates' else (64, 12)
            s = min(w*.94/tw, h*.98/th); cx, cy = (x0+x1)/2, (y0+y1)/2; X = tw*s/2*d; Y = th*s/2                       # letters read left to right for whoever faces it
            Q = [(cx-X, cy-Y, z), (cx+X, cy-Y, z), (cx+X, cy+Y, z), (cx-X, cy+Y, z)]; u = [(0, (PLATE_Y+y+th)/TH), (tw/TW, (PLATE_Y+y+th)/TH), (tw/TW, (PLATE_Y+y)/TH), (0, (PLATE_Y+y)/TH)]
            mesh.setdefault(('body', ''), Mesh()).quad(Q, [(0, 0, d)]*4, u)
    by = {b['name']: b for b in bones}
    for (base, suf), m in mesh.items():
        if suf: bones.append(dict(name=base+suf, parent=base, pivot=by[base]['pivot'], poly_mesh=m.out()))
        else: by[base]['poly_mesh'] = m.out()
    ext = v.get('extent') or [1.1, -3, 3, 3]; info['bones'] = [b['name'] for b in bones]
    size = max(abs(ext[1]), abs(ext[2]))*2+2
    return {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.{NS}.{v["id"]}', 'texture_width': TW, 'texture_height': TH, 'visible_bounds_width': round(size, 1), 'visible_bounds_height': round(ext[3]+2, 1), 'visible_bounds_offset': [0, round(ext[3]/2, 2), 0]}, 'bones': bones}]}, info
P_ = lambda n: f"q.property('{NS}:{n}')"
def animations(v, info):
    """how it moves on screen; the script only sets the numbers"""
    b = {}; r = max(.05, info['r'])
    fork = info.get('forkwheel')
    for w in info['wheels']: b[w] = {'rotation': ['v.spin', 0, 0]}
    if fork: b[fork] = {'rotation': ['v.spin', 0, 0]}
    for h in ('hub_0', 'hub_1'): b[h] = {'rotation': [0, '-v.steer', 0]}
    b['swheel'] = {'rotation': [0, 0, 'v.steer*4']}; b['fork'] = {'rotation': [0, 0, '-v.steer']}; b['prop'] = {'rotation': [0, 0, 'v.spin']}; b['stand'] = {'rotation': [0, 0, 0]}; b['boom'] = {'rotation': [0, 0, 'v.steer*1.5']}
    b['body'] = {'rotation': ['v.pitch', 0, 'v.roll']}
    for nm, kind, p in info['doors']:
        if kind == 'hinge': b[nm] = {'rotation': [0, f'v.door*{-round(p["angle"], 1)}', 0]}
        else: s = bed(p['shift']); b[nm] = {'position': [f'math.min(1,v.door*4)*{s[0]}', 0, f'v.door*{s[2]}']}
    b = {k: x for k, x in b.items() if k in info['bones']}
    return {'loop': True, 'bones': b}
def client(v, info):
    k = 57.2958/max(.05, info['r']); bike = v.get('bike') or v.get('straddle'); tr = v.get('trailer')
    pre = [f'v.spin = math.mod(v.spin + q.ground_speed * q.delta_time * {k:.1f} * {1 if tr else P_("gear")}, 360);']
    if not tr:
        pre += [f'v.steer = v.steer + ({P_("steer")}*3 - v.steer) * math.min(1, q.delta_time*9);', f'v.door = math.clamp(v.door + ({P_("doors")} ? 1 : -1) * q.delta_time*3.5, 0, 1);',
                f'v.roll = v.roll + (' + (f'-v.steer*math.min(1, q.ground_speed/9)*{1.1 if v.get("bike") else .8}' if bike else f'v.steer*math.min(1, q.ground_speed/20)*{-.12 if v["boat"] else .1}') + ' - v.roll) * math.min(1, q.delta_time*6);',
                f'v.pitch = v.pitch + (({P_("brake")} ? 1.4 : 0)*math.min(1, q.ground_speed/6) - v.pitch) * math.min(1, q.delta_time*7);', 'v.blink = math.mod(q.life_time*2, 1) < 0.5;']
    init = ['v.spin = 0; v.steer = 0; v.door = 0; v.roll = 0; v.pitch = 0; v.blink = 0;']
    return {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {'identifier': f'{NS}:{v["id"]}', 'materials': {'default': 'entity_alphatest', 'glass': 'entity_alphablend', 'glow': 'entity_emissive_alpha'},
            'textures': {f'c{i}': f'textures/entity/motorworks/paint_{i}' for i in range(len(COLORS))}, 'geometry': {'default': f'geometry.{NS}.{v["id"]}'}, 'animations': {'drive': f'animation.{NS}.{v["id"]}'},
            'scripts': {'initialize': init, 'pre_animation': pre, 'animate': ['drive']}, 'render_controllers': [f'controller.render.{NS}.' + ('trailer' if tr else 'vehicle')]}}}
def controllers():
    tex = {'textures': {'Array.paint': [f'Texture.c{i}' for i in range(len(COLORS))]}}; mats = [{'*': 'Material.default'}, {'*_gl_*': 'Material.glass'}] + [{f'*{s}*': 'Material.glow'} for s in ('_on_', '_h1_', '_t1_', '_r1_', '_a1_', '_b1_')]
    vis = [{'*': True}]; L = P_('lamps')
    for a, c in (('h', L), ('t', f'({L} || {P_("brake")})'), ('r', f'({P_("gear")} < 0)'), ('a', f'({P_("siren")} && v.blink)'), ('b', f'({P_("siren")} && !v.blink)')): vis += [{f'*_{a}0_*': f'!{c}'}, {f'*_{a}1_*': c}]
    vis.append({'*_p1_*': L}); base = dict(arrays=tex, geometry='Geometry.default', materials=mats, textures=[f'Array.paint[{P_("color")}]'])
    return {'format_version': '1.10.0', 'render_controllers': {f'controller.render.{NS}.vehicle': {**base, 'part_visibility': vis}, f'controller.render.{NS}.trailer': base}}
SEAT_DROP = 0.4                                                                          # measured on a real server: the feet end up this far below the seat
def server(v):
    tr = v.get('trailer'); prop = {f'{NS}:color': {'type': 'int', 'range': [0, len(COLORS)-1], 'default': v['color'], 'client_sync': True}}
    if not tr:
        for n in ('doors', 'lamps', 'brake', 'siren'): prop[f'{NS}:{n}'] = {'type': 'bool', 'default': False, 'client_sync': True}
        prop[f'{NS}:steer'] = {'type': 'int', 'range': [-12, 12], 'default': 0, 'client_sync': True}; prop[f'{NS}:gear'] = {'type': 'int', 'range': [-1, 1], 'default': 1, 'client_sync': True}
    w, h = (1.4 if v['id'] != 'car_hauler' else 2.0, 1.0 if v['id'] != 'camper_trailer' else 2.6) if tr else (min(v['width'], 2.6), v['height'])
    c = {'minecraft:type_family': {'family': ['inanimate', 'motorworks_trailer' if tr else 'motorworks_vehicle'] + (['motorworks_boat'] if v.get('boat') else [])}, 'minecraft:collision_box': {'width': round(w, 2), 'height': round(h, 2)}, 'minecraft:health': {'value': 40, 'max': 40},
         'minecraft:physics': {}, 'minecraft:persistent': {}, 'minecraft:fire_immune': {}, 'minecraft:knockback_resistance': {'value': 1.0}, 'minecraft:movement': {'value': 0.0}, 'minecraft:variable_max_auto_step': {'base_value': 1.0625, 'controlled_value': 1.0625, 'jump_prevented_value': 0.5625},
         'minecraft:damage_sensor': {'triggers': [{'cause': 'all', 'deals_damage': 'no'}]}, 'minecraft:breathable': {'breathes_water': True, 'breathes_air': True}, 'minecraft:conditional_bandwidth_optimization': {'default_values': {'max_optimized_distance': 80.0, 'max_dropped_ticks': 3, 'use_motion_prediction_hints': True}}}
    if v.get('boat'): c['minecraft:breathable'] = {'breathes_water': True, 'breathes_air': True}
    if not tr:
        seats = [{'position': [round(-s[0], 3), round(s[2]+SEAT_DROP, 3), round(s[1], 3)], 'min_rider_count': 0, 'max_rider_count': len(v['seats'])} for s in v['seats']]
        c['minecraft:rideable'] = {'seat_count': len(seats), 'controlling_seat': 0, 'crouching_skip_interact': True, 'family_types': ['player'], 'interact_text': 'action.interact.ride.boat' if v['boat'] else 'action.interact.ride.minecart', 'seats': seats}
    return {'format_version': '1.26.0', 'minecraft:entity': {'description': {'identifier': f'{NS}:{v["id"]}', 'is_spawnable': False, 'is_summonable': True, 'properties': prop}, 'components': c}}
def title(v): return v.get('name') or LANG.get(f'item.{NS}.{v["id"]}', v['id'])
def icon(v):
    m = json.load(open(f'{A}/models/item/{v["id"]}.json'))['textures']; o = None; rgb = COLORS[v['color']]
    for k in sorted(m):
        q = np.array(Image.open(f'{A}/textures/{m[k].split(":")[1]}.png').convert('RGBA')).astype(float)
        if k == 'layer0' and 'layer1' in m: q[..., :3] *= np.array([(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255])/255
        o = q if o is None else np.where(q[..., 3:] > 20, q, o)
    return Image.fromarray(o.round().astype(np.uint8))
def item(v, group):
    return {'format_version': '1.26.0', 'minecraft:item': {'description': {'identifier': f'{NS}:{v["id"]}_item', 'menu_category': {'category': 'equipment', 'group': group}},
            'components': {'minecraft:icon': f'{NS}_{v["id"]}', 'minecraft:display_name': {'value': title(v)}, 'minecraft:max_stack_size': 1, f'{NS}:vehicle': {}}}}
def add(v, bp, rp, icons, group):
    g, info = geometry(v); i = v['id']; dump(f'{rp}/models/entity/motorworks/{i}.geo.json', g); dump(f'{rp}/entity/motorworks/{i}.entity.json', client(v, info))
    dump(f'{rp}/animations/motorworks/{i}.animation.json', {'format_version': '1.8.0', 'animations': {f'animation.{NS}.{i}': animations(v, info)}})
    dump(f'{bp}/entities/motorworks/{i}.json', server(v)); dump(f'{bp}/items/vehicles/{i}.json', item(v, group)); save(f'{rp}/textures/items/motorworks/{i}.png', icon(v)); icons[f'{NS}_{i}'] = {'textures': f'textures/items/motorworks/{i}'}
def stats(v):
    """what the driving script needs to know"""
    if v.get('trailer'): return dict(n=title(v), t=1, hz={'utility_trailer': 1.9, 'camper_trailer': 2.6, 'car_hauler': 2.6}[v['id']])
    f = lambda k, d=4: round(v['f_'+k], d); s = dict(n=title(v), v=f('maxSpeed'), a=f('accel'), b=f('brake'), w=f('wheelbase', 3), l=round(-v['extent'][1], 2), F=v['front'], o=v['offroad'], y=v['family'], T=v['tank'], u=round(v['use'], 3), p=v['price'], h=f('hornPitch', 2), m=round(v['mass'], 2), H=v['height'], W=v['width'])
    if v['bike']: s['k'] = 1
    if v['boat']: s['d'] = f('draft', 3); s['q'] = f('turnRate', 2)
    if v['f_sail']: s['s'] = 1
    if v['f_electric']: s['e'] = 1
    if v['doors']: s['D'] = 1
    if v['decade'] >= 0: s['c'] = v['decade']; s['B'] = v['brand']
    return s

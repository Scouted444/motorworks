#!/usr/bin/env python3
"""
Bakes the Blockbench car/bike exports into Motorworks assets.

Input : a folder containing the unzipped model folders (see SPECS below for names).
Output: assets/motorworks/meshes/<id>.bin          binary mesh (body + wheels)
        assets/motorworks/textures/entity/model/<id>.png   atlas (models that have one)
        assets/motorworks/textures/item/<id>_paint.png / _detail.png   inventory icons
        data/motorworks/imported_cars.json         hitbox / handling / seats per model
        assets/motorworks/models/item/<id>.json    item models
        and merges the lang entries into assets/motorworks/lang/en_us.json

Usage: python3 tools/bake.py <models_dir> [<project_root>]
"""
import json
import os
import shutil
import struct
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from loadmodels import load_obj, load_obj_dir, load_gltf, gltf_texture      # noqa: E402
from loadstrip import load_strip_gltf, used_image                              # noqa: E402
import glob                                                                    # noqa: E402
from wheels import cube_groups, find_wheels, build_wheels, pick_wheels                       # noqa: E402
from render import render                                                      # noqa: E402

# palette material codes (must match Gfx.java)
PAINT, PAINT_DARK, PAINT_LIGHT = -1, -2, -3
TIRE, RIM, UNDER = 17, 18, 28

AE86_DROP = {'enginebay', 'hood_strut', 'tachometer', 'speedometer', 'temp2', 'temp3', 'temp4', 'temp5',
             'ac', 'radio', 'pedals', 'rvm'}

# mode: 'tint'    = grey/white atlas multiplied by the paint colour at render time (dye-able)
#       'palette' = no atlas was supplied: everything uses the paint palette, wheels get tyre/rim materials
#       'color'   = full-colour atlas, rendered as is (livery is fixed)
SPECS = [
    # --- "Textured.gltf" exports (strip='<folder>'): real colour atlas, drawn exactly as supplied
    dict(id='skyline', name='Nissan Skyline R32', dir='Nissan_Skyline_R32_Minecraft', strip=True, kind='car', mode='color',
         length=5.2, speed=1.60, accel=0.065, brake=0.095, color=0, seats=4, horn=1.1),
    dict(id='charger', name='Dodge Charger', dir='DodgeCharger', strip=True, kind='car', mode='color',
         length=6.0, speed=1.55, accel=0.065, brake=0.090, color=0, seats=4, horn=0.8,
         seat_z_front=0.28, seat_z_rear=-0.62, seat_feet=-0.25),
    dict(id='mustang', name='Ford Mustang', dir='Mustang', strip=True, kind='car', mode='color',
         length=5.8, speed=1.65, accel=0.068, brake=0.095, color=0, seats=4, horn=1.0),
    dict(id='golf', name='VW Golf Mk2', dir='Golf', strip=True, kind='car', mode='color',
         length=5.0, speed=1.20, accel=0.045, brake=0.075, color=0, seats=4, horn=1.2,
         seat_z_front=-0.22, seat_z_rear=-1.36),
    dict(id='g63', name='Mercedes G63', dir='G63', strip=True, kind='car', mode='color',
         length=5.6, speed=1.10, accel=0.036, brake=0.062, color=0, seats=4, horn=0.9,
         seat_z_front=0.01),
    dict(id='jeep', name='Jeep Wrangler', dir='Jeep', strip=True, kind='car', mode='color',
         length=5.4, speed=1.05, accel=0.036, brake=0.062, color=0, seats=4, horn=0.9,
         seat_feet=0.25, seat_z_front=-0.50, seat_z_rear=-1.70, black_is_clear=True),
    dict(id='motorcycle', name='Motorcycle', dir='Motorcycle1', strip=True, kind='bike', mode='color',
         front_is_plus_z=True, length=3.0, speed=1.75, accel=0.075, brake=0.100, color=0, seats=2, horn=1.4,
         seat_y=1.02, seat_zs=[-0.45, -0.95]),
    # --- earlier glTF exports
    dict(id='ae86', name='Toyota AE86 Levin', dir='ae86-levin-hatchback-white-doorshood-open', kind='car', mode='color',
         gltf='source/model.gltf', length=5.05, speed=1.35, accel=0.055, brake=0.085, color=0, seats=2, horn=1.2,
         seat_z_front=-0.31),
    dict(id='harley', name='Harley Cruiser', dir='harley-styled-motorcycle-minecraft', kind='bike', mode='color',
         wheels=[(0.38, 0.34), (-1.34, 0.34)], gltf='source/model.gltf', length=3.2, speed=1.55, accel=0.065, brake=0.090,
         color=0, seats=2, horn=1.0, seat_y=1.05, seat_zs=[-0.42, -1.00]),
]

# Not shipped until proper textures exist (re-export as Textured glTF and add an entry above):
#   Silvia, Cadillac, Impala, Offroad, Heavy Pickup (Minecraft_Truck)  - only untextured OBJ exports were supplied
#   3D Jeep  - ripper assigned every cube to one material, per-cube atlas could not be recovered reliably
#   Quad Bike - ripped diffuse (atv.png) does not match the model's real livery
#   Fiat Uno, Vespa, Garbage Truck - no usable export supplied



# ------------------------------------------------------------------ loading

def load_spec(root, s):
    d = os.path.join(root, s['dir'])
    if s.get('strip'):
        path = glob.glob(os.path.join(d, '*_Textured.gltf'))[0]
        q, g = load_strip_gltf(path)
        return q, Image.open(used_image(g, d)).convert('RGBA')
    if 'gltf' in s:
        path = os.path.join(d, s['gltf'])
        if s['id'] == 'ae86':
            q = load_gltf(path, reset_rot={'hood', 'rightdoor', 'leftdoor'}, drop=AE86_DROP)
        else:
            q = load_gltf(path)
        tex = gltf_texture(path)
        return q, tex
    if os.path.exists(os.path.join(d, 'model_1.obj')) or s['id'] in ('impala', 'charger'):
        q = load_obj_dir(d)
    else:
        q = load_obj(os.path.join(d, 'model_0.obj'))
    tex = Image.open(os.path.join(d, s['atlas'])).convert('RGBA') if 'atlas' in s else None
    return q, tex


# ------------------------------------------------------------ normalisation

def normalise(q, s):
    """front -> +Z, ground at y=0, x centred on the wheels, z centred on the bounding box, uniformly scaled."""
    if not s.get('front_is_plus_z'):          # most exports face -Z; flip them so the front is +Z
        for x in q:
            x['p'] = x['p'] * np.array([-1.0, 1.0, -1.0])
            x['n'] = x['n'] * np.array([-1.0, 1.0, -1.0])
    P = np.concatenate([x['p'] for x in q])
    ymin = P[:, 1].min()
    for x in q:
        x['p'] = x['p'] - np.array([0.0, ymin, 0.0])
    # wheels (found before centring so quad/cube indices stay valid)
    wheels = detect_wheels(q, s)
    if not wheels:
        raise SystemExit('no wheels found for ' + s['id'])
    xc = float(np.mean([w['x'] for w in wheels]))
    P = np.concatenate([x['p'] for x in q])
    zc = float((P[:, 2].min() + P[:, 2].max()) / 2)
    L = P[:, 2].max() - P[:, 2].min()
    scale = s['length'] / L
    shift = np.array([-xc, 0.0, -zc])
    for x in q:
        x['p'] = (x['p'] + shift) * scale
    for w in wheels:
        w['x'] = (w['x'] - xc) * scale
        w['y'] = w['y'] * scale
        w['z'] = (w['z'] - zc) * scale
        w['r'] = w['r'] * scale
    return q, wheels, scale


def detect_wheels(q, s):
    if s['id'] == 'ae86':
        out = []
        for name, front in (('fronttire1', True), ('fronttire2', True), ('backtire1', False), ('backtire2', False)):
            idx = [i for i, x in enumerate(q) if name in x['grp']]
            P = np.concatenate([q[i]['p'] for i in idx])
            mn, mx = P.min(0), P.max(0)
            out.append(dict(quads=idx, x=(mn[0] + mx[0]) / 2, y=(mn[1] + mx[1]) / 2, z=(mn[2] + mx[2]) / 2,
                            r=(mx[1] - mn[1]) / 2, front=front))
        return sorted(out, key=lambda w: (not w['front'], -w['x']))
    bike = s['kind'] == 'bike'
    comps, cubes, (bmn, bmx) = find_wheels(q, bike=bike)
    if 'wheels' in s:      # explicit (z, radius) per wheel, front first, in normalised native units
        xm = (bmn[0] + bmx[0]) / 2
        comps = [dict(seed=[], mn=np.array([xm - 0.14, 0.0, z - r]), mx=np.array([xm + 0.14, 2 * r, z + r]),
                      dy=2 * r, dz=2 * r) for z, r in s['wheels']]
    found = build_wheels(comps, cubes, bike=bike)
    picked = pick_wheels(found, bike=bike)
    out = []
    for i, w in enumerate(picked):
        idx = [qi for c in w['cubes'] for qi in cubes[c]['idx']]
        front = (i < 2) if not bike else (i == 0)
        out.append(dict(quads=idx, x=w['x'], y=w['y'], z=w['z'], r=w['r'], front=front))
    if len(out) != (2 if bike else 4):
        raise SystemExit('%s: expected %d wheels, got %d' % (s['id'], 2 if bike else 4, len(out)))
    return out


# --------------------------------------------------------------- derivations

def quad_area(p):
    return 0.5 * (np.linalg.norm(np.cross(p[1] - p[0], p[2] - p[0])) + np.linalg.norm(np.cross(p[2] - p[0], p[3] - p[0])))


def derive_roof(q, wheel_quads):
    bins = {}
    for i, x in enumerate(q):
        if i in wheel_quads or x['n'][1] < 0.9:
            continue
        a = quad_area(x['p'])
        if a < 0.05:
            continue
        y = round(float(x['p'][:, 1].mean()) / 0.05) * 0.05
        bins[y] = bins.get(y, 0.0) + a
    good = [y for y, a in bins.items() if a >= 1.0]
    return max(good) if good else max(bins)


def derive_cabin(q, wheel_quads, roof_y):
    zs = []
    for i, x in enumerate(q):
        if i in wheel_quads or x['n'][1] < 0.9:
            continue
        if abs(float(x['p'][:, 1].mean()) - roof_y) < 0.1 and quad_area(x['p']) > 0.05:
            zs += [float(x['p'][:, 2].min()), float(x['p'][:, 2].max())]
    return min(zs), max(zs)


def derive_car(q, wheels, s, wheel_quads):
    H = max(float(x['p'][:, 1].max()) for x in q)
    roof = s.get('roof') or derive_roof(q, wheel_quads)
    z0, z1 = derive_cabin(q, wheel_quads, roof)
    P = np.concatenate([x['p'] for x in q])
    track = abs(wheels[0]['x'] - wheels[1]['x'])
    seat_x = s.get('seat_x') or 0.22 * track
    hip = 0.36 * roof
    feet = max(-0.4, hip - 0.75)
    if feet + 1.8 > roof - 0.02:
        feet = max(-0.4, roof - 0.02 - 1.8)
    if s.get('seat_feet') is not None:
        feet = s['seat_feet']
    # +Z is the front: the driver sits ~0.7 behind the windscreen header (front edge of the roof), rear row ~0.95 further back
    front_z = s.get('seat_z_front') if s.get('seat_z_front') is not None else (z1 - 0.72)
    rear_z = s.get('seat_z_rear') if s.get('seat_z_rear') is not None else (front_z - 0.95)
    seats = [[seat_x, front_z, feet], [-seat_x, front_z, feet]]       # model +X = left, so seat 0 is the driver (left)
    if s['seats'] >= 4:
        seats += [[seat_x, rear_z, feet], [-seat_x, rear_z, feet]]
    return dict(roof=roof, height=H, seats=seats, cabin=(z0, z1))


def derive_bike(q, wheels, s, wheel_quads):
    H = max(float(x['p'][:, 1].max()) for x in q)
    zf, zr = wheels[0]['z'], wheels[1]['z']
    zc = (zf + zr) / 2
    best = 0.0
    for i, x in enumerate(q):
        if i in wheel_quads or x['n'][1] < 0.7:
            continue
        c = x['p'].mean(0)
        if abs(c[0]) < 0.25 and zc - 0.6 * abs(zf - zr) * 0.5 < c[2] < zc + 0.5 * abs(zf - zr) * 0.5 and c[1] < 0.75 * H:
            best = max(best, float(c[1]))
    seat_top = s.get('seat_y') or (best if best > 0.3 else 0.5 * H)
    feet = seat_top - 0.70                                  # hips sit 0.70 above the feet
    zs = s.get('seat_zs') or [zc - 0.08 * abs(zf - zr), zc - 0.08 * abs(zf - zr) - (0.38 * abs(zf - zr) * 0.5 + 0.15)]
    seats = [[0.0, zs[0], feet]]
    if s['seats'] >= 2:
        seats.append([0.0, zs[1], feet + 0.02])
    return dict(roof=H, height=H, seats=seats, seat_top=seat_top)


# ----------------------------------------------------------------- materials

def palette_material(x, wheel_of, q_index, wheels, bike):
    if q_index in wheel_of:
        w = wheels[wheel_of[q_index]]
        c = x['p'].mean(0)
        dist = float(np.hypot(c[1] - w['y'], c[2] - w['z']))
        outward = abs(x['n'][0]) > 0.85
        return RIM if (outward and dist < 0.62 * w['r']) else TIRE
    if x['n'][1] < -0.6:
        return UNDER
    return PAINT


# ------------------------------------------------------------- transparency

def classify_alpha(q, tex, black_is_clear=False):
    """Per quad, look at the atlas texels under its UV rectangle: fully transparent -> drop, partly transparent
    (glass) -> drawn in the translucent pass, otherwise opaque."""
    arr = np.array(tex.convert('RGBA'))
    a = arr[..., 3]
    rgb_sum = arr[..., :3].sum(-1)
    H, W = a.shape
    dropped = trans = 0
    for x in q:
        u0, v0 = x['uv'][:, 0].min(), x['uv'][:, 1].min()
        u1, v1 = x['uv'][:, 0].max(), x['uv'][:, 1].max()
        x0 = int(np.ceil(u0 * W - 0.5)); x1 = int(np.floor(u1 * W - 0.5))
        y0 = int(np.ceil(v0 * H - 0.5)); y1 = int(np.floor(v1 * H - 0.5))
        if x1 < x0:
            x0 = x1 = int(min(W - 1, max(0, (u0 + u1) / 2 * W)))
        if y1 < y0:
            y0 = y1 = int(min(H - 1, max(0, (v0 + v1) / 2 * H)))
        x0, y0 = max(0, x0), max(0, y0)
        x1, y1 = min(W - 1, x1), min(H - 1, y1)
        blk = a[y0:y1 + 1, x0:x1 + 1]
        if blk.size == 0:
            continue
        if blk.max() < 10 or (black_is_clear and (rgb_sum[y0:y1 + 1, x0:x1 + 1] == 0).all()):
            x['drop'] = True
            dropped += 1
        elif blk.min() < 245:
            x['trans'] = True
            trans += 1
    return dropped, trans


# ---------------------------------------------------------------------- icons

def make_icon(q, tex, s, out_paint, out_detail):
    """32x32 icon. Paint pixels (white mask / palette paint) go to the tintable layer as grey; the rest is detail."""
    SZ = 32
    img_paint = Image.new('RGBA', (SZ, SZ), (0, 0, 0, 0))
    img_detail = Image.new('RGBA', (SZ, SZ), (0, 0, 0, 0))
    # render once with a texture lookup that tells us (colour, is_paint)
    big = 4
    W = SZ * big
    allp = np.concatenate([x['p'] for x in q])
    ext = allp.max(0) - allp.min(0)
    c = (allp.min(0) + allp.max(0)) / 2
    ya, pa = np.radians(142), np.radians(-16)
    cy, sy, cp, sp = np.cos(ya), np.sin(ya), np.cos(pa), np.sin(pa)
    # project
    def proj(p):
        x, y, z = p - c
        x1 = x * cy + z * sy
        z1 = -x * sy + z * cy
        y2 = y * cp - z1 * sp
        z2 = y * sp + z1 * cp
        return x1, y2, z2
    pts_all = np.array([proj(p) for p in allp])
    span = max(pts_all[:, 0].max() - pts_all[:, 0].min(), pts_all[:, 1].max() - pts_all[:, 1].min())
    scale = W * 0.92 / span
    ox = -(pts_all[:, 0].max() + pts_all[:, 0].min()) / 2
    oy = -(pts_all[:, 1].max() + pts_all[:, 1].min()) / 2
    zb = np.full((W, W), 1e9)
    col = np.zeros((W, W, 4), np.uint8)
    ispaint = np.zeros((W, W), bool)
    L = np.array([-0.4, 1, -0.6])
    L /= np.linalg.norm(L)
    ta = np.array(tex) if tex is not None else None
    for qd in q:
        P3 = [proj(p) for p in qd['p']]
        pts = [(W / 2 + (a + ox) * scale, W / 2 - (b + oy) * scale, z) for a, b, z in P3]
        n = qd['n']
        nx, nz = n[0] * cy + n[2] * sy, -n[0] * sy + n[2] * cy
        lit = 0.5 + 0.5 * max(0.0, float(np.dot(n, L)))
        for tri in ((0, 1, 2), (0, 2, 3)):
            A, B, C = [pts[i] for i in tri]
            den = (B[1] - C[1]) * (A[0] - C[0]) + (C[0] - B[0]) * (A[1] - C[1])
            if abs(den) < 1e-9:
                continue
            for yy in range(max(0, int(min(A[1], B[1], C[1]))), min(W - 1, int(max(A[1], B[1], C[1]) + 1)) + 1):
                for xx in range(max(0, int(min(A[0], B[0], C[0]))), min(W - 1, int(max(A[0], B[0], C[0]) + 1)) + 1):
                    px, py = xx + 0.5, yy + 0.5
                    w0 = ((B[1] - C[1]) * (px - C[0]) + (C[0] - B[0]) * (py - C[1])) / den
                    w1 = ((C[1] - A[1]) * (px - C[0]) + (A[0] - C[0]) * (py - C[1])) / den
                    w2 = 1 - w0 - w1
                    if w0 < -1e-3 or w1 < -1e-3 or w2 < -1e-3:
                        continue
                    z = w0 * A[2] + w1 * B[2] + w2 * C[2]
                    if z >= zb[yy, xx]:
                        continue
                    if qd.get('mat') is not None:               # palette model
                        m = qd['mat']
                        if m < 0:
                            rgb, paint = (255, 255, 255), True
                        elif m == TIRE:
                            rgb, paint = (30, 30, 33), False
                        elif m == RIM:
                            rgb, paint = (200, 204, 210), False
                        else:
                            rgb, paint = (20, 20, 22), False
                    else:
                        uv = [qd['uv'][i] for i in tri]
                        u = w0 * uv[0][0] + w1 * uv[1][0] + w2 * uv[2][0]
                        v = w0 * uv[0][1] + w1 * uv[1][1] + w2 * uv[2][1]
                        tx = int(min(ta.shape[1] - 1, max(0, u * ta.shape[1])))
                        ty = int(min(ta.shape[0] - 1, max(0, v * ta.shape[0])))
                        r, g, b, a = ta[ty, tx]
                        if a < 40:
                            continue
                        rgb = (int(r), int(g), int(b))
                        paint = s['mode'] == 'tint' and min(rgb) > 140
                    zb[yy, xx] = z
                    col[yy, xx] = (*[min(255, int(ch * lit)) for ch in rgb], 255)
                    ispaint[yy, xx] = paint
    # downsample 4x4 -> 1
    for y in range(SZ):
        for x in range(SZ):
            blk = col[y * big:(y + 1) * big, x * big:(x + 1) * big].reshape(-1, 4)
            pm = ispaint[y * big:(y + 1) * big, x * big:(x + 1) * big].reshape(-1)
            solid = blk[:, 3] > 0
            if solid.sum() < big * big * 0.35:
                continue
            avg = blk[solid][:, :3].mean(0).astype(int)
            if s['mode'] in ('color', 'palette'):
                img_paint.putpixel((x, y), (*avg, 255))
            elif pm[solid].mean() > 0.5 and s['mode'] == 'tint':
                g = int(avg.mean() * 1.05)
                img_paint.putpixel((x, y), (min(255, g), min(255, g), min(255, g), 255))
            else:
                img_detail.putpixel((x, y), (*avg, 255))
    img_paint.save(out_paint)
    img_detail.save(out_detail)


# -------------------------------------------------------------------- writing

def write_mesh(path, q, wheels, mode, wheel_of):
    parts = []
    body = [i for i in range(len(q)) if i not in wheel_of and not q[i].get('drop')]
    parts.append(((0.0, 0.0, 0.0), 0, body))
    for wi, w in enumerate(wheels):
        idx = [i for i, k in wheel_of.items() if k == wi and not q[i].get('drop')]
        parts.append(((w['x'], w['y'], w['z']), 1 if w['front'] else 0, idx))
    with open(path, 'wb') as f:
        f.write(struct.pack('>ii', 0x4D574B31, len(parts)))
        for pivot, steer, idx in parts:
            f.write(struct.pack('>fffbi', pivot[0], pivot[1], pivot[2], steer, len(idx)))
            for i in idx:
                x = q[i]
                if x.get('mat') is not None:
                    f.write(struct.pack('>bh', 1, x['mat']))
                else:
                    f.write(struct.pack('>bh', 2 if x.get('trans') else 0, 0))
                f.write(struct.pack('>fff', *[float(v) for v in x['n']]))
                for k in range(4):
                    f.write(struct.pack('>fffff', *[float(v) for v in x['p'][k]], float(x['uv'][k][0]), float(x['uv'][k][1])))


def main():
    root = sys.argv[1]
    proj = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
    A = os.path.join(proj, 'src/main/resources/assets/motorworks')
    D = os.path.join(proj, 'src/main/resources/data/motorworks')
    for sub in ('meshes', 'textures/entity/model', 'textures/item', 'models/item', 'lang'):
        os.makedirs(os.path.join(A, sub), exist_ok=True)
    os.makedirs(D, exist_ok=True)
    # remove assets of vehicles that used to be imported but are no longer shipped
    REMOVED = ['silvia', 'cadillac', 'impala', 'truck', 'offroad', 'quad']
    for rid in REMOVED:
        for pth in ('meshes/%s.bin', 'textures/entity/model/%s.png', 'textures/item/%s_paint.png',
                    'textures/item/%s_detail.png', 'models/item/%s.json'):
            fp = os.path.join(A, pth % rid)
            if os.path.exists(fp):
                os.remove(fp)
        rp = os.path.join(D, 'recipes', rid + '.json')
        if os.path.exists(rp):
            os.remove(rp)
    lang_path0 = os.path.join(A, 'lang/en_us.json')
    cur0 = json.load(open(lang_path0))
    for rid in REMOVED:
        cur0.pop('item.motorworks.' + rid, None)
        cur0.pop('entity.motorworks.' + rid, None)
    json.dump(cur0, open(lang_path0, 'w'), indent=2)
    catalog = []
    lang = {}
    previews = []
    for s in SPECS:
        q, tex = load_spec(root, s)
        q, wheels, scale = normalise(q, s)
        wheel_of = {}
        for wi, w in enumerate(wheels):
            for i in w['quads']:
                wheel_of[i] = wi
        bike = s['kind'] in ('bike', 'quad')
        wheel_quads = set(wheel_of)
        info = derive_bike(q, wheels, s, wheel_quads) if bike else derive_car(q, wheels, s, wheel_quads)
        if s['mode'] == 'palette':
            for i, x in enumerate(q):
                x['mat'] = palette_material(x, wheel_of, i, wheels, bike)
        if tex is not None and s['mode'] != 'palette':
            nd, nt = classify_alpha(q, tex, s.get('black_is_clear', False))
            print('   %s: %d fully transparent quads dropped, %d translucent' % (s['id'], nd, nt))
        P = np.concatenate([x['p'] for x in q])
        mn, mx = P.min(0), P.max(0)
        width = float(mx[0] - mn[0])
        length = float(mx[2] - mn[2])
        if bike:
            hit_w = 1.0 if s['kind'] == 'bike' else min(2.0, width)
            hit_h = min(float(mx[1]), 1.9)
        else:
            hit_w = min(2.8, width)
            hit_h = min(float(info['roof']) + 0.05, 2.4)
        wheelbase = abs(wheels[0]['z'] - wheels[-1]['z'])
        radius = float(np.mean([w['r'] for w in wheels]))
        write_mesh(os.path.join(A, 'meshes', s['id'] + '.bin'), q, wheels, s['mode'], wheel_of)
        if tex is not None and s['mode'] != 'palette':
            tex.save(os.path.join(A, 'textures/entity/model', s['id'] + '.png'))
        make_icon(q, tex if s['mode'] != 'palette' else None, s,
                  os.path.join(A, 'textures/item', s['id'] + '_paint.png'),
                  os.path.join(A, 'textures/item', s['id'] + '_detail.png'))
        with open(os.path.join(A, 'models/item', s['id'] + '.json'), 'w') as f:
            json.dump({'parent': 'minecraft:item/generated',
                       'textures': {'layer0': 'motorworks:item/%s_paint' % s['id'], 'layer1': 'motorworks:item/%s_detail' % s['id']}}, f, indent=2)
        lang['item.motorworks.' + s['id']] = s['name']
        lang['entity.motorworks.' + s['id']] = s['name']
        entry = dict(id=s['id'], name=s['name'], kind=s['kind'], mode=s['mode'],
                     width=round(hit_w, 2), height=round(hit_h, 2), length=round(length, 2),
                     wheelbase=round(wheelbase, 3), wheelRadius=round(radius, 3),
                     maxSpeed=s['speed'], accel=s['accel'], brake=s['brake'], defaultColor=s['color'],
                     hornPitch=s['horn'], paintable=False, lean=3.2 if s['kind'] == 'bike' else 1.2,
                     seats=[[round(v, 3) for v in seat] for seat in info['seats']])
        # seats are stored as {right, forward, feetY}: right = -x
        entry['seats'] = [[round(-seat[0], 3), round(seat[1], 3), round(seat[2], 3)] for seat in info['seats']]
        catalog.append(entry)
        print('%-10s quads=%5d wheels=%d scale=%.3f size=%.2fx%.2fx%.2f roof=%.2f hit=%.1fx%.1f wb=%.2f r=%.2f' %
              (s['id'], len(q), len(wheels), scale, width, mx[1], length, info['roof'], hit_w, hit_h, wheelbase, radius))
        previews.append((s, q, tex, wheels, info))
    # crafting recipes (tiered): fast cars need diamonds, bikes are cheap, heavy vehicles use a chest
    RECIPES = {
        'sports': (["IGI", "DFD", "WRW"], {'D': 'minecraft:diamond'}),
        'classic': (["IGI", "IFI", "WRW"], {}),
        'heavy': (["ICI", "IFI", "WRW"], {'C': 'minecraft:chest'}),
        'bike': ([" I ", "IFI", "W W"], {}),
    }
    TIER = {'skyline': 'sports', 'ae86': 'sports', 'charger': 'sports', 'mustang': 'sports', 'golf': 'classic',
            'g63': 'heavy', 'jeep': 'heavy', 'motorcycle': 'bike', 'harley': 'bike'}
    base_key = {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass', 'F': 'minecraft:furnace',
                'W': 'minecraft:black_wool', 'R': 'minecraft:redstone'}
    os.makedirs(os.path.join(D, 'recipes'), exist_ok=True)
    for s in SPECS:
        pattern, extra = RECIPES[TIER[s['id']]]
        used = set(''.join(pattern))
        key = {k: {'item': v} for k, v in {**base_key, **extra}.items() if k in used}
        with open(os.path.join(D, 'recipes', s['id'] + '.json'), 'w') as f:
            json.dump({'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': key,
                       'result': {'item': 'motorworks:' + s['id'], 'count': 1}}, f, indent=2)
    with open(os.path.join(D, 'imported_cars.json'), 'w') as f:
        json.dump(catalog, f, indent=2)
    lang_path = os.path.join(A, 'lang/en_us.json')
    cur = json.load(open(lang_path))
    cur.update(lang)
    json.dump(cur, open(lang_path, 'w'), indent=2)
    return previews


if __name__ == '__main__':
    main()

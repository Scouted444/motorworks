"""Sorts each vehicle's faces into moving parts (wheels, doors, steering wheel...) and lamps, by comparing the poses that
BedrockExport.java wrote, and packs them into data/. usage: pack_models.py <export dir>"""
import sys, json, struct, lzma, io, os
import numpy as np
SRC = sys.argv[1]; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../data')
ONLY = sys.argv[2:] 
def load(i):
    d = open(f'{SRC}/{i}.bin', 'rb').read(); p = 0; o = {}
    while p < len(d):
        l = d[p]; nm = d[p+1:p+1+l].decode(); p += 1+l; n = struct.unpack('>i', d[p:p+4])[0]; p += 4
        o[nm] = np.frombuffer(d, '<f4', n, p).reshape(-1, 4, 13).astype(np.float64); p += n*4
    return o
def rigid(A, B):
    """best rotation + shift taking points A to B"""
    ca, cb = A.mean(0), B.mean(0); U, S, Vt = np.linalg.svd((A-ca).T @ (B-cb)); d = np.sign(np.linalg.det(Vt.T @ U.T)) or 1
    R = Vt.T @ np.diag([1, 1, d]) @ U.T; return R, cb - R @ ca
def axis(R, t):
    """rotation angle (deg), axis and a point on it"""
    ang = np.arccos(np.clip((np.trace(R)-1)/2, -1, 1))
    if ang < 1e-4: return 0., np.array([0., 1, 0]), np.zeros(3)
    a = np.array([R[2, 1]-R[1, 2], R[0, 2]-R[2, 0], R[1, 0]-R[0, 1]]); a /= np.linalg.norm(a)
    p = np.linalg.lstsq(np.eye(3)-R, t, rcond=None)[0]; p -= a*(a@p); return float(np.degrees(ang)), a, p
def clusters(P, Q, idx, tol=2e-3):
    """groups of faces that moved together, as rigid bodies"""
    left = list(idx); out = []
    while left:
        best = None
        for s in left[:: max(1, len(left)//12)][:14]:
            R, t = rigid(P[s], Q[s]); e = np.abs(P[left] @ R.T + t - Q[left]).max((1, 2)); ok = e < tol
            if best is None or ok.sum() > best[0].sum(): best = (ok, R, t)
        ok, R, t = best; g = [k for k, o in zip(left, ok) if o]
        if not g: g = [left[0]]
        R, t = rigid(P[g].reshape(-1, 3), Q[g].reshape(-1, 3)); out.append((g, R, t)); s = set(g); left = [k for k in left if k not in s]
    return out
def popups(o):
    """pop-up headlamps add faces when lit: give every state both sets, remembering which is which"""
    if 'lamps' not in o or len(o['lamps']) == len(o['base']): return o
    k = lambda q: tuple(np.round(q[:, :5]*2048).astype(int).ravel())
    from collections import defaultdict, deque
    have = defaultdict(deque)
    for i, q in enumerate(o['lamps']): have[k(q)].append(i)
    pair = [have[k(q)].popleft() if have[k(q)] else -1 for q in o['base']]; up = np.array(sorted(i for d in have.values() for i in d), int)
    L = np.array([o['lamps'][i] if i >= 0 else o['base'][j] for j, i in enumerate(pair)]); U = o['lamps'][up]; n = len(o['base'])
    for s in o: o[s] = np.concatenate([L if s == 'lamps' else o[s], U])
    base = o['base'] = o['base'].copy(); lit = U[:, 0, 11] > 200; base[n:, :, 11] = 16
    o['only'] = np.array([7 if i < 0 else 0 for i in pair] + [9 if l else 8 for l in lit]); return o
V = json.load(open(f'{SRC}/vehicles.json')); big = io.BytesIO(); meta = []; keys = {}
for m in V:
    if ONLY and m['id'] not in ONLY: continue
    o = popups(load(m['id'])); b = o['base']; P = b[:, :, :3]; n = len(b); part = np.zeros(n, int); lamp = np.zeros(n, int); parts = [dict(name='body', parent=-1)]
    lit = lambda s: o[s][:, 0, 11] if s in o else b[:, 0, 11]
    lamp[lit('base') > 200] = 1                                                     # 1 always bright  2 headlamps  3 tail  4 reverse  5/6 light bar
    lamp[(lit('lamps') > 200) & (lamp == 0)] = 2
    lamp[((lit('lamps') == 144) | (lit('brake') > 200)) & (lamp == 0)] = 3
    lamp[(lit('reverse') > 200) & (lamp == 0)] = 4
    if 'only' in o: lamp = np.where(o['only'] > 0, o['only'], lamp)                  # 7 only while off  8 only while on  9 the same, and lit
    lituv = b[:, :, 3:5].copy()
    if 'beacon1' in o:
        for k, s in ((5, 'beacon1'), (6, 'beacon2')):
            c = np.abs(o[s][:, :, 3:5]-b[:, :, 3:5]).max((1, 2)) > 1e-5; lamp[c] = k; lituv[c] = o[s][c, :, 3:5]
    moved = lambda s: np.where(np.abs(o[s][:, :, :3]-P).max((1, 2)) > 1e-4)[0] if s in o else np.array([], int)
    note = []
    for d in m.get('doors', []):
        i = moved('door%d' % d['i'])
        if not len(i): note.append('no door%d' % d['i']); continue
        R, t = rigid(P[i].reshape(-1, 3), o['door%d' % d['i']][i][:, :, :3].reshape(-1, 3)); e = np.abs(P[i] @ R.T + t - o['door%d' % d['i']][i][:, :, :3]).max()
        a, ax, pv = axis(R, t); 
        if e > .01: note.append('door%d err %.3f' % (d['i'], e))
        parts.append(dict(name='door%d' % d['i'], parent=0, kind='slide' if d['sliding'] else 'hinge', angle=a*np.sign(ax[1]), pivot=pv.tolist(), shift=t.tolist())); part[i] = len(parts)-1
    st = moved('steer'); own = {}
    if len(st):
        for g, R, t in clusters(P, o['steer'][:, :, :3], st):
            a, ax, pv = axis(R, t)
            if ax @ [.2, 1, .5] < 0: a, ax = -a, -ax
            pv = pv + ax*(ax @ (P[g].reshape(-1, 3).mean(0)-pv))
            if len(g) < 3 and len(own): note.append('steer bit %d' % len(g))
            parts.append(dict(name='steer%d' % len(own), parent=0, kind='steer', angle=a, axis=ax.tolist(), pivot=pv.tolist())); k = len(parts)-1; own[k] = 1
            for q in g: part[q] = k
    sp = moved('spin')
    if len(sp):
        for g, R, t in clusters(P, o['spin'][:, :, :3], sp):
            a, ax, pv = axis(R, t); c = P[g].reshape(-1, 3).mean(0)
            if abs(ax[0]) > .9:                                                    # both ends of an axle turn alike: one part each
                a *= np.sign(ax[0]); xs = P[g].mean(1)[:, 0]; sides = [('', np.ones(len(g), bool))] if np.abs(xs).max() < .3 else [('l', xs > 0), ('r', xs <= 0)]; kind = 'wheel'
            else: a *= np.sign(ax[2]); sides = [('', np.ones(len(g), bool))]; kind = 'prop'
            if len(g) < 3: note.append('spin bit %d' % len(g))
            for s, w in sides:
                gg = np.array(g)[w]
                for par in sorted(set(part[gg])):
                    h = gg[part[gg] == par]; parts.append(dict(name='%s%d%s' % (kind, len(parts), s), parent=int(par), kind=kind, ratio=a/40, pivot=[float(P[h][:, :, 0].mean()), pv[1], pv[2]])); part[h] = len(parts)-1
    if 'extra' in o:
        i = moved('extra')
        for g, R, t in clusters(P, o['extra'][:, :, :3], i):
            a, ax, pv = axis(R, t); parts.append(dict(name='extra%d' % len(parts), parent=0, kind='extra', angle=a, axis=ax.tolist(), pivot=pv.tolist())); part[g] = len(parts)-1
    # ------- faces: corner order so that they face the way their normal says
    N = b[:, :, 8:11]; gn = np.cross(P[:, 2]-P[:, 0], P[:, 3]-P[:, 1]); flip = (gn*N.mean(1)).sum(1) < 0
    od = np.where(flip[:, None], [[3, 2, 1, 0]], [[0, 1, 2, 3]]); r = np.arange(n)[:, None]; P = P[r, od]; N = N[r, od]; uv = b[:, :, 3:5][r, od]; luv = lituv[r, od]
    cell = lambda u: (np.minimum(u.mean(1)[:, 0]*16, 15.99).astype(int) + 16*np.minimum(u.mean(1)[:, 1]*16, 15.99).astype(int))
    c = cell(uv); rgb = b[:, 0, 5:8].astype(int); slot = np.zeros(n, int); lslot = np.zeros(n, int); lc = cell(luv)
    for q in range(n):
        slot[q] = keys.setdefault((int(c[q]), *rgb[q].tolist()), len(keys)); lslot[q] = keys.setdefault((int(lc[q]), *rgb[q].tolist()), len(keys))
    f = lambda u, c: np.clip(np.round((u*16-np.stack([c % 16, c//16], 1)[:, None])*4096), 0, 4096)
    area = np.linalg.norm(gn, axis=1)*.5; keep = area > 2e-7
    rec = np.concatenate([np.round(P*4096).reshape(n, 12), np.round(N*127).reshape(n, 12), f(uv, c).reshape(n, 8), slot[:, None], lslot[:, None], part[:, None], lamp[:, None], b[:, 0, 12:13]], 1)[keep].astype('<i2')
    m['parts'] = parts; m['n'] = len(rec); m['at'] = big.tell(); big.write(rec.T.tobytes()); meta.append(m)
    if note or ONLY: print(m['id'], len(rec), [(p['name'], p['parent'], p.get('kind'), int((part == k).sum()), round(p.get('angle', p.get('ratio', 0)), 2)) for k, p in enumerate(parts)] if ONLY else '', np.bincount(lamp).tolist(), note)
if not ONLY:
    open(f'{OUT}/models.xz', 'wb').write(lzma.compress(big.getvalue(), preset=9)); json.dump(dict(slots=[list(k) for k in keys], vehicles=meta), open(f'{OUT}/vehicles.json', 'w'), separators=(',', ':'))
print(len(meta), 'vehicles', len(keys), 'slots', big.tell(), 'bytes')

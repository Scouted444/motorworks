"""Little modelling kit for the block meshes: everything is flat, straight-edged quads in block pixels (0..16).
Models face north (-z). +y is up. UVs follow position, one texel per pixel, unless told otherwise."""
import json, math, os

class Mesh:
    def __init__(self, particle):
        self.particle = particle; self.quads = []; self.scale = None; self.rot = None; self.gui = None
    def quad(self, tex, pts, uv=None, shade=True, cull=None, turn=0):
        """pts: four corners, counter-clockwise seen from outside."""
        if uv is None: uv = self.auto(pts)
        uv = uv[turn:] + uv[:turn]
        v = []
        for (x, y, z), (a, b) in zip(pts, uv): v += [round(c, 4) for c in (x, y, z, a, b)]
        self.quads.append([tex, v, 1 if shade else 0, cull])
    @staticmethod
    def auto(p):
        ax = [p[1][i] - p[0][i] for i in range(3)]; bx = [p[3][i] - p[0][i] for i in range(3)]
        n = [abs(ax[1]*bx[2]-ax[2]*bx[1]), abs(ax[2]*bx[0]-ax[0]*bx[2]), abs(ax[0]*bx[1]-ax[1]*bx[0])]
        k = n.index(max(n))
        f = {0: lambda q: (q[2], 16 - q[1]), 1: lambda q: (q[0], q[2]), 2: lambda q: (q[0], 16 - q[1])}[k]
        uv = [f(q) for q in p]
        # keep inside one tile, whatever block it's drawn over
        for i in (0, 1):
            lo = min(c[i] for c in uv); hi = max(c[i] for c in uv); s = 0
            if hi - lo > 16.001: uv = [tuple((c[j] - lo) * 16 / (hi - lo) if j == i else c[j] for j in (0, 1)) for c in uv]
            else:
                s = -math.floor(lo / 16) * 16
                if hi + s > 16.001: s -= hi + s - 16
                uv = [tuple(c[j] + s if j == i else c[j] for j in (0, 1)) for c in uv]
        return uv
    def box(self, a, b, tex, skip='', cull=True, shade=True, fit='', cut={}, **per):
        """tex for every face, or per face: n s e w u d = texture. fit: faces stretched over the whole tile.
        cut: face -> (u0, v0, u1, v1), the piece of the tile to use."""
        x0, y0, z0 = a; x1, y1, z1 = b
        F = dict(
            n=[(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], s=[(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
            e=[(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)], w=[(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
            u=[(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], d=[(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)])
        full = dict(n=z0 <= 0, s=z1 >= 16, e=x1 >= 16, w=x0 <= 0, u=y1 >= 16, d=y0 <= 0)
        name = dict(n='north', s='south', e='east', w='west', u='up', d='down')
        for f, p in F.items():
            if f in skip: continue
            t = per.get(f, tex)
            uv = None
            if f in cut: u0, v0, u1, v1 = cut[f]; uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
            elif f in fit or fit == 'all': uv = [(0, 0), (0, 16), (16, 16), (16, 0)]
            elif f in 'nse w': 
                if f == 'n': uv = [(16 - x, 16 - y) for x, y, z in p]
                if f == 's': uv = [(x, 16 - y) for x, y, z in p]
                if f == 'e': uv = [(16 - z, 16 - y) for x, y, z in p]
                if f == 'w': uv = [(z, 16 - y) for x, y, z in p]
                uv = self.wrap(uv)
            self.quad(t, p, uv, shade, name[f] if cull and full[f] else None)
    @staticmethod
    def wrap(uv):
        for i in (0, 1):
            lo = min(c[i] for c in uv); hi = max(c[i] for c in uv)
            if hi - lo > 16.001: uv = [tuple((c[j] - lo) * 16 / (hi - lo) if j == i else c[j] for j in (0, 1)) for c in uv]
            elif lo < -0.001 or hi > 16.001:
                s = -lo if lo < 0 else 16 - hi
                uv = [tuple(c[j] + s if j == i else c[j] for j in (0, 1)) for c in uv]
        return uv
    def ring(self, cx, cz, r0, r1, y0, y1, tex, n=8, u=None, v=None, shade=True, turn=0.5, sq=1.0):
        """Straight-sided n-gon tube from radius r0 at y0 to r1 at y1. u: texels per side, v: (top, bottom)."""
        for i in range(n):
            a0 = 2 * math.pi * (i + turn) / n; a1 = 2 * math.pi * (i + 1 + turn) / n
            p = lambda a, r, y: (cx + math.cos(a) * r, y, cz + math.sin(a) * r * sq)
            w = 2 * max(r0, r1) * math.sin(math.pi / n) if u is None else u
            ua = (i * w) % (16 - w + 0.001) if w < 16 else 0
            vt, vb = v if v else (16 - y1 if 0 <= 16 - y1 else 0, 16 - y0)
            self.quad(tex, [p(a0, r1, y1), p(a0, r0, y0), p(a1, r0, y0), p(a1, r1, y1)][::-1], [(ua, vt), (ua, vb), (ua + w, vb), (ua + w, vt)][::-1], shade)
    def disc(self, cx, cz, r, y, tex, n=8, up=True, uvc=None, turn=0.5, shade=True, sq=1.0):
        P = [(cx + math.cos(2 * math.pi * (i + turn) / n) * r, y, cz + math.sin(2 * math.pi * (i + turn) / n) * r * sq) for i in range(n)]
        c = uvc or (8, 8); s = min(1, 8 / r) if r > 8 else 1
        UV = [(c[0] + (x - cx) * s, c[1] + (z - cz) * s) for x, _, z in P]
        i = 1
        while i + 1 < n:                                   # fan of quads
            k = min(i + 2, n - 1); idx = [0, i, i + 1, k]
            q = [P[j] for j in idx]; t = [UV[j] for j in idx]
            if up: q = q[::-1]; t = t[::-1]
            self.quad(tex, q, t, shade); i += 2
    def prism(self, profile, x0, x1, tex, ends=None, axis='x', vs=None, closed=True):
        """profile: points (a, y) counter-clockwise seen from +axis... extruded along the axis from x0 to x1."""
        P = (lambda a, y, t: (t, y, a)) if axis == 'x' else (lambda a, y, t: (a, y, t))
        m = len(profile)
        for i in range(m if closed else m - 1):
            (a, y), (b, z) = profile[i], profile[(i + 1) % m]
            q = [P(a, y, x0), P(b, z, x0), P(b, z, x1), P(a, y, x1)]
            if axis == 'x': q = q[::-1]
            t = tex[i] if isinstance(tex, (list, tuple)) else tex
            if t is None: continue
            uv = None
            if vs: uv = [(x0 if axis == 'x' else x0, vs[i]), (x0, vs[(i + 1) % len(vs)]), (x1, vs[(i + 1) % len(vs)]), (x1, vs[i])]; uv = uv[::-1] if axis == 'x' else uv
            self.quad(t, q, uv)
        if ends:
            for t, flip in ((x0, True), (x1, False)):
                pts = [P(a, y, t) for a, y in profile]
                if (axis == 'x') == flip: pts = pts[::-1]
                for i in range((m - 1) // 2):                         # in slices from side to side, so waisted shapes come out right
                    self.quad(ends, [pts[i], pts[i + 1], pts[m - 2 - i], pts[m - 1 - i]])
    def moved(self, dx, dy, dz):
        for q in self.quads:
            for i in range(4): q[1][i * 5] += dx; q[1][i * 5 + 1] += dy; q[1][i * 5 + 2] += dz
            if dx or dy or dz: q[3] = None
        return self
    def add(self, o):
        self.quads += [[a, list(b), c, d] for a, b, c, d in o.quads]; return self
    def dump(self):
        d = dict(particle=self.particle, quads=self.quads)
        if self.gui: d['gui'] = self.gui
        return d

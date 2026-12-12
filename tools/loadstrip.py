"""Loader for the 3D-Ripper 'Textured.gltf' exports: every cube is its own node+mesh, drawn as triangle strips
(24 vertices = 6 faces x 4, fewer for partial cubes). Returns quads with per-face UVs plus the cube index."""
import os, json, base64
import numpy as np
from PIL import Image

def _accessor(g, bufs, i):
    a=g['accessors'][i]; bv=g['bufferViews'][a['bufferView']]
    off=bv.get('byteOffset',0)+a.get('byteOffset',0)
    nc={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]
    dt={5126:'<f4',5123:'<u2',5125:'<u4',5121:'u1'}[a['componentType']]
    return np.frombuffer(bufs[bv['buffer']],dtype=dt,count=a['count']*nc,offset=off).reshape(a['count'],nc)

def _nodemat(n):
    if 'matrix' in n: return np.array(n['matrix']).reshape(4,4).T
    t=n.get('translation',[0,0,0]); r=n.get('rotation',[0,0,0,1]); s=n.get('scale',[1,1,1])
    x,y,z,w=r
    R=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
    m=np.eye(4); m[:3,:3]=R*np.array(s); m[:3,3]=t; return m

def used_image(g, d):
    """Path of the base-colour image that the primitives' material points at."""
    mi=g['meshes'][0]['primitives'][0].get('material',0)
    m=g['materials'][mi]
    bt=m.get('pbrMetallicRoughness',{}).get('baseColorTexture')
    imgs=g['images']
    if bt is not None:
        return os.path.join(d,imgs[g['textures'][bt['index']]['source']]['uri'])
    # no base colour texture: take the first image that is not the emissive one
    emi=m.get('emissiveTexture',{}).get('index')
    for ti,t in enumerate(g['textures']):
        if ti!=emi: return os.path.join(d,imgs[t['source']]['uri'])
    raise ValueError('no base colour image')

def load_strip_gltf(path):
    d=os.path.dirname(path); g=json.load(open(path))
    bufs=[]
    for b in g['buffers']:
        u=b['uri']; bufs.append(base64.b64decode(u.split(',',1)[1]) if u.startswith('data:') else open(os.path.join(d,u),'rb').read())
    quads=[]; cube=[0]
    def visit(ni,parent):
        n=g['nodes'][ni]; M=parent@_nodemat(n)
        if 'mesh' in n:
            for prim in g['meshes'][n['mesh']]['primitives']:
                at=prim['attributes']
                P=_accessor(g,bufs,at['POSITION']); N=_accessor(g,bufs,at['NORMAL']) if 'NORMAL' in at else None
                T=_accessor(g,bufs,at['TEXCOORD_0'])
                idx=_accessor(g,bufs,prim['indices']).reshape(-1) if 'indices' in prim else np.arange(len(P))
                Pw=(M[:3,:3]@P.T).T+M[:3,3]
                Nw=(np.linalg.inv(M[:3,:3]).T@N.T).T if N is not None else None
                mode=prim.get('mode',4)
                tris=[]
                if mode==5:
                    for k in range(len(idx)-2):
                        a,b,c=int(idx[k]),int(idx[k+1]),int(idx[k+2])
                        if a==b or b==c or a==c: continue
                        tris.append((b,a,c) if k%2 else (a,b,c))
                else:
                    tris=[tuple(int(v) for v in idx[k:k+3]) for k in range(0,len(idx)-2,3)]
                key=lambda i: tuple(np.round(Pw[i],4))
                used=set(); k=0
                while k<len(tris):
                    a=tris[k]; b=tris[k+1] if k+1<len(tris) else None
                    quad=None
                    if b is not None:
                        sh=[v for v in a if key(v) in [key(w) for w in b]]
                        oa=[v for v in a if key(v) not in [key(w) for w in b]]; ob=[v for v in b if key(v) not in [key(w) for w in a]]
                        if len(sh)==2 and len(oa)==1 and len(ob)==1: quad=[oa[0],sh[0],ob[0],sh[1]]
                    if quad is None:
                        quad=[a[0],a[1],a[2],a[2]]; k+=1
                    else: k+=2
                    p=Pw[quad]; uv=T[quad].copy()
                    gn=np.cross(p[1]-p[0],p[2]-p[0])
                    if np.linalg.norm(gn)<1e-10: continue
                    if Nw is not None:
                        nn=Nw[quad].mean(0)
                        if np.dot(nn,gn)<0: quad=[quad[0],quad[3],quad[2],quad[1]]; p=Pw[quad]; uv=T[quad].copy(); gn=-gn
                    else: nn=gn
                    nn=gn/np.linalg.norm(gn)
                    quads.append(dict(p=p,n=nn,uv=uv,cube=cube[0]))
            cube[0]+=1
        for c in n.get('children',[]): visit(c,M)
    for s in g['scenes'][g.get('scene',0)]['nodes']: visit(s,np.eye(4))
    return quads,g


def _nonempty(img_arr, uv_rect):
    """Fraction of texels inside a UV rectangle that carry data (alpha>0 and not pure black for RGB-only atlases)."""
    H, W = img_arr.shape[:2]
    u0, v0, u1, v1 = uv_rect
    x0 = int(np.floor(min(u0, u1) * W + 0.5)); x1 = int(np.ceil(max(u0, u1) * W - 0.5))
    y0 = int(np.floor(min(v0, v1) * H + 0.5)); y1 = int(np.ceil(max(v0, v1) * H - 0.5))
    x0 = max(0, min(W - 1, x0)); y0 = max(0, min(H - 1, y0)); x1 = max(x0 + 1, min(W, x1)); y1 = max(y0 + 1, min(H, y1))
    blk = img_arr[y0:y1, x0:x1]
    return float(((blk[..., 3] > 8) & (blk[..., :3].sum(-1) > 6)).mean())

def assign_atlases(quads, images, big_only=(), prefer=0.9):
    """Several atlases but every cube points at one material: choose, per cube, the atlas whose texels under the
    cube's UV rectangles are actually populated. `images` = list of PIL images in priority order;
    `big_only` = indices that may only be used by cubes whose faces cover a large part of the image (e.g. a 16x16 crate)."""
    arrs = [np.array(im.convert('RGBA')) for im in images]
    cubes = {}
    for q in quads:
        cubes.setdefault(q['cube'], []).append(q)
    choice = {}
    for cid, qs in cubes.items():
        best, best_score = 0, -1.0
        scored = []
        for ai, a in enumerate(arrs):
            scores = []
            large = True
            for q in qs:
                uv = q['uv']; rect = (uv[:, 0].min(), uv[:, 1].min(), uv[:, 0].max(), uv[:, 1].max())
                scores.append(_nonempty(a, rect))
                if (rect[2] - rect[0]) < 0.4 and (rect[3] - rect[1]) < 0.4: large = False
            if ai in big_only and not large:
                continue
            s = float(np.mean(scores))
            scored.append((ai, s))
        # prefer the earliest (main) atlas that is well populated under this cube, else the best-populated one
        good = [ai for ai, s in scored if s >= prefer]
        choice[cid] = good[0] if good else max(scored, key=lambda t: (t[1], -t[0]))[0]
    for q in quads:
        q['atlas'] = choice[q['cube']]
    return choice

def merge_atlases(images, used):
    """Stack the used atlases vertically (padded to the widest) and remap each quad's uv into the merged image."""
    ims = [images[i].convert('RGBA') for i in used]
    Wm = max(im.width for im in ims); Hm = sum(im.height for im in ims)
    merged = Image.new('RGBA', (Wm, Hm), (0, 0, 0, 0)); offs = {}; y = 0
    for i, im in zip(used, ims):
        merged.paste(im, (0, y)); offs[i] = (y, im.width, im.height); y += im.height
    return merged, offs, (Wm, Hm)

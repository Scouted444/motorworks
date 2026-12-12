"""Loaders that turn the uploaded Blockbench exports into lists of quads.
Each quad: dict(p=(4,3) positions, n=(3,) normal, uv=(4,2) uv in 0..1 with v=0 at TOP of atlas)."""
import os, glob, json, base64, struct
import numpy as np

def load_obj(path):
    v=[];vt=[];vn=[]
    for l in open(path, errors='ignore'):
        if l.startswith('v '): v.append(list(map(float,l.split()[1:4])))
        elif l.startswith('vt '): vt.append(list(map(float,l.split()[1:3])))
        elif l.startswith('vn '): vn.append(list(map(float,l.split()[1:4])))
    if len(v)<4 or len(vt)<len(v): return []
    v=np.array(v); vt=np.array(vt); vn=np.array(vn) if vn else None
    n=len(v)//4
    quads=[]
    for i in range(n):
        p=v[4*i:4*i+4]; uv=vt[4*i:4*i+4].copy()
        uv[:,1]=1-uv[:,1]          # OBJ v is bottom-up
        # vertex order is (tl, bl, tr, br) -> reorder to a loop tl,tr,br,bl
        loop=[0,1,3,2]
        p=p[loop]; uv=uv[loop]
        nrm=np.cross(p[1]-p[0], p[2]-p[0])
        L=np.linalg.norm(nrm)
        if vn is not None:
            nn=vn[4*i:4*i+4].mean(0)
        else: nn=nrm
        if np.linalg.norm(nn)<1e-9: nn=nrm
        nn=nn/ (np.linalg.norm(nn)+1e-12)
        quads.append(dict(p=p,n=nn,uv=uv))
    return quads

def load_gltf(path, reset_rot=(), drop=()):
    g=json.load(open(path))
    bufs=[]
    for b in g['buffers']:
        uri=b['uri']
        if uri.startswith('data:'): bufs.append(base64.b64decode(uri.split(',',1)[1]))
        else: bufs.append(open(os.path.join(os.path.dirname(path),uri),'rb').read())
    def acc(i):
        a=g['accessors'][i]; bv=g['bufferViews'][a['bufferView']]
        data=bufs[bv['buffer']]; off=bv.get('byteOffset',0)+a.get('byteOffset',0)
        nc={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]
        dt={5126:'<f4',5123:'<u2',5125:'<u4',5121:'u1'}[a['componentType']]
        arr=np.frombuffer(data,dtype=dt,count=a['count']*nc,offset=off).reshape(a['count'],nc)
        return arr
    def nodemat(n):
        if 'matrix' in n: return np.array(n['matrix']).reshape(4,4).T
        m=np.eye(4)
        t=n.get('translation',[0,0,0]); r=n.get('rotation',[0,0,0,1]); s=n.get('scale',[1,1,1])
        x,y,z,w=r
        R=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
        m[:3,:3]=R*np.array(s); m[:3,3]=t; return m
    quads=[]
    def visit(ni,parent,path=()):
        n=g['nodes'][ni]
        if n.get('name') in drop and (n.get('children') or 'mesh' not in n): return
        if n.get('name') in reset_rot and n.get('children'):
            n=dict(n); n.pop('rotation',None); n.pop('matrix',None)
        M=parent@nodemat(n)
        path=path+(n.get('name') or '',)
        if 'mesh' in n:
            for prim in g['meshes'][n['mesh']]['primitives']:
                P=acc(prim['attributes']['POSITION']); N=acc(prim['attributes']['NORMAL']) if 'NORMAL' in prim['attributes'] else None
                T=acc(prim['attributes']['TEXCOORD_0'])
                idx=acc(prim['indices']).reshape(-1) if 'indices' in prim else np.arange(len(P))
                Pw=(M[:3,:3]@P.T).T+M[:3,3]
                Nw=(M[:3,:3]@N.T).T if N is not None else None
                # triangles -> pair into quads by shared diagonal (Blockbench writes 2 tris per face)
                tris=idx.reshape(-1,3)
                def key(i): return tuple(np.round(Pw[i],4))
                for t in range(0,len(tris)-1,2):
                    a,b=list(tris[t]),list(tris[t+1])
                    ka=[key(i) for i in a]; kb=[key(i) for i in b]
                    shared=[i for i in a if key(i) in kb]
                    if len(shared)!=2: continue
                    onlya=[i for i in a if key(i) not in kb]; onlyb=[i for i in b if key(i) not in ka]
                    if len(onlya)!=1 or len(onlyb)!=1: continue
                    loop=[onlya[0],shared[0],onlyb[0],shared[1]]
                    p=Pw[loop]; uv=T[loop].copy()
                    nrm=np.cross(p[1]-p[0],p[2]-p[0])
                    if np.linalg.norm(nrm)<1e-12: continue
                    nn=Nw[loop].mean(0) if Nw is not None else nrm
                    if np.dot(nn,nrm)<0: loop=[onlya[0],shared[1],onlyb[0],shared[0]]; p=Pw[loop]; uv=T[loop].copy()
                    nn=nn/(np.linalg.norm(nn)+1e-12)
                    quads.append(dict(p=p,n=nn,uv=uv,grp=path))
        for c in n.get('children',[]): visit(c,M,path)
    for s in g['scenes'][g.get('scene',0)]['nodes']: visit(s,np.eye(4))
    return quads

def gltf_texture(path):
    g=json.load(open(path))
    uri=g['images'][0]['uri']
    from PIL import Image
    import io
    return Image.open(io.BytesIO(base64.b64decode(uri.split(',',1)[1]))).convert('RGBA')

def load_obj_dir(d):
    """Multi-file exports: model_0.obj, model_1.obj ... concatenated."""
    files=sorted(glob.glob(os.path.join(d,'model_*.obj')), key=lambda p:int(os.path.basename(p)[6:-4]))
    q=[]
    for f in files: q+=load_obj(f)
    return q

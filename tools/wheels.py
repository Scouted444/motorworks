import numpy as np

def cube_groups(quads):
    """Group quads into cuboids: by their 'cube' id when the loader provides one, else 6 quads per cuboid in order."""
    out=[]
    if quads and 'cube' in quads[0]:
        by={}
        for i,q in enumerate(quads): by.setdefault(q['cube'],[]).append(i)
        for c in sorted(by):
            idx=by[c]; P=np.concatenate([quads[i]['p'] for i in idx])
            out.append(dict(idx=idx,mn=P.min(0),mx=P.max(0)))
        return out
    assert len(quads)%6==0, len(quads)
    for i in range(0,len(quads),6):
        P=np.concatenate([q['p'] for q in quads[i:i+6]])
        out.append(dict(idx=list(range(i,i+6)),mn=P.min(0),mx=P.max(0)))
    return out

def _touch(A,B,eps):
    return np.all(A['mn']-eps<=B['mx']) and np.all(B['mn']-eps<=A['mx'])

def find_wheels(quads, eps=0.04, bike=False, verbose=False):
    """Quads must be normalised: +Z = front, ground at y=0.
    Returns (wheels, cubes) with wheels = [dict(cubes=[...], x, y, z, r, width, front, side)]"""
    cubes=cube_groups(quads)
    mn=np.min([c['mn'] for c in cubes],0); mx=np.max([c['mx'] for c in cubes],0)
    half=(mx[0]-mn[0])/2; H=mx[1]-mn[1]
    xc=(mn[0]+mx[0])/2
    seeds=[]
    for i,c in enumerate(cubes):
        cx=(c['mn'][0]+c['mx'][0])/2-xc
        dy=c['mx'][1]-c['mn'][1]; dz=c['mx'][2]-c['mn'][2]
        side_ok = (abs(cx)<0.35*half) if bike else (abs(cx)>0.55*half)
        if c['mn'][1]<0.12*H and side_ok and dy<0.6*H and dz<0.45*(mx[2]-mn[2]) and dy>0.06:
            seeds.append(i)
    par={i:i for i in seeds}
    def f(a):
        while par[a]!=a: par[a]=par[par[a]]; a=par[a]
        return a
    for a in seeds:
        for b in seeds:
            if a<b and _touch(cubes[a],cubes[b],eps): par[f(a)]=f(b)
    comps={}
    for i in seeds: comps.setdefault(f(i),[]).append(i)
    comp_list=[]
    for cs in comps.values():
        bmn=np.min([cubes[i]['mn'] for i in cs],0); bmx=np.max([cubes[i]['mx'] for i in cs],0)
        comp_list.append(dict(seed=cs,mn=bmn,mx=bmx,dy=bmx[1]-bmn[1],dz=bmx[2]-bmn[2]))
    return comp_list,cubes,(mn,mx)

def build_wheels(comp_list, cubes, bike=False, expected=4):
    """Seed clusters only give a hint (centre z, x range, size). Each wheel is assumed to rest on the ground (y=0),
    so radius = half the larger of height/length of its seeds; the wheel then owns every cube centred inside that circle."""
    if not comp_list: return []
    size=lambda c: max(c['dy'],c['dz'])
    big=max(size(c) for c in comp_list)
    keep=[c for c in comp_list if size(c)>=(0.35 if bike else 0.7)*big]
    # a real wheel is not a long thin plank
    keep=[c for c in keep if 0.45<c['dz']/max(c['dy'],1e-6)<4.0 or c['dy']>0.5*big]
    wheels=[]
    for c in keep:
        R=big/2
        zc=(c['mn'][2]+c['mx'][2])/2; xc=(c['mn'][0]+c['mx'][0])/2
        halfw=max((c['mx'][0]-c['mn'][0])/2,0.04)+0.03
        own=[]
        for i,cu in enumerate(cubes):
            ctr=(cu['mn']+cu['mx'])/2
            if abs(ctr[0]-xc)>halfw: continue
            if np.hypot(ctr[1]-R,ctr[2]-zc)>R*1.0: continue
            if (cu['mx'][1]-cu['mn'][1])>2.1*R or (cu['mx'][2]-cu['mn'][2])>2.1*R: continue
            if cu['mx'][0]-cu['mn'][0]>2*halfw+0.1: continue
            own.append(i)
        if len(own)<3: continue
        wheels.append(dict(cubes=own,x=xc,y=R,z=zc,r=R,dz=2*R,width=2*halfw))
    return wheels

def pick_wheels(wheels, bike=False):
    if bike:
        wheels=sorted(wheels,key=lambda w:w['z'])
        return [wheels[-1],wheels[0]] if len(wheels)>=2 else wheels
    if len(wheels)>4:
        med=float(np.median([w['width'] for w in wheels]))
        filtered=[w for w in wheels if 0.6*med<=w['width']<=1.6*med]
        if len(filtered)>=4: wheels=filtered
    wheels=sorted(wheels,key=lambda w:(-w['z'],-w['x']))
    return wheels

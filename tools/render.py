import numpy as np
from PIL import Image
def render(quads, yaw, pitch, W=420, H=260, tex=None, color=(190,190,200), up=1):
    # camera: yaw about Y, then pitch
    ya,pa=np.radians(yaw),np.radians(pitch)
    cy,sy,cp,sp=np.cos(ya),np.sin(ya),np.cos(pa),np.sin(pa)
    allp=np.concatenate([q['p'] for q in quads]); c=(allp.min(0)+allp.max(0))/2
    ext=(allp.max(0)-allp.min(0)); scale=W*0.80/ max(np.hypot(ext[0],ext[2]),1e-6)
    img=np.zeros((H,W,3),np.uint8); img[:]=(170,190,215)
    zb=np.full((H,W),1e9)
    L=np.array([-0.4,1,-0.6]); L/=np.linalg.norm(L)
    tw=th=0
    if tex is not None: ta=np.array(tex); th,tw=ta.shape[:2]
    for q in quads:
        pts=[]
        for p in q['p']:
            x,y,z=p-c
            x1=x*cy+z*sy; z1=-x*sy+z*cy
            y2=y*cp-z1*sp; z2=y*sp+z1*cp
            pts.append((W/2+x1*scale, H*0.55-y2*scale, z2))
        lit=0.45+0.55*max(0,np.dot(q['n'],L))
        for tri in ((0,1,2),(0,2,3)):
            A,B,C=[pts[i] for i in tri]
            den=(B[1]-C[1])*(A[0]-C[0])+(C[0]-B[0])*(A[1]-C[1])
            if abs(den)<1e-9: continue
            x0=int(max(0,min(A[0],B[0],C[0]))); x1_=int(min(W-1,max(A[0],B[0],C[0])+1))
            y0=int(max(0,min(A[1],B[1],C[1]))); y1=int(min(H-1,max(A[1],B[1],C[1])+1))
            for yy in range(y0,y1+1):
                for xx in range(x0,x1_+1):
                    px,py=xx+.5,yy+.5
                    w0=((B[1]-C[1])*(px-C[0])+(C[0]-B[0])*(py-C[1]))/den
                    w1=((C[1]-A[1])*(px-C[0])+(A[0]-C[0])*(py-C[1]))/den; w2=1-w0-w1
                    if w0<-1e-3 or w1<-1e-3 or w2<-1e-3: continue
                    z=w0*A[2]+w1*B[2]+w2*C[2]
                    if z>=zb[yy,xx]: continue
                    if tex is not None and 'rgb' not in q:
                        uv=[q['uv'][i] for i in tri]; u=w0*uv[0][0]+w1*uv[1][0]+w2*uv[2][0]; v=w0*uv[0][1]+w1*uv[1][1]+w2*uv[2][1]
                        tx=int(min(tw-1,max(0,u*tw))); ty=int(min(th-1,max(0,v*th)))
                        r,g,b,a=ta[ty,tx]
                        if a<20: continue
                        col=(r,g,b)
                    else: col=q.get('rgb',color)
                    zb[yy,xx]=z; img[yy,xx]=[min(255,int(ch*lit)) for ch in col]
    return Image.fromarray(img)

"""在角色原圖之間補上中間的動作畫格，輸出到 core/mascot 的 assets。

原圖每個動作只有 4 張，直接輪播會一格一格跳。這裡先標出手腳、杯子、湯匙在每張原圖的位置，
用光流估出其他部位怎麼移動，再把前後兩張各自變形後接起來。

需要 opencv-python-headless、numpy、pillow。用法：
  python3 tools/mascot/gen_tweens.py            # 全部重做
  python3 tools/mascot/gen_tweens.py walk       # 只做名稱含 walk 的
補間張數 N 要和 MascotClip.kt 的 TWEENS 一樣。
"""
import os
import sys
from multiprocessing import Pool

import cv2
import numpy as np
from PIL import Image

ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
D=os.path.join(ROOT,'core/mascot/src/main/res/drawable-nodpi/daily_')
OUT=os.path.join(ROOT,'core/mascot/src/main/assets/mascot')
N=7
TR=[l.split('>') for l in 'wave_0>wave_1 wave_1>wave_2 wave_2>wave_3 wave_1>wave_3 meal_0>meal_1 meal_1>meal_2 meal_2>meal_3 meal_0>meal_3 water_0>water_1 water_1>water_2 water_2>water_3 water_0>water_3 walk_0>walk_1 walk_1>walk_2 walk_2>walk_3 walk_0>walk_3 sleep_0>sleep_1 sleep_1>sleep_2 sleep_2>sleep_3 wave_0>laugh cheer>laugh surprise>wave_0 apple>surprise apple>laugh apple>wave_0 cheer>surprise cheer>crown crown>wave_0'.split()]

def load(n):
    a=cv2.imread(D+n+'.webp',cv2.IMREAD_UNCHANGED).astype(np.float32); al=a[...,3:]/255
    return np.concatenate([a[...,:3]*al,a[...,3:]],2)
def gray(p):
    bg=np.array([255,120,60],np.float32)
    return cv2.cvtColor((p[...,:3]+bg*(1-p[...,3:]/255)).clip(0,255).astype(np.uint8),cv2.COLOR_BGR2GRAY)
def flow(a,b):
    d=cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM)
    d.setFinestScale(0);d.setPatchSize(12);d.setPatchStride(3);d.setVariationalRefinementIterations(10);d.setGradientDescentIterations(50)
    d.setVariationalRefinementAlpha(40)
    return cv2.GaussianBlur(d.calc(gray(a),gray(b),None),(0,0),3)
G=np.stack(np.meshgrid(np.arange(384),np.arange(384)),-1).astype(np.float32)
def samp(p,m): return cv2.remap(p,m[...,0],m[...,1],cv2.INTER_LINEAR,borderMode=cv2.BORDER_CONSTANT)

# 以下座標量自 250×250 的縮圖，乘上 K 換回 384×384。
K=1.536
A=['kaka','cat','shiba','penguin','bunny','bear','fox','panda']
def T(s): return dict(zip(A,[[tuple(map(float,p.split(','))) for p in c.split()] for c in s.split('|')]))
# points per pose, in 250-unit cells
arms={
'wave_0':T('85,160 132,162|98,182 137,182|105,170 152,170|90,160 158,165|100,165 155,165|95,160 150,160|100,170 148,172|92,160 150,160'),
'wave_1':T('85,160 141,139|98,182 148,150|105,170 158,142|90,160 178,140|100,165 162,148|95,160 165,148|100,170 157,145|92,160 168,135'),
'wave_2':T('88,160 155,110|98,182 162,120|105,170 164,118|90,160 172,118|100,165 160,130|95,160 162,122|100,170 162,122|92,160 172,118'),
'wave_3':T('88,160 178,124|98,182 185,117|105,170 185,108|90,160 185,108|100,165 175,145|95,160 185,120|100,170 187,120|92,160 188,120'),
'cheer':T('58,102 185,102|70,118 178,115|72,102 186,102|58,105 192,105|80,120 182,120|66,108 186,108|66,107 186,107|62,105 190,105'),
'crown':T('70,60 165,60|98,182 137,182|105,170 152,170|90,160 158,165|100,165 155,165|95,160 150,160|100,170 148,172|92,160 150,160'),
}
arms['laugh']={**arms['wave_0'],'kaka':arms['wave_2']['kaka']}
glass={'water_0':T('107,178|115,175|102,168|110,175|110,175|106,168|102,168|104,162'),
'water_1':T('97,150|112,152|95,140|102,142|98,152|94,145|95,150|90,140'),
'water_2':T('87,115|110,125|82,106|95,110|88,120|80,113|80,115|85,112')}
glass['water_3']=glass['water_0']
spoon={'meal_1':T('98,145|113,142|88,137|97,140|100,148|98,145|93,140|97,140'),
'meal_2':T('85,108|114,125|92,120|97,128|97,125|88,118|90,118|92,118')}
arms['laugh']['kaka']=arms['wave_2']['kaka']
_a=lambda i:{'kaka':[],'cat':[],'shiba':[],'penguin':[[(158,160)],[(135,158)]][i],'bunny':[[(160,155)],[(135,155)]][i],'bear':[[(172,155)],[(135,155)]][i],'fox':[[(152,160)],[(138,158)]][i],'panda':[[(168,152)],[(132,150)]][i]}
walk={'walk_0':T('74,204 178,215|70,204 147,215|66,202 170,210|80,202 145,216|88,203 155,214|80,202 150,216|83,200 138,215|85,200 160,212'),
'walk_1':T('92,214 175,215|103,215 135,215|95,212 125,212|103,217 137,217|112,216 133,216|103,214 138,214|108,214 127,215|105,215 145,215'),
'walk_2':T('82,210 174,214|68,203 145,214|65,186 178,205|88,200 150,215|90,204 155,212|90,200 152,216|90,202 150,214|100,195 162,212')}
for k,i in (('walk_0',0),('walk_1',1),('walk_2',0)):
    for m in A: walk[k][m]=walk[k][m]+[tuple(map(float,p)) for p in _a(i)[m]]
walk['walk_3']=walk['walk_1']
paw={'meal_2':T('62,132|88,138|58,136|66,140|75,140|65,140|62,133|68,140'),
'meal_3':T('68,152|86,160|72,154|72,160|80,160|72,156|67,155|70,158')}
def pts(m,x,y):
    for d,r in ((arms,26),(glass,34),(spoon,24),(walk,17),(paw,26)):
        if x in d and y in d: return [(np.array(p)*K,np.array(q)*K,r) for p,q in zip(d[x][m],d[y][m])]
    return []
def gflow(a,b,ps):
    f=flow(a,b); init=f.copy()
    act=[(p,q,r) for p,q,r in ps if np.hypot(*(q-p))>6]
    if not act: return f
    for p,q,r in act:
        w=np.exp(-((G-p.astype(np.float32))**2).sum(-1)/(2*r*r))[...,None]
        w=np.clip(w*1.6,0,1)
        init=init*(1-w)+(q-p).astype(np.float32)*w
    d=cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM)
    d.setFinestScale(0);d.setPatchSize(16);d.setPatchStride(4);d.setVariationalRefinementIterations(10);d.setVariationalRefinementAlpha(40)
    # warp b back by init, solve the residual
    bw=samp(b,G+init); r=d.calc(gray(a),gray(bw),None)
    r=cv2.GaussianBlur(np.clip(r,-14,14),(0,0),4)
    return cv2.GaussianBlur(samp(init,G+r)+r,(0,0),3)
def tween2(m,x,y,ts,f=None,g=None):
    a,b=load(m+'_'+x),load(m+'_'+y)
    ps=pts(m,x,y); f=gflow(a,b,ps); g=gflow(b,a,[(q,p,r) for p,q,r in ps]); out=[]
    for t in ts:
        u=G.copy();v=G.copy()
        for _ in range(12):
            u=.5*u+.5*(G-t*samp(f,u)); v=.5*v+.5*(G-(1-t)*samp(g,v))
        w=np.clip((t-.5)*3+.5,0,1)
        out.append(samp(a,u)*(1-w)+samp(b,v)*w)
    return a,out,b
def job(a):
    m,x,y=a; cv2.setNumThreads(1)
    os.makedirs(f'{OUT}/{m}',exist_ok=True)
    if (x,y)==('water_2','water_3'):
        # 杯子放下的距離太遠，經過 water_1 走比較順。
        k,o1,_=tween2(m,'water_1','water_2',[.75,.5,.25]); _,o2,_=tween2(m,'water_0','water_1',[.75,.5,.25])
        o=o1+[k]+o2
    else: A,o,b=tween2(m,x,y,[(i+1)/(N+1) for i in range(N)])
    for i,p in enumerate(o):
        al=p[...,3:]; q=np.concatenate([np.where(al>0,p[...,:3]*255/np.maximum(al,1),0),al],2).clip(0,255).round().astype(np.uint8)
        q[q[...,3]<6]=0
        Image.fromarray(cv2.cvtColor(q,cv2.COLOR_BGRA2RGBA)).save(f'{OUT}/{m}/{x}-{y}-{i+1}.webp','WEBP',quality=55,alpha_quality=70,method=4)
if __name__=='__main__':
    with Pool() as p: p.map(job,[(m,x,y) for m in A for x,y in TR if len(sys.argv)<2 or any(k in x+y for k in sys.argv[1:])])

"""從角色畫格估出帽子要戴的位置（頭頂中心與頭寬），產生 HatAnchors.kt。

需要 pillow、numpy、scipy。用法：python3 tools/mascot/gen_hat_anchors.py
"""
import glob
import os

import numpy as np
from PIL import Image
from scipy import ndimage as N

ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
D=os.path.join(ROOT,'core/mascot/src/main/res/drawable-nodpi/')
out={}
def scarf(im):
    h=np.asarray(im.convert('RGB').convert('HSV')).astype(int); a=np.asarray(im)[...,3]
    H=h[...,0]*360/255
    return (H>58)&(H<140)&(h[...,1]>45)&(a>100)
for f in sorted(glob.glob(D+'daily_*.webp')):
    n=os.path.basename(f)[6:-5]
    if 'sleep' in n or 'crown' in n: continue
    im=Image.open(f).convert('RGBA'); a=np.asarray(im)[...,3]>128
    l,c=N.label(a); s=N.sum(a,l,range(1,c+1)); body=l==1+int(np.argmax(s))
    g=scarf(im)&body
    ys,xs=np.nonzero(g); 
    # 圍巾本體（去掉右邊的結）最上緣
    ylim=int(np.percentile(ys,12))
    head=body.copy(); head[ylim:]=False
    hy,hx=np.nonzero(head)
    if n.split('_',1)[1]=='cheer':   # 去掉舉起的手
        L,cc=N.label(N.binary_erosion(head,iterations=6)); S=N.sum(head,L,range(1,cc+1)); head=L==1+int(np.argmax(S)); hy,hx=np.nonzero(head)
    low=hy>hy.min()+0.45*(ylim-hy.min())
    cx=np.median(hx[low]) ; w=np.ptp(hx[low])
    col=np.nonzero(body[:,int(cx)])[0].min()
    if n.startswith('bunny'):  # 帽子戴在兩耳之間的額頭，不是耳尖
        rows=head.sum(1); col=min(np.nonzero(rows>0.8*rows.max())[0].min(),162)-w*.13
    if n.startswith('kaka') and 'cheer' not in n: cx+=w*.09  # 嘴巴朝左，頭頂偏右
    if 'cheer' in n: col-=w*.03
    out[n]=(round(float(cx)),int(col),int(w))
lines=['package app.fitbite.core.mascot','','// 由 tools/mascot/gen_hat_anchors.py 產生，請勿手動修改。','',
'/** 帽子位置：頭頂中心 (x, y) 與頭寬，單位是 384×384 畫格的像素。 */',
'internal data class HatAnchor(val x: Int, val y: Int, val width: Int)','',
'/** 睡覺和戴皇冠的畫格沒有列在這裡，代表不戴帽子。 */',
'internal val hatAnchors: Map<Int, HatAnchor> = mapOf(']
lines+=[f'    R.drawable.daily_{k} to HatAnchor({v[0]}, {v[1]}, {v[2]}),' for k,v in out.items()]+[')']
open(os.path.join(ROOT,'core/mascot/src/main/kotlin/app/fitbite/core/mascot/HatAnchors.kt'),'w',encoding='utf-8').write('\n'.join(lines)+'\n')

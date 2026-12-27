"""把一張 4×4 的對戰圖切成 16 格，對齊腳底和大小，輸出 tools/mascot/battle/battle_<角色>_<動作>_<0–3>.webp。

切完再跑 gen_pixel.py 轉成對戰用的像素版，並在 BattleFrames.kt 和 web/src/arena.js 的 DRAWN 加上這隻。

需要 numpy、pillow、scipy。用法：python3 tools/mascot/gen_battle.py <角色> <圖.png>
圖由上到下是攻擊、放招、受傷、倒下，每列從左到右四格，背景透明。
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi')
OUT = os.path.join(ROOT, 'tools/mascot/battle')
ROWS = ['attack', 'cast', 'hurt', 'down']
SIZE = 384
FOOT = 351   # 腳底在 384 畫格裡的高度，和平常的圖一樣
# 站著的格子，用來量這隻多高。
STANDING = [(0, 3), (1, 0), (1, 3), (2, 0), (2, 3), (3, 0)]


def main(pet, path):
    a = np.array(Image.open(path).convert('RGBA')).astype(np.float32)
    # 生成的圖背景常有一層很淡的霧，本體又差一點不到全不透明。
    a[..., 3] = np.clip((a[..., 3] - 40) / (225 - 40), 0, 1) * 255
    h, w = a.shape[:2]
    solid = a[..., 3] > 100
    labels, n = ndimage.label(solid)
    size = ndimage.sum(solid, labels, range(1, n + 1))
    keep = [i + 1 for i, s in enumerate(size) if s > w * h / 16 * .08]
    if len(keep) != 16:
        raise SystemExit(f'應該有 16 隻，找到 {len(keep)} 隻')
    cells = {}
    for i in keep:
        y, x = ndimage.center_of_mass(labels == i)
        cells[int(y * 4 / h), int(x * 4 / w)] = i
    if len(cells) != 16:
        raise SystemExit('有角色跑出自己的格子')
    boxes = {k: ndimage.find_objects((labels == i).astype(int))[0] for k, i in cells.items()}
    usual = np.array(Image.open(f'{RES}/daily_{pet}_wave_0.webp').convert('RGBA'))[..., 3] > 128
    ys = np.where(usual.any(1))[0]
    tall = np.median([boxes[k][0].stop - boxes[k][0].start for k in STANDING])
    scale = (ys[-1] - ys[0]) / tall
    # 趴下或跳起來比較寬，也不能超出畫格。
    scale = min(scale, (SIZE - 12) / max(b[1].stop - b[1].start for b in boxes.values()))
    for (r, c), i in sorted(cells.items()):
        ground = max(boxes[r, k][0].stop for k in range(4))
        ground = ground if (r, c) == (0, 1) else boxes[r, c][0].stop   # 只有跳起來那格離地
        near = ndimage.binary_dilation(labels == i, iterations=3)
        cell = a.copy()
        cell[..., 3] *= near
        yy, xx = boxes[r, c]
        pad = 4
        y0, x0 = max(0, yy.start - pad), max(0, xx.start - pad)
        crop = Image.fromarray(cell[y0:yy.stop + pad, x0:xx.stop + pad].astype(np.uint8), 'RGBA')
        crop = crop.convert('RGBa').resize((round(crop.width * scale), round(crop.height * scale)), Image.LANCZOS).convert('RGBA')
        out = Image.new('RGBA', (SIZE, SIZE))
        left = SIZE / 2 - ((xx.start + xx.stop) / 2 - x0) * scale
        top = FOOT - (ground - y0) * scale
        out.paste(crop, (round(left), round(top)))
        out.save(f'{OUT}/battle_{pet}_{ROWS[r]}_{c}.webp', 'WEBP', quality=86, alpha_quality=100, method=4)
    print(pet, f'放大 {scale:.2f} 倍')


if __name__ == '__main__':
    main(*sys.argv[1:])

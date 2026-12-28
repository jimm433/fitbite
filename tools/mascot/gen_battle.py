"""把每隻四張 2×2 的對戰圖切成 16 格，對齊腳底和大小，輸出 tools/mascot/battle/battle_<角色>_<動作>_<0–3>.webp。

切完再跑 gen_pixel.py 轉成對戰用的像素版。

需要 numpy、pillow、scipy。用法：python3 tools/mascot/gen_battle.py <Battle 資料夾> [角色...]
資料夾裡是 <角色>/<角色>_{attack,skill,hurt,down}.png，每張 768×768、背景透明，先左右再上下。
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi')
OUT = os.path.join(ROOT, 'tools/mascot/battle')
PETS = ['kaka', 'cat', 'shiba', 'penguin', 'bunny', 'bear', 'fox', 'panda', 'mochi']
MOVES = {'attack': 'attack', 'cast': 'skill', 'hurt': 'hurt', 'down': 'down'}
SIZE = 384
FOOT = 351   # 腳底在 384 畫格裡的高度，和平常的圖一樣
# 站著的格子，用來量這隻多高。
STANDING = [('attack', 3), ('cast', 0), ('cast', 3), ('hurt', 0), ('hurt', 3), ('down', 0)]


def clean(cell):
    """去掉背景很淡的霧，只留角色本體。"""
    a = np.array(cell).astype(np.float32)
    a[..., 3] = np.clip((a[..., 3] - 40) / (225 - 40), 0, 1) * 255
    labels, n = ndimage.label(a[..., 3] > 100)
    size = ndimage.sum(labels > 0, labels, range(1, n + 1))
    a[..., 3] *= ndimage.binary_dilation(labels == np.argmax(size) + 1, iterations=3)
    return Image.fromarray(a.astype(np.uint8), 'RGBA')


def main(src, pet):
    cells = {}
    for move, name in MOVES.items():
        sheet = Image.open(f'{src}/{pet}/{pet}_{name}.png').convert('RGBA')
        for i in range(4):
            x, y = i % 2 * SIZE, i // 2 * SIZE
            cells[move, i] = clean(sheet.crop((x, y, x + SIZE, y + SIZE)))
    boxes = {k: c.getchannel('A').point(lambda v: 255 * (v > 100)).getbbox() for k, c in cells.items()}
    usual = Image.open(f'{RES}/daily_{pet}_wave_0.webp').convert('RGBA').getchannel('A').point(lambda v: 255 * (v > 128)).getbbox()
    tall = np.median([boxes[k][3] - boxes[k][1] for k in STANDING])
    # 趴下或跳起來比較寬，也不能超出畫格。
    scale = min((usual[3] - usual[1]) / tall, (SIZE - 12) / max(b[2] - b[0] for b in boxes.values()))
    for (move, i), cell in cells.items():
        b = boxes[move, i]
        n = round(SIZE * scale)
        big = cell.convert('RGBa').resize((n, n), Image.LANCZOS).convert('RGBA')
        out = Image.new('RGBA', (SIZE, SIZE))
        out.paste(big, (round(SIZE / 2 - (b[0] + b[2]) / 2 * scale), round(FOOT - b[3] * scale)))
        out.save(f'{OUT}/battle_{pet}_{move}_{i}.webp', 'WEBP', quality=86, alpha_quality=100, method=4)
    print(pet, f'放大 {scale:.2f} 倍')


if __name__ == '__main__':
    for name in sys.argv[2:] or PETS:
        main(sys.argv[1], name)

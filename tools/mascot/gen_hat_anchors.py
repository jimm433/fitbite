"""產生 HatAnchors.kt：每一格角色的帽子要戴在哪裡、多大、歪幾度。

每個姿勢的第一張由人工標出頭頂位置（KEYS），同一動作的其他張用光流跟著頭移動。
需要 opencv-python-headless、numpy。用法：python3 tools/mascot/gen_hat_anchors.py
"""
import os

import cv2
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
D = os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi/daily_')
OUT = os.path.join(ROOT, 'core/mascot/src/main/kotlin/app/fitbite/core/mascot/HatAnchors.kt')

# 帽口半徑（像素）
SIZE = dict(kaka=36, cat=38, shiba=37, bunny=33, bear=38, fox=34, panda=38)

# 雙耳中間的頭頂 x,y,順時針歪幾度；座標是 384×384 畫格的像素。
NAMES = 'wave_0 laugh cheer surprise apple meal_0 meal_2 walk_0 water_0 water_2 sleep_0'.split()
KEYS = {
    'kaka': '172,60,-10 172,60,-10 180,68,-6 205,58,14 166,67,-13 178,69,-6 182,69,-6 155,94,-8 178,71,-6 190,65,-2 142,168,-10',
    'cat': '195,72,0 181,75,0 204,75,0 191,75,0 188,75,0 183,82,0 182,82,0 168,90,4 185,83,0 180,82,3 134,198,-8',
    'shiba': '197,75,0 180,73,0 200,72,0 191,73,0 180,73,-4 201,88,5 205,87,5 172,98,6 195,88,4 210,83,8 130,190,-5',
    'bunny': '198,105,3 186,105,3 199,100,0 195,103,0 188,105,0 203,113,10 205,113,10 208,118,15 207,116,14 222,110,20 170,187,10',
    'bear': '190,61,0 190,58,0 192,64,0 190,62,0 187,63,0 195,77,2 196,77,2 200,78,4 195,78,2 211,78,6 140,185,-8',
    'fox': '195,83,0 184,81,0 192,80,0 198,81,0 188,82,0 197,92,3 200,92,3 183,105,4 196,91,3 212,82,8 128,180,-8',
    'panda': '188,62,0 189,61,0 194,63,0 195,63,0 180,63,-3 207,70,4 213,70,4 199,72,4 207,73,4 235,75,10 108,190,-14',
}
# 這兩隻沒有耳朵，直接標每張的頭頂 x,y（和歪幾度）。戴皇冠的 reward、other_3 不用標。
PLACES = {
    'mochi': (42, {
        'wave': [(186, 134), (185, 134), (184, 134), (178, 134)],
        'meal': [(186, 120), (186, 120), (186, 120), (186, 120)],
        'water': [(186, 120), (186, 120), (186, 120), (186, 120)],
        'walk': [(186, 114), (186, 115), (186, 116), (186, 116)],
        'sleep': [(186, 160), (186, 152), (186, 142), (186, 136)],
        'cheer': [(186, 132), (186, 132), (186, 132), (186, 132)],
        'fruit': [(186, 132), (186, 129), (186, 129), (186, 132)],
    }),
    'penguin': (39, {
        'wave': [(187, 72), (188, 71), (185, 71, -2), (180, 71, -3)],
        'meal': [(196, 77, 2), (200, 77, 2), (201, 76, 3), (197, 77, 2)],
        'water': [(193, 75, 2), (195, 75, 2), (201, 75, 5), (195, 75, 2)],
        'walk': [(191, 80, 2), (192, 80, 2), (190, 82, 2), (190, 80, 2)],
        'sleep': [(155, 189, -4), (156, 178, -2), (155, 172, -2), (154, 188, -4)],
        'cheer': [(187, 70), (188, 70), (190, 70), (187, 70)],
        'other': [(188, 65), (188, 68), (183, 71, -4)],
    }),
}
# 臉朝左的畫格用轉向的帽子。
FRONT = {'wave_0', 'laugh', 'cheer', 'surprise', 'apple', 'sleep_0'}
ALWAYS_FRONT = {'cat': {'meal_0', 'meal_2', 'water_0', 'water_2'}}
FOLLOW = {'wave_0': ['wave_1', 'wave_2', 'wave_3'], 'meal_0': ['meal_1', 'meal_3'], 'walk_0': ['walk_1', 'walk_2', 'walk_3'],
          'water_0': ['water_1', 'water_3'], 'sleep_0': ['sleep_1', 'sleep_2', 'sleep_3']}


def gray(name):
    a = cv2.imread(D + name + '.webp', cv2.IMREAD_UNCHANGED).astype(np.float32)
    al = a[..., 3:] / 255
    return cv2.cvtColor((a[..., :3] * al + np.array([255, 120, 60]) * (1 - al)).astype(np.uint8), cv2.COLOR_BGR2GRAY)


def follow(mascot, key, other, x, y, angle):
    """頭頂附近的點從 key 移到 other，算出平移和旋轉。"""
    a, b = gray(f'{mascot}_{key}'), gray(f'{mascot}_{other}')
    f = cv2.DISOpticalFlow_create(cv2.DISOPTICAL_FLOW_PRESET_MEDIUM).calc(a, b, None)
    gx, gy = np.meshgrid(np.arange(x - 60, x + 61, 4), np.arange(y - 25, y + 50, 4))
    p = np.stack([gx.ravel(), gy.ravel()], 1).clip(0, 383)
    q = p + f[p[:, 1], p[:, 0]]
    m, _ = cv2.estimateAffinePartial2D(p.astype(np.float32), q.astype(np.float32), ransacReprojThreshold=1.5)
    nx, ny = m @ (x, y, 1)
    turn = np.degrees(np.arctan2(m[1, 0], m[0, 0]))
    return round(nx), round(ny), round(angle + float(np.clip(turn, -12, 12)))


def main():
    rows = {}
    for mascot, text in KEYS.items():
        for name, item in zip(NAMES, text.split()):
            x, y, angle = map(int, item.split(','))
            side = name not in FRONT and name not in ALWAYS_FRONT.get(mascot, ())
            side = side or (mascot == 'kaka' and name != 'cheer')
            r = round(SIZE[mascot] * (.92 if name.startswith('walk') else 1))
            rows[f'{mascot}_{name}'] = (x, y, r, angle, side)
            for other in FOLLOW.get(name, ()):
                rows[f'{mascot}_{other}'] = (*follow(mascot, name, other, x, y, angle)[:2], r, follow(mascot, name, other, x, y, angle)[2], side)
    for mascot, (radius, poses) in PLACES.items():
        for name, places in poses.items():
            side = mascot == 'penguin' and name in ('meal', 'water', 'walk')
            r = round(radius * (.92 if side and name == 'walk' else 1))
            for i, (x, y, *angle) in enumerate(places):
                rows[f'{mascot}_{name}_{i}'] = (x, y, r, angle[0] if angle else 0, side)
    lines = ['package app.fitbite.core.mascot', '', '// 由 tools/mascot/gen_hat_anchors.py 產生，請勿手動修改。', '',
             '/**',
             ' * 帽子位置：雙耳中間的頭頂 ([x], [y])、帽口半徑 [radius]，單位是 384×384 畫格的像素；',
             ' * [angle] 是順時針歪幾度，[side] 表示臉朝左、要用轉向的帽子。',
             ' */',
             'internal data class HatAnchor(val x: Int, val y: Int, val radius: Int, val angle: Int, val side: Boolean)', '',
             '/** 戴皇冠的畫格沒有列在這裡，代表不另外戴帽子。 */',
             'internal val hatAnchors: Map<Int, HatAnchor> = mapOf(']
    lines += [f"    R.drawable.daily_{k} to HatAnchor({x}, {y}, {r}, {a}, {'true' if s else 'false'})," for k, (x, y, r, a, s) in sorted(rows.items())]
    with open(OUT, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines + [')']) + '\n')


if __name__ == '__main__':
    main()

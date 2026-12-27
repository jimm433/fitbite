"""產生對戰的像素場地：每個屬性一張地景（200×190，地平線在第 80 列）和一條會飄的雲（200×30）。

需要 numpy、pillow。用法：python3 tools/mascot/gen_fields.py
圖很小，畫的時候一格放大成好幾點，不要平滑。
"""
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi')
W, H, HORIZON = 200, 190, 80
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16


def rgb(s):
    return np.array([int(s[i:i + 2], 16) for i in (0, 2, 4)], np.uint8)


class Art:
    def __init__(self, h, seed):
        self.a = np.zeros((h, W, 4), np.uint8)
        self.r = np.random.default_rng(seed)

    def dot(self, x, y, color):
        x, y = int(x) % W, int(y)
        if 0 <= y < self.a.shape[0]:
            self.a[y, x] = [*rgb(color), 255]

    def row(self, x0, x1, y, color):
        for x in range(int(x0), int(x1)):
            self.dot(x, y, color)

    def sprite(self, x, y, rows, colors):
        """左下角放在 (x, y)；空白是透明。"""
        for j, line in enumerate(rows):
            for i, ch in enumerate(line):
                if ch in colors:
                    self.dot(x + i, y - len(rows) + 1 + j, colors[ch])

    def bands(self, y0, y1, colors):
        """由上到下換色，交界用網點過渡。"""
        for y in range(y0, y1):
            t = (y - y0) / max(1, y1 - y0) * (len(colors) - 1)
            for x in range(W):
                k = int(t + BAYER[y % 4, x % 4] * .999)
                self.dot(x, y, colors[min(k, len(colors) - 1)])

    def ridge(self, base, tall, colors, freq, snow=None, sharp=False):
        """一排山：亮面朝左、暗面朝右，左右兩邊接得起來。"""
        x = np.arange(W) / W * 2 * np.pi
        phase = self.r.uniform(0, 6.28, 4)
        f = sum(np.sin(x * freq * (k + 1) + phase[k]) / (k + 1) for k in range(3))
        if sharp:
            f = sum(np.abs((np.arange(W) * freq * (k + 1) / W + phase[k]) % 1 * 2 - 1) / (k + 1) for k in range(3))
        f = (f - f.min()) / (f.max() - f.min())
        top = (base - tall * (.35 + .65 * f)).astype(int)
        for i in range(W):
            slope = top[(i + 2) % W] - top[i - 2]
            for y in range(top[i], base):
                c = colors[0] if slope < 0 else colors[1]
                if y == top[i] and len(colors) > 2:
                    c = colors[2]
                if snow and y - top[i] < 4 + (i * 7 % 3) and top[i] < base - tall * .62:
                    c = snow[0] if slope < 0 else snow[1]
                self.dot(i, y, c)
        return top

    def floor(self, colors, stripe):
        """往前越來越寬的橫條地板，加上雜點。"""
        y, wide, k = HORIZON, 3, 0
        while y < H:
            for yy in range(y, min(H, y + wide)):
                for x in range(W):
                    edge = yy == y and BAYER[yy % 4, x % 4] > .5
                    self.dot(x, yy, colors[(k + edge) % 2])
            y, wide, k = y + wide, int(wide * 1.35) + 1, k + 1
        for _ in range(330):
            yy = int(HORIZON + (H - HORIZON) * self.r.random() ** .7)
            xx = self.r.integers(W)
            n = 1 + (yy - HORIZON) // 28
            self.row(xx, xx + n, yy, stripe[self.r.integers(len(stripe))])

    def scatter(self, n, y0, y1, rows_list, colors, gap=9):
        used = []
        for _ in range(n * 12):
            x, y = int(self.r.integers(W)), int(self.r.integers(y0, y1))
            if all(abs(x - a) > gap or abs(y - b) > gap / 2 for a, b in used):
                used.append((x, y))
            if len(used) == n:
                break
        for x, y in sorted(used, key=lambda p: p[1]):
            self.sprite(x, y, rows_list[self.r.integers(len(rows_list))], colors)

    def save(self, name):
        Image.fromarray(self.a, 'RGBA').save(f'{OUT}/{name}.png', optimize=True)


TREE = ['    dd    ', '   dggd   ', '  dgllgd  ', '  dglggd  ', ' dgllgggd ', ' dglggggd ', 'dgllgggggd', 'dglggggggd', ' ddggggdd ', '   dttd   ', '    tt    ']
PINE = ['   d   ', '  dld  ', '  dgd  ', ' dlggd ', ' dgggd ', 'dlggggd', 'dggggd ', '  dtd  ']
TUFT = [['l  l', 'gl g', ' gg '], ['l l', 'glg'], [' l ', 'l g', 'gg ']]
FLOWER = [[' p ', 'pyp', ' p ', ' g '], ['p', 'g']]
PALM = ['  ggg   ggg ', ' gllgg ggllg', 'gl  gglg   g', 'g  ggtlgg   ', '  gl t  lg  ', ' gg  t   gg ', '     t      ', '    tt      ', '    t       ', '    tt      ', '     t      ', '     tt     ']
ROCK = [['  aaa  ', ' alabb ', 'aabbbbc', 'abbbbcc'], [' aa ', 'albb', 'abbc']]
CRYSTAL = [['  l  ', ' lmd ', ' lmd ', 'llmdd', 'lmmdd', ' mmd '], [' l ', 'lmd', 'lmd', 'mmd']]
CACTUS = ['  gg  ', '  lg  ', 'g lg  ', 'lglg g', ' llg g', '  lgg ', '  lg  ', '  lg  ']
SHELL = [['ppp', 'lpl'], [' s ', 'sss', 's s']]
PUFFS = ['     wwww      ', '  wwwwwwwww    ', ' wwwwwwwwwwww  ', 'wwwwwwwwwwwwwww', 'ssswwwsssswwsss', '  sssss  sssss ']
SMALL = ['   www   ', ' wwwwwww ', 'wwwwwwwww', ' sss sss ']


def clouds(name, seed, light, shade, n=6):
    a = Art(30, seed)
    for i in range(n):
        rows = PUFFS if i % 2 == 0 else SMALL
        a.sprite(int(i * W / n + a.r.integers(0, 14)), int(a.r.integers(8, 28)), rows, {'w': light, 's': shade})
    a.save(f'field_{name}_cloud')


def grass():
    a = Art(H, 3)
    a.bands(0, HORIZON, ['4aa8f0', '6cc0f8', '96d8fc', 'c6eefc', 'eafaf4'])
    a.ridge(HORIZON, 34, ['8cc4d8', '74aeca', 'a8d8e4'], 2)
    a.ridge(HORIZON, 18, ['5cb878', '469e68', '7cd08c'], 3)
    for i in range(12):
        a.sprite(int(i * 17 + a.r.integers(0, 6)), HORIZON + 1 + i % 2, TREE, {'d': '1f6b45', 'g': '3a9a56', 'l': '6cc46a', 't': '7a5030'})
    a.floor(['7ccc58', '6cbc4c'], ['94dc68', '5aa840', '94dc68'])
    a.scatter(34, HORIZON + 6, H, TUFT, {'l': 'a4e874', 'g': '479838'}, 12)
    a.scatter(16, HORIZON + 8, H, FLOWER, {'p': 'ffffff', 'y': 'ffd83d', 'g': '479838'}, 16)
    a.scatter(8, HORIZON + 8, H, FLOWER, {'p': 'ff8fb0', 'y': 'fff0a0', 'g': '479838'}, 18)
    a.save('field_grass')
    clouds('grass', 1, 'ffffff', 'cfeafa')


def fire():
    a = Art(H, 8)
    a.bands(0, HORIZON, ['2c1036', '541a3c', '8e2a34', 'd24e2c', 'ff9040'])
    a.ridge(HORIZON, 26, ['54203a', '441830', '6c2c44'], 3, sharp=True)
    # 火山
    cx, wide = 128, 52
    for y in range(28, HORIZON):
        half = 9 + (y - 28) * wide / (HORIZON - 28) * .92
        a.row(cx - half, cx - half * .1, y, '5e2c34')
        a.row(cx - half * .1, cx + half, y, '40202c')
        if (y * 5) % 7 < 3:
            a.dot(cx - half + 2, y, '7c3c3c')
    a.row(cx - 9, cx + 9, 28, 'ffd24a')
    a.row(cx - 8, cx + 8, 29, 'ff8a2a')
    for k, (dx, end) in enumerate([(-4, 58), (3, 72), (7, 50)]):
        x = cx + dx
        for y in range(29, end):
            x += [0, 0, -1, 1, 0][int(a.r.integers(5))]
            a.dot(x, y, 'ffd24a' if y < 36 else 'ff8a2a')
            a.dot(x + 1, y, 'e5441f')
    a.floor(['6a3438', '5c2c34'], ['7e4240', '4a2230', '4a2230'])
    # 岩漿縫
    for _ in range(11):
        x, y = int(a.r.integers(W)), int(a.r.integers(HORIZON + 8, H - 4))
        n = 6 + (y - HORIZON) // 6
        for _ in range(n):
            a.row(x - 1, x + 3, y + 1, '3a1626')
            a.row(x, x + 2, y, 'ffb03a' if a.r.random() < .5 else 'ff6a24')
            x += 2
            y += int(a.r.integers(-1, 2))
    a.scatter(20, HORIZON + 6, H, ROCK, {'a': '8a5450', 'l': 'b07468', 'b': '4e2a34', 'c': '361a28'}, 16)
    a.save('field_fire')
    clouds('fire', 5, '5c2844', '3e1a34')


def water():
    a = Art(H, 12)
    a.bands(0, 58, ['38a0ec', '64bcf6', '98dafa', 'd4f4fa'])
    a.ridge(60, 9, ['70c0b0', '5aa89e'], 2)
    a.bands(58, HORIZON + 4, ['2c86d8', '2f98dc', '44b4e0', '74d6e4'])
    for _ in range(80):
        y = int(a.r.integers(59, HORIZON + 2))
        x = int(a.r.integers(W))
        a.row(x, x + 2 + (y - 58) // 5, y, 'c4f2f8' if a.r.random() < .5 else '1f74c4')
    a.floor(['f4dca4', 'ecd098'], ['fce8b8', 'dcbc80', 'dcbc80'])
    for x in range(W):   # 浪花邊
        e = HORIZON + 3 + int(round(1.6 * np.sin(x / W * 2 * np.pi * 7)))
        for y in range(HORIZON - 1, e):
            a.dot(x, y, '74d6e4')
        a.dot(x, e, 'ffffff')
        a.dot(x, e + 1, 'ffffff')
        a.dot(x, e + 2, 'd8b880')
    for x in (30, 44, 150, 168):
        a.sprite(x, HORIZON + 10 + x % 5, PALM, {'g': '2c9058', 'l': '64c864', 't': '9a6a3c'})
    a.scatter(12, HORIZON + 14, H, SHELL, {'p': 'ff9a8a', 'l': 'ffd0c0', 's': 'ff8450'}, 18)
    a.scatter(6, HORIZON + 14, H, ROCK, {'a': 'b8b0a8', 'l': 'dcd6cc', 'b': '8c8884', 'c': '686670'}, 24)
    a.save('field_water')
    clouds('water', 9, 'ffffff', 'c4e8fa')


def earth():
    a = Art(H, 21)
    a.bands(0, HORIZON, ['f09a5c', 'f8b46c', 'fccc88', 'fee6b4'])
    a.ridge(HORIZON, 22, ['e0a070', 'd09064', 'ecb484'], 2)
    for cx, wide, top in ((22, 26, 34), (92, 17, 46), (165, 32, 28)):   # 平頂山
        for y in range(top, HORIZON):
            half = wide * (.62 + .1 * ((y - top) // 9) + (.02 * (y % 3)))
            layer = (y - top) // 5 % 3
            a.row(cx - half, cx + half * .25, y, ['cc6c40', 'd87c4c', 'bc5c38'][layer])
            a.row(cx + half * .25, cx + half, y, ['a04c34', 'ac583c', '944430'][layer])
        a.row(cx - wide * .62, cx + wide * .62, top, 'f0a468')
    a.floor(['e0a864', 'd49a58'], ['ecbc78', 'bc8048', 'bc8048'])
    for x in (56, 118, 192):
        a.sprite(x, HORIZON + 5 + x % 7, CACTUS, {'g': '3c7c48', 'l': '68ac5c'})
    a.scatter(22, HORIZON + 6, H, ROCK, {'a': 'c08858', 'l': 'eab880', 'b': '986040', 'c': '704430'}, 16)
    a.scatter(12, HORIZON + 8, H, TUFT, {'l': 'c0b050', 'g': '8c8038'}, 18)
    a.save('field_earth')
    clouds('earth', 13, 'fff0d0', 'f8d0a0', 5)


def bolt():
    a = Art(H, 30)
    a.bands(0, HORIZON, ['140e34', '221650', '3a2478', '5c38a0', '8a58c0'])
    for _ in range(60):
        a.dot(a.r.integers(W), a.r.integers(0, 56), ['ffffff', 'b0a0f0', 'ffe88a'][int(a.r.integers(3))])
    for y in range(-11, 12):   # 月亮
        half = (121 - y * y) ** .5
        a.row(44 - half, 44 + half, 24 + y, 'fff0b0')
        a.row(44 + half * .5, 44 + half, 24 + y, 'e8cc88')
    for x, y in ((40, 20), (46, 29), (38, 28)):
        a.row(x, x + 3, y, 'e8cc88')
        a.row(x, x + 3, y + 1, 'e8cc88')
    a.ridge(HORIZON, 40, ['4a3488', '3a2870', '6a50a8'], 3, sharp=True)
    a.ridge(HORIZON, 20, ['32225e', '281a4e', '4a3680'], 5, sharp=True)
    for i in range(14):
        a.sprite(int(i * 15 + a.r.integers(0, 6)), HORIZON + 1, PINE, {'d': '160e30', 'g': '221a48', 'l': '3a2c6c', 't': '160e30'})
    a.floor(['4a3a84', '403276'], ['5c4a9c', '32265e', '32265e'])
    a.scatter(12, HORIZON + 6, H, CRYSTAL, {'l': 'fff6b0', 'm': 'ffd83d', 'd': 'd09020'}, 22)
    a.scatter(8, HORIZON + 6, H, CRYSTAL, {'l': 'ecd8ff', 'm': 'b080ff', 'd': '7044d0'}, 22)
    a.scatter(16, HORIZON + 6, H, ROCK, {'a': '6c5cac', 'l': '9080cc', 'b': '3a2c6c', 'c': '241a48'}, 16)
    a.save('field_bolt')
    clouds('bolt', 17, '6a50a8', '3e2a74')


if __name__ == '__main__':
    for make in (grass, fire, water, earth, bolt):
        make()

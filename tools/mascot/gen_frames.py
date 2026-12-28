"""依 KAKA-Daily 素材包的 animation-list XML 產生 MascotFrames.kt，並把畫格轉成 WebP。

用法：python3 tools/mascot/gen_frames.py <素材包解壓後的 res 目錄>
糯糯（mochi）和 2026-12-28 重畫的企企（penguin）是另外的素材包，先把 res 合在一起再執行，penguin 用新的那包。
"""
import glob
import os
import re
import sys

from PIL import Image

MASCOTS = ['kaka', 'cat', 'shiba', 'penguin', 'bunny', 'bear', 'fox', 'panda', 'mochi']
ACTIONS = ['wave', 'meal', 'water', 'walk', 'sleep', 'cheer', 'fruit', 'reward']
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_KT = os.path.join(ROOT, 'core/mascot/src/main/kotlin/app/fitbite/core/mascot/MascotFrames.kt')
OUT_RES = os.path.join(ROOT, 'core/mascot/src/main/res/drawable-nodpi')


def main(res_dir: str) -> None:
    lines = [
        'package app.fitbite.core.mascot', '',
        'import app.fitbite.core.model.Mascot', 'import app.fitbite.core.model.MascotAction', '',
        '// 由 tools/mascot/gen_frames.py 依素材包的 animation-list 產生，請勿手動修改。', '',
        '/** 一格畫面、停留時間與姿勢名稱。 */', 'data class MascotFrame(val resId: Int, val durationMs: Int, val pose: String)', '',
        '/** 取得角色動作的所有畫格。 */',
        'fun mascotFrames(mascot: Mascot, action: MascotAction): List<MascotFrame> = when (mascot) {',
    ]
    for m in MASCOTS:
        lines.append(f'    Mascot.{m.upper()} -> when (action) {{')
        for a in ACTIONS:
            xml = open(os.path.join(res_dir, 'drawable', f'daily_{m}_{a}.xml'), encoding='utf-8').read()
            items = re.findall(r'@drawable/(\w+)" android:duration="(\d+)"', xml)
            frames = ', '.join(f'MascotFrame(R.drawable.{d}, {t}, "{d.split("_", 2)[2]}")' for d, t in items)
            lines.append(f'        MascotAction.{a.upper()} -> listOf({frames})')
        lines.append('    }')
    lines.append('}')
    with open(OUT_KT, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines) + '\n')

    os.makedirs(OUT_RES, exist_ok=True)
    for png in sorted(glob.glob(os.path.join(res_dir, 'drawable-nodpi', '*.png'))):
        name = os.path.splitext(os.path.basename(png))[0]
        Image.open(png).save(os.path.join(OUT_RES, name + '.webp'), 'WEBP', quality=90, alpha_quality=100, method=6)


if __name__ == '__main__':
    main(sys.argv[1])

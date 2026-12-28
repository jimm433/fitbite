"""異色的寵物：把原本的角色改色，產生 coat_<毛色>_*.webp、pixel_<毛色>.png 和 CoatFrames.kt。

新毛色要先在 Coat.kt 和網頁版 domain.js 的 COATS 加一個，再加到這裡的 COATS。

需要 numpy、pillow。用法：python3 tools/mascot/gen_coats.py [毛色...]
"""
import sys

import numpy as np
from PIL import Image, ImageFilter

import gen_pixel
from gen_pixel import RES, ROOT

KT = ROOT / "core/mascot/src/main/kotlin/app/fitbite/core/mascot/CoatFrames.kt"
# 角色；要換掉的毛色範圍（色相從、到、最低飽和度）；由暗到亮的新顏色；對應的明暗；比這個亮的不換。
COATS = {
    "snow": ("kaka", (14, 32, 0.42), [(92, 70, 62), (196, 180, 172), (238, 231, 226), (255, 253, 250)], (0.18, 0.72), 9),
    "milktea": ("shiba", (14, 35, 0.5), [(120, 84, 66), (186, 144, 116), (218, 184, 154), (242, 220, 198)], (0.3, 0.8), 9),
    "blueberry": ("bear", (12, 23.5, 0.42), [(48, 50, 84), (88, 98, 150), (136, 150, 204), (190, 200, 234)], (0.12, 0.58), 0.65),
    "sakura": ("fox", (15, 33, 0.55), [(120, 66, 84), (222, 140, 160), (246, 184, 197), (253, 220, 226)], (0.28, 0.72), 9),
}


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def recolor(img, hue, colors, light, top):
    """依「像不像原本的毛」的程度混入新顏色，領巾、蘋果、皇冠才不會跟著變。"""
    a = np.asarray(img.convert("RGBA")).astype(np.float32) / 255
    rgb = a[..., :3]
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    most, least = rgb.max(-1), rgb.min(-1)
    d = np.maximum(most - least, 1e-5)
    h = np.where(most == r, ((g - b) / d) % 6, np.where(most == g, (b - r) / d + 2, (r - g) / d + 4)) * 60
    s = (most - least) / np.maximum(most, 1e-5)
    y = rgb @ np.array([0.3, 0.59, 0.11], np.float32)
    low, high, sat = hue
    w = smooth(low - 6, low, h) * (1 - smooth(high, high + 6, h)) * smooth(sat - 0.08, sat, s) * (1 - smooth(top - 0.07, top, y))
    # 去掉一點一點沒換到的雜毛。
    w = np.asarray(Image.fromarray((w * 255).astype(np.uint8)).filter(ImageFilter.MedianFilter(7))).astype(np.float32) / 255
    t = np.clip((y - light[0]) / (light[1] - light[0]), 0, 1)
    steps = np.linspace(0, 1, len(colors))
    new = np.stack([np.interp(t, steps, [c[i] / 255 for c in colors]) for i in range(3)], -1)
    rgb = rgb * (1 - w[..., None]) + new * w[..., None]
    return Image.fromarray((np.concatenate([rgb, a[..., 3:]], -1) * 255).round().astype(np.uint8), "RGBA")


def poses(pet):
    return sorted(p.stem.split("_", 2)[2] for p in RES.glob(f"daily_{pet}_*.webp"))


def build(coat):
    pet, *how = COATS[coat]
    files = {pose: RES / f"daily_{pet}_{pose}.webp" for pose in poses(pet)}
    made = {pose: recolor(Image.open(path), *how) for pose, path in files.items()}
    for pose, img in made.items():
        img.save(RES / f"coat_{coat}_{pose}.webp", "WEBP", quality=86, alpha_quality=90, method=6)
    gen_pixel.build(coat, [recolor(Image.open(p), *how) for p in gen_pixel.sources(pet)])


def kotlin():
    lines = ["package app.fitbite.core.mascot", "", "import app.fitbite.core.model.Coat", "", "// 由 tools/mascot/gen_coats.py 產生，請勿手動修改。", "",
             "/** 異色的每一格：原本的圖對到改色的圖。 */", "internal fun coatFrames(coat: Coat): Map<Int, Int> = when (coat) {"]
    for coat, (pet, *_) in COATS.items():
        lines.append(f"    Coat.{coat.upper()} -> mapOf(")
        lines += [f"        R.drawable.daily_{pet}_{p} to R.drawable.coat_{coat}_{p}," for p in poses(pet)]
        lines.append("    )")
    lines += ["}", "", "fun pixelSheet(coat: Coat): Int = when (coat) {"]
    lines += [f"    Coat.{c.upper()} -> R.drawable.pixel_{c}" for c in COATS]
    KT.write_text("\n".join(lines + ["}"]) + "\n", encoding="utf-8")


if __name__ == "__main__":
    for name in sys.argv[1:] or COATS:
        build(name)
    kotlin()

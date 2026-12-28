"""把對戰會用到的動作轉成像素版，每隻一張圖：core/mascot 的 pixel_<角色>.png。

由上到下四種大小（特寫、我方、關主、對手），由左到右是每個動作；順序和 BattleFrames.kt、web/src/arena.js 一致。
有 tools/mascot/battle/battle_<角色>_*.webp 的用那 16 張，其他角色用平常最像的動作。

用法：python3 tools/mascot/gen_pixel.py [角色...]
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "core/mascot/src/main/res/drawable-nodpi"
ART = Path(__file__).parent / "battle"
SIZES = [72, 64, 52, 44]
SOURCE = 384
COLORS = 20
PETS = ["kaka", "cat", "shiba", "penguin", "bunny", "bear", "fox", "panda", "mochi"]
MOVES = [f"{move}_{i}" for move in ("attack", "cast", "hurt", "down") for i in range(4)]
# 平常、攻擊、放招（也是勝利）、輔助、受傷、倒下。
STAND = ["wave_0", "laugh", "cheer", "crown", "surprise", "sleep_1"]
MOCHI = ["wave_0", "wave_2", "cheer_2", "reward_2", "walk_2", "sleep_1"]


def sources(pet):
    if (ART / f"battle_{pet}_attack_0.webp").exists():
        return [ART / f"battle_{pet}_{m}.webp" for m in MOVES] + [RES / f"daily_{pet}_cheer.webp"]
    return [RES / f"daily_{pet}_{p}.webp" for p in (MOCHI if pet == "mochi" else STAND)]


def shrink(art, n):
    """縮成 n×n。格子裡有明顯較深的地方（眼睛、嘴巴、毛色分界）就用深色，縮小後才看得到五官。"""
    k = 6
    big = np.asarray(art.resize((n * k, n * k), Image.LANCZOS), dtype=np.float32) / 255
    cells = big.reshape(n, k, n, k, 4).transpose(0, 2, 1, 3, 4).reshape(n, n, k * k, 4)
    a = cells[..., 3]
    total = a.sum(-1)
    mean = (cells[..., :3] * a[..., None]).sum(2) / np.maximum(total, 1e-4)[..., None]
    light = cells[..., :3] @ np.array([0.3, 0.59, 0.11], np.float32) + (a < 0.5) * 9
    order = np.argsort(light, -1)[..., : k * k * 2 // 5]
    dark = np.take_along_axis(cells[..., :3], order[..., None], 2).mean(2)
    solid = total / (k * k) >= 0.5
    full = (a >= 0.5).all(-1)
    gap = mean @ np.array([0.3, 0.59, 0.11]) - dark @ np.array([0.3, 0.59, 0.11])
    rgb = np.where((full & (gap > 0.13))[..., None], dark, mean)
    return rgb, solid


def lively(rgb):
    """像素少，顏色要比原圖更鮮、更有對比。"""
    grey = rgb @ np.array([0.3, 0.59, 0.11])
    rgb = grey[..., None] + (rgb - grey[..., None]) * 1.12
    return np.clip((rgb - 0.5) * 1.12 + 0.5, 0, 1)


def palette(points):
    """同一隻的每張圖共用一組顏色，換動作時顏色才不會閃。"""
    strip = Image.fromarray((points.reshape(1, -1, 3) * 255).astype(np.uint8))
    q = strip.quantize(COLORS, Image.Quantize.MEDIANCUT, kmeans=4)
    return np.array(q.getpalette()[: COLORS * 3], np.float32).reshape(-1, 3) / 255


def outline(solid):
    pad = np.pad(solid, 1)
    near = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
    return near & ~solid


def build(pet):
    arts = [Image.open(p).convert("RGBA") for p in sources(pet)]
    parts = {(n, i): shrink(art, n) for n in SIZES for i, art in enumerate(arts)}
    parts = {key: (lively(rgb), solid) for key, (rgb, solid) in parts.items()}
    colors = palette(np.concatenate([rgb[solid] for rgb, solid in parts.values()]))
    darkest = colors[np.argmin(colors.sum(-1))]
    line = np.minimum(darkest * 0.5, 0.16)
    sheet = np.zeros((sum(SIZES), SIZES[0] * len(arts), 4), np.uint8)
    top = 0
    for n in SIZES:
        for i in range(len(arts)):
            rgb, solid = parts[n, i]
            pick = ((rgb[:, :, None] - colors) ** 2).sum(-1).argmin(-1)
            tile = sheet[top : top + n, i * n : (i + 1) * n]
            tile[solid] = np.concatenate([colors[pick[solid]] * 255, np.full((solid.sum(), 1), 255)], -1)
            tile[outline(solid)] = [*(line * 255).astype(int), 255]
        top += n
    Image.fromarray(sheet).quantize(COLORS + 2, Image.Quantize.FASTOCTREE).save(RES / f"pixel_{pet}.png")


for name in sys.argv[1:] or PETS:
    build(name)

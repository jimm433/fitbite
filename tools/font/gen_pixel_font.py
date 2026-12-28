"""對戰畫面的像素字型（Fusion Pixel 12px，SIL OFL 1.1），只留對戰會用到的字。

用法：npm pack @fontsource/fusion-pixel-12px-proportional-tc，解開後
python3 tools/font/gen_pixel_font.py <package/files 資料夾>
需要 fonttools、brotli。對戰的文字改了，測試說缺字時再跑一次；朋友暱稱裡沒收的字會用一般字型。
"""
import re
import sys
import tempfile
from pathlib import Path

from fontTools import merge, subset
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[2]
SOURCES = ["web/src/battle.js", "web/src/battle.jsx", "core/domain/src/main/kotlin/app/fitbite/core/domain/Battle.kt",
           "feature/profile/src/main/java/app/fitbite/feature/profile/ArenaScreen.kt",
           "feature/profile/src/main/java/app/fitbite/feature/profile/TeamScreen.kt",
           "feature/profile/src/main/java/app/fitbite/feature/profile/ArenaArt.kt",
           "core/model/src/main/kotlin/app/fitbite/core/model/Mascot.kt", "core/model/src/main/kotlin/app/fitbite/core/model/Coat.kt", "web/src/mascot.jsx"]
EXTRA = ""


def main(folder):
    text = "".join((ROOT / s).read_text() for s in SOURCES if (ROOT / s).exists()) + EXTRA
    chars = sorted(set(re.findall(r"[　-〿一-鿿＀-￯·…×]", text)) | set(map(chr, range(32, 127))))
    parts = []
    tmp = Path(tempfile.mkdtemp())
    left = set(chars)
    for name in ("latin", "extra"):
        font = TTFont(next(Path(folder).glob(f"*-{name}-400-normal.woff2")))
        have = {c for c in left if ord(c) in font.getBestCmap()}
        left -= have
        s = subset.Subsetter(subset.Options(layout_features=[], hinting=False, name_IDs=["*"]))
        s.populate(unicodes=[ord(c) for c in have])
        s.subset(font)
        font.flavor = None
        parts.append(str(tmp / f"{name}.ttf"))
        font.save(parts[-1])
    font = merge.Merger().merge(parts)
    font.save(ROOT / "core/designsystem/src/main/res/font/fusion_pixel.ttf")
    font.flavor = "woff2"
    font.save(ROOT / "web/public/fusion-pixel.woff2")
    (ROOT / "web/test/pixel-font.txt").write_text("".join(c for c in chars if c not in left) + "\n")
    print(len(chars), "字，沒有的：", "".join(left))


main(sys.argv[1])

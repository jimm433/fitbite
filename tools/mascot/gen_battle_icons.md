# battle_icons.png

`core/mascot/src/main/res/drawable-nodpi/battle_icons.png`：對戰用的像素圖示，每格 18×18，橫排。
App 在 `ArenaScreen.kt` 的 `PixelIcon`、網頁版在 `battle.jsx` 的 `PIXEL_ICONS`，順序要和圖一致。

順序：PAW, FIRE, WATER, GRASS, EARTH, BOLT, GUARD, HEAL, FOCUS, NUMB, ORANGE, TEA, CHILI, BUBBLE, BAG, GEM, CLOSE, STAR, LOCK, BACK。

圖示由 Phosphor 的實心圖示縮成 16 格、上亮下暗、描 `#1c1230` 的邊；腳印、劍、水晶、叉叉是手排的。
要加新圖示就接在最右邊，並改 `style.css` 裡 `.pix`、`.orbs i`、`.card3 em` 的整張寬度（18 × 格數）。

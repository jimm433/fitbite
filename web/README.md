# FitBite 網頁版

給 iPhone 用的網頁 App，用 Safari 打開 <https://jimm433.github.io/fitbite/>，加到主畫面就能使用。合併到 main 後由 `.github/workflows/web.yml` 自動發佈。

- 飲食、喝水、體重只存在手機瀏覽器（localStorage），不會上傳。
- 好友、聊天、挑戰用和 Android 版相同的 Firestore 資料與規則（`firebase/firestore.rules`）。
- 食物資料、寵物圖、圖示在建置時直接取自 Android 專案。
- `src/domain.js`、`src/fooddata.js`、`src/interactions.js` 是 `core:domain` 規則的 JavaScript 版，改其中一邊時另一邊也要改。
- 沒有：桌面小工具、讀步數、推播通知（要有自己的伺服器才能發送）、掃條碼。

```
npm ci
npm test
npm run build                        # 輸出到 dist/
FITBITE_EMULATOR=1 npm run build     # 連到本機的 Firebase 模擬器（Auth 9099、Firestore 8080）
```

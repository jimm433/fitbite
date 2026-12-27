# FitBite 輕食日記

個人自用的 Android 飲食管理 App：快速記錄飲食、個人化熱量目標、Samsung Health（Health Connect）同步、桌面 Widget 與虛擬寵物。

- 產品需求與架構文件：[PRD 與開發架構 v0.1](https://claude.ai/artifact/LVMwZ6wEiEWn9BRnFFPJAW)
- 測試裝置：Galaxy S24+

## 專案結構

| 模組 | 內容 |
| --- | --- |
| `app` | 進入點、底部導航 |
| `core:model` | 純 Kotlin 資料模型 |
| `core:domain` | 熱量與營養素計算（BMI、BMR、TDEE、安全下限） |
| `core:designsystem` | 主題、配色、字體、共用元件（熱量圓環、營養素進度條） |
| `core:data` | 本機資料存取（DataStore 個人資料、SQLite 食物資料庫） |
| `feature:dashboard` | 首頁儀表板 |
| `feature:onboarding` | 首次引導與個人資料編輯 |
| `feature:search` | 食物搜尋 |
| `tools/food-data` | 食藥署食品營養成分資料轉檔（在 GitHub Actions 執行「Update food data」） |

技術：Kotlin、Jetpack Compose、Material 3、MVVM。minSdk 28、targetSdk 36、compileSdk 37.1。

## 安裝到手機

用手機瀏覽器（已登入 GitHub）打開：

**https://github.com/jimm433/fitbite/releases/latest/download/FitBite.apk**

下載完點開安裝即可。main 每次更新都會自動發佈新版，同一個連結永遠是最新版，直接安裝會覆蓋舊版並保留資料。第一次安裝需要允許瀏覽器「安裝未知應用程式」。

## 本機建置

需要 JDK 17 以上與 Android SDK（API 37.1）。用 Android Studio 開啟資料夾，或執行：

```
./gradlew assembleDebug test
```

## 資料來源

食物營養資料來自[衛生福利部食品藥物管理署「食品營養成分資料集」](https://data.gov.tw/dataset/8543)，依政府資料開放授權條款第 1 版使用。超商、速食店與包裝食品（`foods_brand.csv`）整理自各品牌公布的營養標示，來源與查詢日期寫在 `tools/food-data/brands/` 各檔案開頭。

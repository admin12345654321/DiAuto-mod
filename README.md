# DiAuto 0.3.12-mod1

**BYD DiLink 車機用的無線／USB Android Auto 接收器，修改版。**

## ⬇️ 下載

## 🆕 最新：PX5 / MTCD 車機安裝相容版（AA ＋ 內嵌 CarPlay）

**[⬇ DiAuto-0.3.12-mod1-carplay-newpkg.apk](https://github.com/admin12345654321/DiAuto-mod/releases/download/v0.3.12-mod1-carplay-newpkg/DiAuto-0.3.12-mod1-carplay-newpkg.apk)**（30 MB）

依照 CarDesk 在這類車機上成功安裝的經驗改的三個地方：

| 改動 | 說明 |
|---|---|
| `minSdk` 26 → **23** | 連 Android 6.0.1 的老車機都能裝，8.0 當然沒問題 |
| 只簽 v2 → **v1 + v2 + v3 三重簽章** | PX5/MTCD 這類改機 ROM 常只認 v1，這是「未安裝應用程式」最常見的原因 |
| 包名 → **`com.andrerinas.headunitrevived.mod`** | 排除舊版殘留紀錄造成的簽章衝突，可與舊版並存 |

開 App 先選 Android Auto 或 CarPlay，CarPlay 用內嵌的 DiPlay（無桌面圖示）。獨立 Release：`v0.3.12-mod1-carplay-newpkg`

---

**舊版（純 AA，功能完全一樣，差在打包方式）：**

### 👉 [標準版：DiAuto-0.3.12-mod1-android8-17-v7a-v8a.apk](https://github.com/admin12345654321/DiAuto-mod/releases/download/v0.3.12-mod1/DiAuto-0.3.12-mod1-android8-17-v7a-v8a.apk)

12.3 MB ｜ `minSdk 26`（Android 8.0）～ `targetSdk 36` ｜ `armeabi-v7a` + `arm64-v8a` ｜ 原生庫直接在 APK 內載入
先裝這個；大部分 Android 8 以上車機都能直接裝。

### 👉 [相容版：DiAuto-0.3.12-mod1-compat-android8.apk](https://github.com/admin12345654321/DiAuto-mod/releases/download/v0.3.12-mod1/DiAuto-0.3.12-mod1-compat-android8.apk)

8.7 MB ｜ `minSdk 26` ｜ `targetSdk 28` ｜ 原生庫改成安裝時解壓（舊式做法）
**只有在標準版安裝時跳「未安裝應用程式」才換這一顆。** 針對 PX5 / MTCD 這類改過 framework 的後裝車機，通過安裝檢查的機率較高。

### 👉 [選擇器版：DiAuto-0.3.12-mod1-chooser-carplay.apk](https://github.com/admin12345654321/DiAuto-mod/releases/download/v0.3.12-mod1/DiAuto-0.3.12-mod1-chooser-carplay.apk)

12.4 MB ｜ 開了 App 先出現選擇畫面：**Android Auto** 進 DiAuto，**CarPlay** 直接啟動已安裝的官方 DiPlay。
CarPlay 是「呼叫原廠 DiPlay」而不是重做——Apple MFi 認證內嵌在官方 APK 裡，自行編譯的版本無法通過 iPhone 認證，所以這一版把兩個入口放在一起，CarPlay 用的仍是官方簽章版。
使用前提：車機上要先裝好官方 DiPlay（[下載](https://github.com/shihabal3amri/DiPlay/releases)），沒裝的話按 CarPlay 會提示並帶你去下載頁。

三顆簽名相同，可以互相覆蓋安裝。想先看版本說明：[Releases 頁面](https://github.com/admin12345654321/DiAuto-mod/releases/tag/v0.3.12-mod1)

### 安裝步驟

1. 把 APK 傳到車機（U 盤、或車機瀏覽器直接下載）
2. **先卸載原版 DiAuto**——簽名不同，無法覆蓋安裝
3. 安裝後首次啟動，允許「顯示在其他應用上層」與「使用情況存取」權限（個別 App 音量增益需要後者）

---

## CarPlay 內嵌版（獨立發佈）

> 這一版與上面的 AA 版**分開發佈**，Release 標籤是 `v0.3.12-mod1-carplay`，不要搞混。

**[⬇ DiAuto-0.3.12-mod1-carplay-embedded.apk](https://github.com/admin12345654321/DiAuto-mod/releases/download/v0.3.12-mod1-carplay/DiAuto-0.3.12-mod1-carplay-embedded.apk)**（30 MB）

- 開 App 先選 **Android Auto** 或 **CarPlay**
- CarPlay 用 DiPlay 0.2.22 的接收端，**已打包在 APK 內**，不用另外裝
- 內嵌的 DiPlay **拿掉了桌面圖示宣告**，**不會出現在車機應用程式列表**，只由本 App 啟動
- 首次按 CarPlay 安裝一次：有 root 靜默安裝；無 root 會跳一次系統安裝視窗
- 已有官方 DiPlay 的話會被移除再換成內嵌版（簽章不同）
- 內嵌的 DiPlay 只去掉了桌面圖示宣告，程式與 MFi 認證資料未動，但**重新簽章**；萬一 CarPlay 連不上 iPhone，卸載後改裝[官方版](https://github.com/shihabal3amri/DiPlay/releases)即可

## 這個版本改了什麼

上游：[shihabal3amri/DiAuto](https://github.com/shihabal3amri/DiAuto)，基準 commit `e11553c`（v0.3.12），授權 AGPL-3.0。

| 項目 | 上游原版 | 本修改版 |
|---|---|---|
| `minSdk` | 16 / 21（分 flavor） | **26（Android 8.0）** |
| `targetSdk` | 33 | **36（Android 16）** |
| 編譯 SDK | 33 | **compileSdk 36 / build-tools 36.0.0** |
| CPU 架構 | 四種 ABI 全包 | **只留 `armeabi-v7a` + `arm64-v8a`** |
| 個別 App 音量 | 無 | **新增，可對單一 App 疊加 0～+20 dB** |

Android 8 ~ 17 世代的 DiLink 車機都能裝、能跑；砍掉 x86 架構讓安裝包從原本的多 ABI 縮到 12 MB，車機幾乎沒有 x86 版本。

## 新增功能：個別 App 音量增益

**入口：設定 → 個別 App 音量增益**

解決的就是「音量條已經拉滿還是很小聲」的 App——高德地圖的導航語音是最常見的例子。

- 用 Android 內建的 `LoudnessEnhancer` 掛在**全域輸出混音**（audio session 0）上，**不需要 root**
- 可以對每個 App 單獨設定增益值，靠 `UsageStatsManager` 判斷前景 App 自動切換 profile
- 前景服務常駐，開機後自動恢復上次的設定
- 有一組「全域增益」給沒有單獨設定的 App 用
- 長按列表中的 App 可以刪掉它的 profile

### 已知限制（先看再裝）

- **只能加音量，不能減音量**——`LoudnessEnhancer` 不支援負增益
- 是否真的生效，取決於車機的 `AudioFlinger` 允不允許在 output mix 上掛音效；部分車機鎖住的話會顯示「無法建立音效」
- Android Auto 串流本身有原本的音量偏移邏輯，兩者會疊加，實際聽感要自己調
- **未在實車 / 多款車機上實測**，屬於實驗性功能

## 連線方式

App 是「車機端」的 AA 接收器，連線模式在 **設定 → 助手連線策略**：

| 策略 | 誰開熱點 | 備註 |
|---|---|---|
| WiFi 直連 (P2P) | — | 原生 AA 無線標準流程，最穩，優先試 |
| 車機熱點 (Passive) | 車機 | 車機開熱點、手機連，DiLink 上成功率高 |
| 普通 Wifi (NSD) | 任意一方 | 同一網段即可，家中 Wi-Fi 也能測 |
| 手機熱點 (Host) | 手機 | 手機熱點必須 **5 GHz**，2.4 GHz 會連上就斷、沒畫面 |
| 搜尋附近裝置 (Beta) | — | 走 Google Nearby |

## 自己編譯

需要 JDK 17、Android SDK（platform 36、build-tools 36.0.0）、NDK `29.0.14206865`、CMake `3.22.1`。

```sh
export ANDROID_HOME=/path/to/android-sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties

./gradlew :app:testGithubDebugUnitTest :app:assembleGithubDebug :app:assembleGithubRelease
```

產物在 `app/build/outputs/apk/github/`。

Release 版預設不簽名，要簽名就在專案根目錄放一個**不要提交**的 `key.properties`：

```properties
storeFile=/absolute/path/to/your-release-keystore.jks
storePassword=YOUR_PASSWORD
keyAlias=YOUR_ALIAS
keyPassword=YOUR_PASSWORD
```

> 本專案自簽的 APK 跟原版簽名不同，所以無法覆蓋安裝原版，也無法透過原版的商店更新。

## 授權與出處

- 本專案是 [Open Headunit](https://github.com/andreknieriem/open-headunit) 的衍生分支，作者群與 [Michael Reid](https://github.com/mikereidis/headunit) 的原始工作都在其中。
- 上游授權為 **AGPL-3.0**，本修改版同樣以 AGPL-3.0 釋出：**[LICENSE](LICENSE)**、[COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt](COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt)。
- **你有分發這個 fork 的編譯檔（傳給朋友、發論壇、賣機器預裝）就必須同時提供這份原始碼**，並保留本授權。
- 對上游的完整改動 diff：[DiAuto-0.3.12-mod1.patch](DiAuto-0.3.12-mod1.patch)（18 個檔案）。
- 原始上游 README 保留在 [README.upstream.md](README.upstream.md)。

DiAuto 與 Google、BYD 均無關聯。Android Auto 是 Google LLC 的商標。

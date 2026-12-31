# ⚡ Termux AI Terminal (`com.termux` v0.118.3 + AI Hub)

**Full real Termux Linux terminal bundled inside a single Android APK**, supercharged with a **One-Tap Auto Command Hub (41 presets)**, **Universal Internet Downloader**, **Bilingual AI Terminal Assistant (Hindi / Hinglish / English + optional Live Gemini / OpenAI)**, and **109 Searchable Termux Commands**.

> Built on top of [termux/termux-app](https://github.com/termux/termux-app) (`v0.118.3`, GPLv3). Keeps `applicationId = "com.termux"` and `targetSdkVersion = 28` so all official Termux bootstrap binaries (`pkg`, `apt`, `bash`, `python`, `git`, `curl`, `yt-dlp`, `ffmpeg`, `aria2c`, etc.) execute natively on Android 7–15+.

---

## ✨ Features / खासियतें

### 1. ⚡ One-Tap Hub (`TermuxAiHubActivity`)
Bas ek option par tap karo — poori multi-step Termux commands apne aap live terminal me run hongi:
- **Setup & System**: Full First-Time Setup, Grant Storage Permission, Non-Interactive Update & Upgrade, Auto-Fix `dpkg`/`apt` Errors, Change Mirror Repo, Complete Device Info, Zsh + Oh My Zsh
- **Download Pack**: Install `yt-dlp` + `ffmpeg` + `aria2` + `curl` + `wget` + `gallery-dl`, Update `yt-dlp`, View Saved Downloads, Clean Temp `.part` files
- **Coding Mega Pack**: Full Developer Setup, Python 3 + libs, Node.js LTS + yarn, C/C++ Clang/CMake, Go, Rust, Java OpenJDK 17, PHP + Composer, Editors (`nano`, `vim`, `nvim`, `micro`), Git + SSH Key Generator
- **Network & SSH**: Internet Speed Test, Public & Local IP + DNS, Network Diagnostic Suite (`nmap`, `traceroute`, `whois`), Localhost Port Check, SSH Server Start/Stop (port 8022)
- **Servers**: Local Python HTTP Server (port 8080), PHP Dev Server (8000), Nginx, Tmux, Cloudflared HTTPS Tunnel
- **Media & AI/Fun**: FFmpeg + ImageMagick, Archive Pack (`zip`/`unzip`/`tar`/`7zip`), Large Folder Finder, Termux:API CLI, Python AI SDKs (`google-genai`, `openai`, `rich`), Fastfetch, Htop, Midnight Commander, Matrix Fun Pack

### 2. 📥 Universal Internet Downloader
Paste **any URL** (with 1-tap clipboard paste button) and download straight to `/sdcard/Download/TermuxAI/`:
- **Auto Smart Detect** (YouTube / Instagram / X / TikTok / Reddit / Vimeo / SoundCloud → `yt-dlp`, GitHub repo → `git clone`, archives/APKs/videos/PDFs → `aria2c 16x`, other files → `curl -L -C - -O`)
- **Explicit modes**: Best MP4, 720p HD, MP3 Audio, Full Playlist, `aria2c` 16x, `curl` resume, `git clone`, Full Website Mirror (`wget -mkEpnp`)
- **Auto-install missing tools** toggle automatically installs `yt-dlp`/`ffmpeg`/`aria2`/`wget`/`git` if not yet installed
- Safe POSIX single-quote shell escaping on all URLs and paths

### 3. 🤖 AI Terminal Assistant (Offline + Optional Live AI)
- **Works 100% offline out-of-the-box** with zero API key needed (Hindi Devanagari + Hinglish + English intent parser!)
- **Paste any URL** directly in chat to get ready-to-run download commands
- **🩺 Fix Last Error** button reads the actual live terminal transcript (last 40 lines) and diagnoses/fixes errors
- **Optional Live AI**: Add your own **Gemini API Key** (`gemini-2.5-flash`) or **OpenAI-compatible API endpoint/key** in the **Custom & Settings** tab (stored locally on device only — never hardcoded)
- Every command returned by AI gets **1-tap `▶ Run`**, **`⌨ Type`**, and **`📋 Copy`** buttons

### 4. 📚 All Commands Library (109 Searchable)
Searchable A–Z reference across `pkg/apt`, `Files`, `Download`, `Network`, `Git`, `Python`, `Node`, `FFmpeg`, `Archive`, `System`, `SSH`, `Editors`, and `Fun` with Hindi/Hinglish descriptions and 1-tap execution.

### 5. ⭐ Custom 1-Tap Scripts & Safety Guard
- Create, edit, and delete your own multi-line 1-tap Termux scripts
- Built-in confirmation warning before running destructive commands (`rm -rf /`, `mkfs`, `dd if=`, etc.)
- Top **AI Quick Bar** directly above the live terminal (toggleable in Settings)

---

## 📦 Installation Note & "App not installed" Fix

Because real Termux bootstrap binaries hardcode `/data/data/com.termux/files/usr`, this APK keeps `applicationId = "com.termux"` and `android:sharedUserId="com.termux"`.

### If your phone says "App not installed" (ऐप इंस्टॉल नहीं हुआ):
1. **Uninstall ALL existing Termux apps & plugins first** — Android blocks installation (silently showing "App not installed") if **Termux** from **Play Store / F-Droid**, OR **any plugin** (`Termux:API`, `Termux:Boot`, `Termux:Styling`, `Termux:Widget`, `Termux:Float`, `Termux:Tasker`) with a different signing key is installed (or was uninstalled with *"Keep app data"* checked!).
2. **Use the right APK for your phone:**
   - Most modern Android phones: **`arm64-v8a`** (recommended)
   - Older 32-bit Android phones: **`armeabi-v7a`**
   - Unsure / Emulator: **`universal`**
3. **Check `v1.0.1-ai`+ upgrades:** Includes `versionCode 1100`, **v2 + v3 APK signatures**, and **16KB ELF page alignment** for Android 15/16 devices.
4. **Storage & OEM blockers:** Ensure at least 500 MB free space. On Samsung, also check *Settings → Security & privacy → Auto Blocker* (turn off temporarily if sideloading).

---

## 🛠️ Build From Source

Requires JDK 21 (or 17), Gradle 8.8, Android SDK `compileSdk 34`, and NDK `22.1.7171670`:

```bash
export ANDROID_HOME=/path/to/android-sdk
gradle :app:downloadBootstraps
TERMUX_APK_VERSION_TAG=ai-v1.0 gradle :app:assembleDebug
```

Run unit tests:
```bash
gradle :app:testDebugUnitTest --tests "com.termux.app.ai.TermuxAiEngineTest"
```

---

## 📁 Added Files

- `app/src/main/java/com/termux/app/ai/TermuxAiModels.java`
- `app/src/main/java/com/termux/app/ai/TermuxAiPreferences.java`
- `app/src/main/java/com/termux/app/ai/TermuxAiData.java`
- `app/src/main/java/com/termux/app/ai/TermuxAiEngine.java`
- `app/src/main/java/com/termux/app/ai/TermuxAiHubActivity.java`
- `app/src/test/java/com/termux/app/ai/TermuxAiEngineTest.java`

Modified integration files:
- `app/src/main/java/com/termux/app/TermuxActivity.java` (AI Quick Bar + direct terminal bridge + transcript reader)
- `app/src/main/res/layout/activity_termux.xml` (Top AI Quick Bar + Drawer shortcut)
- `app/src/main/res/values/styles.xml` (`Theme.TermuxAi.Hub` non-translucent dark theme)
- `app/src/main/res/values/strings.xml` (`TERMUX_APP_NAME` → `Termux AI`)
- `app/src/main/AndroidManifest.xml` (register `TermuxAiHubActivity`)
- Gradle build scripts upgraded to AGP `8.5.2` + `compileSdkVersion 34` while preserving `targetSdkVersion 28`

---

## ⚖️ License

Based on [termux/termux-app](https://github.com/termux/termux-app) — licensed under **GPL-3.0** (`LICENSE.md`).

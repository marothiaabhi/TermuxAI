# ⚡ Termux AI v3.0 — Tactical Field HUD (`com.termux` v0.118.3-ai.3)

**Lightweight real Termux Linux terminal bundled inside a single Android APK** — featuring a **Kalidroid-inspired Tactical Field HUD (`T_ TermuxAI HUD`)** that opens on launch, with a **6-tab segmented console** (`HUD | Services | Netstack | Scripts | AI | System`) and an **Android 16 / Realme 15T VM Engine Optimizer**.

> Built on top of [termux/termux-app](https://github.com/termux/termux-app) (`v0.118.3`, GPLv3). Keeps `applicationId = "com.termux"` and `targetSdkVersion = 28` so all official Termux bootstrap binaries run natively on Android 7–16+.

---

## 🆚 Kalidroid vs Termux AI v2.0

| Feature | Kalidroid (QEMU/AVF VM) | Termux AI v2.0 (Native + Lab) |
|---|---|---|
| **APK + Rootfs Size** | ~373 MB APK + ~971 MB rootfs (2+ GB storage) | **~34 MB APK** (fast install, instant start) |
| **Linux Environment** | Single Kali Linux ARM64 VM | Native Termux + **5 Rootless PRoot Distros** (Ubuntu 24.04, Debian 12, Alpine, Fedora, Arch) |
| **Android 16 / Dimensity VM Stability** | Falls back to slow QEMU TCG when AVF/KVM unavailable | **Auto-tuned VM Engine** (`PRoot Safe Mode` + optimized `QEMU -smp 2 -m 2048M -accel tcg,thread=multi`) |
| **Graphical Desktop (XFCE4)** | XFCE4 over X11 | **1-Tap XFCE4 + TigerVNC Desktop** (`127.0.0.1:5901`) |
| **Background Services Control** | SSH, Nginx, PostgreSQL, Tor | **8 Services (Start / Stop / Status)**: SSH, Python HTTP, Nginx, PHP, PostgreSQL, Redis, VNC Desktop, Cloudflared |
| **Device & USB OTG Inspector** | VM status & USB manager | **Live Device Readiness** (CPU/RAM/Storage/Battery/ABI) + **USB OTG Scanner** (VID/PID) |
| **AI Copilot** | Paid tier copilot | **Free Offline Hindi/Hinglish/English AI** + optional **Live Gemini / OpenAI API Key** + **Fix Last Error** |
| **Activity Log & Backups** | Activity Log & VM snapshots | **Command Activity Log (50 entries)** + **1-Tap Home `.tar.gz` Backup** |
| **In-App Update Checker** | GitHub release check | **GitHub Releases Update Checker** |
| **Hardware Wi-Fi Monitor Mode / USB Passthrough** | Requires VM + compatible OTG adapter/firmware | *Not supported in unrooted userspace (OS limit)* |
| **Offensive Attack Toolkits** | Security testing focus | *Intentionally excluded — focused on dev, sysadmin, Linux lab & defensive diagnostics* |

---

## 📱 Realme 15T / Android 16 (API 36) VM Engine Guide

Your **Realme 15T** runs **MediaTek Dimensity 6400 Max** (`2× Cortex-A76 + 6× Cortex-A55`, `arm64-v8a`, 8/12 GB RAM). Because stock Android / Dimensity chips don't expose hardware `/dev/kvm` to normal apps, VM apps fall back to software emulation and can hit **Android 16 Phantom Process Killer (`signal 9`)** or **Realme UI background throttling**.

Inside **`🖥️ Lab` → VM Engine & Android 16 / Realme Optimizer**:
1. Tap **`🛠️ Developer Options`** → turn ON **"Disable child process restrictions"**.
2. Tap **`🔋 Battery / App Info`** → set Battery to **Allow background activity / Unrestricted**, and lock Termux AI in Recents.
3. Tap **`🔒 Wake Lock`** before running long servers/builds/VMs.
4. For **fastest zero-crash Linux**, use **`PRoot-Distro`** (or **`🛡️ PRoot Safe Mode`** with `PROOT_NO_SECCOMP=1` if a child process hangs on Android 16).
5. When using **QEMU**, Termux AI auto-tunes safe flags for your phone:
   ```bash
   qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp 2 -m 2048M -accel tcg,thread=multi,tb-size=256 -nographic
   ```

---

## ✨ What's Inside All 6 Tabs

1. **`⚡ Hub`** — 49 One-Tap auto-run scripts across *Linux Lab, Setup, Download, Coding, Network, Servers, Media, AI & Fun*
2. **`🖥️ Lab`** — Device Readiness Telemetry, Android 16/Realme VM Engine Optimizer, 8 Toggleable Services, 5 PRoot Linux Distros, USB OTG Inspector, Netstack Diagnostics, HTTP Header Inspector & Workspace Backup
3. **`📥 DL`** — Universal Internet Downloader (Auto Smart detect for videos/MP3/playlists via `yt-dlp`, GitHub repos via `git clone`, fast 16x files via `aria2c`, `curl` resume, and website mirrors via `wget`)
4. **`🤖 AI`** — Offline bilingual Hindi/Hinglish/English AI + optional **Gemini / OpenAI** live mode + **`🩺 Fix Last Error`** reading the live terminal transcript
5. **`📚 Cmds`** — 109 searchable Termux & Linux commands with 1-tap `Run` / `Type` / `Copy`
6. **`⭐ More`** — Custom 1-tap multi-line scripts, **Live AI API Settings**, **GitHub Update Checker**, and **Activity Log**

---

## 📦 Installation & "App not installed" Troubleshooting

- **Recommended APK:** **`arm64-v8a`** (34 MB) for modern phones (including **Realme 15T**); `armeabi-v7a` for older 32-bit phones; `universal` for emulators.
- **`v2.0.0-ai` compatibility:** `versionCode 1200`, **v2 + v3 APK signing**, and **16KB (`0x4000`) ELF page alignment** for Android 15/16.
- **If Android shows "App not installed":** Completely uninstall any existing **Termux** (Play Store / F-Droid) **AND** any plugins (`Termux:API`, `Termux:Boot`, `Termux:Styling`, `Termux:Widget`, `Termux:Float`, `Termux:Tasker`) sharing `android:sharedUserId="com.termux"` first, because Android rejects signature mismatches silently.

---

## 🛠️ Build From Source

```bash
gradle :app:downloadBootstraps
TERMUX_APK_VERSION_TAG=v2.0.0-ai gradle :app:assembleDebug :app:testDebugUnitTest --tests "com.termux.app.ai.TermuxAiEngineTest"
```

## ⚖️ License

Based on [termux/termux-app](https://github.com/termux/termux-app) — licensed under **GPL-3.0** (`LICENSE.md`).

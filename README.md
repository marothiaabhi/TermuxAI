# ⚡ Abimux AI v3.2 — Tactical Field HUD & Voice AI (`com.termux` v0.118.3-ai.5)

[![Abimux AI Build & Test](https://github.com/marothiaabhi/TermuxAI/actions/workflows/termux_ai_ci.yml/badge.svg)](https://github.com/marothiaabhi/TermuxAI/actions/workflows/termux_ai_ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/marothiaabhi/TermuxAI?label=APK%20Release)](https://github.com/marothiaabhi/TermuxAI/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE.md)

**Lightweight real Linux terminal bundled inside a single Android APK** — featuring a **Kalidroid-inspired Tactical Field HUD (`A_ AbimuxAI HUD`)**, a **Voice Assistant (Hindi/English STT + TTS + safe 3s auto-run)**, **multi-provider AI alternatives to Gemini** (Groq, OpenRouter, Ollama Local, OpenAI-compatible, Offline Bilingual), and an **Android 16 / Realme 15T VM Engine Optimizer**.

> Powered by [termux/termux-app](https://github.com/termux/termux-app) (`v0.118.3`, GPLv3). Keeps `applicationId = "com.termux"` and `targetSdkVersion = 28` so all official Termux bootstrap binaries run natively on Android 7–16+.

---

## 🎙️ Voice AI & Gemini Alternatives (`v3.2`)

Tap **`MIC`** directly on the terminal quick bar or inside the **`AI`** tab to speak commands in **Hindi, Hinglish, or English**:
- **Live Speech-to-Text (`SpeechRecognizer` + `RecognizerIntent` fallback)** with `HI/EN` (`hi-IN`) and `EN` (`en-IN`) modes
- **Spoken AI Replies (`TextToSpeech`)** with markdown/code stripping so replies sound natural
- **Safe Voice Auto-Run (optional, default OFF):** When enabled, a **single safe command** triggers a cancellable **3-second countdown** (`RUN NOW` / `CANCEL`). Destructive commands (`rm -rf /`, `dd`, `mkfs`, etc.) **always** require manual confirmation.
- **Built-in Provider Switcher & 1-Tap Presets:**
  - **Offline Bilingual AI** — works with zero internet / zero API key
  - **Google Gemini** — `gemini-2.5-flash` (Google AI Studio API key)
  - **Groq (Free Tier, Ultra-Fast)** — `https://api.groq.com/openai/v1` (`llama-3.3-70b-versatile`)
  - **OpenRouter (Free Models)** — `https://openrouter.ai/api/v1` (`meta-llama/llama-3.3-70b-instruct:free`)
  - **Ollama Local (No API Key)** — `http://127.0.0.1:11434/v1` (`qwen2.5-coder:3b`) on Termux or PC Wi-Fi
  - **Any OpenAI-Compatible Endpoint** (DeepSeek, Mistral, LM Studio, llama.cpp, etc.)

---

## 🆚 Kalidroid vs Abimux AI v3.2

| Feature | Kalidroid (QEMU/AVF VM) | Abimux AI v3.2 (HUD + Voice AI) |
|---|---|---|
| **APK + Rootfs Size** | ~373 MB APK + ~971 MB rootfs (2+ GB storage) | **~35 MB APK** (fast install, instant start) |
| **Linux Environment** | Single Kali Linux ARM64 VM | Native Termux + **5 Rootless PRoot Distros** (Ubuntu 24.04, Debian 12, Alpine, Fedora, Arch) |
| **Android 16 / Dimensity VM Stability** | Falls back to slow QEMU TCG when AVF/KVM unavailable | **Auto-tuned VM Engine** (`PRoot Safe Mode` + optimized `QEMU -smp 2 -m 2048M -accel tcg,thread=multi`) |
| **Graphical Desktop (XFCE4)** | XFCE4 over X11 | **1-Tap XFCE4 + TigerVNC Desktop** (`127.0.0.1:5901`) |
| **Background Services Control** | SSH, Nginx, PostgreSQL, Tor | **8 Services (Start / Stop / Status)**: SSH, Python HTTP, Nginx, PHP, PostgreSQL, Redis, VNC Desktop, Cloudflared |
| **Device & USB OTG Inspector** | VM status & USB manager | **Live Device Readiness** (CPU/RAM/Storage/Battery/ABI) + **USB OTG Scanner** (VID/PID) |
| **AI Copilot** | Paid tier copilot | **Free Offline Hindi/Hinglish/English AI** + **Voice (STT + TTS + 3s Safe Auto-Run)** + **Gemini / Groq / OpenRouter / Ollama Local / OpenAI** + **Fix Last Error** |
| **Activity Log & Backups** | Activity Log & VM snapshots | **Command Activity Log (50 entries)** + **1-Tap Home `.tar.gz` Backup** |
| **In-App Update Checker** | GitHub release check | **GitHub Releases Update Checker** |
| **Hardware Wi-Fi Monitor Mode / USB Passthrough** | Requires VM + compatible OTG adapter/firmware | *Not supported in unrooted userspace (OS limit)* |
| **Offensive Attack Toolkits** | Security testing focus | *Intentionally excluded — focused on dev, sysadmin, Linux lab & defensive diagnostics* |

---

## 📱 Realme 15T / Android 16 (API 36) VM Engine Guide

Your **Realme 15T** runs **MediaTek Dimensity 6400 Max** (`2× Cortex-A76 + 6× Cortex-A55`, `arm64-v8a`, 8/12 GB RAM). Because stock Android / Dimensity chips don't expose hardware `/dev/kvm` to normal apps, VM apps fall back to software emulation and can hit **Android 16 Phantom Process Killer (`signal 9`)** or **Realme UI background throttling**.

Inside **`HUD` → Android 16 / Realme VM Engine Tuner**:
1. Tap **`Developer Options`** → turn ON **"Disable child process restrictions"**.
2. Tap **`Battery / App Info`** → set Battery to **Allow background activity / Unrestricted**, and lock Abimux AI in Recents.
3. Tap **`Wake Lock`** before running long servers/builds/VMs.
4. For **fastest zero-crash Linux**, use **`PRoot-Distro`** (or **`PRoot Safe Mode`** with `PROOT_NO_SECCOMP=1` if a child process hangs on Android 16).
5. When using **QEMU**, Abimux AI auto-tunes safe flags for your phone:
   ```bash
   qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp 2 -m 2048M -accel tcg,thread=multi,tb-size=256 -nographic
   ```

---

## ✨ What's Inside All 6 HUD Tabs

1. **`HUD`** — Live `ONLINE` + `UPTIME` ticker, 3-column KPI tiles (`CPU CORES`, `FREE RAM`, `FREE DISK`), System Matrix, Android 16/Realme VM Engine Tuner & Quick Modules
2. **`Services`** — 8 toggleable background services + 5 rootless PRoot Linux Distros (`INSTALL` / `LOGIN` / `RM`)
3. **`Netstack`** — Visual topology strip (`HOST ⇄ TERMUX ⇄ WAN`), Ports/IP/Speed/Headers diagnostics & Universal Internet Downloader (`yt-dlp`, `aria2c`, `curl`, `wget`, `git clone`)
4. **`Scripts`** — Toggleable **49 One-Tap Kits** and **109 Searchable Commands A–Z**
5. **`AI`** — Voice-enabled AI Copilot (`MIC` STT + `TTS` reply + optional 3s safe auto-run countdown), provider switcher (`AUTO / OFFLINE / GEMINI / GROQ / OPENROUTER / OLLAMA LOCAL`), and **`FIX ERROR`**
6. **`System`** — Custom 1-tap scripts, **1-Tap AI Provider Presets**, Voice & HUD settings, **GitHub Update Checker**, USB OTG Manager & Activity Log

---

## 📦 Installation & "App not installed" Troubleshooting

- **Recommended APK:** **`abimux-ai_v3.2.0-ai_arm64-v8a.apk`** (~35 MB) for modern phones (including **Realme 15T**); `armeabi-v7a` for older 32-bit phones; `universal` for emulators.
- **`v3.2.0-ai` compatibility:** `versionCode 1500`, **v2 + v3 APK signing**, and **16KB (`0x4000`) ELF page alignment** for Android 15/16.
- **If Android shows "App not installed":** Completely uninstall any existing **Termux** (Play Store / F-Droid) **AND** any plugins (`Termux:API`, `Termux:Boot`, `Termux:Styling`, `Termux:Widget`, `Termux:Float`, `Termux:Tasker`) sharing `android:sharedUserId="com.termux"` first, because Android rejects signature mismatches silently.

---

## 🛠️ Build From Source

```bash
gradle :app:downloadBootstraps
TERMUX_APK_VERSION_TAG=v3.2.0-ai gradle :app:assembleDebug :app:testDebugUnitTest --tests "com.termux.app.ai.TermuxAiEngineTest"
```

## Contributing & Security

Contributions, bug reports, and feature ideas are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a Pull Request. All changes to `main` are reviewed and approved by the maintainer before merging.

For responsible vulnerability disclosure and release signing-key notes, see [SECURITY.md](SECURITY.md).

## ⚖️ License

Based on [termux/termux-app](https://github.com/termux/termux-app) — licensed under **GPL-3.0** (`LICENSE.md`).

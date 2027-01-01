package com.termux.app.ai;

import com.termux.app.ai.TermuxAiModels.CommandEntry;
import com.termux.app.ai.TermuxAiModels.DistroEntry;
import com.termux.app.ai.TermuxAiModels.LabService;
import com.termux.app.ai.TermuxAiModels.Preset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Curated One-Tap Termux automation presets, A-Z command library,
 * Kalidroid-style Lab Services & PRoot Linux Distros,
 * and universal internet downloader command builder.
 */
public final class TermuxAiData {

    public static final String CAT_ALL = "All";

    public static final String DL_MODE_AUTO = "auto";
    public static final String DL_MODE_VIDEO_BEST = "video_best";
    public static final String DL_MODE_VIDEO_720 = "video_720";
    public static final String DL_MODE_AUDIO_MP3 = "audio_mp3";
    public static final String DL_MODE_PLAYLIST = "playlist";
    public static final String DL_MODE_ARIA2 = "aria2";
    public static final String DL_MODE_CURL = "curl";
    public static final String DL_MODE_WGET_SITE = "wget_site";
    public static final String DL_MODE_GIT = "git";

    private TermuxAiData() {}

    public static List<String> getPresetCategories() {
        return Arrays.asList("All", "Linux Lab", "Setup", "Download", "Coding", "Network", "Servers", "Media", "AI & Fun");
    }

    public static List<String> getCommandCategories() {
        return Arrays.asList("All", "pkg/apt", "Files", "Download", "Network", "Git", "Python", "Node", "FFmpeg", "Archive", "System", "SSH", "Editors", "Fun");
    }

    public static List<Preset> getPresets() {
        List<Preset> list = new ArrayList<>();

        // --- LINUX LAB (Kalidroid-Style Workstation Features) ---
        list.add(new Preset(
            "lab_proot_setup",
            "🐧 Install PRoot Linux Distro Manager",
            "Bina root ke full Ubuntu / Debian / Alpine / Fedora / Arch Linux run karne ke liye proot-distro install karo.",
            "Linux Lab", "LAB", "#00E676",
            "pkg update -y && pkg install -y proot-distro && proot-distro list && echo '=== PRoot Distro Manager Ready! ==='"
        ));
        list.add(new Preset(
            "lab_xfce_vnc",
            "🖥️ Install XFCE4 GUI Desktop (VNC)",
            "Termux me poora graphical Linux desktop (XFCE4 + TigerVNC + Terminal) 1 tap me install karo.",
            "Linux Lab", "GUI", "#00D4FF",
            "pkg update -y && pkg install -y x11-repo && pkg install -y xfce4 xfce4-terminal tigervnc && mkdir -p ~/.vnc && printf '#!/bin/sh\nxrdb $HOME/.Xresources 2>/dev/null\nstartxfce4 &\n' > ~/.vnc/xstartup && chmod +x ~/.vnc/xstartup && echo '=== Run vncserver :1 (connect 127.0.0.1:5901) ==='"
        ));
        list.add(new Preset(
            "lab_vnc_start",
            "▶️ Start VNC GUI Desktop (:5901)",
            "Graphical XFCE4 desktop server 127.0.0.1:5901 par start karo (AVNC / VNC Viewer se connect karo).",
            "Linux Lab", "LIVE", "#00E676",
            "(command -v vncserver >/dev/null || (pkg install -y x11-repo && pkg install -y tigervnc xfce4)) && vncserver -kill :1 2>/dev/null; vncserver :1 -geometry 1280x720 -depth 24 && echo '=== VNC Ready: 127.0.0.1:5901 ==='"
        ));
        list.add(new Preset(
            "lab_vnc_stop",
            "⏹️ Stop VNC GUI Desktop",
            "Background VNC desktop server safely band karo aur RAM free karo.",
            "Linux Lab", "STOP", "#FF6B6B",
            "vncserver -kill :1 2>/dev/null && echo 'VNC stopped.' || echo 'VNC was not running.'"
        ));
        list.add(new Preset(
            "lab_databases",
            "🗄️ Install PostgreSQL + Redis + SQLite",
            "Backend apps aur local Linux lab ke liye full database stack setup karo.",
            "Linux Lab", "DB", "#A78BFA",
            "pkg update -y && pkg install -y postgresql redis sqlite && psql --version && redis-server --version"
        ));
        list.add(new Preset(
            "lab_qemu",
            "⚙️ Install QEMU Virtual Machine Tools",
            "Lightweight headless VMs aur ARM64/x86_64 disk images test karne ke liye QEMU install karo.",
            "Linux Lab", "VM", "#FFB300",
            "pkg update -y && pkg install -y qemu-utils qemu-system-x86-64-headless qemu-system-aarch64-headless && qemu-img --version | head -n 1"
        ));
        list.add(new Preset(
            "lab_netstack",
            "📊 Netstack & Listening Ports Check",
            "Active TCP/UDP ports, sockets, routes, DNS aur local interfaces ka live diagnostic dekho.",
            "Linux Lab", "DIAG", "#00D4FF",
            "echo '=== LISTENING PORTS ==='; (ss -tuln 2>/dev/null || netstat -tuln 2>/dev/null || cat /proc/net/tcp); echo '=== ROUTES ==='; (ip route 2>/dev/null || route -n 2>/dev/null || true); echo '=== PUBLIC IP ==='; curl -s https://ifconfig.me; echo ''"
        ));
        list.add(new Preset(
            "lab_backup",
            "💾 Backup Termux Home Workspace",
            "Apne saare projects, scripts aur config files ko /sdcard/Download/AbimuxAI me .tar.gz backup karo.",
            "Linux Lab", "SAVE", "#00E676",
            "mkdir -p /sdcard/Download/AbimuxAI && FILE=\"/sdcard/Download/AbimuxAI/abimux-backup-$(date +%Y%m%d-%H%M).tar.gz\" && tar -czf \"$FILE\" --exclude='./storage' -C ~ . && ls -lh \"$FILE\" && echo '=== Backup Saved! ==='"
        ));

        // --- SETUP ---
        list.add(new Preset(
            "setup_full",
            "⚡ Full First-Time Termux Setup",
            "Storage permission + Update + Upgrade + Essential tools (git, curl, wget, python, nano, vim, zip, unzip, htop, tree) ek tap me!",
            "Setup", "BEST", "#00E676",
            "termux-setup-storage; sleep 2; DEBIAN_FRONTEND=noninteractive pkg update -y && DEBIAN_FRONTEND=noninteractive pkg upgrade -y -o Dpkg::Options::=\"--force-confold\" && pkg install -y curl wget git python nano vim unzip zip tar tree htop jq proot openssh && mkdir -p /sdcard/Download/AbimuxAI ~/projects ~/downloads && echo '=== Abimux AI Setup Complete! ==='"
        ));
        list.add(new Preset(
            "setup_storage",
            "📂 Grant Storage Permission",
            "Phone ke internal storage (/sdcard) aur Downloads folder ka access Termux ko do.",
            "Setup", "1-TAP", "#00D4FF",
            "termux-setup-storage && sleep 1 && ls -la ~/storage"
        ));
        list.add(new Preset(
            "setup_update",
            "🔄 Update & Upgrade Everything",
            "Termux ke saare packages aur pip ko latest version par update karo.",
            "Setup", "AUTO", "#00E676",
            "DEBIAN_FRONTEND=noninteractive pkg update -y && DEBIAN_FRONTEND=noninteractive pkg upgrade -y -o Dpkg::Options::=\"--force-confold\" && (command -v pip >/dev/null && python -m pip install --upgrade pip || true) && echo '=== All Updated! ==='"
        ));
        list.add(new Preset(
            "setup_fix",
            "🩺 Auto-Fix Termux Errors",
            "Broken dpkg, apt lock, missing dependencies aur old cache ko automatically fix karo.",
            "Setup", "FIX", "#FFB300",
            "DEBIAN_FRONTEND=noninteractive dpkg --configure -a && DEBIAN_FRONTEND=noninteractive apt --fix-broken install -y && pkg update -y && apt autoremove -y && apt clean && echo '=== Errors Fixed & Cleaned! ==='"
        ));
        list.add(new Preset(
            "setup_repo",
            "🌍 Change Package Mirror Repo",
            "Slow download ho raha ho to fastest Termux mirror server select karo.",
            "Setup", "TOOL", "#00D4FF",
            "termux-change-repo"
        ));
        list.add(new Preset(
            "setup_sysinfo",
            "📱 Complete Device & System Info",
            "Android version, CPU architecture, RAM, Storage aur Termux paths ek sath dekho.",
            "Setup", "INFO", "#A78BFA",
            "echo '--- ARCH & KERNEL ---'; uname -a; echo '--- STORAGE ---'; df -h $HOME /sdcard 2>/dev/null || df -h; echo '--- MEMORY ---'; free -h 2>/dev/null || cat /proc/meminfo | head -n 5; echo '--- ANDROID ---'; getprop ro.build.version.release; getprop ro.product.model"
        ));
        list.add(new Preset(
            "setup_zsh",
            "✨ Install Zsh + Beautiful Shell",
            "Colorful modern Zsh terminal + Oh My Zsh auto-setup karo.",
            "Setup", "PRO", "#A78BFA",
            "pkg update -y && pkg install -y zsh git curl && sh -c \"$(curl -fsSL https://raw.githubusercontent.com/ohmyzsh/ohmyzsh/master/tools/install.sh)\" \"\" --unattended && chsh -s zsh && echo '=== Restart Termux for Zsh! ==='"
        ));

        // --- DOWNLOAD ---
        list.add(new Preset(
            "dl_pack",
            "📥 Install Complete Downloader Pack",
            "yt-dlp + ffmpeg + aria2 + curl + wget + gallery-dl + python sab install karo (YouTube/Insta/Files sab ke liye).",
            "Download", "PACK", "#00E676",
            "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl && mkdir -p /sdcard/Download/AbimuxAI && echo '=== Downloader Pack Ready! ==='"
        ));
        list.add(new Preset(
            "dl_update_ytdlp",
            "🔄 Update yt-dlp & gallery-dl",
            "YouTube / Instagram / Twitter downloader error aaye to turant latest version update karo.",
            "Download", "FIX", "#FFB300",
            "pip install -U yt-dlp gallery-dl && yt-dlp --version"
        ));
        list.add(new Preset(
            "dl_list",
            "📁 View Downloaded Files",
            "/sdcard/Download/AbimuxAI aur ~/downloads me saari downloaded files ki list aur size dekho.",
            "Download", "LIST", "#00D4FF",
            "mkdir -p /sdcard/Download/AbimuxAI && echo '=== /sdcard/Download/AbimuxAI ===' && ls -lh /sdcard/Download/AbimuxAI && echo '=== ~/downloads ===' && ls -lh ~/downloads 2>/dev/null || true"
        ));
        list.add(new Preset(
            "dl_clean_tmp",
            "🧹 Clean Temp & Partial Downloads",
            "Adhoore .part, .ytdl aur apt cache files delete karke phone storage free karo.",
            "Download", "CLEAN", "#FF6B6B",
            "rm -f /sdcard/Download/AbimuxAI/*.part /sdcard/Download/AbimuxAI/*.ytdl ~/downloads/*.part 2>/dev/null; apt clean; echo '=== Temp Files Cleaned! ==='"
        ));

        // --- CODING ---
        list.add(new Preset(
            "code_all",
            "💻 Full Developer Mega Setup",
            "Python + Node.js + Git + C/C++ Clang + Make + CMake + SQLite + OpenSSH + Nano + Vim + Tmux sab ek click me!",
            "Coding", "MEGA", "#00E676",
            "pkg update -y && pkg install -y python nodejs-lts git clang make cmake sqlite openssh nano vim tmux curl wget jq ripgrep && python -m pip install -U pip requests flask && echo '=== Full Dev Setup Ready! ==='"
        ));
        list.add(new Preset(
            "code_python",
            "🐍 Python 3 + pip + Useful Libs",
            "Python, pip, virtualenv, requests, flask, rich aur beautifulsoup4 install karo.",
            "Coding", "PY", "#38BDF8",
            "pkg update -y && pkg install -y python && python -m pip install -U pip virtualenv requests flask rich beautifulsoup4 && python --version"
        ));
        list.add(new Preset(
            "code_node",
            "🟢 Node.js + npm + yarn",
            "JavaScript / TypeScript / React / Express development ke liye Node.js LTS setup karo.",
            "Coding", "JS", "#00E676",
            "pkg update -y && pkg install -y nodejs-lts git && npm install -g yarn && node -v && npm -v"
        ));
        list.add(new Preset(
            "code_cpp",
            "⚙️ C / C++ Compiler Stack",
            "clang, gcc alias, make, cmake, gdb aur binutils install karo.",
            "Coding", "C++", "#A78BFA",
            "pkg update -y && pkg install -y clang make cmake gdb binutils pkg-config && clang --version"
        ));
        list.add(new Preset(
            "code_go",
            "🐹 Go (Golang) Setup",
            "Go language compiler aur toolchain install karo.",
            "Coding", "GO", "#00D4FF",
            "pkg update -y && pkg install -y golang && go version"
        ));
        list.add(new Preset(
            "code_rust",
            "🦀 Rust + Cargo Setup",
            "Rust compiler aur Cargo package manager install karo.",
            "Coding", "RS", "#FFB300",
            "pkg update -y && pkg install -y rust && rustc --version && cargo --version"
        ));
        list.add(new Preset(
            "code_java",
            "☕ Java OpenJDK 17",
            "Java programs compile aur run karne ke liye OpenJDK 17 setup karo.",
            "Coding", "JAVA", "#FF6B6B",
            "pkg update -y && pkg install -y openjdk-17 && java -version && javac -version"
        ));
        list.add(new Preset(
            "code_php",
            "🐘 PHP + Composer + SQLite",
            "Backend PHP development aur local testing stack install karo.",
            "Coding", "PHP", "#A78BFA",
            "pkg update -y && pkg install -y php composer sqlite && php -v"
        ));
        list.add(new Preset(
            "code_editors",
            "📝 Pro Code Editors Pack",
            "Nano, Vim, Neovim aur Micro (mouse-friendly modern editor) install karo.",
            "Coding", "EDIT", "#00D4FF",
            "pkg update -y && pkg install -y nano vim neovim micro && echo '=== Editors Ready: nano, vim, nvim, micro ==='"
        ));
        list.add(new Preset(
            "code_git_ssh",
            "🔑 Git + SSH Key Generator",
            "Git install karo aur GitHub ke liye nayi ed25519 SSH key generate karke dikhao.",
            "Coding", "GIT", "#00E676",
            "pkg install -y git openssh && mkdir -p ~/.ssh && ([ -f ~/.ssh/id_ed25519 ] || ssh-keygen -t ed25519 -N '' -f ~/.ssh/id_ed25519) && echo '=== Copy Public Key to GitHub ===' && cat ~/.ssh/id_ed25519.pub"
        ));

        // --- NETWORK ---
        list.add(new Preset(
            "net_speedtest",
            "🚀 Internet Speed Test",
            "Download / Upload speed aur ping check karo (speedtest-cli auto-install).",
            "Network", "SPEED", "#00E676",
            "(command -v speedtest-cli >/dev/null || (pkg install -y python && pip install speedtest-cli)) && speedtest-cli"
        ));
        list.add(new Preset(
            "net_ip",
            "🌐 My Public & Local IP + DNS",
            "Public IP, ISP location, Wi-Fi/local IP aur DNS connectivity ek sath check karo.",
            "Network", "IP", "#00D4FF",
            "echo '=== Public IP ==='; curl -s https://ifconfig.me; echo ''; echo '=== Local Interfaces ==='; ifconfig 2>/dev/null || ip addr 2>/dev/null; echo '=== Ping Test (8.8.8.8) ==='; ping -c 3 8.8.8.8"
        ));
        list.add(new Preset(
            "net_tools",
            "🛠️ Network Diagnostic Suite",
            "nmap, netcat, dnsutils, traceroute, whois, iproute2 aur curl install karo.",
            "Network", "PACK", "#FFB300",
            "pkg update -y && pkg install -y nmap dnsutils traceroute whois curl wget net-tools && echo '=== Network Tools Ready ==='"
        ));
        list.add(new Preset(
            "net_nmap_local",
            "🔍 Nmap Check Localhost Ports",
            "Apne hi device (127.0.0.1) ke open ports aur running services check karo.",
            "Network", "SCAN", "#A78BFA",
            "(command -v nmap >/dev/null || pkg install -y nmap) && nmap -sV 127.0.0.1"
        ));
        list.add(new Preset(
            "net_ssh_start",
            "🔐 Start SSH Server (Port 8022)",
            "PC/Laptop se apne phone ke Termux ko connect karne ke liye SSH server start karo.",
            "Network", "SSH", "#00E676",
            "pkg install -y openssh && echo 'User:' && whoami && echo 'Set password if first time, then sshd starts:' && passwd && sshd && echo 'SSH running on port 8022!'"
        ));
        list.add(new Preset(
            "net_ssh_stop",
            "🛑 Stop SSH Server",
            "Running SSH server (sshd) ko safely band karo.",
            "Network", "STOP", "#FF6B6B",
            "pkill sshd && echo 'SSH server stopped.' || echo 'SSH server was not running.'"
        ));

        // --- SERVERS ---
        list.add(new Preset(
            "srv_python_http",
            "🌍 Start Local Web Server (8080)",
            "/sdcard/Download folder ko Wi-Fi par HTTP server (port 8080) me share karo.",
            "Servers", "LIVE", "#00E676",
            "(command -v python >/dev/null || pkg install -y python) && echo 'Open http://127.0.0.1:8080 (Ctrl+C to stop)' && cd /sdcard/Download && python -m http.server 8080"
        ));
        list.add(new Preset(
            "srv_php",
            "🐘 Start PHP Dev Server (8000)",
            "Current folder ya ~/www par PHP built-in server port 8000 me chalu karo.",
            "Servers", "LIVE", "#A78BFA",
            "(command -v php >/dev/null || pkg install -y php) && mkdir -p ~/www && echo 'Open http://127.0.0.1:8000 (Ctrl+C to stop)' && php -S 0.0.0.0:8000 -t ~/www"
        ));
        list.add(new Preset(
            "srv_nginx",
            "⚡ Install & Start Nginx Server",
            "High-performance Nginx web server install aur start karo (port 8080).",
            "Servers", "PRO", "#00D4FF",
            "pkg update -y && pkg install -y nginx && nginx && echo 'Nginx started! Default: http://127.0.0.1:8080'"
        ));
        list.add(new Preset(
            "srv_tmux",
            "🪟 Install Tmux Multiplexer",
            "Background me multiple terminal sessions ek sath chalane ke liye tmux setup karo.",
            "Servers", "TOOL", "#FFB300",
            "pkg install -y tmux && tmux -V && echo 'Run: tmux new -s work'"
        ));
        list.add(new Preset(
            "srv_cloudflared",
            "☁️ Install Cloudflared Tunnel",
            "Apne local server ko public HTTPS link par share karne ke liye cloudflared install karo.",
            "Servers", "TUNNEL", "#00D4FF",
            "pkg update -y && pkg install -y cloudflared && cloudflared --version && echo 'Usage: cloudflared tunnel --url http://127.0.0.1:8080'"
        ));

        // --- MEDIA ---
        list.add(new Preset(
            "media_ffmpeg",
            "🎬 Install FFmpeg + ImageMagick",
            "Video convert, audio extract, compress, resize aur image editing tools install karo.",
            "Media", "PACK", "#00E676",
            "pkg update -y && pkg install -y ffmpeg imagemagick && ffmpeg -version | head -n 1"
        ));
        list.add(new Preset(
            "media_archive",
            "🗜️ Install Zip / 7z / Tar / Unrar",
            "Kisi bhi zip, tar.gz, 7z ya compressed file ko extract/compress karne ke tools.",
            "Media", "PACK", "#FFB300",
            "pkg update -y && pkg install -y zip unzip tar gzip bzip2 xz-utils && (pkg install -y 7zip || pkg install -y p7zip) && echo '=== Archive Tools Ready ==='"
        ));
        list.add(new Preset(
            "media_large",
            "📊 Find Largest Folders",
            "Storage kahan bhar rahi hai — Termux home aur Downloads me bade folders dikhao.",
            "Media", "SIZE", "#00D4FF",
            "echo '=== Home Folder ==='; du -sh ~/* 2>/dev/null | sort -hr | head -n 15; echo '=== Downloads ==='; du -sh /sdcard/Download/* 2>/dev/null | sort -hr | head -n 15"
        ));
        list.add(new Preset(
            "media_api",
            "📲 Install Termux:API Package",
            "Battery, torch, notification, TTS, camera, clipboard commands ke liye (needs Termux:API app).",
            "Media", "API", "#A78BFA",
            "pkg update -y && pkg install -y termux-api && echo '=== Termux:API CLI Installed ==='"
        ));

        // --- AI & FUN ---
        list.add(new Preset(
            "ai_python_sdk",
            "🤖 Install AI Python SDKs",
            "Gemini API (google-genai), OpenAI SDK, requests aur Rich terminal UI install karo.",
            "AI & Fun", "AI", "#A78BFA",
            "pkg update -y && pkg install -y python && python -m pip install -U pip google-genai openai requests rich && echo '=== AI Python SDKs Ready! ==='"
        ));
        list.add(new Preset(
            "ai_fastfetch",
            "✨ Fastfetch / Neofetch Banner",
            "Cool Linux style ASCII system banner dikhao.",
            "AI & Fun", "COOL", "#00E676",
            "(command -v fastfetch >/dev/null || pkg install -y fastfetch) && fastfetch"
        ));
        list.add(new Preset(
            "ai_btop",
            "📈 Live CPU/RAM Monitor (btop/htop)",
            "Real-time graphical process aur CPU/RAM monitor terminal me open karo.",
            "AI & Fun", "LIVE", "#00D4FF",
            "(command -v htop >/dev/null || pkg install -y htop) && htop"
        ));
        list.add(new Preset(
            "ai_ranger",
            "🗂️ Terminal File Manager (mc/ranger)",
            "Keyboard se files browse karne ke liye Midnight Commander / Ranger install karo.",
            "AI & Fun", "FILE", "#FFB300",
            "pkg update -y && pkg install -y mc python && mc"
        ));
        list.add(new Preset(
            "ai_fun",
            "🎮 Hacker Matrix + Fun Pack",
            "cmatrix, figlet, cowsay, fortune aur sl install karke cool Matrix rain chalu karo!",
            "AI & Fun", "FUN", "#00E676",
            "pkg update -y && pkg install -y cmatrix figlet cowsay fortune && figlet 'ABIMUX AI' && sleep 1 && cmatrix"
        ));

        return list;
    }

    public static List<CommandEntry> getCommands() {
        List<CommandEntry> c = new ArrayList<>();

        // pkg / apt
        c.add(new CommandEntry("pkg update -y && pkg upgrade -y", "Update & Upgrade All", "Saare installed packages ko latest update karo", "pkg/apt", false));
        c.add(new CommandEntry("pkg install ", "Install Package", "Koi bhi Termux package install karo (e.g. python)", "pkg/apt", true));
        c.add(new CommandEntry("pkg uninstall ", "Uninstall Package", "Installed package ko remove karo", "pkg/apt", true));
        c.add(new CommandEntry("pkg search ", "Search Package", "Termux repo me package khojo", "pkg/apt", true));
        c.add(new CommandEntry("pkg show ", "Package Details", "Package ka version, size aur info dekho", "pkg/apt", true));
        c.add(new CommandEntry("pkg list-installed", "List Installed", "Saare installed packages dikhao", "pkg/apt", false));
        c.add(new CommandEntry("pkg list-all", "List All Available", "Termux ke saare available packages ki list", "pkg/apt", false));
        c.add(new CommandEntry("pkg clean", "Clean Cache", "Downloaded .deb cache clear karke space bachao", "pkg/apt", false));
        c.add(new CommandEntry("apt autoremove -y", "Remove Unused", "Faltu unused dependencies delete karo", "pkg/apt", false));
        c.add(new CommandEntry("dpkg --configure -a", "Fix Broken dpkg", "Interrupted package installation fix karo", "pkg/apt", false));
        c.add(new CommandEntry("apt --fix-broken install -y", "Fix Broken Deps", "Tooti hui dependencies automatically repair karo", "pkg/apt", false));
        c.add(new CommandEntry("termux-change-repo", "Change Repo Mirror", "Fast download mirror choose karo", "pkg/apt", false));

        // Files
        c.add(new CommandEntry("termux-setup-storage", "Setup Storage", "Phone internal storage (/sdcard) access do", "Files", false));
        c.add(new CommandEntry("ls -la", "List All Files", "Hidden files samet detailed file list dekho", "Files", false));
        c.add(new CommandEntry("ls -lh", "List with Sizes", "Human-readable KB/MB/GB size ke sath list", "Files", false));
        c.add(new CommandEntry("pwd", "Current Directory", "Abhi kis folder me ho uska path dekho", "Files", false));
        c.add(new CommandEntry("cd /sdcard/Download", "Open Downloads", "Phone ke Downloads folder me jao", "Files", false));
        c.add(new CommandEntry("cd ~", "Go Home", "Termux home folder me wapas jao", "Files", false));
        c.add(new CommandEntry("cd ..", "Go Back One Folder", "Parent directory me jao", "Files", false));
        c.add(new CommandEntry("mkdir -p ", "Create Folder", "Naya folder banao (nested bhi chalega)", "Files", true));
        c.add(new CommandEntry("touch ", "Create Empty File", "Nayi blank file banao", "Files", true));
        c.add(new CommandEntry("cat ", "Read File", "Text file ka content terminal me print karo", "Files", true));
        c.add(new CommandEntry("cp -r ", "Copy File/Folder", "File ya folder copy karo: cp -r src dst", "Files", true));
        c.add(new CommandEntry("mv ", "Move / Rename", "File move ya rename karo: mv old new", "Files", true));
        c.add(new CommandEntry("rm -i ", "Delete File Safely", "Confirmation ke sath file delete karo", "Files", true));
        c.add(new CommandEntry("rm -rf ", "Force Delete Folder", "Folder aur uske andar sab delete (dhyaan se!)", "Files", true));
        c.add(new CommandEntry("chmod +x ", "Make Executable", "Script ko run karne layak permission do", "Files", true));
        c.add(new CommandEntry("find . -name \"*\"", "Find Files", "Current folder me file search karo", "Files", true));
        c.add(new CommandEntry("du -sh *", "Folder Sizes", "Har file/folder ka total size dekho", "Files", false));
        c.add(new CommandEntry("tree -L 2", "Folder Tree View", "Folder structure ko tree diagram me dekho", "Files", false));
        c.add(new CommandEntry("termux-open ", "Open File in App", "Android ke default app me file/PDF/video kholo", "Files", true));

        // Download
        c.add(new CommandEntry("curl -L -C - -O ", "curl Resume Download", "Direct link se file download + resume support", "Download", true));
        c.add(new CommandEntry("wget -c ", "wget Download", "Internet se file download karo resume ke sath", "Download", true));
        c.add(new CommandEntry("wget -mkEpnp ", "Mirror Full Website", "Poori website offline ke liye download karo", "Download", true));
        c.add(new CommandEntry("aria2c -x 16 -s 16 -d /sdcard/Download/AbimuxAI ", "aria2c 16x Fast Download", "Ultra-fast multi-connection file download", "Download", true));
        c.add(new CommandEntry("yt-dlp -P /sdcard/Download/AbimuxAI ", "yt-dlp Best Video", "YouTube/Insta/X/TikTok video download karo", "Download", true));
        c.add(new CommandEntry("yt-dlp -x --audio-format mp3 -P /sdcard/Download/AbimuxAI ", "yt-dlp MP3 Audio", "Sirf audio MP3 quality me download karo", "Download", true));
        c.add(new CommandEntry("yt-dlp -F ", "yt-dlp List Formats", "Video ki saari available qualities (4K/1080p/720p) dekho", "Download", true));
        c.add(new CommandEntry("gallery-dl -d /sdcard/Download/AbimuxAI ", "gallery-dl Images", "Instagram/Reddit/gallery images batch download", "Download", true));
        c.add(new CommandEntry("curl -sI ", "Check URL Headers", "File size, HTTP status aur redirect check karo", "Download", true));

        // Network
        c.add(new CommandEntry("curl -s https://ifconfig.me && echo ''", "My Public IP", "Apna current internet public IP dekho", "Network", false));
        c.add(new CommandEntry("ifconfig", "Local Network Info", "Wi-Fi/mobile IP aur interfaces dekho", "Network", false));
        c.add(new CommandEntry("ping -c 4 google.com", "Ping Test", "Internet connection aur latency check karo", "Network", false));
        c.add(new CommandEntry("traceroute google.com", "Traceroute", "Network packets ka route trace karo", "Network", false));
        c.add(new CommandEntry("nslookup google.com", "DNS Lookup", "Domain ka IP address check karo", "Network", false));
        c.add(new CommandEntry("speedtest-cli", "Internet Speed Test", "Download/upload Mbps speed measure karo", "Network", false));
        c.add(new CommandEntry("nmap -sV 127.0.0.1", "Scan Local Ports", "Apne device par open ports inspect karo", "Network", false));
        c.add(new CommandEntry("netstat -tulnp", "Active Connections", "Open ports aur listening services dekho", "Network", false));
        c.add(new CommandEntry("whois ", "WHOIS Domain Info", "Domain registration details check karo", "Network", true));
        c.add(new CommandEntry("cloudflared tunnel --url http://127.0.0.1:8080", "Cloudflare Public URL", "Local port 8080 ko HTTPS link par live karo", "Network", false));

        // Git
        c.add(new CommandEntry("git clone ", "Git Clone Repo", "GitHub repository download karo", "Git", true));
        c.add(new CommandEntry("git status", "Git Status", "Modified aur untracked files dekho", "Git", false));
        c.add(new CommandEntry("git add . && git commit -m \"update\"", "Git Add & Commit", "Saare changes stage aur commit karo", "Git", false));
        c.add(new CommandEntry("git pull", "Git Pull", "Remote se latest code update karo", "Git", false));
        c.add(new CommandEntry("git push", "Git Push", "Apne commits GitHub par upload karo", "Git", false));
        c.add(new CommandEntry("git log --oneline -n 10", "Git Recent Logs", "Last 10 commits ek-ek line me dekho", "Git", false));
        c.add(new CommandEntry("git branch -a", "List Branches", "Saare local aur remote branches dekho", "Git", false));
        c.add(new CommandEntry("git diff", "Show Diff", "Uncommitted code changes compare karo", "Git", false));

        // Python
        c.add(new CommandEntry("python --version", "Python Version", "Installed Python version check karo", "Python", false));
        c.add(new CommandEntry("python -m http.server 8080", "Python Web Server", "Current folder ko port 8080 par serve karo", "Python", false));
        c.add(new CommandEntry("python -m venv venv && source venv/bin/activate", "Create & Activate venv", "Naya isolated Python virtual environment banao", "Python", false));
        c.add(new CommandEntry("pip install ", "Pip Install", "Python library install karo", "Python", true));
        c.add(new CommandEntry("pip install -r requirements.txt", "Install Requirements", "Project ki saari Python dependencies install karo", "Python", false));
        c.add(new CommandEntry("pip list", "List Python Packages", "Saari installed pip libraries dekho", "Python", false));
        c.add(new CommandEntry("python ", "Run Python Script", "Python file execute karo", "Python", true));

        // Node
        c.add(new CommandEntry("node -v && npm -v", "Node & npm Version", "Node.js aur npm version check karo", "Node", false));
        c.add(new CommandEntry("npm init -y", "Init Node Project", "Naya package.json initialize karo", "Node", false));
        c.add(new CommandEntry("npm install", "Install Dependencies", "node_modules install karo", "Node", false));
        c.add(new CommandEntry("npm install ", "Install npm Package", "Node library install karo", "Node", true));
        c.add(new CommandEntry("npm run dev", "Run Dev Server", "Vite/Next/Node dev script start karo", "Node", false));
        c.add(new CommandEntry("npx ", "Run npx Tool", "Install kiye bina npm CLI chalao", "Node", true));

        // FFmpeg
        c.add(new CommandEntry("ffmpeg -i input.mp4 -vn -ab 192k output.mp3", "Video to MP3", "MP4 video se high-quality MP3 audio nikalo", "FFmpeg", true));
        c.add(new CommandEntry("ffmpeg -i input.mp4 -vcodec libx264 -crf 28 compressed.mp4", "Compress Video", "Quality bachate hue video size kam karo", "FFmpeg", true));
        c.add(new CommandEntry("ffmpeg -i input.mkv -c copy output.mp4", "Convert MKV to MP4", "Re-encode kiye bina fast container convert", "FFmpeg", true));
        c.add(new CommandEntry("ffmpeg -i input.mp4 -vf \"fps=12,scale=480:-1\" output.gif", "Video to GIF", "Video clip ko animated GIF banao", "FFmpeg", true));
        c.add(new CommandEntry("ffmpeg -i input.mp4 -ss 00:00:10 -t 00:00:30 -c copy clip.mp4", "Cut Video Clip", "10s se 40s tak fast trim karo", "FFmpeg", true));

        // Archive
        c.add(new CommandEntry("unzip ", "Unzip Archive", ".zip file ko extract karo", "Archive", true));
        c.add(new CommandEntry("zip -r archive.zip ", "Create Zip", "Folder ko .zip file me pack karo", "Archive", true));
        c.add(new CommandEntry("tar -xvf ", "Extract tar / tar.gz", "Tarball archive extract karo", "Archive", true));
        c.add(new CommandEntry("tar -czvf archive.tar.gz ", "Create tar.gz", "Folder ko compressed tar.gz banao", "Archive", true));
        c.add(new CommandEntry("7z x ", "Extract 7z / rar", "7-Zip ya compressed file extract karo", "Archive", true));

        // System
        c.add(new CommandEntry("clear", "Clear Screen", "Terminal screen saaf karo", "System", false));
        c.add(new CommandEntry("history | tail -n 30", "Recent History", "Last 30 run ki hui commands dekho", "System", false));
        c.add(new CommandEntry("uname -a", "Kernel & Arch", "System architecture (aarch64/arm) dekho", "System", false));
        c.add(new CommandEntry("df -h", "Disk Space", "Free aur used storage check karo", "System", false));
        c.add(new CommandEntry("free -h", "RAM Usage", "Available aur used memory dekho", "System", false));
        c.add(new CommandEntry("ps aux", "Running Processes", "Saari active processes list karo", "System", false));
        c.add(new CommandEntry("htop", "Interactive Task Manager", "Live CPU/RAM/process monitor kholo", "System", false));
        c.add(new CommandEntry("kill -9 ", "Force Kill PID", "Atki hui process band karo (PID do)", "System", true));
        c.add(new CommandEntry("whoami", "Current Username", "Termux user ID dekho", "System", false));
        c.add(new CommandEntry("date", "Current Date/Time", "System date aur time print karo", "System", false));
        c.add(new CommandEntry("termux-wake-lock", "Keep CPU Awake", "Background download/server ke time sleep roko", "System", false));
        c.add(new CommandEntry("termux-wake-unlock", "Release Wake Lock", "Battery bachane ke liye wake lock hatao", "System", false));
        c.add(new CommandEntry("termux-info", "Termux Diagnostic Info", "Bug report ya specs ke liye full info", "System", false));
        c.add(new CommandEntry("exit", "Exit Session", "Current terminal session band karo", "System", false));

        // SSH
        c.add(new CommandEntry("sshd", "Start SSH Daemon", "Port 8022 par SSH server start karo", "SSH", false));
        c.add(new CommandEntry("pkill sshd", "Stop SSH Daemon", "SSH server band karo", "SSH", false));
        c.add(new CommandEntry("passwd", "Set SSH Password", "Remote login password set/change karo", "SSH", false));
        c.add(new CommandEntry("ssh user@host -p 22", "Connect Remote SSH", "Kisi remote Linux server se connect karo", "SSH", true));
        c.add(new CommandEntry("ssh-keygen -t ed25519", "Generate SSH Key", "Nayi secure SSH key pair banao", "SSH", false));
        c.add(new CommandEntry("scp ", "Secure Copy via SSH", "Remote server se file bhejo/lao", "SSH", true));

        // Editors
        c.add(new CommandEntry("nano ", "Edit with Nano", "Easy beginner-friendly text editor kholo", "Editors", true));
        c.add(new CommandEntry("micro ", "Edit with Micro", "Modern editor (Ctrl+S save, Ctrl+Q quit)", "Editors", true));
        c.add(new CommandEntry("vim ", "Edit with Vim", "Powerful coder text editor kholo", "Editors", true));
        c.add(new CommandEntry("nvim ", "Edit with Neovim", "Modern Vim fork kholo", "Editors", true));

        // Fun
        c.add(new CommandEntry("fastfetch", "System Banner", "Cool ASCII logo + phone specs dikhao", "Fun", false));
        c.add(new CommandEntry("cmatrix", "Matrix Rain", "Hacker-style falling green code effect", "Fun", false));
        c.add(new CommandEntry("figlet Abimux AI", "Big ASCII Text", "Bade ASCII art letters print karo", "Fun", false));
        c.add(new CommandEntry("cowsay Namaste Abimux AI", "Talking Cow", "Funny ASCII cow message", "Fun", false));

        return c;
    }

    /**
     * Safely quote a string for POSIX sh single-quoted context.
     */
    public static String shellQuote(String input) {
        if (input == null) return "''";
        return "'" + input.replace("'", "'\"'\"'") + "'";
    }

    public static String detectDownloadMode(String url) {
        if (url == null) return DL_MODE_CURL;
        String u = url.trim().toLowerCase(Locale.ROOT);
        if (u.contains("youtube.com/playlist") || u.contains("list=")) {
            return DL_MODE_PLAYLIST;
        }
        if (u.contains("youtube.com") || u.contains("youtu.be")
                || u.contains("instagram.com") || u.contains("tiktok.com")
                || u.contains("twitter.com") || u.contains("x.com")
                || u.contains("reddit.com") || u.contains("facebook.com")
                || u.contains("fb.watch") || u.contains("vimeo.com")
                || u.contains("dailymotion.com") || u.contains("soundcloud.com")
                || u.contains("twitch.tv")) {
            return DL_MODE_VIDEO_BEST;
        }
        if (u.endsWith(".git") || (u.startsWith("https://github.com/") && u.split("/").length == 5)) {
            return DL_MODE_GIT;
        }
        if (u.endsWith(".zip") || u.endsWith(".apk") || u.endsWith(".mp4")
                || u.endsWith(".mkv") || u.endsWith(".mp3") || u.endsWith(".pdf")
                || u.endsWith(".tar.gz") || u.endsWith(".iso") || u.endsWith(".7z")
                || u.endsWith(".rar") || u.endsWith(".img") || u.endsWith(".deb")
                || u.endsWith(".bin") || u.endsWith(".exe") || u.endsWith(".dmg")) {
            return DL_MODE_ARIA2;
        }
        return DL_MODE_CURL;
    }

    public static String buildDownloadCommand(String rawUrl, String mode, String outputDir, boolean autoInstall) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        String dir = (outputDir == null || outputDir.trim().isEmpty())
                ? TermuxAiPreferences.DEFAULT_DOWNLOAD_DIR : outputDir.trim();
        String resolvedMode = (mode == null || mode.equals(DL_MODE_AUTO)) ? detectDownloadMode(url) : mode;

        String qUrl = shellQuote(url);
        String qDir = shellQuote(dir);

        StringBuilder sb = new StringBuilder();
        sb.append("mkdir -p ").append(qDir).append(" && ");

        switch (resolvedMode) {
            case DL_MODE_VIDEO_BEST:
                if (autoInstall) {
                    sb.append("(command -v yt-dlp >/dev/null && command -v ffmpeg >/dev/null || (pkg update -y && pkg install -y python ffmpeg && pip install -U yt-dlp)) && ");
                }
                sb.append("yt-dlp -f 'bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/b' --merge-output-format mp4 -P ").append(qDir)
                  .append(" -o '%(title).120s.%(ext)s' ").append(qUrl);
                break;

            case DL_MODE_VIDEO_720:
                if (autoInstall) {
                    sb.append("(command -v yt-dlp >/dev/null && command -v ffmpeg >/dev/null || (pkg update -y && pkg install -y python ffmpeg && pip install -U yt-dlp)) && ");
                }
                sb.append("yt-dlp -f 'bv*[height<=720][ext=mp4]+ba[ext=m4a]/b[height<=720]/b' --merge-output-format mp4 -P ").append(qDir)
                  .append(" -o '%(title).120s.%(ext)s' ").append(qUrl);
                break;

            case DL_MODE_AUDIO_MP3:
                if (autoInstall) {
                    sb.append("(command -v yt-dlp >/dev/null && command -v ffmpeg >/dev/null || (pkg update -y && pkg install -y python ffmpeg && pip install -U yt-dlp)) && ");
                }
                sb.append("yt-dlp -x --audio-format mp3 --audio-quality 0 -P ").append(qDir)
                  .append(" -o '%(title).120s.%(ext)s' ").append(qUrl);
                break;

            case DL_MODE_PLAYLIST:
                if (autoInstall) {
                    sb.append("(command -v yt-dlp >/dev/null && command -v ffmpeg >/dev/null || (pkg update -y && pkg install -y python ffmpeg && pip install -U yt-dlp)) && ");
                }
                sb.append("yt-dlp --yes-playlist -f 'bv*[height<=720]+ba/b' --merge-output-format mp4 -P ").append(qDir)
                  .append(" -o '%(playlist_title)s/%(playlist_index)s - %(title).100s.%(ext)s' ").append(qUrl);
                break;

            case DL_MODE_ARIA2:
                if (autoInstall) {
                    sb.append("(command -v aria2c >/dev/null || pkg install -y aria2) && ");
                }
                sb.append("aria2c -x 16 -s 16 -k 1M -d ").append(qDir).append(" ").append(qUrl);
                break;

            case DL_MODE_WGET_SITE:
                if (autoInstall) {
                    sb.append("(command -v wget >/dev/null || pkg install -y wget) && ");
                }
                sb.append("wget -mkEpnp --no-check-certificate -P ").append(shellQuote(dir + "/website")).append(" ").append(qUrl);
                break;

            case DL_MODE_GIT:
                if (autoInstall) {
                    sb.append("(command -v git >/dev/null || pkg install -y git) && ");
                }
                sb.append("mkdir -p ~/projects && cd ~/projects && git clone ").append(qUrl).append(" && ls -la");
                break;

            case DL_MODE_CURL:
            default:
                if (autoInstall) {
                    sb.append("(command -v curl >/dev/null || pkg install -y curl) && ");
                }
                sb.append("cd ").append(qDir).append(" && curl -L -C - -O --fail ").append(qUrl).append(" && ls -lh");
                break;
        }

        sb.append(" && echo '=== Download Complete! Saved in ").append(dir.replace("'", "")).append(" ==='");
        return sb.toString();
    }

    /**
     * Kalidroid-style toggleable background services (Start / Stop / Status).
     */
    public static List<LabService> getLabServices() {
        List<LabService> list = new ArrayList<>();
        list.add(new LabService(
            "svc_ssh",
            "SSH Server (sshd)",
            "Port 8022",
            "Laptop/PC se secure remote shell access ke liye",
            "#00E676",
            "(command -v sshd >/dev/null || pkg install -y openssh) && whoami && echo 'Tip: first time run passwd' && sshd && echo 'SSH running on port 8022!'",
            "pkill sshd && echo 'SSH stopped.' || echo 'SSH not running.'",
            "pgrep -a sshd && echo 'STATUS: RUNNING (port 8022)' || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_http",
            "Python HTTP Server",
            "Port 8080",
            "/sdcard/Download folder Wi-Fi/localhost par serve karo",
            "#00D4FF",
            "(command -v python >/dev/null || pkg install -y python) && pkill -f 'http.server 8080' 2>/dev/null; cd /sdcard/Download && nohup python -m http.server 8080 > ~/http8080.log 2>&1 & echo 'Started! Open http://127.0.0.1:8080'",
            "pkill -f 'http.server 8080' && echo 'HTTP server stopped.' || echo 'HTTP server not running.'",
            "pgrep -af 'http.server 8080' && echo 'STATUS: RUNNING' || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_nginx",
            "Nginx Web Server",
            "Port 8080",
            "High-performance HTTP web server & reverse proxy",
            "#38BDF8",
            "(command -v nginx >/dev/null || pkg install -y nginx) && nginx && echo 'Nginx started! http://127.0.0.1:8080'",
            "nginx -s stop 2>/dev/null || pkill nginx && echo 'Nginx stopped.' || echo 'Nginx not running.'",
            "pgrep -a nginx && echo 'STATUS: RUNNING' || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_php",
            "PHP Dev Server",
            "Port 8000",
            "~/www folder par local PHP backend server",
            "#A78BFA",
            "(command -v php >/dev/null || pkg install -y php) && mkdir -p ~/www && pkill -f 'php -S 0.0.0.0:8000' 2>/dev/null; nohup php -S 0.0.0.0:8000 -t ~/www > ~/php8000.log 2>&1 & echo 'PHP server live: http://127.0.0.1:8000'",
            "pkill -f 'php -S 0.0.0.0:8000' && echo 'PHP server stopped.' || echo 'PHP server not running.'",
            "pgrep -af 'php -S 0.0.0.0:8000' && echo 'STATUS: RUNNING' || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_postgres",
            "PostgreSQL Database",
            "Port 5432",
            "Persistent relational SQL database service",
            "#00E676",
            "(command -v postgres >/dev/null || pkg install -y postgresql) && ([ -d ~/pgdata ] || initdb ~/pgdata) && pg_ctl -D ~/pgdata -l ~/pgdata/postgres.log start && echo 'PostgreSQL started on 5432!'",
            "pg_ctl -D ~/pgdata stop 2>/dev/null && echo 'PostgreSQL stopped.' || echo 'PostgreSQL not running.'",
            "pg_ctl -D ~/pgdata status 2>/dev/null || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_redis",
            "Redis Cache Server",
            "Port 6379",
            "Fast in-memory key-value database & queue",
            "#FFB300",
            "(command -v redis-server >/dev/null || pkg install -y redis) && redis-server --daemonize yes && echo 'Redis started on 6379!'",
            "redis-cli shutdown 2>/dev/null || pkill redis-server && echo 'Redis stopped.' || echo 'Redis not running.'",
            "pgrep -a redis-server && redis-cli ping || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_vnc",
            "XFCE4 VNC Desktop",
            "Port 5901",
            "Full Linux graphical desktop (AVNC / VNC Viewer)",
            "#A78BFA",
            "(command -v vncserver >/dev/null || (pkg install -y x11-repo && pkg install -y tigervnc xfce4 xfce4-terminal)) && vncserver -kill :1 2>/dev/null; vncserver :1 -geometry 1280x720 -depth 24 && echo 'VNC Desktop ready at 127.0.0.1:5901'",
            "vncserver -kill :1 2>/dev/null && echo 'VNC stopped.' || echo 'VNC not running.'",
            "vncserver -list 2>/dev/null || echo 'STATUS: STOPPED'"
        ));
        list.add(new LabService(
            "svc_tunnel",
            "Cloudflared Tunnel",
            "HTTPS",
            "Local port 8080 ko temporary public HTTPS URL par share karo",
            "#00D4FF",
            "(command -v cloudflared >/dev/null || pkg install -y cloudflared) && echo 'Starting HTTPS tunnel for :8080 (Ctrl+C to stop)...' && cloudflared tunnel --url http://127.0.0.1:8080",
            "pkill cloudflared && echo 'Tunnel stopped.' || echo 'Tunnel not running.'",
            "pgrep -a cloudflared && echo 'STATUS: RUNNING' || echo 'STATUS: STOPPED'"
        ));
        return list;
    }

    /**
     * Rootless persistent Linux distributions powered by Termux proot-distro.
     */
    public static List<DistroEntry> getDistros() {
        List<DistroEntry> list = new ArrayList<>();
        list.add(new DistroEntry("ubuntu", "Ubuntu 24.04 LTS", "~30 MB", "Most popular developer & AI Linux distro with full apt repo", "#FF7043"));
        list.add(new DistroEntry("debian", "Debian 12 Bookworm", "~28 MB", "Rock-solid lightweight stable Linux server environment", "#E91E63"));
        list.add(new DistroEntry("alpine", "Alpine Linux", "~5 MB", "Ultra-lightweight musl container distro — instant boot", "#00D4FF"));
        list.add(new DistroEntry("fedora", "Fedora Linux", "~45 MB", "Modern RPM-based developer workstation with dnf", "#38BDF8"));
        list.add(new DistroEntry("archlinux", "Arch Linux", "~90 MB", "Rolling release distro with pacman for power users", "#A78BFA"));
        return list;
    }

    public static String buildDistroInstallCmd(String distroId) {
        String id = shellQuote(distroId);
        return "(command -v proot-distro >/dev/null || (pkg update -y && pkg install -y proot-distro)) && proot-distro install " + id + " && echo '=== Installed " + distroId + "! Tap Login to enter. ==='";
    }

    public static String buildDistroLoginCmd(String distroId) {
        String id = shellQuote(distroId);
        return "(command -v proot-distro >/dev/null || pkg install -y proot-distro) && proot-distro login " + id;
    }

    public static String buildDistroRemoveCmd(String distroId) {
        String id = shellQuote(distroId);
        return "proot-distro remove " + id;
    }

    public static int computeSafeQemuRamMb(long totalRamMb) {
        if (totalRamMb <= 0) return 1024;
        long quarter = totalRamMb / 4;
        if (quarter < 768) return 768;
        if (quarter > 2048) return 2048;
        return (int) ((quarter / 256) * 256);
    }

    public static int computeSafeQemuSmp(int cpuCores) {
        if (cpuCores <= 2) return 1;
        return 2; // Best for big.LITTLE ARM64 SoCs (e.g. Dimensity 6400 Max: 2x A76 + 6x A55)
    }
}

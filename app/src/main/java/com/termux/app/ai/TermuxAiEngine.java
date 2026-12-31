package com.termux.app.ai;

import android.os.Handler;
import android.os.Looper;

import com.termux.app.ai.TermuxAiModels.AiCommandSuggestion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dual-mode AI Terminal Assistant:
 * 1) Smart Offline bilingual (Hindi/Hinglish/English) intent-to-Termux engine (no API key needed)
 * 2) Optional Live LLM via Gemini API or any OpenAI-compatible endpoint
 */
public final class TermuxAiEngine {

    private static final Pattern URL_PATTERN = Pattern.compile("(https?://[^\\s\"'<>]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```(?:bash|sh|shell|zsh|termux)?\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern PORT_PATTERN = Pattern.compile("\\b([1-9][0-9]{2,4})\\b");

    private static final String SYSTEM_PROMPT =
        "You are Termux AI, an expert Android Termux terminal assistant. " +
        "Reply concisely in the same language as the user (Hindi/Hinglish/English). " +
        "Always provide exact, safe, copy-paste-ready Termux commands (using pkg, apt, bash, python, pip, yt-dlp, aria2c, curl, wget, git, etc. — never sudo unless discussing proot/root). " +
        "Wrap every runnable command or script inside ```bash ... ``` fenced code blocks so the app can show 1-tap Run buttons. " +
        "For downloads, save to /sdcard/Download/TermuxAI by default. " +
        "Never recommend destructive commands without warning.";

    private TermuxAiEngine() {}

    public interface Callback {
        void onResult(String text, List<AiCommandSuggestion> commands, String sourceTag);
    }

    public static void ask(TermuxAiPreferences prefs, String prompt, Callback callback) {
        String mode = prefs.getAiMode();
        String geminiKey = prefs.getGeminiApiKey();
        String openaiKey = prefs.getOpenAiApiKey();

        boolean useGemini = (TermuxAiPreferences.MODE_GEMINI.equals(mode) && !geminiKey.isEmpty())
                || (TermuxAiPreferences.MODE_AUTO.equals(mode) && !geminiKey.isEmpty());
        boolean useOpenAi = !useGemini && (
                (TermuxAiPreferences.MODE_OPENAI.equals(mode) && !openaiKey.isEmpty())
                || (TermuxAiPreferences.MODE_AUTO.equals(mode) && !openaiKey.isEmpty()));

        if (TermuxAiPreferences.MODE_OFFLINE.equals(mode) || (!useGemini && !useOpenAi)) {
            OfflineResult r = runOffline(prompt, prefs.getDownloadDir());
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(r.text, r.commands, "Offline AI"));
            return;
        }

        new Thread(() -> {
            try {
                String reply;
                String tag;
                if (useGemini) {
                    reply = callGemini(prefs, prompt);
                    tag = "Gemini AI";
                } else {
                    reply = callOpenAi(prefs, prompt);
                    tag = "Live AI";
                }
                List<AiCommandSuggestion> cmds = extractCodeBlocks(reply);
                String cleanText = stripCodeBlocks(reply);
                if (cleanText.isEmpty()) cleanText = "Yeh Termux command run karo:";
                final String finalText = cleanText;
                final String finalTag = tag;
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(finalText, cmds, finalTag));
            } catch (Exception e) {
                OfflineResult fallback = runOffline(prompt, prefs.getDownloadDir());
                String msg = "⚠ Live AI error (" + safeMsg(e) + "). Offline AI se jawab:\n\n" + fallback.text;
                new Handler(Looper.getMainLooper()).post(() -> callback.onResult(msg, fallback.commands, "Offline Fallback"));
            }
        }).start();
    }

    private static String callGemini(TermuxAiPreferences prefs, String prompt) throws Exception {
        String model = prefs.getGeminiModel();
        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/" + model
                + ":generateContent?key=" + prefs.getGeminiApiKey();

        JSONObject body = new JSONObject();
        JSONObject sysParts = new JSONObject();
        sysParts.put("text", SYSTEM_PROMPT);
        body.put("system_instruction", new JSONObject().put("parts", new JSONArray().put(sysParts)));

        JSONObject userParts = new JSONObject();
        userParts.put("text", prompt);
        JSONObject content = new JSONObject().put("role", "user").put("parts", new JSONArray().put(userParts));
        body.put("contents", new JSONArray().put(content));

        String raw = httpPostJson(endpoint, body.toString(), null);
        JSONObject res = new JSONObject(raw);
        JSONArray candidates = res.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new IllegalStateException("Empty Gemini response");
        }
        JSONObject part = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0);
        return part.getString("text").trim();
    }

    private static String callOpenAi(TermuxAiPreferences prefs, String prompt) throws Exception {
        String baseUrl = prefs.getOpenAiBaseUrl();
        while (baseUrl.endsWith("/")) baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        String endpoint = baseUrl + "/chat/completions";

        JSONObject body = new JSONObject();
        body.put("model", prefs.getOpenAiModel());
        JSONArray msgs = new JSONArray();
        msgs.put(new JSONObject().put("role", "system").put("content", SYSTEM_PROMPT));
        msgs.put(new JSONObject().put("role", "user").put("content", prompt));
        body.put("messages", msgs);

        String raw = httpPostJson(endpoint, body.toString(), "Bearer " + prefs.getOpenAiApiKey());
        JSONObject res = new JSONObject(raw);
        return res.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim();
    }

    private static String httpPostJson(String endpoint, String jsonBody, String authHeader) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (authHeader != null && !authHeader.isEmpty()) {
                conn.setRequestProperty("Authorization", authHeader);
            }

            byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }

            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (is != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                }
            }
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code);
            }
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private static String safeMsg(Exception e) {
        String m = e.getMessage();
        return (m == null || m.isEmpty()) ? e.getClass().getSimpleName() : m;
    }

    public static List<AiCommandSuggestion> extractCodeBlocks(String markdown) {
        List<AiCommandSuggestion> out = new ArrayList<>();
        if (markdown == null) return out;
        Matcher m = CODE_BLOCK_PATTERN.matcher(markdown);
        int idx = 1;
        while (m.find()) {
            String cmd = m.group(1).trim();
            if (!cmd.isEmpty()) {
                // Skip leading "$ " prompt prefixes if LLM included them
                String[] lines = cmd.split("\\n");
                StringBuilder cleaned = new StringBuilder();
                for (String line : lines) {
                    String trimmed = line;
                    if (trimmed.startsWith("$ ")) trimmed = trimmed.substring(2);
                    if (cleaned.length() > 0) cleaned.append('\n');
                    cleaned.append(trimmed);
                }
                String label = out.isEmpty() ? "Run Command" : "Command " + idx;
                out.add(new AiCommandSuggestion(label, cleaned.toString()));
                idx++;
            }
        }
        return out;
    }

    private static String stripCodeBlocks(String markdown) {
        if (markdown == null) return "";
        return CODE_BLOCK_PATTERN.matcher(markdown).replaceAll("").trim().replaceAll("\\n{3,}", "\n\n");
    }

    public static boolean isDangerousCommand(String command) {
        if (command == null) return false;
        String lower = command.toLowerCase(Locale.ROOT);
        return lower.contains("rm -rf /")
                || lower.contains("rm -rf /*")
                || lower.contains("rm -rf ~")
                || lower.contains("rm -rf $home")
                || lower.contains("mkfs")
                || lower.contains("dd if=")
                || lower.contains(":(){ :|:& };:");
    }

    public static final class OfflineResult {
        public final String text;
        public final List<AiCommandSuggestion> commands;

        public OfflineResult(String text, List<AiCommandSuggestion> commands) {
            this.text = text;
            this.commands = commands;
        }
    }

    public static OfflineResult runOffline(String rawPrompt, String downloadDir) {
        String prompt = rawPrompt == null ? "" : rawPrompt.trim();
        String p = prompt.toLowerCase(Locale.ROOT);
        List<AiCommandSuggestion> cmds = new ArrayList<>();

        // 1) If user pasted a URL directly, build smart download commands!
        Matcher urlMatcher = URL_PATTERN.matcher(prompt);
        if (urlMatcher.find()) {
            String url = urlMatcher.group(1).replaceAll("[.,;!?)]+$", "");
            boolean wantMp3 = p.contains("mp3") || p.contains("audio") || p.contains("song") || p.contains("गाना") || p.contains("ऑडियो");
            boolean want720 = p.contains("720");
            boolean wantSite = p.contains("website") || p.contains("mirror") || p.contains("poori site") || p.contains("वेबसाइट");
            boolean wantClone = p.contains("clone") || p.contains("git ");
            if (wantClone) {
                cmds.add(new AiCommandSuggestion("Git Clone Repo",
                    TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_GIT, downloadDir, true)));
                return new OfflineResult("Git repository clone karne ke liye 1 tap karo:", cmds);
            } else if (wantMp3) {
                cmds.add(new AiCommandSuggestion("Download MP3 Audio",
                    TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_AUDIO_MP3, downloadDir, true)));
                return new OfflineResult("Link mila! Ise high-quality MP3 audio me download karne ki command ready hai (auto-install ke sath):", cmds);
            } else if (wantSite) {
                cmds.add(new AiCommandSuggestion("Mirror Website",
                    TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_WGET_SITE, downloadDir, true)));
                return new OfflineResult("Poori website offline download karne ke liye yeh command run karo:", cmds);
            } else if (want720) {
                cmds.add(new AiCommandSuggestion("Download 720p Video",
                    TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_VIDEO_720, downloadDir, true)));
                return new OfflineResult("720p HD MP4 download karne ke liye 1 tap karo:", cmds);
            } else {
                String detected = TermuxAiData.detectDownloadMode(url);
                cmds.add(new AiCommandSuggestion("Smart Download (" + detected + ")",
                    TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_AUTO, downloadDir, true)));
                if (TermuxAiData.DL_MODE_VIDEO_BEST.equals(detected)) {
                    cmds.add(new AiCommandSuggestion("Only MP3 Audio",
                        TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_AUDIO_MP3, downloadDir, true)));
                } else {
                    cmds.add(new AiCommandSuggestion("Fast 16x (aria2c)",
                        TermuxAiData.buildDownloadCommand(url, TermuxAiData.DL_MODE_ARIA2, downloadDir, true)));
                }
                return new OfflineResult("Link detect ho gaya! Niche 1 tap karke sidha " + downloadDir + " me download karo:", cmds);
            }
        }

        // 2) Error fixing intent
        if (containsAny(p, "fix", "error", "broken", "dpkg", "apt lock", "cannot locate", "e: unable", "permission denied", "ठीक", "एरर", "problem", "fail")) {
            if (p.contains("yt-dlp") || p.contains("youtube") || p.contains("instagram")) {
                cmds.add(new AiCommandSuggestion("Update yt-dlp", "pip install -U yt-dlp gallery-dl && yt-dlp --version"));
                return new OfflineResult("YouTube/Instagram download error zyada tar purane yt-dlp ki wajah se aata hai. Ise run karke update karo:", cmds);
            }
            if (p.contains("permission") || p.contains("sdcard") || p.contains("storage")) {
                cmds.add(new AiCommandSuggestion("Fix Storage Permission", "termux-setup-storage && ls -la ~/storage"));
                return new OfflineResult("Storage permission error fix karne ke liye yeh command run karo:", cmds);
            }
            if (p.contains("repo") || p.contains("403") || p.contains("404") || p.contains("mirror")) {
                cmds.add(new AiCommandSuggestion("Change Termux Mirror", "termux-change-repo"));
                return new OfflineResult("Repository/404 error fix karne ke liye fastest mirror choose karo:", cmds);
            }
            cmds.add(new AiCommandSuggestion("Auto-Fix dpkg & apt", "dpkg --configure -a && apt --fix-broken install -y && pkg update -y && apt clean"));
            cmds.add(new AiCommandSuggestion("Change Mirror Repo", "termux-change-repo"));
            return new OfflineResult("Broken package / dpkg / apt errors ko automatically repair karne ke liye pehli command run karo:", cmds);
        }

        // 3) YouTube / Video / Download intent without URL
        if (containsAny(p, "youtube", "video", "reel", "instagram", "mp3", "download", "डाउनलोड", "वीडियो", "गाना", "yt-dlp", "downloader")) {
            cmds.add(new AiCommandSuggestion("Install Full Downloader Pack",
                "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl && mkdir -p " + TermuxAiData.shellQuote(downloadDir)));
            cmds.add(new AiCommandSuggestion("View Saved Downloads", "ls -lh " + TermuxAiData.shellQuote(downloadDir)));
            return new OfflineResult("Koi bhi YouTube/Instagram/file download karne ke liye:\n1. Pehle Downloader Pack install karo (niche button se), ya\n2. Download tab me jaakar seedha URL paste karke 1-tap download karo!", cmds);
        }

        // 4) Storage / Permission
        if (containsAny(p, "storage", "sdcard", "gallery", "permission", "स्टोरेज", "फाइल एक्सेस")) {
            cmds.add(new AiCommandSuggestion("Setup Storage", "termux-setup-storage && ls -la ~/storage"));
            return new OfflineResult("Phone internal storage (/sdcard) access enable karne ke liye run karo:", cmds);
        }

        // 5) Programming languages
        if (containsAny(p, "python", "pip", "पायथन", "py")) {
            cmds.add(new AiCommandSuggestion("Install Python + Libs", "pkg update -y && pkg install -y python && python -m pip install -U pip requests flask rich && python --version"));
            return new OfflineResult("Python 3 aur popular libraries install karne ki command:", cmds);
        }
        if (containsAny(p, "node", "npm", "javascript", "js", "react", "vite", "नोड")) {
            cmds.add(new AiCommandSuggestion("Install Node.js LTS", "pkg update -y && pkg install -y nodejs-lts git && npm install -g yarn && node -v && npm -v"));
            return new OfflineResult("Node.js LTS, npm aur yarn setup karne ke liye run karo:", cmds);
        }
        if (containsAny(p, "java", "jdk", "जावा")) {
            cmds.add(new AiCommandSuggestion("Install OpenJDK 17", "pkg update -y && pkg install -y openjdk-17 && java -version"));
            return new OfflineResult("Java OpenJDK 17 install karne ke liye run karo:", cmds);
        }
        if (containsAny(p, "c++", "clang", "gcc", "cmake", "c language")) {
            cmds.add(new AiCommandSuggestion("Install C/C++ Stack", "pkg update -y && pkg install -y clang make cmake gdb && clang --version"));
            return new OfflineResult("C/C++ compiler stack (clang, make, cmake, gdb):", cmds);
        }
        if (containsAny(p, "rust", "cargo")) {
            cmds.add(new AiCommandSuggestion("Install Rust", "pkg update -y && pkg install -y rust && rustc --version"));
            return new OfflineResult("Rust aur Cargo setup karne ki command:", cmds);
        }
        if (containsAny(p, "golang", " go ")) {
            cmds.add(new AiCommandSuggestion("Install Go", "pkg update -y && pkg install -y golang && go version"));
            return new OfflineResult("Go (Golang) compiler install karne ki command:", cmds);
        }
        if (containsAny(p, "php", "laravel", "composer")) {
            cmds.add(new AiCommandSuggestion("Install PHP + Composer", "pkg update -y && pkg install -y php composer sqlite && php -v"));
            return new OfflineResult("PHP + Composer + SQLite install karo:", cmds);
        }
        if (containsAny(p, "git", "github", "गिट")) {
            cmds.add(new AiCommandSuggestion("Install Git + SSH Key", "pkg install -y git openssh && mkdir -p ~/.ssh && ([ -f ~/.ssh/id_ed25519 ] || ssh-keygen -t ed25519 -N '' -f ~/.ssh/id_ed25519) && cat ~/.ssh/id_ed25519.pub"));
            return new OfflineResult("Git install karke GitHub SSH key banane ki command:", cmds);
        }

        // 6) Generic Setup / Update / Upgrade (checked after specific languages/tools)
        if (containsAny(p, "setup", "first time", "fresh", "shuru", "सुरु", "सेटअप", "sab install", "all tool")) {
            cmds.add(new AiCommandSuggestion("Full Termux Setup",
                "termux-setup-storage; sleep 1; DEBIAN_FRONTEND=noninteractive pkg update -y && DEBIAN_FRONTEND=noninteractive pkg upgrade -y -o Dpkg::Options::=\"--force-confold\" && pkg install -y curl wget git python nano vim unzip zip tar tree htop jq openssh"));
            return new OfflineResult("Poore Termux ko 1 tap me complete setup karne ki command:", cmds);
        }
        if (containsAny(p, "update", "upgrade", "अपडेट")) {
            cmds.add(new AiCommandSuggestion("Update Everything", "DEBIAN_FRONTEND=noninteractive pkg update -y && DEBIAN_FRONTEND=noninteractive pkg upgrade -y -o Dpkg::Options::=\"--force-confold\" && echo 'Updated!'"));
            return new OfflineResult("Saare Termux packages latest version par update karo:", cmds);
        }

        // 7) Server / localhost
        if (containsAny(p, "server", "localhost", "http", "host", "वेब सर्वर", "सर्वर")) {
            String port = "8080";
            Matcher pm = PORT_PATTERN.matcher(prompt);
            if (pm.find()) port = pm.group(1);
            cmds.add(new AiCommandSuggestion("Python Server :" + port,
                "(command -v python >/dev/null || pkg install -y python) && echo 'Open http://127.0.0.1:" + port + "' && cd /sdcard/Download && python -m http.server " + port));
            cmds.add(new AiCommandSuggestion("Cloudflared Public Tunnel",
                "(command -v cloudflared >/dev/null || pkg install -y cloudflared) && cloudflared tunnel --url http://127.0.0.1:" + port));
            return new OfflineResult("Local web server port " + port + " par chalu karne ki command (aur optional public link tunnel):", cmds);
        }

        // 8) Speed / IP / Network / SSH / Nmap
        if (containsAny(p, "speed", "स्पीड", "mbps")) {
            cmds.add(new AiCommandSuggestion("Internet Speed Test", "(command -v speedtest-cli >/dev/null || (pkg install -y python && pip install speedtest-cli)) && speedtest-cli"));
            return new OfflineResult("Internet download/upload speed check karne ki command:", cmds);
        }
        if (containsAny(p, "ip", "wifi", "ping", "dns", "net")) {
            cmds.add(new AiCommandSuggestion("Check IP & Ping", "echo 'Public IP:' && curl -s https://ifconfig.me && echo '' && ifconfig 2>/dev/null || ip addr && ping -c 3 8.8.8.8"));
            return new OfflineResult("Apna public IP, local Wi-Fi IP aur ping latency check karo:", cmds);
        }
        if (containsAny(p, "ssh", "remote", "laptop", "pc connect")) {
            cmds.add(new AiCommandSuggestion("Start SSH Server (8022)", "pkg install -y openssh && whoami && passwd && sshd && echo 'SSH running on port 8022'"));
            cmds.add(new AiCommandSuggestion("Stop SSH Server", "pkill sshd && echo 'SSH stopped'"));
            return new OfflineResult("PC/Laptop se Termux connect karne ke liye SSH server start/stop commands:", cmds);
        }
        if (containsAny(p, "nmap", "port", "scan")) {
            cmds.add(new AiCommandSuggestion("Scan Localhost Ports", "(command -v nmap >/dev/null || pkg install -y nmap) && nmap -sV 127.0.0.1"));
            return new OfflineResult("Apne khud ke device (127.0.0.1) ke open ports check karne ki command:", cmds);
        }

        // 9) Files / Zip / Disk / RAM / Clean
        if (containsAny(p, "zip", "unzip", "tar", "rar", "7z", "extract", "compress", "जिप")) {
            cmds.add(new AiCommandSuggestion("Install Archive Tools", "pkg install -y zip unzip tar gzip bzip2 xz-utils p7zip"));
            cmds.add(new AiCommandSuggestion("Unzip Example", "unzip file.zip"));
            return new OfflineResult("Saare archive tools (zip/unzip/tar/7z) install karne ki command:", cmds);
        }
        if (containsAny(p, "space", "size", "disk", "full", "storage check", "ram", "memory", "clean", "saaf", "साफ")) {
            cmds.add(new AiCommandSuggestion("Check Disk & RAM", "df -h && echo '---' && free -h 2>/dev/null; echo '--- BIG FOLDERS ---'; du -sh ~/* /sdcard/Download/* 2>/dev/null | sort -hr | head -n 12"));
            cmds.add(new AiCommandSuggestion("Clean Cache", "apt autoremove -y && apt clean && echo 'Cache cleaned!'"));
            return new OfflineResult("Phone storage aur RAM usage dekhne + cache clean karne ke commands:", cmds);
        }

        // 10) Media / FFmpeg
        if (containsAny(p, "ffmpeg", "convert", "audio extract", "video compress", "gif")) {
            cmds.add(new AiCommandSuggestion("Install FFmpeg", "pkg update -y && pkg install -y ffmpeg && ffmpeg -version | head -n 1"));
            cmds.add(new AiCommandSuggestion("Video to MP3 Template", "ffmpeg -i input.mp4 -vn -ab 192k output.mp3"));
            return new OfflineResult("Video/Audio convert aur compress karne ke liye FFmpeg setup karo:", cmds);
        }

        // 11) Fun / Matrix / Neofetch / Zsh
        if (containsAny(p, "matrix", "hacker", "fun", "cool", "fastfetch", "neofetch", "zsh", "theme")) {
            cmds.add(new AiCommandSuggestion("Fastfetch Banner", "(command -v fastfetch >/dev/null || pkg install -y fastfetch) && fastfetch"));
            cmds.add(new AiCommandSuggestion("Hacker Matrix Rain", "(command -v cmatrix >/dev/null || pkg install -y cmatrix) && cmatrix"));
            return new OfflineResult("Cool Linux terminal banner aur Matrix rain effect:", cmds);
        }

        // 12) Generic "install X" extraction
        Matcher installMatcher = Pattern.compile("(?:install|instol|इंस्टॉल)\\s+([a-z0-9_+.-]+)").matcher(p);
        if (installMatcher.find()) {
            String pkg = installMatcher.group(1);
            if (!pkg.equals("karo") && !pkg.equals("kare") && !pkg.equals("please") && !pkg.equals("all")) {
                cmds.add(new AiCommandSuggestion("Install " + pkg, "pkg update -y && pkg install -y " + pkg));
                cmds.add(new AiCommandSuggestion("Search " + pkg, "pkg search " + pkg));
                return new OfflineResult("'" + pkg + "' ko Termux me install ya search karne ke commands:", cmds);
            }
        }

        // Fallback helpful response
        cmds.add(new AiCommandSuggestion("Full Setup", "termux-setup-storage; sleep 1; pkg update -y && pkg upgrade -y && pkg install -y curl wget git python nano unzip"));
        cmds.add(new AiCommandSuggestion("Install Downloader Pack", "pkg install -y python ffmpeg aria2 curl wget && pip install -U yt-dlp"));
        cmds.add(new AiCommandSuggestion("Device Info", "uname -a && df -h && free -h 2>/dev/null || true"));
        return new OfflineResult(
            "Offline AI me yeh query direct match nahi hui.\n" +
            "• Koi bhi download link (URL) yahan paste karo — main automatic command bana dunga!\n" +
            "• Ya phir Custom/Settings tab me free Gemini API Key add karke FULL Live AI unlock karo!\n" +
            "• Tab tak niche quick commands try karo:",
            cmds
        );
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}

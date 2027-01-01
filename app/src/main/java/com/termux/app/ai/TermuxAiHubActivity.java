package com.termux.app.ai;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.termux.BuildConfig;
import com.termux.app.TermuxActivity;
import com.termux.app.ai.TermuxAiModels.ActivityLogEntry;
import com.termux.app.ai.TermuxAiModels.AiCommandSuggestion;
import com.termux.app.ai.TermuxAiModels.ChatMessage;
import com.termux.app.ai.TermuxAiModels.CommandEntry;
import com.termux.app.ai.TermuxAiModels.CustomMacro;
import com.termux.app.ai.TermuxAiModels.DistroEntry;
import com.termux.app.ai.TermuxAiModels.LabService;
import com.termux.app.ai.TermuxAiModels.Preset;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Termux AI v3.1 — Tactical Field HUD inspired by Kalidroid's HUD interface,
 * with Voice Assistant (STT + TTS + safe 3s auto-run) and multi-provider AI
 * (Offline Bilingual, Gemini, Groq, OpenRouter, Ollama Local, OpenAI-compatible).
 */
public class TermuxAiHubActivity extends Activity {

    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";
    public static final String EXTRA_PREFILL_PROMPT = "extra_prefill_prompt";
    public static final String EXTRA_AUTO_LISTEN = "extra_auto_listen";

    private static final int REQ_RECORD_AUDIO = 4101;
    private static final int REQ_SPEECH_INTENT = 4102;

    // Primary Kalidroid-style HUD tabs
    public static final int TAB_HUD = 0;
    public static final int TAB_SERVICES = 1;
    public static final int TAB_NETSTACK = 2;
    public static final int TAB_SCRIPTS = 3;
    public static final int TAB_AI = 4;
    public static final int TAB_SYSTEM = 5;

    // Back-compatible aliases
    public static final int TAB_PRESETS = TAB_SCRIPTS;
    public static final int TAB_LAB = TAB_HUD;
    public static final int TAB_DOWNLOAD = TAB_NETSTACK;
    public static final int TAB_COMMANDS = TAB_SCRIPTS;
    public static final int TAB_CUSTOM = TAB_SYSTEM;

    // Exact Kalidroid HUD Color Palette
    private static final int COL_BG = Color.parseColor("#0C0F11");
    private static final int COL_SURFACE = Color.parseColor("#12181A");
    private static final int COL_CARD = Color.parseColor("#161D1F");
    private static final int COL_WELL = Color.parseColor("#141A22");
    private static final int COL_BORDER = Color.parseColor("#1D2426");
    private static final int COL_BORDER_ACTIVE = Color.parseColor("#4A5F56");
    private static final int COL_MINT = Color.parseColor("#5FF0A8");
    private static final int COL_GREEN = Color.parseColor("#22C55E");
    private static final int COL_CYAN = Color.parseColor("#00F0FF");
    private static final int COL_AMBER = Color.parseColor("#FFCF6B");
    private static final int COL_AMBER_BORDER = Color.parseColor("#6B5A2E");
    private static final int COL_PURPLE = Color.parseColor("#A855F7");
    private static final int COL_RED = Color.parseColor("#F87171");
    private static final int COL_TEXT = Color.parseColor("#F1F5F9");
    private static final int COL_MUTED = Color.parseColor("#8892A0");
    private static final int COL_DARK_TXT = Color.parseColor("#08120D");

    private TermuxAiPreferences mPrefs;
    private int mCurrentTab = TAB_HUD;

    private FrameLayout mContentContainer;
    private TextView mEngineBadge;
    private final List<TextView> mSegButtons = new ArrayList<>();

    // Live uptime ticker
    private static final long sAppStartMs = System.currentTimeMillis();
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());
    private TextView mUptimeText;
    private final Runnable mUptimeTicker = new Runnable() {
        @Override
        public void run() {
            if (mUptimeText != null) {
                long sec = Math.max(0, (System.currentTimeMillis() - sAppStartMs) / 1000L);
                long h = sec / 3600;
                long m = (sec % 3600) / 60;
                long s = sec % 60;
                mUptimeText.setText(String.format(Locale.US, "UPTIME  %02d:%02d:%02d", h, m, s));
            }
            mUiHandler.postDelayed(this, 1000);
        }
    };

    // Scripts tab state (One-Tap Kits vs 109 Commands)
    private boolean mShowCommandsMode = false;
    private String mSelectedCategory = TermuxAiData.CAT_ALL;
    private String mScriptQuery = "";
    private LinearLayout mScriptsListLayout;
    private LinearLayout mScriptsChipsLayout;
    private TextView mToggleKitsBtn;
    private TextView mToggleCmdsBtn;

    // Downloader state (inside Netstack tab)
    private String mSelectedDlMode = TermuxAiData.DL_MODE_AUTO;
    private EditText mDlUrlInput;
    private EditText mDlDirInput;
    private CheckBox mDlAutoInstallCheck;
    private TextView mDlPreviewText;
    private LinearLayout mDlModeChipsLayout;

    // AI Copilot & Voice Assistant state
    private final List<ChatMessage> mChatMessages = new ArrayList<>();
    private LinearLayout mChatListLayout;
    private ScrollView mChatScrollView;
    private EditText mChatInput;
    private LinearLayout mAiProviderChipsLayout;
    private LinearLayout mVoiceControlRow;
    private LinearLayout mVoiceStatusBanner;
    private TextView mVoiceStatusText;
    private LinearLayout mAutoRunActionRow;
    private Button mMicButton;

    private SpeechRecognizer mSpeechRecognizer;
    private boolean mIsListening = false;
    private TextToSpeech mTts;
    private boolean mTtsReady = false;
    private String mPendingSpeech;
    private Runnable mAutoRunRunnable;
    private AiCommandSuggestion mPendingAutoRunCmd;
    private int mAutoRunSecondsLeft = 0;

    // Macros state
    private LinearLayout mMacrosListLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPrefs = new TermuxAiPreferences(this);

        Window w = getWindow();
        w.setStatusBarColor(COL_SURFACE);
        w.setNavigationBarColor(COL_BG);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        mChatMessages.add(new ChatMessage(
            false,
            "TermuxAI Voice Copilot ready. MIC dabao aur Hindi/English me bolo (jaise \"python install karo\", \"battery status\", \"speed test\"), koi bhi URL paste karo, ya FIX ERROR dabao.",
            Arrays.asList(
                new AiCommandSuggestion("FULL SETUP", "termux-setup-storage; sleep 1; DEBIAN_FRONTEND=noninteractive pkg update -y && pkg install -y curl wget git python nano unzip"),
                new AiCommandSuggestion("DOWNLOADER PACK", "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl")
            ),
            false,
            getActiveAiBadge()
        ));

        setContentView(buildRootLayout());

        int initialTab = getIntent() != null ? getIntent().getIntExtra(EXTRA_INITIAL_TAB, TAB_HUD) : TAB_HUD;
        switchTab(initialTab);

        String prefill = getIntent() != null ? getIntent().getStringExtra(EXTRA_PREFILL_PROMPT) : null;
        if (prefill != null && !prefill.trim().isEmpty()) {
            switchTab(TAB_AI);
            sendAiPrompt(prefill, false);
        } else if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_AUTO_LISTEN, false)) {
            switchTab(TAB_AI);
            mUiHandler.postDelayed(this::startVoiceInput, 250);
        }

        mUiHandler.post(mUptimeTicker);
    }

    @Override
    protected void onDestroy() {
        mUiHandler.removeCallbacks(mUptimeTicker);
        cancelAutoRun();
        stopAndDestroyRecognizer();
        if (mTts != null) {
            try {
                mTts.stop();
                mTts.shutdown();
            } catch (Exception ignored) {}
            mTts = null;
        }
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceInput();
            } else {
                toast("Mic permission required for voice commands");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH_INTENT && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                handleSpokenPrompt(results.get(0));
            }
        }
    }

    private boolean hasLiveAi() {
        String mode = mPrefs.getAiMode();
        if (TermuxAiPreferences.MODE_OFFLINE.equals(mode)) return false;
        if (TermuxAiPreferences.MODE_OLLAMA.equals(mode)) return true;
        return !mPrefs.getGeminiApiKey().isEmpty()
            || !mPrefs.getOpenAiApiKey().isEmpty()
            || TermuxAiEngine.isLocalEndpoint(mPrefs.getOpenAiBaseUrl());
    }

    private String getActiveAiBadge() {
        String mode = mPrefs.getAiMode();
        if (TermuxAiPreferences.MODE_OFFLINE.equals(mode)) return "OFFLINE AI";
        if (TermuxAiPreferences.MODE_GEMINI.equals(mode)) return mPrefs.getGeminiApiKey().isEmpty() ? "OFFLINE AI" : "GEMINI AI";
        if (TermuxAiPreferences.MODE_GROQ.equals(mode)) return mPrefs.getOpenAiApiKey().isEmpty() ? "OFFLINE AI" : "GROQ AI";
        if (TermuxAiPreferences.MODE_OPENROUTER.equals(mode)) return mPrefs.getOpenAiApiKey().isEmpty() ? "OFFLINE AI" : "OPENROUTER AI";
        if (TermuxAiPreferences.MODE_OLLAMA.equals(mode)) return "OLLAMA LOCAL";
        if (TermuxAiPreferences.MODE_OPENAI.equals(mode)) {
            return (!mPrefs.getOpenAiApiKey().isEmpty() || TermuxAiEngine.isLocalEndpoint(mPrefs.getOpenAiBaseUrl()))
                ? TermuxAiEngine.inferProviderTag(mPrefs.getOpenAiBaseUrl()).toUpperCase(Locale.ROOT)
                : "OFFLINE AI";
        }
        if (!mPrefs.getGeminiApiKey().isEmpty()) return "GEMINI AI";
        if (!mPrefs.getOpenAiApiKey().isEmpty() || TermuxAiEngine.isLocalEndpoint(mPrefs.getOpenAiBaseUrl())) {
            return TermuxAiEngine.inferProviderTag(mPrefs.getOpenAiBaseUrl()).toUpperCase(Locale.ROOT);
        }
        return "OFFLINE AI";
    }

    private View buildRootLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COL_BG);
        root.setFitsSystemWindows(true);
        root.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(buildTopHudHeader());
        root.addView(buildSegmentedTabBar());

        // Hairline divider
        View div = new View(this);
        div.setBackgroundColor(COL_BORDER);
        div.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        root.addView(div);

        mContentContainer = new FrameLayout(this);
        mContentContainer.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(mContentContainer);

        return root;
    }

    private View buildTopHudHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(COL_SURFACE);
        header.setPadding(dp(12), dp(10), dp(12), dp(8));

        // T_ Monospace logo mark (Kalidroid HUD inspired)
        TextView logoMark = new TextView(this);
        logoMark.setText("T_");
        logoMark.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        logoMark.setTextColor(COL_MINT);
        logoMark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        logoMark.setPadding(dp(7), dp(3), dp(7), dp(3));
        logoMark.setBackground(roundRect(COL_CARD, COL_BORDER_ACTIVE, 4, 1));
        header.addView(logoMark);

        TextView brand = new TextView(this);
        brand.setText(" TermuxAI HUD");
        brand.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        brand.setTextColor(COL_TEXT);
        brand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        brand.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(brand);

        // Live Android/ABI Engine pill
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "arm64";
        String shortAbi = abi.contains("arm64") ? "A64" : (abi.contains("arm") ? "A32" : abi.toUpperCase(Locale.ROOT));
        mEngineBadge = new TextView(this);
        mEngineBadge.setText("API " + Build.VERSION.SDK_INT + " · " + shortAbi);
        mEngineBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mEngineBadge.setTextColor(COL_MINT);
        mEngineBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        mEngineBadge.setPadding(dp(7), dp(3), dp(7), dp(3));
        mEngineBadge.setBackground(roundRect(Color.parseColor("#0F241B"), COL_BORDER_ACTIVE, 4, 1));
        mEngineBadge.setOnClickListener(v -> switchTab(TAB_HUD));
        header.addView(mEngineBadge);

        View sp = new View(this);
        sp.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        header.addView(sp);

        // Terminal quick-return pill
        TextView termBtn = new TextView(this);
        termBtn.setText(">_ Term");
        termBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        termBtn.setTextColor(COL_CYAN);
        termBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        termBtn.setPadding(dp(8), dp(4), dp(8), dp(4));
        termBtn.setBackground(roundRect(COL_CARD, COL_BORDER, 4, 1));
        termBtn.setOnClickListener(v -> finish());
        header.addView(termBtn);

        return header;
    }

    private View buildSegmentedTabBar() {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setFillViewport(true);
        hsv.setBackgroundColor(COL_SURFACE);

        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setPadding(dp(10), dp(2), dp(10), dp(8));

        String[] labels = {"HUD", "Services", "Netstack", "Scripts", "AI", "System"};
        mSegButtons.clear();
        for (int i = 0; i < labels.length; i++) {
            final int tabIdx = i;
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(11), dp(6), dp(11), dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> switchTab(tabIdx));
            mSegButtons.add(tv);
            strip.addView(tv);
        }

        hsv.addView(strip);
        return hsv;
    }

    private void switchTab(int tab) {
        if (tab < 0 || tab >= mSegButtons.size()) tab = TAB_HUD;
        if (mCurrentTab == TAB_AI && tab != TAB_AI) {
            stopAndDestroyRecognizer();
            cancelAutoRun();
        }
        mCurrentTab = tab;
        mUptimeText = null;
        if (tab != TAB_AI) {
            mAiProviderChipsLayout = null;
            mVoiceControlRow = null;
            mVoiceStatusBanner = null;
            mVoiceStatusText = null;
            mAutoRunActionRow = null;
            mMicButton = null;
        }
        mContentContainer.removeAllViews();

        for (int i = 0; i < mSegButtons.size(); i++) {
            TextView tv = mSegButtons.get(i);
            boolean active = (i == tab);
            tv.setTextColor(active ? COL_DARK_TXT : COL_MUTED);
            tv.setBackground(roundRect(active ? COL_MINT : COL_CARD, active ? COL_MINT : COL_BORDER, 4, 1));
        }

        switch (tab) {
            case TAB_HUD:
                mContentContainer.addView(buildHudTab());
                break;
            case TAB_SERVICES:
                mContentContainer.addView(buildServicesTab());
                break;
            case TAB_NETSTACK:
                mContentContainer.addView(buildNetstackTab());
                break;
            case TAB_SCRIPTS:
                mContentContainer.addView(buildScriptsTab());
                break;
            case TAB_AI:
                mContentContainer.addView(buildAiTab());
                break;
            case TAB_SYSTEM:
                mContentContainer.addView(buildSystemTab());
                break;
        }
    }

    // ==================== TAB 0: KALIDROID-STYLE FIELD HUD ====================
    private View buildHudTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(24));
        sv.addView(body);

        long[] mem = getMemoryMb();
        long[] disk = getStorageGb();
        int cores = Runtime.getRuntime().availableProcessors();
        int battery = getBatteryPercent();
        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "arm64-v8a";
        int safeRam = TermuxAiData.computeSafeQemuRamMb(mem[1]);
        int safeSmp = TermuxAiData.computeSafeQemuSmp(cores);

        // Status Strip: ● ONLINE  |  UPTIME 00:00:00
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusRow.setPadding(dp(2), 0, dp(2), dp(8));

        TextView onlinePill = new TextView(this);
        onlinePill.setText("● ONLINE");
        onlinePill.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        onlinePill.setTextColor(COL_MINT);
        onlinePill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        onlinePill.setPadding(dp(8), dp(3), dp(8), dp(3));
        onlinePill.setBackground(roundRect(Color.parseColor("#0E231A"), COL_BORDER_ACTIVE, 4, 1));
        statusRow.addView(onlinePill);

        mUptimeText = new TextView(this);
        mUptimeText.setText("UPTIME  00:00:00");
        mUptimeText.setTypeface(Typeface.MONOSPACE);
        mUptimeText.setTextColor(COL_MUTED);
        mUptimeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        mUptimeText.setGravity(Gravity.END);
        mUptimeText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        statusRow.addView(mUptimeText);
        body.addView(statusRow);

        // Hero Workstation Card (exact Kalidroid "Boot Kali Linux VM" look)
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(roundRect(COL_CARD, COL_BORDER_ACTIVE, 6, 1));
        hero.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView heroKicker = monoKicker("01 / WORKSTATION", COL_MINT);
        hero.addView(heroKicker);

        TextView heroTitle = new TextView(this);
        heroTitle.setText("TermuxAI Linux Engine");
        heroTitle.setTextColor(COL_TEXT);
        heroTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        heroTitle.setPadding(0, dp(4), 0, dp(2));
        hero.addView(heroTitle);

        TextView heroSub = new TextView(this);
        heroSub.setText(Build.MODEL + " · Android " + Build.VERSION.RELEASE + " · " + abi + " · Native + PRoot");
        heroSub.setTypeface(Typeface.MONOSPACE);
        heroSub.setTextColor(COL_MUTED);
        heroSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        heroSub.setPadding(0, 0, 0, dp(12));
        hero.addView(heroSub);

        Button bootBtn = createTacticalButton("▶  OPEN LIVE TERMINAL SESSION", COL_MINT, COL_DARK_TXT, COL_MINT);
        LinearLayout.LayoutParams bootLp = matchWrap();
        bootLp.height = dp(42);
        bootBtn.setLayoutParams(bootLp);
        bootBtn.setOnClickListener(v -> finish());
        hero.addView(bootBtn);

        // Secondary Hero Row: PRoot Ubuntu + 1-Tap Setup
        LinearLayout heroSubRow = new LinearLayout(this);
        heroSubRow.setOrientation(LinearLayout.HORIZONTAL);
        heroSubRow.setPadding(0, dp(8), 0, 0);

        Button prootBtn = createTacticalButton("▶  BOOT UBUNTU (PROOT)", COL_WELL, COL_CYAN, COL_BORDER);
        prootBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        prootBtn.setOnClickListener(v -> confirmAndExecute("Ubuntu PRoot",
            "(command -v proot-distro >/dev/null || pkg install -y proot-distro) && PROOT_NO_SECCOMP=1 proot-distro login ubuntu || proot-distro install ubuntu", true));
        heroSubRow.addView(prootBtn);

        View hSp = new View(this);
        hSp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        heroSubRow.addView(hSp);

        Button setupBtn = createTacticalButton("⚡  1-TAP SETUP", COL_WELL, COL_MINT, COL_BORDER);
        setupBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        setupBtn.setOnClickListener(v -> confirmAndExecute("Full Setup",
            "termux-setup-storage; sleep 1; DEBIAN_FRONTEND=noninteractive pkg update -y && DEBIAN_FRONTEND=noninteractive pkg upgrade -y -o Dpkg::Options::=\"--force-confold\" && pkg install -y curl wget git python nano vim unzip zip tar tree htop jq openssh proot-distro", true));
        heroSubRow.addView(setupBtn);

        hero.addView(heroSubRow);
        body.addView(hero);

        // 3-Column Live KPI Telemetry Strip (like Kalidroid CPU LOAD | GUEST RAM | NET I/O)
        LinearLayout kpiRow = new LinearLayout(this);
        kpiRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams kpiLp = matchWrap();
        kpiLp.setMargins(0, dp(10), 0, dp(10));
        kpiRow.setLayoutParams(kpiLp);

        int ramUsedPct = mem[1] > 0 ? (int) (((mem[1] - mem[0]) * 100L) / mem[1]) : 0;
        int diskUsedPct = disk[1] > 0 ? (int) (((disk[1] - disk[0]) * 100L) / disk[1]) : 0;

        kpiRow.addView(buildKpiTile("CPU CORES", cores + "x", "ARM64 READY", 68, COL_MINT));
        kpiRow.addView(horizontalGap(6));
        kpiRow.addView(buildKpiTile("FREE RAM", mem[0] + " MB", ramUsedPct + "% used", ramUsedPct, COL_CYAN));
        kpiRow.addView(horizontalGap(6));
        kpiRow.addView(buildKpiTile("FREE DISK", String.format(Locale.US, "%.1f GB", disk[0] / 1024.0), diskUsedPct + "% used", diskUsedPct, COL_AMBER));
        body.addView(kpiRow);

        // System Hardware Info Table (Kalidroid HUD key-value card)
        LinearLayout specCard = new LinearLayout(this);
        specCard.setOrientation(LinearLayout.VERTICAL);
        specCard.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        specCard.setPadding(dp(12), dp(10), dp(12), dp(10));

        specCard.addView(monoKicker("02 / SYSTEM MATRIX", COL_MUTED));
        addSpecRow(specCard, "Engine", "PRoot Native / QEMU TCG (-smp " + safeSmp + " -m " + safeRam + "M)", COL_MINT);
        addSpecRow(specCard, "Device", Build.MANUFACTURER.toUpperCase(Locale.ROOT) + " " + Build.MODEL, COL_TEXT);
        addSpecRow(specCard, "OS / API", "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", COL_CYAN);
        addSpecRow(specCard, "Battery", battery >= 0 ? battery + "% Live" : "N/A", COL_GREEN);
        addSpecRow(specCard, "USB OTG", getUsbSummaryShort(), COL_AMBER);
        addSpecRow(specCard, "AI Copilot", hasLiveAi() ? "Gemini / Live AI Active" : "Offline Bilingual Engine", COL_PURPLE);
        body.addView(specCard);

        // Android 16 / Realme VM Optimizer Card
        LinearLayout optCard = new LinearLayout(this);
        optCard.setOrientation(LinearLayout.VERTICAL);
        optCard.setBackground(roundRect(COL_CARD, COL_AMBER_BORDER, 6, 1));
        optCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams oLp = matchWrap();
        oLp.setMargins(0, dp(10), 0, 0);
        optCard.setLayoutParams(oLp);

        optCard.addView(monoKicker("03 / VM ENGINE TUNER · ANDROID " + Build.VERSION.RELEASE, COL_AMBER));
        TextView optDesc = new TextView(this);
        optDesc.setText("Realme / Android 16 signal-9 fix: Developer Options → Disable child process restrictions ON karein, aur Battery Unrestricted rakhein.");
        optDesc.setTextColor(COL_MUTED);
        optDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        optDesc.setPadding(0, dp(4), 0, dp(8));
        optCard.addView(optDesc);

        LinearLayout optRow1 = new LinearLayout(this);
        optRow1.setOrientation(LinearLayout.HORIZONTAL);
        Button devBtn = createTacticalButton("DEV OPTIONS", COL_WELL, COL_AMBER, COL_AMBER_BORDER);
        devBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        devBtn.setOnClickListener(v -> openAndroidSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "Developer Options"));
        optRow1.addView(devBtn);
        optRow1.addView(horizontalGap(6));
        Button batBtn = createTacticalButton("BATTERY", COL_WELL, COL_CYAN, COL_BORDER);
        batBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        batBtn.setOnClickListener(v -> openAppBatterySettings());
        optRow1.addView(batBtn);
        optRow1.addView(horizontalGap(6));
        Button wakeBtn = createTacticalButton("WAKE LOCK", COL_WELL, COL_MINT, COL_BORDER);
        wakeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        wakeBtn.setOnClickListener(v -> confirmAndExecute("Wake Lock", "termux-wake-lock && echo 'Wake Lock Active!'", true));
        optRow1.addView(wakeBtn);
        optCard.addView(optRow1);

        LinearLayout optRow2 = new LinearLayout(this);
        optRow2.setOrientation(LinearLayout.HORIZONTAL);
        optRow2.setPadding(0, dp(6), 0, 0);
        Button diagBtn = createTacticalButton("VM DIAGNOSTIC", COL_WELL, COL_MINT, COL_BORDER_ACTIVE);
        diagBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        diagBtn.setOnClickListener(v -> confirmAndExecute("VM Diagnostic", buildVmDiagnosticCmd(safeRam, safeSmp), true));
        optRow2.addView(diagBtn);
        optRow2.addView(horizontalGap(6));
        Button safeBtn = createTacticalButton("PROOT SAFE MODE", COL_WELL, COL_PURPLE, COL_BORDER);
        safeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        safeBtn.setOnClickListener(v -> confirmAndExecute("PRoot Safe Mode",
            "(command -v proot-distro >/dev/null || pkg install -y proot-distro) && PROOT_NO_SECCOMP=1 proot-distro login ubuntu", true));
        optRow2.addView(safeBtn);
        optRow2.addView(horizontalGap(6));
        Button isoBtn = createTacticalButton("BOOT QEMU ISO", COL_WELL, COL_AMBER, COL_BORDER);
        isoBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        isoBtn.setOnClickListener(v -> showQemuBootDialog(safeRam, safeSmp));
        optRow2.addView(isoBtn);
        optCard.addView(optRow2);
        body.addView(optCard);

        // Quick Module Launch Grid (2x3)
        TextView modLbl = monoKicker("04 / QUICK MODULES", COL_MUTED);
        modLbl.setPadding(dp(2), dp(14), 0, dp(6));
        body.addView(modLbl);

        LinearLayout grid1 = new LinearLayout(this);
        grid1.setOrientation(LinearLayout.HORIZONTAL);
        grid1.addView(buildQuickTile("SERVICES", "8 Daemons", COL_MINT, v -> switchTab(TAB_SERVICES)));
        grid1.addView(horizontalGap(6));
        grid1.addView(buildQuickTile("NETSTACK", "DL + Diag", COL_CYAN, v -> switchTab(TAB_NETSTACK)));
        grid1.addView(horizontalGap(6));
        grid1.addView(buildQuickTile("XFCE4 GUI", "VNC :5901", COL_PURPLE, v ->
            confirmAndExecute("Start XFCE4 VNC",
                "(command -v vncserver >/dev/null || (pkg install -y x11-repo && pkg install -y tigervnc xfce4 xfce4-terminal)) && vncserver -kill :1 2>/dev/null; vncserver :1 -geometry 1280x720 -depth 24 && echo 'VNC: 127.0.0.1:5901'", true)));
        body.addView(grid1);

        LinearLayout grid2 = new LinearLayout(this);
        grid2.setOrientation(LinearLayout.HORIZONTAL);
        grid2.setPadding(0, dp(6), 0, 0);
        grid2.addView(buildQuickTile("SCRIPTS", "49+109 Cmds", COL_AMBER, v -> switchTab(TAB_SCRIPTS)));
        grid2.addView(horizontalGap(6));
        grid2.addView(buildQuickTile("AI COPILOT", "Ask / Fix", COL_MINT, v -> switchTab(TAB_AI)));
        grid2.addView(horizontalGap(6));
        grid2.addView(buildQuickTile("BACKUP", "Save .tar.gz", COL_CYAN, v ->
            confirmAndExecute("Backup Home",
                "mkdir -p /sdcard/Download/TermuxAI && FILE=\"/sdcard/Download/TermuxAI/termux-backup-$(date +%Y%m%d-%H%M).tar.gz\" && tar -czf \"$FILE\" --exclude='./storage' -C ~ . && ls -lh \"$FILE\"", true)));
        body.addView(grid2);

        return sv;
    }

    private View buildKpiTile(String label, String value, String sub, int pct, int accent) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        tile.setPadding(dp(10), dp(9), dp(10), dp(9));
        tile.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        v.setTextColor(accent);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tile.addView(v);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l.setTextColor(COL_MUTED);
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.8f);
        l.setPadding(0, dp(2), 0, dp(5));
        tile.addView(l);

        // Mini progress track (weight-based exact percentage fill)
        int clamped = Math.max(8, Math.min(100, pct));
        LinearLayout barRow = new LinearLayout(this);
        barRow.setOrientation(LinearLayout.HORIZONTAL);
        barRow.setBackgroundColor(COL_BORDER);
        barRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));
        View pFill = new View(this);
        pFill.setBackgroundColor(accent);
        pFill.setLayoutParams(new LinearLayout.LayoutParams(0, dp(3), clamped));
        View pEmpty = new View(this);
        pEmpty.setLayoutParams(new LinearLayout.LayoutParams(0, dp(3), 100 - clamped));
        barRow.addView(pFill);
        barRow.addView(pEmpty);
        tile.addView(barRow);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTypeface(Typeface.MONOSPACE);
        s.setTextColor(COL_MUTED);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        s.setPadding(0, dp(4), 0, 0);
        tile.addView(s);

        return tile;
    }

    private void addSpecRow(LinearLayout parent, String key, String value, int valColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView k = new TextView(this);
        k.setText(key);
        k.setTypeface(Typeface.MONOSPACE);
        k.setTextColor(COL_MUTED);
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        k.setLayoutParams(new LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(k);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        v.setTextColor(valColor);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        v.setGravity(Gravity.END);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(v);

        parent.addView(row);

        View sep = new View(this);
        sep.setBackgroundColor(COL_BORDER);
        sep.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        parent.addView(sep);
    }

    private View buildQuickTile(String title, String sub, int accent, View.OnClickListener onClick) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        t.setOnClickListener(onClick);

        TextView ti = new TextView(this);
        ti.setText(title);
        ti.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        ti.setTextColor(accent);
        ti.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        t.addView(ti);

        TextView su = new TextView(this);
        su.setText(sub);
        su.setTypeface(Typeface.MONOSPACE);
        su.setTextColor(COL_MUTED);
        su.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.2f);
        su.setPadding(0, dp(2), 0, 0);
        t.addView(su);
        return t;
    }

    // ==================== TAB 1: SERVICES & DISTROS (OPENRC-STYLE) ====================
    private View buildServicesTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(24));
        sv.addView(body);

        // Header banner
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setBackground(roundRect(COL_CARD, COL_BORDER_ACTIVE, 6, 1));
        banner.setPadding(dp(12), dp(10), dp(12), dp(10));
        banner.addView(monoKicker("DAEMON MANAGER · 8 SERVICES CONFIGURED", COL_MINT));
        TextView bSub = new TextView(this);
        bSub.setText("Toggle Termux background servers with 1 tap. Run Wake Lock from HUD for long-running sessions.");
        bSub.setTextColor(COL_MUTED);
        bSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        bSub.setPadding(0, dp(3), 0, 0);
        banner.addView(bSub);
        body.addView(banner);

        TextView sLbl = monoKicker("01 / BACKGROUND DAEMONS", COL_MUTED);
        sLbl.setPadding(dp(2), dp(12), 0, dp(6));
        body.addView(sLbl);

        for (LabService s : TermuxAiData.getLabServices()) {
            body.addView(buildServiceCard(s));
        }

        TextView dLbl = monoKicker("02 / PROOT LINUX DISTROS (NO-ROOT ARM64)", COL_MUTED);
        dLbl.setPadding(dp(2), dp(14), 0, dp(6));
        body.addView(dLbl);

        for (DistroEntry d : TermuxAiData.getDistros()) {
            body.addView(buildDistroCard(d));
        }

        return sv;
    }

    private View buildServiceCard(LabService s) {
        int accent = parseColorSafe(s.accentHex, COL_MINT);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(7));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView dot = new TextView(this);
        dot.setText("● ");
        dot.setTextColor(accent);
        dot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        top.addView(dot);

        TextView name = new TextView(this);
        name.setText(s.name);
        name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        name.setTextColor(COL_TEXT);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(name);

        TextView port = new TextView(this);
        port.setText(s.portLabel.toUpperCase(Locale.ROOT));
        port.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        port.setTextColor(accent);
        port.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        port.setPadding(dp(6), dp(2), dp(6), dp(2));
        port.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
        top.addView(port);
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(s.description);
        desc.setTextColor(COL_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        desc.setPadding(0, dp(3), 0, dp(7));
        card.addView(desc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button startBtn = createTacticalButton("▶ START", COL_MINT, COL_DARK_TXT, COL_MINT);
        startBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        startBtn.setOnClickListener(v -> confirmAndExecute("Start " + s.name, s.startCmd, true));
        row.addView(startBtn);
        row.addView(horizontalGap(6));

        Button stopBtn = createTacticalButton("■ STOP", COL_WELL, COL_RED, COL_BORDER);
        stopBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        stopBtn.setOnClickListener(v -> confirmAndExecute("Stop " + s.name, s.stopCmd, true));
        row.addView(stopBtn);
        row.addView(horizontalGap(6));

        Button statusBtn = createTacticalButton("STATUS", COL_WELL, COL_CYAN, COL_BORDER);
        statusBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        statusBtn.setOnClickListener(v -> confirmAndExecute("Status " + s.name, s.statusCmd, true));
        row.addView(statusBtn);

        card.addView(row);
        return card;
    }

    private View buildDistroCard(DistroEntry d) {
        int accent = parseColorSafe(d.accentHex, COL_CYAN);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(7));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = new TextView(this);
        name.setText(d.name);
        name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        name.setTextColor(COL_TEXT);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(name);

        TextView sz = new TextView(this);
        sz.setText(d.sizeHint);
        sz.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sz.setTextColor(accent);
        sz.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        top.addView(sz);
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(d.description);
        desc.setTextColor(COL_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        desc.setPadding(0, dp(2), 0, dp(7));
        card.addView(desc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button inst = createTacticalButton("INSTALL", COL_WELL, accent, accent);
        inst.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        inst.setOnClickListener(v -> confirmAndExecute("Install " + d.name, TermuxAiData.buildDistroInstallCmd(d.id), true));
        row.addView(inst);
        row.addView(horizontalGap(6));

        Button login = createTacticalButton("▶ LOGIN", COL_MINT, COL_DARK_TXT, COL_MINT);
        login.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        login.setOnClickListener(v -> confirmAndExecute("Login " + d.name, TermuxAiData.buildDistroLoginCmd(d.id), true));
        row.addView(login);
        row.addView(horizontalGap(6));

        Button rm = createTacticalButton("RM", COL_WELL, COL_RED, COL_BORDER);
        rm.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(32)));
        rm.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Remove " + d.name + "?")
            .setMessage("Yeh distro rootfs aur uska data delete ho jayega.")
            .setPositiveButton("Remove", (dg, w) -> executeInTermuxWithLog("Remove " + d.name, TermuxAiData.buildDistroRemoveCmd(d.id), true))
            .setNegativeButton("Cancel", null)
            .show());
        row.addView(rm);

        card.addView(row);
        return card;
    }

    // ==================== TAB 2: NETSTACK & UNIVERSAL DOWNLOADER ====================
    private View buildNetstackTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(24));
        sv.addView(body);

        // Visual Network Topology Card (Kalidroid-style!)
        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.VERTICAL);
        topo.setBackground(roundRect(COL_CARD, COL_BORDER_ACTIVE, 6, 1));
        topo.setPadding(dp(12), dp(11), dp(12), dp(11));

        LinearLayout tTop = new LinearLayout(this);
        tTop.setOrientation(LinearLayout.HORIZONTAL);
        tTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView tTitle = monoKicker("VIRTUAL NETWORK TOPOLOGY", COL_TEXT);
        tTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tTop.addView(tTitle);
        TextView linkBadge = new TextView(this);
        linkBadge.setText("LINK ACTIVE");
        linkBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        linkBadge.setTextColor(COL_MINT);
        linkBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        linkBadge.setPadding(dp(6), dp(2), dp(6), dp(2));
        linkBadge.setBackground(roundRect(Color.parseColor("#0E231A"), COL_BORDER_ACTIVE, 4, 1));
        tTop.addView(linkBadge);
        topo.addView(tTop);

        LinearLayout nodes = new LinearLayout(this);
        nodes.setOrientation(LinearLayout.HORIZONTAL);
        nodes.setGravity(Gravity.CENTER_VERTICAL);
        nodes.setPadding(0, dp(10), 0, dp(8));
        nodes.addView(buildTopoNode("HOST", "Android", COL_CYAN));
        nodes.addView(topoArrow());
        nodes.addView(buildTopoNode("TERMUX", "Userspace", COL_MINT));
        nodes.addView(topoArrow());
        nodes.addView(buildTopoNode("WAN", "Internet", COL_AMBER));
        topo.addView(nodes);

        // Quick Diagnostic buttons row
        LinearLayout dRow = new LinearLayout(this);
        dRow.setOrientation(LinearLayout.HORIZONTAL);
        Button portsBtn = createTacticalButton("PORTS", COL_WELL, COL_MINT, COL_BORDER);
        portsBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        portsBtn.setOnClickListener(v -> confirmAndExecute("Listening Ports",
            "echo '=== LISTENING PORTS ==='; (ss -tuln 2>/dev/null || netstat -tuln 2>/dev/null || cat /proc/net/tcp)", true));
        dRow.addView(portsBtn);
        dRow.addView(horizontalGap(5));
        Button ipBtn = createTacticalButton("IP / DNS", COL_WELL, COL_CYAN, COL_BORDER);
        ipBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        ipBtn.setOnClickListener(v -> confirmAndExecute("IP & DNS",
            "echo '=== PUBLIC IP ==='; curl -s https://ifconfig.me; echo ''; echo '=== LOCAL ==='; (ifconfig 2>/dev/null || ip addr 2>/dev/null); ping -c 3 8.8.8.8", true));
        dRow.addView(ipBtn);
        dRow.addView(horizontalGap(5));
        Button spdBtn = createTacticalButton("SPEED", COL_WELL, COL_AMBER, COL_BORDER);
        spdBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        spdBtn.setOnClickListener(v -> confirmAndExecute("Speed Test",
            "(command -v speedtest-cli >/dev/null || (pkg install -y python && pip install speedtest-cli)) && speedtest-cli", true));
        dRow.addView(spdBtn);
        dRow.addView(horizontalGap(5));
        Button hdrBtn = createTacticalButton("HEADERS", COL_WELL, COL_PURPLE, COL_BORDER);
        hdrBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        hdrBtn.setOnClickListener(v -> showHttpHeaderDialog());
        dRow.addView(hdrBtn);
        topo.addView(dRow);
        body.addView(topo);

        // Universal Internet Downloader Console Card
        LinearLayout dlCard = new LinearLayout(this);
        dlCard.setOrientation(LinearLayout.VERTICAL);
        dlCard.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        dlCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams dlCardLp = matchWrap();
        dlCardLp.setMargins(0, dp(10), 0, 0);
        dlCard.setLayoutParams(dlCardLp);

        dlCard.addView(monoKicker("02 / UNIVERSAL DOWNLOAD ENGINE", COL_CYAN));
        TextView dlDesc = new TextView(this);
        dlDesc.setText("Video, MP3, Playlist, direct ZIP/APK/MP4 (aria2c 16x), Git repo ya poori website — link paste karo aur 1 tap me download karo.");
        dlDesc.setTextColor(COL_MUTED);
        dlDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        dlDesc.setPadding(0, dp(3), 0, dp(8));
        dlCard.addView(dlDesc);

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        mDlUrlInput = createStyledInput("https://... URL yahan paste karo");
        mDlUrlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        mDlUrlInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mDlUrlInput.addTextChangedListener(new SimpleTextWatcher(s -> updateDlPreview()));
        urlRow.addView(mDlUrlInput);
        urlRow.addView(horizontalGap(6));

        Button pasteBtn = createTacticalButton("PASTE", COL_WELL, COL_CYAN, COL_BORDER);
        pasteBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        pasteBtn.setPadding(dp(12), 0, dp(12), 0);
        pasteBtn.setOnClickListener(v -> {
            String clip = readClipboard();
            if (clip != null && !clip.trim().isEmpty()) {
                mDlUrlInput.setText(clip.trim());
                toast("URL pasted!");
            } else {
                toast("Clipboard empty");
            }
        });
        urlRow.addView(pasteBtn);
        dlCard.addView(urlRow);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setPadding(0, dp(8), 0, dp(6));
        mDlModeChipsLayout = new LinearLayout(this);
        mDlModeChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(mDlModeChipsLayout);
        dlCard.addView(hsv);
        renderDlModeChips();

        mDlDirInput = createStyledInput("/sdcard/Download/TermuxAI");
        mDlDirInput.setText(mPrefs.getDownloadDir());
        mDlDirInput.addTextChangedListener(new SimpleTextWatcher(s -> {
            mPrefs.setDownloadDir(s);
            updateDlPreview();
        }));
        dlCard.addView(mDlDirInput);

        mDlAutoInstallCheck = new CheckBox(this);
        mDlAutoInstallCheck.setText("Auto-install missing engine (yt-dlp / ffmpeg / aria2 / wget)");
        mDlAutoInstallCheck.setTextColor(COL_TEXT);
        mDlAutoInstallCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        mDlAutoInstallCheck.setChecked(mPrefs.shouldAutoInstallDownloader());
        mDlAutoInstallCheck.setPadding(0, dp(6), 0, dp(4));
        mDlAutoInstallCheck.setOnCheckedChangeListener((b, checked) -> {
            mPrefs.setAutoInstallDownloader(checked);
            updateDlPreview();
        });
        dlCard.addView(mDlAutoInstallCheck);

        Button dlBtn = createTacticalButton("▶  EXECUTE DOWNLOAD IN TERMUX", COL_MINT, COL_DARK_TXT, COL_MINT);
        LinearLayout.LayoutParams dLp = matchWrap();
        dLp.height = dp(42);
        dLp.setMargins(0, dp(6), 0, dp(8));
        dlBtn.setLayoutParams(dLp);
        dlBtn.setOnClickListener(v -> {
            String url = mDlUrlInput.getText().toString().trim();
            if (url.isEmpty()) {
                toast("Pehle URL paste karo!");
                return;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("ftp://")) {
                url = "https://" + url;
            }
            String cmd = TermuxAiData.buildDownloadCommand(
                url, mSelectedDlMode, mDlDirInput.getText().toString(), mDlAutoInstallCheck.isChecked());
            confirmAndExecute("Download", cmd, true);
        });
        dlCard.addView(dlBtn);

        mDlPreviewText = new TextView(this);
        mDlPreviewText.setTypeface(Typeface.MONOSPACE);
        mDlPreviewText.setTextColor(COL_MINT);
        mDlPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        mDlPreviewText.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
        mDlPreviewText.setPadding(dp(9), dp(7), dp(9), dp(7));
        dlCard.addView(mDlPreviewText);
        updateDlPreview();

        body.addView(dlCard);

        // Quick download tool rows
        TextView qLbl = monoKicker("03 / DOWNLOADER UTILITIES", COL_MUTED);
        qLbl.setPadding(dp(2), dp(12), 0, dp(6));
        body.addView(qLbl);

        addCompactActionCard(body, "Install Full Downloader Pack", "yt-dlp + ffmpeg + aria2 + curl + wget + gallery-dl",
            "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl && mkdir -p " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()), COL_MINT);
        addCompactActionCard(body, "Fix / Update yt-dlp", "YouTube / Instagram errors fix karo",
            "pip install -U yt-dlp gallery-dl && yt-dlp --version", COL_AMBER);
        addCompactActionCard(body, "List Downloaded Files", "Saved files aur sizes dekho",
            "mkdir -p " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()) + " && ls -lh " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()), COL_CYAN);

        return sv;
    }

    private View buildTopoNode(String top, String sub, int accent) {
        LinearLayout n = new LinearLayout(this);
        n.setOrientation(LinearLayout.VERTICAL);
        n.setGravity(Gravity.CENTER);
        n.setBackground(roundRect(COL_WELL, accent, 5, 1));
        n.setPadding(dp(8), dp(8), dp(8), dp(8));
        n.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView t = new TextView(this);
        t.setText(top);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setTextColor(accent);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        n.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTypeface(Typeface.MONOSPACE);
        s.setTextColor(COL_MUTED);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        n.addView(s);
        return n;
    }

    private TextView topoArrow() {
        TextView a = new TextView(this);
        a.setText(" ⇄ ");
        a.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        a.setTextColor(COL_MINT);
        a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        return a;
    }

    private void renderDlModeChips() {
        if (mDlModeChipsLayout == null) return;
        mDlModeChipsLayout.removeAllViews();
        String[][] modes = {
            {TermuxAiData.DL_MODE_AUTO, "AUTO"},
            {TermuxAiData.DL_MODE_VIDEO_BEST, "MP4 BEST"},
            {TermuxAiData.DL_MODE_VIDEO_720, "720P"},
            {TermuxAiData.DL_MODE_AUDIO_MP3, "MP3"},
            {TermuxAiData.DL_MODE_PLAYLIST, "PLAYLIST"},
            {TermuxAiData.DL_MODE_ARIA2, "ARIA2 16X"},
            {TermuxAiData.DL_MODE_CURL, "CURL"},
            {TermuxAiData.DL_MODE_GIT, "GIT CLONE"},
            {TermuxAiData.DL_MODE_WGET_SITE, "SITE MIRROR"}
        };
        for (String[] m : modes) {
            boolean active = m[0].equals(mSelectedDlMode);
            TextView chip = createChip(m[1], active, COL_CYAN);
            chip.setOnClickListener(v -> {
                mSelectedDlMode = m[0];
                renderDlModeChips();
                updateDlPreview();
            });
            mDlModeChipsLayout.addView(chip);
        }
    }

    private void updateDlPreview() {
        if (mDlPreviewText == null || mDlUrlInput == null) return;
        String url = mDlUrlInput.getText().toString().trim();
        if (url.isEmpty()) url = "https://example.com/file";
        String dir = mDlDirInput != null ? mDlDirInput.getText().toString() : mPrefs.getDownloadDir();
        boolean auto = mDlAutoInstallCheck == null || mDlAutoInstallCheck.isChecked();
        mDlPreviewText.setText("└─$ " + TermuxAiData.buildDownloadCommand(url, mSelectedDlMode, dir, auto));
    }

    // ==================== TAB 3: SCRIPTS (ONE-TAP KITS + 109 COMMANDS) ====================
    private View buildScriptsTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // Toggle switch: 49 ONE-TAP KITS | 109 COMMANDS
        LinearLayout toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setPadding(dp(12), dp(10), dp(12), dp(6));

        mToggleKitsBtn = new TextView(this);
        mToggleKitsBtn.setText("ONE-TAP KITS (49)");
        mToggleKitsBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mToggleKitsBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        mToggleKitsBtn.setGravity(Gravity.CENTER);
        mToggleKitsBtn.setPadding(dp(10), dp(8), dp(10), dp(8));
        mToggleKitsBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mToggleKitsBtn.setOnClickListener(v -> {
            mShowCommandsMode = false;
            mSelectedCategory = TermuxAiData.CAT_ALL;
            updateScriptsToggle();
            renderScriptsChips();
            renderScriptsList();
        });
        toggleRow.addView(mToggleKitsBtn);
        toggleRow.addView(horizontalGap(6));

        mToggleCmdsBtn = new TextView(this);
        mToggleCmdsBtn.setText("COMMANDS A–Z (109)");
        mToggleCmdsBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mToggleCmdsBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        mToggleCmdsBtn.setGravity(Gravity.CENTER);
        mToggleCmdsBtn.setPadding(dp(10), dp(8), dp(10), dp(8));
        mToggleCmdsBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mToggleCmdsBtn.setOnClickListener(v -> {
            mShowCommandsMode = true;
            mSelectedCategory = TermuxAiData.CAT_ALL;
            updateScriptsToggle();
            renderScriptsChips();
            renderScriptsList();
        });
        toggleRow.addView(mToggleCmdsBtn);
        wrap.addView(toggleRow);
        updateScriptsToggle();

        EditText search = createStyledInput("grep commands... (python, vnc, git, zip, ssh)");
        search.setText(mScriptQuery);
        LinearLayout.LayoutParams sLp = matchWrap();
        sLp.setMargins(dp(12), dp(2), dp(12), dp(6));
        search.setLayoutParams(sLp);
        search.addTextChangedListener(new SimpleTextWatcher(s -> {
            mScriptQuery = s;
            renderScriptsList();
        }));
        wrap.addView(search);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        mScriptsChipsLayout = new LinearLayout(this);
        mScriptsChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        mScriptsChipsLayout.setPadding(dp(12), dp(2), dp(12), dp(8));
        hsv.addView(mScriptsChipsLayout);
        wrap.addView(hsv);
        renderScriptsChips();

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mScriptsListLayout = new LinearLayout(this);
        mScriptsListLayout.setOrientation(LinearLayout.VERTICAL);
        mScriptsListLayout.setPadding(dp(12), dp(2), dp(12), dp(24));
        sv.addView(mScriptsListLayout);
        wrap.addView(sv);

        renderScriptsList();
        return wrap;
    }

    private void updateScriptsToggle() {
        if (mToggleKitsBtn == null || mToggleCmdsBtn == null) return;
        mToggleKitsBtn.setTextColor(!mShowCommandsMode ? COL_DARK_TXT : COL_MUTED);
        mToggleKitsBtn.setBackground(roundRect(!mShowCommandsMode ? COL_MINT : COL_CARD, !mShowCommandsMode ? COL_MINT : COL_BORDER, 4, 1));
        mToggleCmdsBtn.setTextColor(mShowCommandsMode ? COL_DARK_TXT : COL_MUTED);
        mToggleCmdsBtn.setBackground(roundRect(mShowCommandsMode ? COL_CYAN : COL_CARD, mShowCommandsMode ? COL_CYAN : COL_BORDER, 4, 1));
    }

    private void renderScriptsChips() {
        if (mScriptsChipsLayout == null) return;
        mScriptsChipsLayout.removeAllViews();
        List<String> cats = mShowCommandsMode ? TermuxAiData.getCommandCategories() : TermuxAiData.getPresetCategories();
        for (String cat : cats) {
            boolean active = cat.equals(mSelectedCategory);
            TextView chip = createChip(cat.toUpperCase(Locale.ROOT), active, mShowCommandsMode ? COL_CYAN : COL_MINT);
            chip.setOnClickListener(v -> {
                mSelectedCategory = cat;
                renderScriptsChips();
                renderScriptsList();
            });
            mScriptsChipsLayout.addView(chip);
        }
    }

    private void renderScriptsList() {
        if (mScriptsListLayout == null) return;
        mScriptsListLayout.removeAllViews();
        String q = mScriptQuery == null ? "" : mScriptQuery.trim().toLowerCase(Locale.ROOT);
        int count = 0;

        if (!mShowCommandsMode) {
            for (Preset p : TermuxAiData.getPresets()) {
                if (!TermuxAiData.CAT_ALL.equals(mSelectedCategory) && !p.category.equals(mSelectedCategory)) continue;
                if (!q.isEmpty()) {
                    String hay = (p.title + " " + p.subtitle + " " + p.category + " " + p.command).toLowerCase(Locale.ROOT);
                    if (!hay.contains(q)) continue;
                }
                mScriptsListLayout.addView(buildPresetCard(p));
                count++;
            }
        } else {
            for (CommandEntry e : TermuxAiData.getCommands()) {
                if (!TermuxAiData.CAT_ALL.equals(mSelectedCategory) && !e.category.equals(mSelectedCategory)) continue;
                if (!q.isEmpty()) {
                    String hay = (e.command + " " + e.title + " " + e.description + " " + e.category).toLowerCase(Locale.ROOT);
                    if (!hay.contains(q)) continue;
                }
                mScriptsListLayout.addView(buildCommandCard(e));
                count++;
            }
        }

        if (count == 0) {
            mScriptsListLayout.addView(emptyLabel("No matching entries. Try the AI tab!"));
        }
    }

    private View buildPresetCard(Preset p) {
        int accent = parseColorSafe(p.accentHex, COL_MINT);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(p.title);
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);

        TextView badge = new TextView(this);
        badge.setText(p.badge);
        badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        badge.setTextColor(accent);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        badge.setPadding(dp(6), dp(2), dp(6), dp(2));
        badge.setBackground(roundRect(COL_WELL, accent, 4, 1));
        top.addView(badge);
        card.addView(top);

        TextView sub = new TextView(this);
        sub.setText(p.subtitle);
        sub.setTextColor(COL_MUTED);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        sub.setPadding(0, dp(3), 0, dp(8));
        card.addView(sub);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button runBtn = createTacticalButton("▶  RUN KIT", COL_MINT, COL_DARK_TXT, COL_MINT);
        runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        runBtn.setOnClickListener(v -> confirmAndExecute(p.title, p.command, true));
        actions.addView(runBtn);
        actions.addView(horizontalGap(6));

        Button viewBtn = createTacticalButton("INSPECT", COL_WELL, COL_CYAN, COL_BORDER);
        viewBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        viewBtn.setPadding(dp(12), 0, dp(12), 0);
        viewBtn.setOnClickListener(v -> showCommandPreviewDialog(p.title, p.command));
        actions.addView(viewBtn);

        card.addView(actions);
        return card;
    }

    private View buildCommandCard(CommandEntry e) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        card.setPadding(dp(11), dp(9), dp(11), dp(9));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(7));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView title = new TextView(this);
        title.setText(e.title);
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);
        TextView cat = new TextView(this);
        cat.setText(e.category.toUpperCase(Locale.ROOT));
        cat.setTypeface(Typeface.MONOSPACE);
        cat.setTextColor(COL_CYAN);
        cat.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        top.addView(cat);
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(e.description);
        desc.setTextColor(COL_MUTED);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        desc.setPadding(0, dp(2), 0, dp(5));
        card.addView(desc);

        TextView code = new TextView(this);
        code.setText("└─$ " + e.command);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextColor(COL_MINT);
        code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.8f);
        code.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
        code.setPadding(dp(8), dp(5), dp(8), dp(5));
        code.setTextIsSelectable(true);
        card.addView(code);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(7), 0, 0);

        Button runBtn = createTacticalButton(e.needsInput ? "FILL & RUN" : "▶ RUN",
            e.needsInput ? COL_WELL : COL_MINT, e.needsInput ? COL_CYAN : COL_DARK_TXT, e.needsInput ? COL_CYAN : COL_MINT);
        runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1f));
        runBtn.setOnClickListener(v -> {
            if (e.needsInput) executeInTermuxWithLog(e.title, e.command, false);
            else confirmAndExecute(e.title, e.command, true);
        });
        row.addView(runBtn);
        row.addView(horizontalGap(6));

        Button typeBtn = createTacticalButton("TYPE", COL_WELL, COL_TEXT, COL_BORDER);
        typeBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
        typeBtn.setPadding(dp(10), 0, dp(10), 0);
        typeBtn.setOnClickListener(v -> executeInTermuxWithLog(e.title, e.command, false));
        row.addView(typeBtn);
        row.addView(horizontalGap(6));

        Button copyBtn = createTacticalButton("COPY", COL_WELL, COL_MUTED, COL_BORDER);
        copyBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
        copyBtn.setPadding(dp(10), 0, dp(10), 0);
        copyBtn.setOnClickListener(v -> copyToClipboard(e.command));
        row.addView(copyBtn);

        card.addView(row);
        return card;
    }

    // ==================== TAB 4: AI VOICE COPILOT CONSOLE ====================
    private View buildAiTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // 1) Multi-provider selector strip (Gemini alternatives!)
        HorizontalScrollView pHsv = new HorizontalScrollView(this);
        pHsv.setHorizontalScrollBarEnabled(false);
        pHsv.setBackgroundColor(COL_SURFACE);
        mAiProviderChipsLayout = new LinearLayout(this);
        mAiProviderChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        mAiProviderChipsLayout.setPadding(dp(12), dp(8), dp(12), dp(4));
        pHsv.addView(mAiProviderChipsLayout);
        wrap.addView(pHsv);
        renderAiProviderChips();

        // 2) Voice control toggles + quick prompts
        HorizontalScrollView vHsv = new HorizontalScrollView(this);
        vHsv.setHorizontalScrollBarEnabled(false);
        mVoiceControlRow = new LinearLayout(this);
        mVoiceControlRow.setOrientation(LinearLayout.HORIZONTAL);
        mVoiceControlRow.setPadding(dp(12), dp(4), dp(12), dp(6));
        vHsv.addView(mVoiceControlRow);
        wrap.addView(vHsv);
        renderVoiceControlRow();

        // 3) Live Voice Listening / 3s Safe Auto-Run Countdown Banner
        mVoiceStatusBanner = new LinearLayout(this);
        mVoiceStatusBanner.setOrientation(LinearLayout.VERTICAL);
        mVoiceStatusBanner.setBackground(roundRect(Color.parseColor("#0F2329"), COL_CYAN, 6, 1));
        mVoiceStatusBanner.setPadding(dp(11), dp(8), dp(11), dp(8));
        LinearLayout.LayoutParams bLp = matchWrap();
        bLp.setMargins(dp(12), 0, dp(12), dp(6));
        mVoiceStatusBanner.setLayoutParams(bLp);
        mVoiceStatusBanner.setVisibility(View.GONE);

        mVoiceStatusText = new TextView(this);
        mVoiceStatusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mVoiceStatusText.setTextColor(COL_CYAN);
        mVoiceStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        mVoiceStatusBanner.addView(mVoiceStatusText);

        mAutoRunActionRow = new LinearLayout(this);
        mAutoRunActionRow.setOrientation(LinearLayout.HORIZONTAL);
        mAutoRunActionRow.setPadding(0, dp(6), 0, 0);
        mAutoRunActionRow.setVisibility(View.GONE);
        mVoiceStatusBanner.addView(mAutoRunActionRow);
        wrap.addView(mVoiceStatusBanner);

        // 4) Chat ScrollView
        mChatScrollView = new ScrollView(this);
        mChatScrollView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mChatListLayout = new LinearLayout(this);
        mChatListLayout.setOrientation(LinearLayout.VERTICAL);
        mChatListLayout.setPadding(dp(12), dp(4), dp(12), dp(12));
        mChatScrollView.addView(mChatListLayout);
        wrap.addView(mChatScrollView);
        renderChatMessages();

        // 5) Input bar with prominent MIC voice button + SEND button
        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackgroundColor(COL_SURFACE);
        inputBar.setPadding(dp(10), dp(8), dp(10), dp(8));

        mMicButton = createTacticalButton("MIC", Color.parseColor("#0F2329"), COL_CYAN, COL_CYAN);
        mMicButton.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(42)));
        mMicButton.setOnClickListener(v -> {
            if (mIsListening) stopAndDestroyRecognizer();
            else startVoiceInput();
        });
        inputBar.addView(mMicButton);
        inputBar.addView(horizontalGap(6));

        mChatInput = createStyledInput("└─$ bolo ya type karo / paste URL...");
        mChatInput.setMaxLines(3);
        mChatInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        inputBar.addView(mChatInput);
        inputBar.addView(horizontalGap(6));

        Button sendBtn = createTacticalButton("SEND ▶", COL_MINT, COL_DARK_TXT, COL_MINT);
        sendBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        sendBtn.setPadding(dp(13), 0, dp(13), 0);
        sendBtn.setOnClickListener(v -> {
            String txt = mChatInput.getText().toString().trim();
            if (!txt.isEmpty()) {
                mChatInput.setText("");
                sendAiPrompt(txt, false);
            }
        });
        inputBar.addView(sendBtn);
        wrap.addView(inputBar);
        return wrap;
    }

    private void renderAiProviderChips() {
        if (mAiProviderChipsLayout == null) return;
        mAiProviderChipsLayout.removeAllViews();
        String cur = mPrefs.getAiMode();
        String[][] providers = {
            {TermuxAiPreferences.MODE_AUTO, "AUTO (" + getActiveAiBadge() + ")"},
            {TermuxAiPreferences.MODE_OFFLINE, "OFFLINE"},
            {TermuxAiPreferences.MODE_GEMINI, "GEMINI"},
            {TermuxAiPreferences.MODE_GROQ, "GROQ"},
            {TermuxAiPreferences.MODE_OPENROUTER, "OPENROUTER"},
            {TermuxAiPreferences.MODE_OLLAMA, "OLLAMA LOCAL"}
        };
        for (String[] p : providers) {
            boolean active = p[0].equals(cur);
            int accent = TermuxAiPreferences.MODE_GROQ.equals(p[0]) ? COL_AMBER
                : TermuxAiPreferences.MODE_OPENROUTER.equals(p[0]) ? COL_PURPLE
                : TermuxAiPreferences.MODE_OLLAMA.equals(p[0]) ? COL_CYAN
                : COL_MINT;
            TextView ch = createChip(p[1], active, accent);
            ch.setOnClickListener(v -> {
                mPrefs.setAiMode(p[0]);
                renderAiProviderChips();
                if (TermuxAiPreferences.MODE_GROQ.equals(p[0]) && mPrefs.getOpenAiApiKey().isEmpty()) {
                    toast("Add free Groq key in System tab");
                } else if (TermuxAiPreferences.MODE_OPENROUTER.equals(p[0]) && mPrefs.getOpenAiApiKey().isEmpty()) {
                    toast("Add free OpenRouter key in System tab");
                } else if (TermuxAiPreferences.MODE_GEMINI.equals(p[0]) && mPrefs.getGeminiApiKey().isEmpty()) {
                    toast("Add Gemini key in System tab");
                } else if (TermuxAiPreferences.MODE_OLLAMA.equals(p[0])) {
                    toast("Ollama Local mode (no key needed)");
                }
            });
            mAiProviderChipsLayout.addView(ch);
        }
    }

    private void renderVoiceControlRow() {
        if (mVoiceControlRow == null) return;
        mVoiceControlRow.removeAllViews();

        boolean isHi = TermuxAiPreferences.VOICE_LANG_HI.equals(mPrefs.getVoiceLang());
        TextView langChip = createChip(isHi ? "LANG: HI/EN" : "LANG: EN", false, COL_CYAN);
        langChip.setOnClickListener(v -> {
            mPrefs.setVoiceLang(isHi ? TermuxAiPreferences.VOICE_LANG_EN : TermuxAiPreferences.VOICE_LANG_HI);
            renderVoiceControlRow();
        });
        mVoiceControlRow.addView(langChip);

        boolean ttsOn = mPrefs.isVoiceTtsEnabled();
        TextView ttsChip = createChip(ttsOn ? "TTS: ON" : "TTS: OFF", ttsOn, COL_CYAN);
        ttsChip.setOnClickListener(v -> {
            mPrefs.setVoiceTtsEnabled(!ttsOn);
            if (ttsOn && mTts != null) {
                try { mTts.stop(); } catch (Exception ignored) {}
            }
            renderVoiceControlRow();
        });
        mVoiceControlRow.addView(ttsChip);

        boolean autoRun = mPrefs.isVoiceAutoRunEnabled();
        TextView arChip = createChip(autoRun ? "AUTO-RUN: 3S" : "AUTO-RUN: OFF", autoRun, COL_AMBER);
        arChip.setOnClickListener(v -> {
            mPrefs.setVoiceAutoRunEnabled(!autoRun);
            renderVoiceControlRow();
            toast(!autoRun ? "Safe single voice command will auto-run after 3s countdown" : "Manual tap required to run voice commands");
        });
        mVoiceControlRow.addView(arChip);

        TextView fixBtn = createChip("FIX ERROR", true, COL_AMBER);
        fixBtn.setOnClickListener(v -> {
            String transcript = TermuxActivity.getLastTerminalTranscript(40);
            sendAiPrompt((transcript == null || transcript.trim().isEmpty())
                ? "Fix common Termux dpkg apt errors"
                : "Fix this Termux error:\n" + transcript, false);
        });
        mVoiceControlRow.addView(fixBtn);

        for (String qp : new String[]{"python setup", "battery status", "speed test", "open ubuntu", "server 8080", "my ip", "clean cache"}) {
            TextView ch = createChip(qp.toUpperCase(Locale.ROOT), false, COL_MINT);
            ch.setOnClickListener(v -> sendAiPrompt(qp, false));
            mVoiceControlRow.addView(ch);
        }
    }

    private void startVoiceInput() {
        cancelAutoRun();
        if (mTts != null) {
            try { mTts.stop(); } catch (Exception ignored) {}
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            launchSpeechIntentFallback();
            return;
        }
        stopAndDestroyRecognizer();
        try {
            mSpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            mSpeechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {
                    mIsListening = true;
                    updateMicUi(true, "● LISTENING (" + (TermuxAiPreferences.VOICE_LANG_HI.equals(mPrefs.getVoiceLang()) ? "HI/EN" : "EN") + ") — Bolo command...");
                }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {
                    updateMicUi(true, "● PROCESSING SPEECH...");
                }
                @Override public void onError(int error) {
                    mIsListening = false;
                    updateMicUi(false, null);
                    String msg;
                    switch (error) {
                        case SpeechRecognizer.ERROR_NO_MATCH: msg = "Kuch sunai nahi diya — dubara MIC dabao"; break;
                        case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: msg = "Voice timeout — MIC dabakar bolo"; break;
                        case SpeechRecognizer.ERROR_NETWORK:
                        case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: msg = "Speech network error — internet check karo"; break;
                        case SpeechRecognizer.ERROR_AUDIO: msg = "Mic busy ya audio error"; break;
                        default: msg = "Voice error (" + error + ")"; break;
                    }
                    toast(msg);
                    stopAndDestroyRecognizer();
                }
                @Override public void onResults(Bundle results) {
                    mIsListening = false;
                    updateMicUi(false, null);
                    ArrayList<String> matches = results != null
                        ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    stopAndDestroyRecognizer();
                    if (matches != null && !matches.isEmpty() && !matches.get(0).trim().isEmpty()) {
                        handleSpokenPrompt(matches.get(0));
                    }
                }
                @Override public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> matches = partialResults != null
                        ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (matches != null && !matches.isEmpty() && mChatInput != null) {
                        mChatInput.setText(matches.get(0));
                        mChatInput.setSelection(mChatInput.getText().length());
                    }
                }
                @Override public void onEvent(int eventType, Bundle params) {}
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, mPrefs.getVoiceLang());
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Termux command bolo...");
            mSpeechRecognizer.startListening(intent);
        } catch (Exception e) {
            stopAndDestroyRecognizer();
            launchSpeechIntentFallback();
        }
    }

    private void launchSpeechIntentFallback() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, mPrefs.getVoiceLang());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Termux command bolo...");
            startActivityForResult(intent, REQ_SPEECH_INTENT);
        } catch (Exception e) {
            toast("Speech recognizer available nahi hai. Google Voice Typing enable karo.");
        }
    }

    private void stopAndDestroyRecognizer() {
        mIsListening = false;
        if (mSpeechRecognizer != null) {
            try { mSpeechRecognizer.cancel(); } catch (Exception ignored) {}
            try { mSpeechRecognizer.destroy(); } catch (Exception ignored) {}
            mSpeechRecognizer = null;
        }
        updateMicUi(false, null);
    }

    private void updateMicUi(boolean listening, String statusMsg) {
        if (mMicButton != null) {
            mMicButton.setText(listening ? "STOP" : "MIC");
            mMicButton.setTextColor(listening ? COL_DARK_TXT : COL_CYAN);
            mMicButton.setBackground(roundRect(listening ? COL_RED : Color.parseColor("#0F2329"),
                listening ? COL_RED : COL_CYAN, 4, 1));
        }
        if (mVoiceStatusBanner != null && mVoiceStatusText != null) {
            if (listening && statusMsg != null) {
                mVoiceStatusBanner.setBackground(roundRect(Color.parseColor("#0F2329"), COL_CYAN, 6, 1));
                mVoiceStatusText.setTextColor(COL_CYAN);
                mVoiceStatusText.setText(statusMsg);
                if (mAutoRunActionRow != null) mAutoRunActionRow.setVisibility(View.GONE);
                mVoiceStatusBanner.setVisibility(View.VISIBLE);
            } else if (mPendingAutoRunCmd == null) {
                mVoiceStatusBanner.setVisibility(View.GONE);
            }
        }
    }

    private void handleSpokenPrompt(String spoken) {
        if (spoken == null || spoken.trim().isEmpty()) return;
        if (mChatInput != null) mChatInput.setText("");
        sendAiPrompt(spoken.trim(), true);
    }

    private void speakReply(String rawText) {
        if (!mPrefs.isVoiceTtsEnabled()) return;
        String clean = TermuxAiEngine.cleanSpeechText(rawText);
        if (clean.isEmpty()) return;
        if (mTts == null) {
            mPendingSpeech = clean;
            mTts = new TextToSpeech(this, status -> {
                if (status == TextToSpeech.SUCCESS && mTts != null) {
                    Locale target = TermuxAiPreferences.VOICE_LANG_HI.equals(mPrefs.getVoiceLang())
                        ? new Locale("hi", "IN") : new Locale("en", "IN");
                    int res = mTts.setLanguage(target);
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        mTts.setLanguage(Locale.ENGLISH);
                    }
                    mTtsReady = true;
                    if (mPendingSpeech != null) {
                        String toSpeak = mPendingSpeech;
                        mPendingSpeech = null;
                        mTts.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, "termux_ai_reply");
                    }
                }
            });
            return;
        }
        if (mTtsReady) {
            Locale target = TermuxAiPreferences.VOICE_LANG_HI.equals(mPrefs.getVoiceLang())
                ? new Locale("hi", "IN") : new Locale("en", "IN");
            int res = mTts.setLanguage(target);
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                mTts.setLanguage(Locale.ENGLISH);
            }
            mTts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "termux_ai_reply");
        } else {
            mPendingSpeech = clean;
        }
    }

    private void startAutoRunCountdown(AiCommandSuggestion cmd) {
        cancelAutoRun();
        mPendingAutoRunCmd = cmd;
        mAutoRunSecondsLeft = 3;

        if (mVoiceStatusBanner == null || mVoiceStatusText == null || mAutoRunActionRow == null) return;
        mVoiceStatusBanner.setBackground(roundRect(Color.parseColor("#241F10"), COL_AMBER, 6, 1));
        mVoiceStatusText.setTextColor(COL_AMBER);
        mVoiceStatusBanner.setVisibility(View.VISIBLE);

        mAutoRunActionRow.removeAllViews();
        Button runNow = createTacticalButton("▶ RUN NOW", COL_MINT, COL_DARK_TXT, COL_MINT);
        runNow.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        runNow.setOnClickListener(v -> {
            AiCommandSuggestion c = mPendingAutoRunCmd;
            cancelAutoRun();
            if (c != null) confirmAndExecute(c.label, c.command, true);
        });
        mAutoRunActionRow.addView(runNow);
        mAutoRunActionRow.addView(horizontalGap(6));

        Button cancel = createTacticalButton("CANCEL", COL_WELL, COL_RED, COL_BORDER);
        cancel.setLayoutParams(new LinearLayout.LayoutParams(0, dp(32), 1f));
        cancel.setOnClickListener(v -> {
            cancelAutoRun();
            toast("Auto-run cancelled");
        });
        mAutoRunActionRow.addView(cancel);
        mAutoRunActionRow.setVisibility(View.VISIBLE);

        mAutoRunRunnable = new Runnable() {
            @Override
            public void run() {
                if (mPendingAutoRunCmd == null) return;
                if (mAutoRunSecondsLeft <= 0) {
                    AiCommandSuggestion c = mPendingAutoRunCmd;
                    cancelAutoRun();
                    confirmAndExecute(c.label, c.command, true);
                    return;
                }
                if (mVoiceStatusText != null) {
                    mVoiceStatusText.setText("AUTO-RUN IN " + mAutoRunSecondsLeft + "s: " + mPendingAutoRunCmd.label + "\n└─$ " + mPendingAutoRunCmd.command);
                }
                mAutoRunSecondsLeft--;
                mUiHandler.postDelayed(this, 1000);
            }
        };
        mUiHandler.post(mAutoRunRunnable);
    }

    private void cancelAutoRun() {
        if (mAutoRunRunnable != null) {
            mUiHandler.removeCallbacks(mAutoRunRunnable);
            mAutoRunRunnable = null;
        }
        mPendingAutoRunCmd = null;
        if (mAutoRunActionRow != null) mAutoRunActionRow.setVisibility(View.GONE);
        if (mVoiceStatusBanner != null && !mIsListening) mVoiceStatusBanner.setVisibility(View.GONE);
    }

    private int mAiRequestSeq = 0;

    private void sendAiPrompt(String prompt, boolean fromVoice) {
        cancelAutoRun();
        final int reqId = ++mAiRequestSeq;
        final boolean shouldSpeak = fromVoice;
        final boolean shouldAutoRun = fromVoice && mPrefs.isVoiceAutoRunEnabled();
        mChatMessages.add(new ChatMessage(true, (fromVoice ? "[VOICE] " : "") + prompt, null, false, "operator@android"));
        ChatMessage loadingMsg = new ChatMessage(false, "processing...", null, true, getActiveAiBadge());
        mChatMessages.add(loadingMsg);
        renderChatMessages();

        TermuxAiEngine.ask(mPrefs, prompt, (text, commands, sourceTag) -> {
            if (isFinishing() || isDestroyed()) return;
            mChatMessages.remove(loadingMsg);
            mChatMessages.add(new ChatMessage(false, text, commands, false, sourceTag.toUpperCase(Locale.ROOT)));
            renderChatMessages();
            if (reqId == mAiRequestSeq && shouldSpeak) {
                speakReply(text);
            }
            if (reqId == mAiRequestSeq && shouldAutoRun
                    && TermuxAiEngine.shouldAutoRunVoiceCommand(mPrefs.isVoiceAutoRunEnabled(), commands)) {
                startAutoRunCountdown(commands.get(0));
            }
        });
    }

    private void renderChatMessages() {
        if (mChatListLayout == null) return;
        mChatListLayout.removeAllViews();
        for (ChatMessage msg : mChatMessages) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(roundRect(msg.isUser ? Color.parseColor("#11211B") : COL_CARD,
                msg.isUser ? COL_BORDER_ACTIVE : COL_BORDER, 6, 1));
            card.setPadding(dp(11), dp(9), dp(11), dp(9));
            LinearLayout.LayoutParams lp = matchWrap();
            lp.setMargins(0, 0, 0, dp(8));
            card.setLayoutParams(lp);

            TextView promptHdr = new TextView(this);
            promptHdr.setText(msg.isUser ? "┌──(you㉿termux)-[~]" : "┌──(" + msg.sourceTag + ")-[hud]");
            promptHdr.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            promptHdr.setTextColor(msg.isUser ? COL_MINT : COL_CYAN);
            promptHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
            card.addView(promptHdr);

            TextView bodyTv = new TextView(this);
            bodyTv.setText(msg.text);
            bodyTv.setTextColor(msg.isLoading ? COL_MUTED : COL_TEXT);
            bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            bodyTv.setPadding(0, dp(4), 0, 0);
            bodyTv.setTextIsSelectable(true);
            card.addView(bodyTv);

            if (msg.commands != null) {
                for (AiCommandSuggestion s : msg.commands) {
                    LinearLayout cBox = new LinearLayout(this);
                    cBox.setOrientation(LinearLayout.VERTICAL);
                    cBox.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
                    cBox.setPadding(dp(9), dp(7), dp(9), dp(7));
                    LinearLayout.LayoutParams cLp = matchWrap();
                    cLp.setMargins(0, dp(7), 0, 0);
                    cBox.setLayoutParams(cLp);

                    TextView code = new TextView(this);
                    code.setText("└─$ " + s.command);
                    code.setTypeface(Typeface.MONOSPACE);
                    code.setTextColor(COL_MINT);
                    code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                    code.setTextIsSelectable(true);
                    cBox.addView(code);

                    LinearLayout r = new LinearLayout(this);
                    r.setOrientation(LinearLayout.HORIZONTAL);
                    r.setPadding(0, dp(7), 0, 0);

                    Button runBtn = createTacticalButton("▶ RUN: " + s.label.toUpperCase(Locale.ROOT), COL_MINT, COL_DARK_TXT, COL_MINT);
                    runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1f));
                    runBtn.setOnClickListener(v -> confirmAndExecute(s.label, s.command, true));
                    r.addView(runBtn);
                    r.addView(horizontalGap(5));

                    Button typeBtn = createTacticalButton("TYPE", COL_CARD, COL_CYAN, COL_BORDER);
                    typeBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
                    typeBtn.setPadding(dp(9), 0, dp(9), 0);
                    typeBtn.setOnClickListener(v -> executeInTermuxWithLog(s.label, s.command, false));
                    r.addView(typeBtn);
                    r.addView(horizontalGap(5));

                    Button cpBtn = createTacticalButton("COPY", COL_CARD, COL_MUTED, COL_BORDER);
                    cpBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
                    cpBtn.setPadding(dp(9), 0, dp(9), 0);
                    cpBtn.setOnClickListener(v -> copyToClipboard(s.command));
                    r.addView(cpBtn);

                    cBox.addView(r);
                    card.addView(cBox);
                }
            }
            mChatListLayout.addView(card);
        }
        if (mChatScrollView != null) {
            mChatScrollView.post(() -> mChatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    // ==================== TAB 5: SYSTEM, MACROS, SETTINGS, LOGS & UPDATES ====================
    private View buildSystemTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(28));
        sv.addView(body);

        // 1) Custom Macros
        LinearLayout mHdr = new LinearLayout(this);
        mHdr.setOrientation(LinearLayout.HORIZONTAL);
        mHdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView mLbl = monoKicker("01 / CUSTOM 1-TAP SCRIPTS", COL_MINT);
        mLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mHdr.addView(mLbl);
        Button addBtn = createTacticalButton("+ NEW SCRIPT", COL_MINT, COL_DARK_TXT, COL_MINT);
        addBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        addBtn.setPadding(dp(10), 0, dp(10), 0);
        addBtn.setOnClickListener(v -> showMacroEditorDialog(null));
        mHdr.addView(addBtn);
        body.addView(mHdr);

        mMacrosListLayout = new LinearLayout(this);
        mMacrosListLayout.setOrientation(LinearLayout.VERTICAL);
        mMacrosListLayout.setPadding(0, dp(6), 0, dp(12));
        body.addView(mMacrosListLayout);
        renderMacrosList();

        // 2) Live AI & HUD Settings
        LinearLayout sCard = new LinearLayout(this);
        sCard.setOrientation(LinearLayout.VERTICAL);
        sCard.setBackground(roundRect(COL_CARD, COL_BORDER_ACTIVE, 6, 1));
        sCard.setPadding(dp(12), dp(12), dp(12), dp(12));

        sCard.addView(monoKicker("02 / AI & VOICE CONFIGURATION", COL_PURPLE));

        TextView presetLbl = fieldLbl("QUICK PROVIDER PRESETS (GEMINI ALTERNATIVES):");
        sCard.addView(presetLbl);

        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetRow.setPadding(0, dp(2), 0, dp(4));
        presetScroll.addView(presetRow);
        sCard.addView(presetScroll);

        sCard.addView(fieldLbl("GEMINI API KEY (LOCAL ONLY):"));
        EditText geminiKey = createStyledInput("AIza...");
        geminiKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        geminiKey.setText(mPrefs.getGeminiApiKey());
        sCard.addView(geminiKey);

        sCard.addView(fieldLbl("GEMINI MODEL:"));
        EditText geminiModel = createStyledInput(TermuxAiPreferences.DEFAULT_GEMINI_MODEL);
        geminiModel.setText(mPrefs.getGeminiModel());
        sCard.addView(geminiModel);

        sCard.addView(fieldLbl("OPENAI-COMPATIBLE BASE URL (GROQ / OPENROUTER / OLLAMA):"));
        EditText oaiUrl = createStyledInput(TermuxAiPreferences.DEFAULT_OPENAI_URL);
        oaiUrl.setText(mPrefs.getOpenAiBaseUrl());
        sCard.addView(oaiUrl);

        sCard.addView(fieldLbl("PROVIDER API KEY (OPTIONAL FOR OLLAMA LOCAL):"));
        EditText oaiKey = createStyledInput("gsk-... / sk-or-... / sk-...");
        oaiKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        oaiKey.setText(mPrefs.getOpenAiApiKey());
        sCard.addView(oaiKey);

        sCard.addView(fieldLbl("PROVIDER MODEL:"));
        EditText oaiModel = createStyledInput(TermuxAiPreferences.DEFAULT_OPENAI_MODEL);
        oaiModel.setText(mPrefs.getOpenAiModel());
        sCard.addView(oaiModel);

        TextView groqChip = createChip("GROQ FREE", false, COL_AMBER);
        groqChip.setOnClickListener(v -> {
            oaiUrl.setText(TermuxAiPreferences.GROQ_BASE_URL);
            oaiModel.setText(TermuxAiPreferences.GROQ_DEFAULT_MODEL);
            mPrefs.setAiMode(TermuxAiPreferences.MODE_GROQ);
            toast("Groq preset loaded! Free key at console.groq.com, then tap SAVE.");
        });
        presetRow.addView(groqChip);

        TextView orChip = createChip("OPENROUTER FREE", false, COL_PURPLE);
        orChip.setOnClickListener(v -> {
            oaiUrl.setText(TermuxAiPreferences.OPENROUTER_BASE_URL);
            oaiModel.setText(TermuxAiPreferences.OPENROUTER_DEFAULT_MODEL);
            mPrefs.setAiMode(TermuxAiPreferences.MODE_OPENROUTER);
            toast("OpenRouter free model preset loaded! Key at openrouter.ai, then tap SAVE.");
        });
        presetRow.addView(orChip);

        TextView ollamaChip = createChip("OLLAMA LOCAL (NO KEY)", false, COL_CYAN);
        ollamaChip.setOnClickListener(v -> {
            oaiUrl.setText(TermuxAiPreferences.OLLAMA_BASE_URL);
            oaiModel.setText(TermuxAiPreferences.OLLAMA_DEFAULT_MODEL);
            oaiKey.setText("");
            mPrefs.setAiMode(TermuxAiPreferences.MODE_OLLAMA);
            toast("Ollama Local preset loaded (NO key needed)! Tap SAVE.");
        });
        presetRow.addView(ollamaChip);

        TextView openaiChip = createChip("OPENAI DEFAULT", false, COL_MINT);
        openaiChip.setOnClickListener(v -> {
            oaiUrl.setText(TermuxAiPreferences.DEFAULT_OPENAI_URL);
            oaiModel.setText(TermuxAiPreferences.DEFAULT_OPENAI_MODEL);
            mPrefs.setAiMode(TermuxAiPreferences.MODE_OPENAI);
            toast("OpenAI preset loaded. Add key & tap SAVE.");
        });
        presetRow.addView(openaiChip);

        CheckBox voiceTtsCheck = new CheckBox(this);
        voiceTtsCheck.setText("Speak AI replies out loud (Hindi/English TTS)");
        voiceTtsCheck.setTextColor(COL_TEXT);
        voiceTtsCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        voiceTtsCheck.setChecked(mPrefs.isVoiceTtsEnabled());
        voiceTtsCheck.setPadding(0, dp(8), 0, 0);
        sCard.addView(voiceTtsCheck);

        CheckBox voiceAutoRunCheck = new CheckBox(this);
        voiceAutoRunCheck.setText("Auto-run single safe voice command (3s countdown)");
        voiceAutoRunCheck.setTextColor(COL_TEXT);
        voiceAutoRunCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        voiceAutoRunCheck.setChecked(mPrefs.isVoiceAutoRunEnabled());
        sCard.addView(voiceAutoRunCheck);

        CheckBox openHudCheck = new CheckBox(this);
        openHudCheck.setText("Open Kalidroid-style HUD on app launch");
        openHudCheck.setTextColor(COL_TEXT);
        openHudCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        openHudCheck.setChecked(mPrefs.shouldOpenHudOnStart());
        sCard.addView(openHudCheck);

        CheckBox showBarCheck = new CheckBox(this);
        showBarCheck.setText("Show quick HUD bar above live terminal");
        showBarCheck.setTextColor(COL_TEXT);
        showBarCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        showBarCheck.setChecked(mPrefs.shouldShowAiBar());
        sCard.addView(showBarCheck);

        CheckBox confirmDanger = new CheckBox(this);
        confirmDanger.setText("Confirm dangerous commands (rm -rf /, dd, mkfs)");
        confirmDanger.setTextColor(COL_TEXT);
        confirmDanger.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        confirmDanger.setChecked(mPrefs.shouldConfirmDanger());
        sCard.addView(confirmDanger);

        Button saveBtn = createTacticalButton("SAVE CONFIGURATION", COL_MINT, COL_DARK_TXT, COL_MINT);
        LinearLayout.LayoutParams sLp = matchWrap();
        sLp.height = dp(40);
        sLp.setMargins(0, dp(10), 0, 0);
        saveBtn.setLayoutParams(sLp);
        saveBtn.setOnClickListener(v -> {
            mPrefs.setGeminiApiKey(geminiKey.getText().toString());
            mPrefs.setGeminiModel(geminiModel.getText().toString());
            mPrefs.setOpenAiBaseUrl(oaiUrl.getText().toString());
            mPrefs.setOpenAiApiKey(oaiKey.getText().toString());
            mPrefs.setOpenAiModel(oaiModel.getText().toString());
            mPrefs.setVoiceTtsEnabled(voiceTtsCheck.isChecked());
            mPrefs.setVoiceAutoRunEnabled(voiceAutoRunCheck.isChecked());
            mPrefs.setOpenHudOnStart(openHudCheck.isChecked());
            mPrefs.setShowAiBar(showBarCheck.isChecked());
            mPrefs.setConfirmDanger(confirmDanger.isChecked());
            toast("Configuration saved! Mode: " + mPrefs.getAiMode().toUpperCase(Locale.ROOT));
        });
        sCard.addView(saveBtn);
        body.addView(sCard);

        // 3) Updates & USB OTG Scanner
        LinearLayout updCard = new LinearLayout(this);
        updCard.setOrientation(LinearLayout.HORIZONTAL);
        updCard.setGravity(Gravity.CENTER_VERTICAL);
        updCard.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        updCard.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams uLp = matchWrap();
        uLp.setMargins(0, dp(10), 0, 0);
        updCard.setLayoutParams(uLp);
        LinearLayout uTxt = new LinearLayout(this);
        uTxt.setOrientation(LinearLayout.VERTICAL);
        uTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        uTxt.addView(monoKicker("03 / RELEASE CHANNEL", COL_CYAN));
        TextView ver = new TextView(this);
        ver.setText("v" + BuildConfig.VERSION_NAME + " (build " + BuildConfig.VERSION_CODE + ")");
        ver.setTypeface(Typeface.MONOSPACE);
        ver.setTextColor(COL_MUTED);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        uTxt.addView(ver);
        updCard.addView(uTxt);
        Button chkBtn = createTacticalButton("CHECK UPDATES", COL_WELL, COL_CYAN, COL_CYAN);
        chkBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        chkBtn.setPadding(dp(10), 0, dp(10), 0);
        chkBtn.setOnClickListener(v -> checkForUpdatesOnGitHub());
        updCard.addView(chkBtn);
        body.addView(updCard);

        // 4) USB OTG Card
        LinearLayout usbCard = new LinearLayout(this);
        usbCard.setOrientation(LinearLayout.VERTICAL);
        usbCard.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        usbCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams usLp = matchWrap();
        usLp.setMargins(0, dp(8), 0, 0);
        usbCard.setLayoutParams(usLp);
        usbCard.addView(monoKicker("04 / USB OTG MANAGER", COL_AMBER));
        TextView usbOut = new TextView(this);
        usbOut.setText(getUsbSummaryFull());
        usbOut.setTypeface(Typeface.MONOSPACE);
        usbOut.setTextColor(COL_MUTED);
        usbOut.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        usbOut.setPadding(0, dp(4), 0, 0);
        usbCard.addView(usbOut);
        body.addView(usbCard);

        // 5) Activity Log
        LinearLayout logHdr = new LinearLayout(this);
        logHdr.setOrientation(LinearLayout.HORIZONTAL);
        logHdr.setGravity(Gravity.CENTER_VERTICAL);
        logHdr.setPadding(0, dp(14), 0, dp(6));
        TextView lLbl = monoKicker("05 / ACTIVITY LOG", COL_MUTED);
        lLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        logHdr.addView(lLbl);
        Button clearBtn = createTacticalButton("CLEAR", COL_WELL, COL_RED, COL_BORDER);
        clearBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(28)));
        clearBtn.setPadding(dp(10), 0, dp(10), 0);
        clearBtn.setOnClickListener(v -> {
            mPrefs.clearActivityLog();
            switchTab(TAB_SYSTEM);
        });
        logHdr.addView(clearBtn);
        body.addView(logHdr);

        List<ActivityLogEntry> logs = mPrefs.getActivityLog();
        if (logs.isEmpty()) {
            body.addView(emptyLabel("No commands executed yet."));
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm", Locale.US);
            int limit = Math.min(logs.size(), 20);
            for (int i = 0; i < limit; i++) {
                ActivityLogEntry e = logs.get(i);
                LinearLayout lc = new LinearLayout(this);
                lc.setOrientation(LinearLayout.VERTICAL);
                lc.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
                lc.setPadding(dp(10), dp(8), dp(10), dp(8));
                LinearLayout.LayoutParams lLp = matchWrap();
                lLp.setMargins(0, 0, 0, dp(6));
                lc.setLayoutParams(lLp);

                TextView lt = new TextView(this);
                lt.setText(e.title + "  ·  " + fmt.format(new Date(e.timestampMs)));
                lt.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                lt.setTextColor(COL_TEXT);
                lt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                lc.addView(lt);

                TextView lcmd = new TextView(this);
                lcmd.setText("└─$ " + e.command);
                lcmd.setTypeface(Typeface.MONOSPACE);
                lcmd.setTextColor(COL_MINT);
                lcmd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                lcmd.setMaxLines(2);
                lc.addView(lcmd);

                LinearLayout lr = new LinearLayout(this);
                lr.setOrientation(LinearLayout.HORIZONTAL);
                lr.setPadding(0, dp(6), 0, 0);
                Button rr = createTacticalButton("↻ RE-RUN", COL_MINT, COL_DARK_TXT, COL_MINT);
                rr.setLayoutParams(new LinearLayout.LayoutParams(0, dp(28), 1f));
                rr.setOnClickListener(v -> confirmAndExecute(e.title, e.command, true));
                lr.addView(rr);
                lr.addView(horizontalGap(5));
                Button cp = createTacticalButton("COPY", COL_WELL, COL_MUTED, COL_BORDER);
                cp.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(28)));
                cp.setPadding(dp(10), 0, dp(10), 0);
                cp.setOnClickListener(v -> copyToClipboard(e.command));
                lr.addView(cp);
                lc.addView(lr);
                body.addView(lc);
            }
        }

        return sv;
    }

    private void renderMacrosList() {
        if (mMacrosListLayout == null) return;
        mMacrosListLayout.removeAllViews();
        List<CustomMacro> list = mPrefs.getCustomMacros();
        if (list.isEmpty()) {
            mMacrosListLayout.addView(emptyLabel("No custom scripts yet."));
            return;
        }
        for (CustomMacro m : list) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
            card.setPadding(dp(11), dp(9), dp(11), dp(9));
            LinearLayout.LayoutParams lp = matchWrap();
            lp.setMargins(0, 0, 0, dp(7));
            card.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(m.name);
            t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            t.setTextColor(COL_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            card.addView(t);

            TextView code = new TextView(this);
            code.setText("└─$ " + m.script);
            code.setTypeface(Typeface.MONOSPACE);
            code.setTextColor(COL_MINT);
            code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            code.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
            code.setPadding(dp(8), dp(5), dp(8), dp(5));
            card.addView(code);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(7), 0, 0);
            Button run = createTacticalButton("▶ RUN", COL_MINT, COL_DARK_TXT, COL_MINT);
            run.setLayoutParams(new LinearLayout.LayoutParams(0, dp(31), 1f));
            run.setOnClickListener(v -> confirmAndExecute(m.name, m.script, true));
            row.addView(run);
            row.addView(horizontalGap(5));
            Button edit = createTacticalButton("EDIT", COL_WELL, COL_CYAN, COL_BORDER);
            edit.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
            edit.setPadding(dp(10), 0, dp(10), 0);
            edit.setOnClickListener(v -> showMacroEditorDialog(m));
            row.addView(edit);
            row.addView(horizontalGap(5));
            Button del = createTacticalButton("DEL", COL_WELL, COL_RED, COL_BORDER);
            del.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(31)));
            del.setPadding(dp(10), 0, dp(10), 0);
            del.setOnClickListener(v -> {
                mPrefs.deleteMacro(m.id);
                renderMacrosList();
            });
            row.addView(del);
            card.addView(row);
            mMacrosListLayout.addView(card);
        }
    }

    // ==================== DIALOGS & HELPERS ====================
    private String buildVmDiagnosticCmd(int safeRamMb, int safeSmp) {
        return "echo '=== DEVICE & KERNEL ==='; uname -a; getprop ro.build.version.release; getprop ro.product.model; " +
            "echo '=== KVM CHECK ==='; ([ -c /dev/kvm ] && ls -l /dev/kvm || echo 'NO /dev/kvm (normal on Dimensity/stock Android — use PRoot or QEMU TCG)'); " +
            "echo '=== ENGINES ==='; (command -v proot-distro >/dev/null && echo 'proot-distro: INSTALLED' || echo 'proot-distro: NOT INSTALLED'); " +
            "(command -v qemu-system-aarch64 >/dev/null && qemu-system-aarch64 --version | head -n 1 || echo 'QEMU: NOT INSTALLED'); " +
            "echo '=== RECOMMENDED QEMU ==='; echo 'qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp " + safeSmp + " -m " + safeRamMb + "M -accel tcg,thread=multi,tb-size=256 -nographic'";
    }

    private void showQemuBootDialog(int safeRamMb, int safeSmp) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(4));
        EditText pathIn = new EditText(this);
        pathIn.setHint("/sdcard/Download/linux.iso");
        pathIn.setText("/sdcard/Download/");
        form.addView(pathIn);
        TextView hint = new TextView(this);
        hint.setText("Auto-tuned: " + safeSmp + " vCPUs, " + safeRamMb + " MB RAM, multi-threaded TCG.");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hint.setPadding(0, dp(8), 0, 0);
        form.addView(hint);

        new AlertDialog.Builder(this)
            .setTitle("Boot QEMU ARM64 VM")
            .setView(form)
            .setPositiveButton("Launch VM", (d, w) -> {
                String path = pathIn.getText().toString().trim();
                if (path.isEmpty()) return;
                String cmd = "(command -v qemu-system-aarch64 >/dev/null || pkg install -y qemu-utils qemu-system-aarch64-headless) && " +
                    "mkdir -p ~/vms && ([ -f ~/vms/disk.qcow2 ] || qemu-img create -f qcow2 ~/vms/disk.qcow2 8G) && " +
                    "qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp " + safeSmp + " -m " + safeRamMb +
                    "M -accel tcg,thread=multi,tb-size=256 -nographic -drive file=~/vms/disk.qcow2,if=virtio -cdrom " + TermuxAiData.shellQuote(path) + " -boot d";
                confirmAndExecute("QEMU VM Boot", cmd, true);
            })
            .setNeutralButton("Create 8G Disk", (d, w) ->
                confirmAndExecute("Create QCOW2 Disk", "(command -v qemu-img >/dev/null || pkg install -y qemu-utils) && mkdir -p ~/vms && qemu-img create -f qcow2 ~/vms/disk.qcow2 8G && ls -lh ~/vms/disk.qcow2", true))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showHttpHeaderDialog() {
        EditText in = new EditText(this);
        in.setHint("https://example.com");
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        new AlertDialog.Builder(this)
            .setTitle("HTTP Header Inspector")
            .setView(in)
            .setPositiveButton("Inspect", (d, w) -> {
                String url = in.getText().toString().trim();
                if (url.isEmpty()) return;
                if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://" + url;
                confirmAndExecute("HTTP Headers", "curl -sIL " + TermuxAiData.shellQuote(url), true);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showMacroEditorDialog(CustomMacro existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(4));
        EditText nameIn = new EditText(this);
        nameIn.setHint("Script name");
        nameIn.setText(existing != null ? existing.name : "");
        form.addView(nameIn);
        EditText descIn = new EditText(this);
        descIn.setHint("Short note (optional)");
        descIn.setText(existing != null ? existing.description : "");
        form.addView(descIn);
        EditText scriptIn = new EditText(this);
        scriptIn.setHint("Commands");
        scriptIn.setMinLines(4);
        scriptIn.setTypeface(Typeface.MONOSPACE);
        scriptIn.setText(existing != null ? existing.script : "");
        form.addView(scriptIn);

        new AlertDialog.Builder(this)
            .setTitle(existing == null ? "New Custom Script" : "Edit Script")
            .setView(form)
            .setPositiveButton("Save", (d, w) -> {
                String n = nameIn.getText().toString().trim();
                String s = scriptIn.getText().toString().trim();
                if (n.isEmpty() || s.isEmpty()) {
                    toast("Name & command required");
                    return;
                }
                mPrefs.addOrUpdateMacro(new CustomMacro(existing != null ? existing.id : null, n, descIn.getText().toString().trim(), s));
                renderMacrosList();
                toast("Saved!");
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showCommandPreviewDialog(String title, String command) {
        TextView tv = new TextView(this);
        tv.setText("└─$ " + command);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(COL_MINT);
        tv.setBackgroundColor(COL_BG);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(sv)
            .setPositiveButton("RUN NOW", (d, w) -> confirmAndExecute(title, command, true))
            .setNeutralButton("COPY", (d, w) -> copyToClipboard(command))
            .setNegativeButton("Close", null)
            .show();
    }

    private void checkForUpdatesOnGitHub() {
        toast("Checking GitHub releases...");
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL("https://api.github.com/repos/marothiaabhi/TermuxAI/releases/latest").openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                if (conn.getResponseCode() != 200) throw new IllegalStateException("HTTP " + conn.getResponseCode());
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONObject o = new JSONObject(sb.toString());
                String latestTag = o.optString("tag_name", "unknown");
                String releaseUrl = o.optString("html_url", "https://github.com/marothiaabhi/TermuxAI/releases");
                new Handler(Looper.getMainLooper()).post(() -> new AlertDialog.Builder(this)
                    .setTitle("TermuxAI Updates")
                    .setMessage("Installed: v" + BuildConfig.VERSION_NAME + "\nLatest: " + latestTag)
                    .setPositiveButton("Open Release", (d, w) -> {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl))); }
                        catch (Exception e) { copyToClipboard(releaseUrl); }
                    })
                    .setNegativeButton("Close", null)
                    .show());
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> toast("Update check failed"));
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void confirmAndExecute(String title, String command, boolean runNow) {
        if (mPrefs.shouldConfirmDanger() && TermuxAiEngine.isDangerousCommand(command)) {
            new AlertDialog.Builder(this)
                .setTitle("Safety Warning")
                .setMessage("Dangerous command detected:\n\n" + command + "\n\nRun anyway?")
                .setPositiveButton("Run", (d, w) -> executeInTermuxWithLog(title, command, runNow))
                .setNegativeButton("Cancel", null)
                .show();
        } else {
            executeInTermuxWithLog(title, command, runNow);
        }
    }

    private void executeInTermuxWithLog(String title, String command, boolean runNow) {
        if (runNow) mPrefs.recordActivity(title, command);
        TermuxActivity.executeInTerminal(this, command, runNow);
        finish();
    }

    private void openAndroidSettings(String action, String label) {
        try { startActivity(new Intent(action)); }
        catch (Exception e) { toast("Open " + label + " from phone Settings"); }
    }

    private void openAppBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            openAndroidSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, "Battery Settings");
        }
    }

    private void addCompactActionCard(LinearLayout parent, String title, String desc, String cmd, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_BORDER, 6, 1));
        card.setPadding(dp(11), dp(9), dp(11), dp(9));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(7));
        card.setLayoutParams(lp);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(COL_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        txt.addView(t);
        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(COL_MUTED);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        txt.addView(d);
        card.addView(txt);
        Button btn = createTacticalButton("▶ RUN", accent, COL_DARK_TXT, accent);
        btn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        btn.setPadding(dp(12), 0, dp(12), 0);
        btn.setOnClickListener(v -> confirmAndExecute(title, cmd, true));
        card.addView(btn);
        parent.addView(card);
    }

    private String getUsbSummaryShort() {
        try {
            UsbManager um = (UsbManager) getSystemService(Context.USB_SERVICE);
            HashMap<String, UsbDevice> devices = um != null ? um.getDeviceList() : null;
            if (devices == null || devices.isEmpty()) return "None Attached";
            UsbDevice first = devices.values().iterator().next();
            return devices.size() + " device (" + (first.getProductName() != null ? first.getProductName() : "OTG") + ")";
        } catch (Exception e) {
            return "Unavailable";
        }
    }

    private String getUsbSummaryFull() {
        try {
            UsbManager um = (UsbManager) getSystemService(Context.USB_SERVICE);
            HashMap<String, UsbDevice> devices = um != null ? um.getDeviceList() : null;
            if (devices == null || devices.isEmpty()) {
                return "No USB OTG device detected. Plug external adapter/storage and refresh.";
            }
            StringBuilder sb = new StringBuilder();
            for (UsbDevice dev : devices.values()) {
                sb.append(String.format(Locale.US, "• %s  [VID:%04X PID:%04X]\n",
                    dev.getProductName() != null ? dev.getProductName() : dev.getDeviceName(),
                    dev.getVendorId(), dev.getProductId()));
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "USB manager unavailable.";
        }
    }

    private long[] getMemoryMb() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) {
                am.getMemoryInfo(mi);
                return new long[]{mi.availMem / (1024 * 1024), mi.totalMem / (1024 * 1024)};
            }
        } catch (Exception ignored) {}
        return new long[]{0, 0};
    }

    private long[] getStorageGb() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long availMb = (sf.getAvailableBlocksLong() * sf.getBlockSizeLong()) / (1024 * 1024);
            long totalMb = (sf.getBlockCountLong() * sf.getBlockSizeLong()) / (1024 * 1024);
            return new long[]{availMb, totalMb};
        } catch (Exception ignored) {}
        return new long[]{0, 0};
    }

    private int getBatteryPercent() {
        try {
            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level >= 0 && scale > 0) return (level * 100) / scale;
            }
        } catch (Exception ignored) {}
        return -1;
    }

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("TermuxAI", text));
            toast("Copied!");
        }
    }

    private String readClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            return cs == null ? null : cs.toString();
        }
        return null;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private int parseColorSafe(String hex, int fallback) {
        try { return Color.parseColor(hex); } catch (Exception e) { return fallback; }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View horizontalGap(int dpVal) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(dpVal), 1));
        return v;
    }

    private GradientDrawable roundRect(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(strokeDp), stroke);
        return gd;
    }

    private TextView monoKicker(String text, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
        return tv;
    }

    private TextView fieldLbl(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setTextColor(COL_MUTED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        tv.setPadding(0, dp(9), 0, dp(3));
        return tv;
    }

    private EditText createStyledInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Color.parseColor("#546070"));
        et.setTextColor(COL_TEXT);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        et.setBackground(roundRect(COL_WELL, COL_BORDER, 4, 1));
        et.setPadding(dp(10), dp(9), dp(10), dp(9));
        return et;
    }

    private TextView createChip(String label, boolean active, int accent) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setTextColor(active ? COL_DARK_TXT : COL_MUTED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        tv.setBackground(roundRect(active ? accent : COL_CARD, active ? accent : COL_BORDER, 4, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(5), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private Button createTacticalButton(String text, int bg, int fg, int stroke) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setTextColor(fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.2f);
        b.setBackground(roundRect(bg, stroke, 4, 1));
        b.setStateListAnimator(null);
        return b;
    }

    private TextView emptyLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(COL_MUTED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(16), dp(24), dp(16), dp(24));
        return tv;
    }

    private static class SimpleTextWatcher implements TextWatcher {
        interface OnChange { void onChanged(String text); }
        private final OnChange listener;
        SimpleTextWatcher(OnChange l) { this.listener = l; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable s) { listener.onChanged(s == null ? "" : s.toString()); }
    }
}

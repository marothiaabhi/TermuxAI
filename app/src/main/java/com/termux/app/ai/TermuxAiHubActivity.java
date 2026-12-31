package com.termux.app.ai;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
 * Full-screen dark-terminal Termux AI Hub v2.0 (Kalidroid-Style Linux Lab Edition):
 * - Tab 0: One-Tap Auto Scripts (49+ presets)
 * - Tab 1: Lab Control Center (VM Engine for Android 16/Realme, Device Telemetry, USB OTG, Services, PRoot Distros, XFCE4, Backup)
 * - Tab 2: Universal Internet Downloader
 * - Tab 3: AI Terminal Assistant (Offline Hindi/English + Optional Gemini/OpenAI)
 * - Tab 4: A-Z Searchable Termux Command Library (109 commands)
 * - Tab 5: Custom Macros, Activity Log, Update Checker & AI Settings
 */
public class TermuxAiHubActivity extends Activity {

    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";
    public static final String EXTRA_PREFILL_PROMPT = "extra_prefill_prompt";

    public static final int TAB_PRESETS = 0;
    public static final int TAB_LAB = 1;
    public static final int TAB_DOWNLOAD = 2;
    public static final int TAB_AI = 3;
    public static final int TAB_COMMANDS = 4;
    public static final int TAB_CUSTOM = 5;

    // Color Palette — Obsidian Cyberpunk Terminal
    private static final int COL_BG = Color.parseColor("#0A0E17");
    private static final int COL_SURFACE = Color.parseColor("#111827");
    private static final int COL_CARD = Color.parseColor("#162032");
    private static final int COL_CARD_BORDER = Color.parseColor("#24344D");
    private static final int COL_CODE_BG = Color.parseColor("#070B12");
    private static final int COL_TEXT = Color.parseColor("#F1F5F9");
    private static final int COL_SUBTEXT = Color.parseColor("#94A3B8");
    private static final int COL_GREEN = Color.parseColor("#00E676");
    private static final int COL_CYAN = Color.parseColor("#00D4FF");
    private static final int COL_PURPLE = Color.parseColor("#A78BFA");
    private static final int COL_AMBER = Color.parseColor("#FFB300");
    private static final int COL_RED = Color.parseColor("#FF6B6B");

    private TermuxAiPreferences mPrefs;
    private int mCurrentTab = TAB_PRESETS;

    private FrameLayout mContentContainer;
    private TextView mHeaderTitle;
    private TextView mHeaderSubtitle;
    private TextView mModeBadge;
    private final List<LinearLayout> mNavButtons = new ArrayList<>();

    // Presets tab state
    private String mSelectedPresetCategory = TermuxAiData.CAT_ALL;
    private String mPresetQuery = "";
    private LinearLayout mPresetsListLayout;
    private LinearLayout mPresetChipsLayout;

    // Downloader tab state
    private String mSelectedDlMode = TermuxAiData.DL_MODE_AUTO;
    private EditText mDlUrlInput;
    private EditText mDlDirInput;
    private CheckBox mDlAutoInstallCheck;
    private TextView mDlPreviewText;
    private LinearLayout mDlModeChipsLayout;

    // AI Chat tab state
    private final List<ChatMessage> mChatMessages = new ArrayList<>();
    private LinearLayout mChatListLayout;
    private ScrollView mChatScrollView;
    private EditText mChatInput;

    // Commands tab state
    private String mSelectedCmdCategory = TermuxAiData.CAT_ALL;
    private String mCmdQuery = "";
    private LinearLayout mCommandsListLayout;
    private LinearLayout mCmdChipsLayout;

    // Custom tab state
    private LinearLayout mMacrosListLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPrefs = new TermuxAiPreferences(this);

        Window w = getWindow();
        w.setStatusBarColor(COL_SURFACE);
        w.setNavigationBarColor(COL_SURFACE);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        // Welcome AI message
        mChatMessages.add(new ChatMessage(
            false,
            "Namaste! Main Termux AI hoon.\nHindi, Hinglish ya English me likho ki kya karna hai — jaise \"python install karo\", koi bhi YouTube/file link paste karo, ya \"Fix Last Error\" dabao!",
            Arrays.asList(
                new AiCommandSuggestion("⚡ Full Setup", "termux-setup-storage; sleep 1; pkg update -y && pkg upgrade -y && pkg install -y curl wget git python nano unzip"),
                new AiCommandSuggestion("📥 Downloader Pack", "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl")
            ),
            false,
            hasLiveAi() ? "Live AI Ready" : "Offline AI Ready"
        ));

        setContentView(buildRootLayout());

        int initialTab = getIntent() != null ? getIntent().getIntExtra(EXTRA_INITIAL_TAB, TAB_PRESETS) : TAB_PRESETS;
        switchTab(initialTab);

        String prefill = getIntent() != null ? getIntent().getStringExtra(EXTRA_PREFILL_PROMPT) : null;
        if (prefill != null && !prefill.trim().isEmpty()) {
            switchTab(TAB_AI);
            sendAiPrompt(prefill);
        }
    }

    private boolean hasLiveAi() {
        String mode = mPrefs.getAiMode();
        if (TermuxAiPreferences.MODE_OFFLINE.equals(mode)) return false;
        return !mPrefs.getGeminiApiKey().isEmpty() || !mPrefs.getOpenAiApiKey().isEmpty();
    }

    private View buildRootLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COL_BG);
        root.setFitsSystemWindows(true);
        root.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(buildHeader());

        mContentContainer = new FrameLayout(this);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        mContentContainer.setLayoutParams(contentLp);
        root.addView(mContentContainer);

        root.addView(buildBottomNav());
        return root;
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(COL_SURFACE);
        header.setPadding(dp(14), dp(12), dp(12), dp(12));

        // Back to Terminal button
        TextView backBtn = new TextView(this);
        backBtn.setText("‹ Terminal");
        backBtn.setTextColor(COL_CYAN);
        backBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        backBtn.setTypeface(Typeface.DEFAULT_BOLD);
        backBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        backBtn.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 10, 1));
        backBtn.setOnClickListener(v -> finish());
        header.addView(backBtn);

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tLp.setMargins(dp(12), 0, dp(8), 0);
        titleWrap.setLayoutParams(tLp);

        mHeaderTitle = new TextView(this);
        mHeaderTitle.setText("⚡ Termux AI Hub");
        mHeaderTitle.setTextColor(COL_TEXT);
        mHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        mHeaderTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleWrap.addView(mHeaderTitle);

        mHeaderSubtitle = new TextView(this);
        mHeaderSubtitle.setText("1-Tap Auto Commands • Full Termux");
        mHeaderSubtitle.setTextColor(COL_SUBTEXT);
        mHeaderSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        titleWrap.addView(mHeaderSubtitle);

        header.addView(titleWrap);

        mModeBadge = new TextView(this);
        mModeBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        mModeBadge.setTypeface(Typeface.DEFAULT_BOLD);
        mModeBadge.setPadding(dp(8), dp(4), dp(8), dp(4));
        mModeBadge.setOnClickListener(v -> switchTab(TAB_CUSTOM));
        updateModeBadge();
        header.addView(mModeBadge);

        return header;
    }

    private void updateModeBadge() {
        if (mModeBadge == null) return;
        if (hasLiveAi()) {
            String label = !mPrefs.getGeminiApiKey().isEmpty() && !TermuxAiPreferences.MODE_OPENAI.equals(mPrefs.getAiMode())
                ? "GEMINI LIVE" : "LIVE AI";
            mModeBadge.setText("● " + label);
            mModeBadge.setTextColor(COL_GREEN);
            mModeBadge.setBackground(roundRect(Color.parseColor("#0D2B1E"), COL_GREEN, 12, 1));
        } else {
            mModeBadge.setText("● OFFLINE AI");
            mModeBadge.setTextColor(COL_CYAN);
            mModeBadge.setBackground(roundRect(Color.parseColor("#0D2233"), COL_CYAN, 12, 1));
        }
    }

    private View buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(COL_SURFACE);
        nav.setPadding(dp(4), dp(6), dp(4), dp(8));

        String[] icons = {"⚡", "🖥️", "📥", "🤖", "📚", "⭐"};
        String[] labels = {"Hub", "Lab", "DL", "AI", "Cmds", "More"};

        mNavButtons.clear();
        for (int i = 0; i < icons.length; i++) {
            final int tabIdx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(1), 0, dp(1), 0);
            item.setLayoutParams(lp);
            item.setPadding(dp(2), dp(6), dp(2), dp(6));

            TextView icon = new TextView(this);
            icon.setText(icons[i]);
            icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            icon.setGravity(Gravity.CENTER);
            item.addView(icon);

            TextView lbl = new TextView(this);
            lbl.setText(labels[i]);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
            lbl.setTypeface(Typeface.DEFAULT_BOLD);
            lbl.setGravity(Gravity.CENTER);
            item.addView(lbl);

            item.setOnClickListener(v -> switchTab(tabIdx));
            mNavButtons.add(item);
            nav.addView(item);
        }
        return nav;
    }

    private void switchTab(int tab) {
        mCurrentTab = tab;
        mContentContainer.removeAllViews();
        updateModeBadge();

        for (int i = 0; i < mNavButtons.size(); i++) {
            LinearLayout item = mNavButtons.get(i);
            boolean active = (i == tab);
            item.setBackground(active ? roundRect(COL_CARD, COL_GREEN, 12, 1) : null);
            TextView lbl = (TextView) item.getChildAt(1);
            lbl.setTextColor(active ? COL_GREEN : COL_SUBTEXT);
        }

        switch (tab) {
            case TAB_PRESETS:
                mHeaderTitle.setText("⚡ One-Tap Hub");
                mHeaderSubtitle.setText("49+ auto-run scripts — Tap & watch live");
                mContentContainer.addView(buildPresetsTab());
                break;
            case TAB_LAB:
                mHeaderTitle.setText("🖥️ Linux Lab & VM");
                mHeaderSubtitle.setText("Android 16 VM Engine, Distros, Services & USB");
                mContentContainer.addView(buildLabTab());
                break;
            case TAB_DOWNLOAD:
                mHeaderTitle.setText("📥 Downloader");
                mHeaderSubtitle.setText("Video, MP3, Files, Websites & Git Repos");
                mContentContainer.addView(buildDownloaderTab());
                break;
            case TAB_AI:
                mHeaderTitle.setText("🤖 AI Assistant");
                mHeaderSubtitle.setText("Hindi / Hinglish / English → Termux Commands");
                mContentContainer.addView(buildAiTab());
                break;
            case TAB_COMMANDS:
                mHeaderTitle.setText("📚 All Commands");
                mHeaderSubtitle.setText("100+ Termux & Linux commands with 1-tap run");
                mContentContainer.addView(buildCommandsTab());
                break;
            case TAB_CUSTOM:
                mHeaderTitle.setText("⭐ More & Settings");
                mHeaderSubtitle.setText("Macros, Activity Log, Updates & Live AI Key");
                mContentContainer.addView(buildCustomAndSettingsTab());
                break;
        }
    }

    // ==================== TAB 0: ONE-TAP PRESETS ====================
    private View buildPresetsTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // Search box
        EditText search = createStyledInput("Search presets... (e.g. python, youtube, fix, ssh)");
        search.setText(mPresetQuery);
        LinearLayout.LayoutParams sLp = matchWrap();
        sLp.setMargins(dp(12), dp(10), dp(12), dp(6));
        search.setLayoutParams(sLp);
        search.addTextChangedListener(new SimpleTextWatcher(s -> {
            mPresetQuery = s;
            renderPresetsList();
        }));
        wrap.addView(search);

        // Category chips
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        mPresetChipsLayout = new LinearLayout(this);
        mPresetChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        mPresetChipsLayout.setPadding(dp(12), dp(4), dp(12), dp(8));
        hsv.addView(mPresetChipsLayout);
        wrap.addView(hsv);
        renderPresetChips();

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mPresetsListLayout = new LinearLayout(this);
        mPresetsListLayout.setOrientation(LinearLayout.VERTICAL);
        mPresetsListLayout.setPadding(dp(12), dp(4), dp(12), dp(20));
        sv.addView(mPresetsListLayout);
        wrap.addView(sv);

        renderPresetsList();
        return wrap;
    }

    private void renderPresetChips() {
        if (mPresetChipsLayout == null) return;
        mPresetChipsLayout.removeAllViews();
        for (String cat : TermuxAiData.getPresetCategories()) {
            boolean active = cat.equals(mSelectedPresetCategory);
            TextView chip = createChip(cat, active, COL_GREEN);
            chip.setOnClickListener(v -> {
                mSelectedPresetCategory = cat;
                renderPresetChips();
                renderPresetsList();
            });
            mPresetChipsLayout.addView(chip);
        }
    }

    private void renderPresetsList() {
        if (mPresetsListLayout == null) return;
        mPresetsListLayout.removeAllViews();
        String q = mPresetQuery == null ? "" : mPresetQuery.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (Preset p : TermuxAiData.getPresets()) {
            if (!TermuxAiData.CAT_ALL.equals(mSelectedPresetCategory) && !p.category.equals(mSelectedPresetCategory)) {
                continue;
            }
            if (!q.isEmpty()) {
                String hay = (p.title + " " + p.subtitle + " " + p.category + " " + p.command).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            mPresetsListLayout.addView(buildPresetCard(p));
            count++;
        }
        if (count == 0) {
            mPresetsListLayout.addView(emptyLabel("Koi matching preset nahi mila. AI Chat tab me try karo!"));
        }
    }

    private View buildPresetCard(Preset p) {
        int accent;
        try {
            accent = Color.parseColor(p.accentHex);
        } catch (Exception e) {
            accent = COL_GREEN;
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 14, 1));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(10));
        card.setLayoutParams(lp);

        // Top row: Title + Badge
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(p.title);
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);

        TextView badge = new TextView(this);
        badge.setText(p.badge);
        badge.setTextColor(accent);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(7), dp(3), dp(7), dp(3));
        badge.setBackground(roundRect(Color.argb(36, Color.red(accent), Color.green(accent), Color.blue(accent)), accent, 8, 1));
        top.addView(badge);
        card.addView(top);

        // Subtitle
        TextView sub = new TextView(this);
        sub.setText(p.subtitle);
        sub.setTextColor(COL_SUBTEXT);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setPadding(0, dp(5), 0, dp(8));
        card.addView(sub);

        // Action row
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button runBtn = createActionButton("▶  RUN ALL IN TERMUX", accent, Color.parseColor("#06100A"));
        runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
        runBtn.setOnClickListener(v -> confirmAndExecute(p.title, p.command, true));
        actions.addView(runBtn);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        actions.addView(spacer);

        Button viewBtn = createActionButton("👁 View", COL_SURFACE, COL_CYAN);
        viewBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));
        viewBtn.setPadding(dp(12), 0, dp(12), 0);
        viewBtn.setOnClickListener(v -> showCommandPreviewDialog(p.title, p.command));
        actions.addView(viewBtn);

        card.addView(actions);
        return card;
    }

    // ==================== TAB 1: LINUX LAB & VM ENGINE (KALIDROID-STYLE) ====================
    private View buildLabTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(10), dp(12), dp(28));
        sv.addView(body);

        // 1) Device Readiness & Live Telemetry
        body.addView(buildDeviceTelemetryCard());

        // 2) Android 16 / Realme VM Engine Optimizer
        body.addView(buildVmEngineCard());

        // 3) Background Services Control Center
        TextView svcTitle = spacedLabel("🔌 Background Services Control Center");
        svcTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        svcTitle.setPadding(dp(2), dp(14), 0, dp(6));
        body.addView(svcTitle);
        for (LabService s : TermuxAiData.getLabServices()) {
            body.addView(buildServiceCard(s));
        }

        // 4) PRoot Linux Distro Manager (No-Root, Fast ARM64)
        TextView dTitle = spacedLabel("🐧 PRoot Linux Distros (No-Root, Fast ARM64)");
        dTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        dTitle.setPadding(dp(2), dp(12), 0, dp(6));
        body.addView(dTitle);
        for (DistroEntry d : TermuxAiData.getDistros()) {
            body.addView(buildDistroCard(d));
        }

        // 5) USB OTG Inspector
        body.addView(buildUsbInspectorCard());

        // 6) Diagnostics & Workspace Backup
        TextView diagTitle = spacedLabel("🩺 Diagnostics & Workspace Backup");
        diagTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        diagTitle.setPadding(dp(2), dp(14), 0, dp(6));
        body.addView(diagTitle);

        addQuickUtilityCard(body,
            "📊 Netstack & Listening Ports",
            "Active TCP/UDP ports, routes, aur public IP inspect karo",
            "echo '=== LISTENING PORTS ==='; (ss -tuln 2>/dev/null || netstat -tuln 2>/dev/null || cat /proc/net/tcp); echo '=== PUBLIC IP ==='; curl -s https://ifconfig.me; echo ''",
            COL_CYAN);

        LinearLayout hdrCard = new LinearLayout(this);
        hdrCard.setOrientation(LinearLayout.HORIZONTAL);
        hdrCard.setGravity(Gravity.CENTER_VERTICAL);
        hdrCard.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        hdrCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams hLp = matchWrap();
        hLp.setMargins(0, 0, 0, dp(8));
        hdrCard.setLayoutParams(hLp);
        LinearLayout hTxt = new LinearLayout(this);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ht = new TextView(this);
        ht.setText("🔎 HTTP Header Inspector");
        ht.setTextColor(COL_TEXT);
        ht.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        ht.setTypeface(Typeface.DEFAULT_BOLD);
        hTxt.addView(ht);
        TextView hd = new TextView(this);
        hd.setText("Kisi website URL ke response headers & status check karo");
        hd.setTextColor(COL_SUBTEXT);
        hd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hTxt.addView(hd);
        hdrCard.addView(hTxt);
        Button hBtn = createActionButton("Check", COL_PURPLE, Color.parseColor("#0B0615"));
        hBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        hBtn.setPadding(dp(12), 0, dp(12), 0);
        hBtn.setOnClickListener(v -> showHttpHeaderDialog());
        hdrCard.addView(hBtn);
        body.addView(hdrCard);

        addQuickUtilityCard(body,
            "💾 Backup Termux Home (.tar.gz)",
            "Saare projects aur scripts /sdcard/Download/TermuxAI me backup karo",
            "mkdir -p /sdcard/Download/TermuxAI && FILE=\"/sdcard/Download/TermuxAI/termux-backup-$(date +%Y%m%d-%H%M).tar.gz\" && tar -czf \"$FILE\" --exclude='./storage' -C ~ . && ls -lh \"$FILE\"",
            COL_GREEN);
        addQuickUtilityCard(body,
            "📦 List Saved Backups",
            "Pehle save kiye gaye Termux backups ki list dekho",
            "ls -lh /sdcard/Download/TermuxAI/termux-backup-*.tar.gz 2>/dev/null || echo 'No backups found yet.'",
            COL_AMBER);

        return sv;
    }

    private View buildDeviceTelemetryCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CYAN, 14, 1));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(10));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("📱 Device Readiness (Live)");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);

        Button refresh = createActionButton("↻ Refresh", COL_SURFACE, COL_CYAN);
        refresh.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        refresh.setPadding(dp(10), 0, dp(10), 0);
        refresh.setOnClickListener(v -> switchTab(TAB_LAB));
        top.addView(refresh);
        card.addView(top);

        String abi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "unknown";
        int cores = Runtime.getRuntime().availableProcessors();
        long[] mem = getMemoryMb();
        long[] disk = getStorageGb();
        int battery = getBatteryPercent();

        String info = String.format(Locale.US,
            "Device  : %s %s\n" +
            "Android : %s (API %d)  |  ABI: %s\n" +
            "CPU     : %d cores\n" +
            "RAM     : %d MB free / %d MB total\n" +
            "Storage : %.1f GB free / %.1f GB total\n" +
            "Battery : %d%%",
            Build.MANUFACTURER.toUpperCase(Locale.ROOT), Build.MODEL,
            Build.VERSION.RELEASE, Build.VERSION.SDK_INT, abi,
            cores,
            mem[0], mem[1],
            disk[0] / 1024.0, disk[1] / 1024.0,
            battery);

        TextView mono = new TextView(this);
        mono.setText(info);
        mono.setTypeface(Typeface.MONOSPACE);
        mono.setTextColor(COL_GREEN);
        mono.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        mono.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 8, 1));
        mono.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams mLp = matchWrap();
        mLp.setMargins(0, dp(8), 0, 0);
        mono.setLayoutParams(mLp);
        card.addView(mono);

        return card;
    }

    private View buildVmEngineCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_AMBER, 14, 1));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(6));
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText("⚙️ VM Engine & Android 16 / Realme Optimizer");
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);

        boolean isAndroid14Plus = Build.VERSION.SDK_INT >= 34;
        boolean isRealmeLike = Build.MANUFACTURER.toLowerCase(Locale.ROOT).contains("realme")
            || Build.MANUFACTURER.toLowerCase(Locale.ROOT).contains("oppo")
            || Build.MANUFACTURER.toLowerCase(Locale.ROOT).contains("oneplus");

        long[] mem = getMemoryMb();
        int cores = Runtime.getRuntime().availableProcessors();
        int safeRamMb = TermuxAiData.computeSafeQemuRamMb(mem[1]);
        int safeSmp = TermuxAiData.computeSafeQemuSmp(cores);

        StringBuilder note = new StringBuilder();
        note.append("Auto-Tuned Profile: QEMU -smp ").append(safeSmp)
            .append(" -m ").append(safeRamMb).append("M -accel tcg,thread=multi\n");
        if (isAndroid14Plus) {
            note.append("• Android ").append(Build.VERSION.RELEASE)
                .append(" detected: PRoot/VM crash (signal 9) rokne ke liye Developer Options me \"Disable child process restrictions\" ON karein!\n");
        }
        if (isRealmeLike) {
            note.append("• Realme / ColorOS detected: Battery optimization \"Allow background activity / Unrestricted\" karein aur Recents me app LOCK karein.\n");
        }
        note.append("• Dimensity / Stock Android par KVM/AVF aksar closed hota hai — fastest zero-crash experience ke liye PRoot-Distro (Native ARM64) use karein!");

        TextView desc = new TextView(this);
        desc.setText(note.toString());
        desc.setTextColor(COL_SUBTEXT);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        desc.setPadding(0, dp(5), 0, dp(10));
        card.addView(desc);

        // Row 1: Android Settings fixes
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button devBtn = createActionButton("🛠️ Developer Options", COL_AMBER, Color.parseColor("#0A0A0A"));
        devBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        devBtn.setOnClickListener(v -> openAndroidSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "Developer Options"));
        row1.addView(devBtn);

        View sp1 = new View(this);
        sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row1.addView(sp1);

        Button batBtn = createActionButton("🔋 Battery / App Info", COL_SURFACE, COL_CYAN);
        batBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        batBtn.setOnClickListener(v -> openAppBatterySettings());
        row1.addView(batBtn);
        card.addView(row1);

        // Row 2: VM Checks & Safe Mode
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(6), 0, 0);

        Button checkBtn = createActionButton("🧪 VM Diagnostic", COL_GREEN, Color.parseColor("#06100A"));
        checkBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        checkBtn.setOnClickListener(v -> confirmAndExecute("VM Diagnostic", buildVmDiagnosticCmd(safeRamMb, safeSmp), true));
        row2.addView(checkBtn);

        View sp2 = new View(this);
        sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row2.addView(sp2);

        Button safeProotBtn = createActionButton("🛡️ PRoot Safe Mode", COL_PURPLE, Color.parseColor("#0B0615"));
        safeProotBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
        safeProotBtn.setOnClickListener(v -> confirmAndExecute("PRoot Safe Mode",
            "(command -v proot-distro >/dev/null || pkg install -y proot-distro) && echo 'Using PROOT_NO_SECCOMP=1 safe mode for Android 16...' && PROOT_NO_SECCOMP=1 proot-distro login ubuntu", true));
        row2.addView(safeProotBtn);
        card.addView(row2);

        // Row 3: Wake lock + QEMU Setup + Boot ISO
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.setPadding(0, dp(6), 0, 0);

        Button wakeBtn = createActionButton("🔒 Wake Lock", COL_SURFACE, COL_TEXT);
        wakeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(35), 1f));
        wakeBtn.setOnClickListener(v -> confirmAndExecute("Wake Lock", "termux-wake-lock && echo 'Wake lock ON — CPU will stay awake!'", true));
        row3.addView(wakeBtn);

        View sp3 = new View(this);
        sp3.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row3.addView(sp3);

        Button qemuBtn = createActionButton("⚙️ Install QEMU", COL_SURFACE, COL_AMBER);
        qemuBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(35), 1f));
        qemuBtn.setOnClickListener(v -> confirmAndExecute("Install QEMU",
            "pkg update -y && pkg install -y qemu-utils qemu-system-aarch64-headless qemu-system-x86-64-headless && mkdir -p ~/vms && qemu-img --version | head -n 1", true));
        row3.addView(qemuBtn);

        View sp4 = new View(this);
        sp4.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row3.addView(sp4);

        Button isoBtn = createActionButton("💿 Boot ISO", COL_SURFACE, COL_CYAN);
        isoBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(35), 1f));
        isoBtn.setOnClickListener(v -> showQemuBootDialog(safeRamMb, safeSmp));
        row3.addView(isoBtn);
        card.addView(row3);

        return card;
    }

    private String buildVmDiagnosticCmd(int safeRamMb, int safeSmp) {
        return "echo '=== ANDROID & KERNEL ==='; uname -a; getprop ro.build.version.release; getprop ro.product.model; " +
            "echo '=== KVM CHECK ==='; ([ -c /dev/kvm ] && ls -l /dev/kvm || echo 'NO /dev/kvm (normal on stock Android — use PRoot or QEMU TCG)'); " +
            "echo '=== ENGINE STATUS ==='; (command -v proot-distro >/dev/null && echo 'proot-distro: INSTALLED' || echo 'proot-distro: NOT INSTALLED'); " +
            "(command -v qemu-system-aarch64 >/dev/null && qemu-system-aarch64 --version | head -n 1 || echo 'QEMU: NOT INSTALLED'); " +
            "echo '=== RAM & STORAGE ==='; free -h 2>/dev/null || cat /proc/meminfo | head -n 3; df -h $HOME; " +
            "echo '=== RECOMMENDED QEMU CMD ==='; " +
            "echo 'qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp " + safeSmp + " -m " + safeRamMb + "M -accel tcg,thread=multi,tb-size=256 -nographic -hda ~/vms/disk.qcow2'";
    }

    private void showQemuBootDialog(int safeRamMb, int safeSmp) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(4));

        EditText pathIn = new EditText(this);
        pathIn.setHint("/sdcard/Download/linux.iso ya ~/vms/disk.qcow2");
        pathIn.setText("/sdcard/Download/");
        form.addView(pathIn);

        TextView hint = new TextView(this);
        hint.setText("Auto-tuned for this phone: " + safeSmp + " vCPUs, " + safeRamMb + " MB RAM, multi-threaded TCG (no KVM crash!).");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hint.setPadding(0, dp(8), 0, 0);
        form.addView(hint);

        new AlertDialog.Builder(this)
            .setTitle("💿 Boot Optimized ARM64 VM (QEMU)")
            .setView(form)
            .setPositiveButton("▶ Launch VM", (d, w) -> {
                String path = pathIn.getText().toString().trim();
                if (path.isEmpty()) {
                    toast("ISO ya qcow2 path do!");
                    return;
                }
                String qPath = TermuxAiData.shellQuote(path);
                String cmd = "(command -v qemu-system-aarch64 >/dev/null || pkg install -y qemu-utils qemu-system-aarch64-headless) && " +
                    "mkdir -p ~/vms && ([ -f ~/vms/disk.qcow2 ] || qemu-img create -f qcow2 ~/vms/disk.qcow2 8G) && " +
                    "qemu-system-aarch64 -machine virt -cpu cortex-a57 -smp " + safeSmp + " -m " + safeRamMb +
                    "M -accel tcg,thread=multi,tb-size=256 -nographic -drive file=~/vms/disk.qcow2,if=virtio -cdrom " + qPath + " -boot d";
                confirmAndExecute("QEMU VM Boot", cmd, true);
            })
            .setNeutralButton("Create 8G Disk", (d, w) ->
                confirmAndExecute("Create QCOW2 Disk",
                    "(command -v qemu-img >/dev/null || pkg install -y qemu-utils) && mkdir -p ~/vms && qemu-img create -f qcow2 ~/vms/disk.qcow2 8G && ls -lh ~/vms/disk.qcow2", true))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private View buildServiceCard(LabService s) {
        int accent;
        try { accent = Color.parseColor(s.accentHex); } catch (Exception e) { accent = COL_GREEN; }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(s.name);
        t.setTextColor(COL_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(t);

        TextView port = new TextView(this);
        port.setText(s.portLabel);
        port.setTextColor(accent);
        port.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        port.setTypeface(Typeface.DEFAULT_BOLD);
        port.setPadding(dp(7), dp(2), dp(7), dp(2));
        port.setBackground(roundRect(COL_CODE_BG, accent, 8, 1));
        top.addView(port);
        card.addView(top);

        TextView d = new TextView(this);
        d.setText(s.description);
        d.setTextColor(COL_SUBTEXT);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        d.setPadding(0, dp(2), 0, dp(7));
        card.addView(d);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button startBtn = createActionButton("▶ Start", accent, Color.parseColor("#06100A"));
        startBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        startBtn.setOnClickListener(v -> confirmAndExecute("Start " + s.name, s.startCmd, true));
        row.addView(startBtn);

        View sp1 = new View(this);
        sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp1);

        Button stopBtn = createActionButton("■ Stop", COL_SURFACE, COL_RED);
        stopBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        stopBtn.setOnClickListener(v -> confirmAndExecute("Stop " + s.name, s.stopCmd, true));
        row.addView(stopBtn);

        View sp2 = new View(this);
        sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp2);

        Button statusBtn = createActionButton("● Status", COL_SURFACE, COL_CYAN);
        statusBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        statusBtn.setOnClickListener(v -> confirmAndExecute("Status " + s.name, s.statusCmd, true));
        row.addView(statusBtn);

        card.addView(row);
        return card;
    }

    private View buildDistroCard(DistroEntry d) {
        int accent;
        try { accent = Color.parseColor(d.accentHex); } catch (Exception e) { accent = COL_CYAN; }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText("🐧 " + d.name);
        t.setTextColor(COL_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(t);

        TextView sz = new TextView(this);
        sz.setText(d.sizeHint);
        sz.setTextColor(accent);
        sz.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        top.addView(sz);
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(d.description);
        desc.setTextColor(COL_SUBTEXT);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        desc.setPadding(0, dp(2), 0, dp(7));
        card.addView(desc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button inst = createActionButton("⬇ Install", accent, Color.parseColor("#06100A"));
        inst.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        inst.setOnClickListener(v -> confirmAndExecute("Install " + d.name, TermuxAiData.buildDistroInstallCmd(d.id), true));
        row.addView(inst);

        View sp1 = new View(this);
        sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp1);

        Button login = createActionButton("▶ Login", COL_GREEN, Color.parseColor("#06100A"));
        login.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        login.setOnClickListener(v -> confirmAndExecute("Login " + d.name, TermuxAiData.buildDistroLoginCmd(d.id), true));
        row.addView(login);

        View sp2 = new View(this);
        sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp2);

        Button rm = createActionButton("🗑", COL_SURFACE, COL_RED);
        rm.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(33)));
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

    private View buildUsbInspectorCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, dp(8), 0, dp(4));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText("🔌 USB OTG Device Inspector");
        t.setTextColor(COL_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(t);

        Button ref = createActionButton("↻ Scan", COL_SURFACE, COL_CYAN);
        ref.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        ref.setPadding(dp(10), 0, dp(10), 0);
        ref.setOnClickListener(v -> switchTab(TAB_LAB));
        top.addView(ref);
        card.addView(top);

        StringBuilder sb = new StringBuilder();
        try {
            UsbManager um = (UsbManager) getSystemService(Context.USB_SERVICE);
            HashMap<String, UsbDevice> devices = um != null ? um.getDeviceList() : null;
            if (devices == null || devices.isEmpty()) {
                sb.append("No USB OTG device detected. External storage / adapter plug karke Scan dabao.");
            } else {
                for (UsbDevice dev : devices.values()) {
                    sb.append(String.format(Locale.US, "• %s (VID:%04X PID:%04X)\n",
                        dev.getProductName() != null ? dev.getProductName() : dev.getDeviceName(),
                        dev.getVendorId(), dev.getProductId()));
                }
            }
        } catch (Exception e) {
            sb.append("USB status unavailable on this device.");
        }

        TextView out = new TextView(this);
        out.setText(sb.toString().trim());
        out.setTextColor(COL_SUBTEXT);
        out.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        out.setPadding(0, dp(6), 0, 0);
        card.addView(out);
        return card;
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

    private void openAndroidSettings(String action, String label) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            toast(label + " open nahi ho saka — phone Settings se manually kholo");
        }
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

    // ==================== TAB 2: UNIVERSAL DOWNLOADER ====================
    private View buildDownloaderTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(12), dp(14), dp(24));
        sv.addView(body);

        // Hero card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(roundRect(COL_CARD, COL_CYAN, 14, 1));
        hero.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView heroTitle = new TextView(this);
        heroTitle.setText("🌐 Internet se kuch bhi download karo!");
        heroTitle.setTextColor(COL_TEXT);
        heroTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        heroTitle.setTypeface(Typeface.DEFAULT_BOLD);
        hero.addView(heroTitle);

        TextView heroSub = new TextView(this);
        heroSub.setText("YouTube, Instagram, X, TikTok, direct ZIP/APK/MP4/PDF files, GitHub repos ya poori website — link paste karo aur 1 tap me Termux se download karo.");
        heroSub.setTextColor(COL_SUBTEXT);
        heroSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        heroSub.setPadding(0, dp(4), 0, dp(10));
        hero.addView(heroSub);

        // URL Input + Paste row
        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        mDlUrlInput = createStyledInput("https://... link yahan paste karo");
        mDlUrlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        mDlUrlInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mDlUrlInput.addTextChangedListener(new SimpleTextWatcher(s -> updateDlPreview()));
        urlRow.addView(mDlUrlInput);

        View sp = new View(this);
        sp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        urlRow.addView(sp);

        Button pasteBtn = createActionButton("📋 Paste", COL_SURFACE, COL_CYAN);
        pasteBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        pasteBtn.setPadding(dp(12), 0, dp(12), 0);
        pasteBtn.setOnClickListener(v -> {
            String clip = readClipboard();
            if (clip != null && !clip.trim().isEmpty()) {
                mDlUrlInput.setText(clip.trim());
                toast("Link pasted!");
            } else {
                toast("Clipboard khaali hai");
            }
        });
        urlRow.addView(pasteBtn);
        hero.addView(urlRow);

        // Mode label
        TextView modeLbl = sectionLabel("Download Mode chuno:");
        modeLbl.setPadding(0, dp(12), 0, dp(6));
        hero.addView(modeLbl);

        // Mode chips (horizontal scroll)
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        mDlModeChipsLayout = new LinearLayout(this);
        mDlModeChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(mDlModeChipsLayout);
        hero.addView(hsv);
        renderDlModeChips();

        // Save Folder
        TextView dirLbl = sectionLabel("Save Folder:");
        dirLbl.setPadding(0, dp(12), 0, dp(4));
        hero.addView(dirLbl);

        mDlDirInput = createStyledInput("/sdcard/Download/TermuxAI");
        mDlDirInput.setText(mPrefs.getDownloadDir());
        mDlDirInput.addTextChangedListener(new SimpleTextWatcher(s -> {
            mPrefs.setDownloadDir(s);
            updateDlPreview();
        }));
        hero.addView(mDlDirInput);

        // Auto-install checkbox
        mDlAutoInstallCheck = new CheckBox(this);
        mDlAutoInstallCheck.setText("Missing tool auto-install karo (yt-dlp / ffmpeg / aria2 / wget)");
        mDlAutoInstallCheck.setTextColor(COL_TEXT);
        mDlAutoInstallCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mDlAutoInstallCheck.setChecked(mPrefs.shouldAutoInstallDownloader());
        mDlAutoInstallCheck.setPadding(0, dp(8), 0, dp(4));
        mDlAutoInstallCheck.setOnCheckedChangeListener((b, checked) -> {
            mPrefs.setAutoInstallDownloader(checked);
            updateDlPreview();
        });
        hero.addView(mDlAutoInstallCheck);

        // Big Download button
        Button dlBtn = createActionButton("🚀  DOWNLOAD NOW IN TERMUX", COL_GREEN, Color.parseColor("#06100A"));
        LinearLayout.LayoutParams dlLp = matchWrap();
        dlLp.height = dp(46);
        dlLp.setMargins(0, dp(10), 0, dp(8));
        dlBtn.setLayoutParams(dlLp);
        dlBtn.setOnClickListener(v -> {
            String url = mDlUrlInput.getText().toString().trim();
            if (url.isEmpty()) {
                toast("Pehle koi URL paste karo!");
                return;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("ftp://")) {
                url = "https://" + url;
            }
            String cmd = TermuxAiData.buildDownloadCommand(
                url, mSelectedDlMode, mDlDirInput.getText().toString(), mDlAutoInstallCheck.isChecked());
            executeInTermux(cmd, true);
        });
        hero.addView(dlBtn);

        // Preview command
        mDlPreviewText = new TextView(this);
        mDlPreviewText.setTypeface(Typeface.MONOSPACE);
        mDlPreviewText.setTextColor(COL_CYAN);
        mDlPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        mDlPreviewText.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 8, 1));
        mDlPreviewText.setPadding(dp(10), dp(8), dp(10), dp(8));
        hero.addView(mDlPreviewText);
        updateDlPreview();

        body.addView(hero);

        // Quick Downloader Utilities
        TextView qLbl = sectionLabel("Quick Download Tools:");
        qLbl.setPadding(dp(2), dp(16), 0, dp(8));
        body.addView(qLbl);

        addQuickUtilityCard(body,
            "📦 Install Full Downloader Pack (1-Tap)",
            "yt-dlp + ffmpeg + aria2 + curl + wget + gallery-dl sab install karo",
            "pkg update -y && pkg install -y python ffmpeg aria2 curl wget git && pip install -U yt-dlp gallery-dl && mkdir -p " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()),
            COL_GREEN);
        addQuickUtilityCard(body,
            "🔄 Fix / Update yt-dlp",
            "YouTube ya Instagram download fail ho raha ho to latest update karo",
            "pip install -U yt-dlp gallery-dl && yt-dlp --version",
            COL_AMBER);
        addQuickUtilityCard(body,
            "📁 Show Downloaded Files",
            "Saved files list aur file sizes check karo",
            "mkdir -p " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()) + " && ls -lh " + TermuxAiData.shellQuote(mPrefs.getDownloadDir()),
            COL_CYAN);
        addQuickUtilityCard(body,
            "📂 Grant Storage Permission First",
            "/sdcard/Download me save karne ke liye storage permission enable karo",
            "termux-setup-storage",
            COL_PURPLE);

        return sv;
    }

    private void renderDlModeChips() {
        if (mDlModeChipsLayout == null) return;
        mDlModeChipsLayout.removeAllViews();
        String[][] modes = {
            {TermuxAiData.DL_MODE_AUTO, "✨ Auto Smart"},
            {TermuxAiData.DL_MODE_VIDEO_BEST, "🎬 Best MP4"},
            {TermuxAiData.DL_MODE_VIDEO_720, "📺 720p HD"},
            {TermuxAiData.DL_MODE_AUDIO_MP3, "🎵 MP3 Audio"},
            {TermuxAiData.DL_MODE_PLAYLIST, "📃 Playlist"},
            {TermuxAiData.DL_MODE_ARIA2, "⚡ aria2c 16x"},
            {TermuxAiData.DL_MODE_CURL, "📄 curl File"},
            {TermuxAiData.DL_MODE_GIT, "🐙 Git Clone"},
            {TermuxAiData.DL_MODE_WGET_SITE, "🌍 Full Site"}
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
        if (url.isEmpty()) url = "https://example.com/file-or-video";
        String dir = mDlDirInput != null ? mDlDirInput.getText().toString() : mPrefs.getDownloadDir();
        boolean auto = mDlAutoInstallCheck == null || mDlAutoInstallCheck.isChecked();
        String cmd = TermuxAiData.buildDownloadCommand(url, mSelectedDlMode, dir, auto);
        mDlPreviewText.setText("$ " + cmd);
    }

    private void addQuickUtilityCard(LinearLayout parent, String title, String desc, String cmd, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(lp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(COL_TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(t);
        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(COL_SUBTEXT);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        texts.addView(d);
        card.addView(texts);

        Button run = createActionButton("▶ Run", accent, Color.parseColor("#06100A"));
        run.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        run.setPadding(dp(12), 0, dp(12), 0);
        run.setOnClickListener(v -> confirmAndExecute(title, cmd, true));
        card.addView(run);

        parent.addView(card);
    }

    // ==================== TAB 2: AI CHAT ASSISTANT ====================
    private View buildAiTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // Quick chips bar
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(12), dp(8), dp(12), dp(6));

        TextView fixBtn = createChip("🩺 Fix Last Error", true, COL_AMBER);
        fixBtn.setOnClickListener(v -> {
            String transcript = TermuxActivity.getLastTerminalTranscript(40);
            if (transcript == null || transcript.trim().isEmpty()) {
                sendAiPrompt("Fix common Termux dpkg apt errors");
            } else {
                sendAiPrompt("Fix this Termux error:\n" + transcript);
            }
        });
        chips.addView(fixBtn);

        String[] quickPrompts = {
            "python install karo",
            "youtube mp3 download",
            "internet speed check",
            "local server 8080",
            "my ip address",
            "storage permission",
            "ssh start karo",
            "clean cache"
        };
        for (String qp : quickPrompts) {
            TextView ch = createChip(qp, false, COL_PURPLE);
            ch.setOnClickListener(v -> sendAiPrompt(qp));
            chips.addView(ch);
        }
        hsv.addView(chips);
        wrap.addView(hsv);

        // Messages scroll area
        mChatScrollView = new ScrollView(this);
        mChatScrollView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mChatListLayout = new LinearLayout(this);
        mChatListLayout.setOrientation(LinearLayout.VERTICAL);
        mChatListLayout.setPadding(dp(12), dp(6), dp(12), dp(12));
        mChatScrollView.addView(mChatListLayout);
        wrap.addView(mChatScrollView);
        renderChatMessages();

        // Bottom input bar
        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackgroundColor(COL_SURFACE);
        inputBar.setPadding(dp(10), dp(8), dp(10), dp(8));

        mChatInput = createStyledInput("Puchho... (e.g. 'python install' ya URL paste karo)");
        mChatInput.setMaxLines(3);
        mChatInput.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        inputBar.addView(mChatInput);

        View sp = new View(this);
        sp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
        inputBar.addView(sp);

        Button sendBtn = createActionButton("Send ➤", COL_GREEN, Color.parseColor("#06100A"));
        sendBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        sendBtn.setPadding(dp(14), 0, dp(14), 0);
        sendBtn.setOnClickListener(v -> {
            String txt = mChatInput.getText().toString().trim();
            if (!txt.isEmpty()) {
                mChatInput.setText("");
                sendAiPrompt(txt);
            }
        });
        inputBar.addView(sendBtn);

        wrap.addView(inputBar);
        return wrap;
    }

    private void sendAiPrompt(String prompt) {
        mChatMessages.add(new ChatMessage(true, prompt, null, false, "You"));
        ChatMessage loadingMsg = new ChatMessage(false, "Thinking...", null, true, "Termux AI");
        mChatMessages.add(loadingMsg);
        renderChatMessages();

        TermuxAiEngine.ask(mPrefs, prompt, (text, commands, sourceTag) -> {
            mChatMessages.remove(loadingMsg);
            mChatMessages.add(new ChatMessage(false, text, commands, false, sourceTag));
            renderChatMessages();
        });
    }

    private void renderChatMessages() {
        if (mChatListLayout == null) return;
        mChatListLayout.removeAllViews();
        for (ChatMessage msg : mChatMessages) {
            LinearLayout bubbleWrap = new LinearLayout(this);
            bubbleWrap.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams bwLp = matchWrap();
            bwLp.setMargins(0, 0, 0, dp(10));
            bubbleWrap.setLayoutParams(bwLp);
            bubbleWrap.setGravity(msg.isUser ? Gravity.END : Gravity.START);

            LinearLayout bubble = new LinearLayout(this);
            bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setBackground(roundRect(
                msg.isUser ? Color.parseColor("#183226") : COL_CARD,
                msg.isUser ? COL_GREEN : COL_CARD_BORDER,
                14, 1));
            bubble.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                msg.isUser ? ViewGroup.LayoutParams.WRAP_CONTENT : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
            bubble.setLayoutParams(bLp);

            if (!msg.isUser && msg.sourceTag != null) {
                TextView tag = new TextView(this);
                tag.setText("🤖 " + msg.sourceTag);
                tag.setTextColor(COL_PURPLE);
                tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                tag.setTypeface(Typeface.DEFAULT_BOLD);
                tag.setPadding(0, 0, 0, dp(4));
                bubble.addView(tag);
            }

            TextView tv = new TextView(this);
            tv.setText(msg.text);
            tv.setTextColor(msg.isLoading ? COL_SUBTEXT : COL_TEXT);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tv.setTextIsSelectable(true);
            bubble.addView(tv);

            // Command suggestion blocks with 1-tap Run!
            if (msg.commands != null && !msg.commands.isEmpty()) {
                for (AiCommandSuggestion s : msg.commands) {
                    LinearLayout cmdBox = new LinearLayout(this);
                    cmdBox.setOrientation(LinearLayout.VERTICAL);
                    cmdBox.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 10, 1));
                    cmdBox.setPadding(dp(10), dp(8), dp(10), dp(8));
                    LinearLayout.LayoutParams cLp = matchWrap();
                    cLp.setMargins(0, dp(8), 0, 0);
                    cmdBox.setLayoutParams(cLp);

                    TextView code = new TextView(this);
                    code.setText("$ " + s.command);
                    code.setTypeface(Typeface.MONOSPACE);
                    code.setTextColor(COL_GREEN);
                    code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                    code.setTextIsSelectable(true);
                    cmdBox.addView(code);

                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setPadding(0, dp(8), 0, 0);

                    Button runBtn = createActionButton("▶ Run: " + s.label, COL_GREEN, Color.parseColor("#06100A"));
                    runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
                    runBtn.setOnClickListener(v -> confirmAndExecute(s.label, s.command, true));
                    row.addView(runBtn);

                    View sp1 = new View(this);
                    sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
                    row.addView(sp1);

                    Button typeBtn = createActionButton("⌨ Type", COL_SURFACE, COL_CYAN);
                    typeBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
                    typeBtn.setPadding(dp(10), 0, dp(10), 0);
                    typeBtn.setOnClickListener(v -> executeInTermux(s.command, false));
                    row.addView(typeBtn);

                    View sp2 = new View(this);
                    sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
                    row.addView(sp2);

                    Button copyBtn = createActionButton("📋", COL_SURFACE, COL_TEXT);
                    copyBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(34)));
                    copyBtn.setOnClickListener(v -> copyToClipboard(s.command));
                    row.addView(copyBtn);

                    cmdBox.addView(row);
                    bubble.addView(cmdBox);
                }
            }

            bubbleWrap.addView(bubble);
            mChatListLayout.addView(bubbleWrap);
        }

        if (mChatScrollView != null) {
            mChatScrollView.post(() -> mChatScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    // ==================== TAB 3: A-Z COMMAND LIBRARY ====================
    private View buildCommandsTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        EditText search = createStyledInput("Search 100+ commands... (e.g. git, zip, curl, ffmpeg)");
        search.setText(mCmdQuery);
        LinearLayout.LayoutParams sLp = matchWrap();
        sLp.setMargins(dp(12), dp(10), dp(12), dp(6));
        search.setLayoutParams(sLp);
        search.addTextChangedListener(new SimpleTextWatcher(s -> {
            mCmdQuery = s;
            renderCommandsList();
        }));
        wrap.addView(search);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        mCmdChipsLayout = new LinearLayout(this);
        mCmdChipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        mCmdChipsLayout.setPadding(dp(12), dp(4), dp(12), dp(8));
        hsv.addView(mCmdChipsLayout);
        wrap.addView(hsv);
        renderCmdChips();

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mCommandsListLayout = new LinearLayout(this);
        mCommandsListLayout.setOrientation(LinearLayout.VERTICAL);
        mCommandsListLayout.setPadding(dp(12), dp(4), dp(12), dp(20));
        sv.addView(mCommandsListLayout);
        wrap.addView(sv);

        renderCommandsList();
        return wrap;
    }

    private void renderCmdChips() {
        if (mCmdChipsLayout == null) return;
        mCmdChipsLayout.removeAllViews();
        for (String cat : TermuxAiData.getCommandCategories()) {
            boolean active = cat.equals(mSelectedCmdCategory);
            TextView chip = createChip(cat, active, COL_CYAN);
            chip.setOnClickListener(v -> {
                mSelectedCmdCategory = cat;
                renderCmdChips();
                renderCommandsList();
            });
            mCmdChipsLayout.addView(chip);
        }
    }

    private void renderCommandsList() {
        if (mCommandsListLayout == null) return;
        mCommandsListLayout.removeAllViews();
        String q = mCmdQuery == null ? "" : mCmdQuery.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (CommandEntry e : TermuxAiData.getCommands()) {
            if (!TermuxAiData.CAT_ALL.equals(mSelectedCmdCategory) && !e.category.equals(mSelectedCmdCategory)) {
                continue;
            }
            if (!q.isEmpty()) {
                String hay = (e.command + " " + e.title + " " + e.description + " " + e.category).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            mCommandsListLayout.addView(buildCommandCard(e));
            count++;
        }
        if (count == 0) {
            mCommandsListLayout.addView(emptyLabel("Koi command match nahi hui."));
        }
    }

    private View buildCommandCard(CommandEntry e) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(e.title);
        title.setTextColor(COL_TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(title);

        TextView cat = new TextView(this);
        cat.setText(e.category);
        cat.setTextColor(COL_CYAN);
        cat.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        top.addView(cat);
        card.addView(top);

        TextView desc = new TextView(this);
        desc.setText(e.description);
        desc.setTextColor(COL_SUBTEXT);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        desc.setPadding(0, dp(2), 0, dp(6));
        card.addView(desc);

        TextView code = new TextView(this);
        code.setText("$ " + e.command);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextColor(COL_GREEN);
        code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        code.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 8, 1));
        code.setPadding(dp(9), dp(6), dp(9), dp(6));
        code.setTextIsSelectable(true);
        card.addView(code);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);

        Button runBtn = createActionButton(e.needsInput ? "⌨ Fill & Run" : "▶ Run Now",
            e.needsInput ? COL_CYAN : COL_GREEN, Color.parseColor("#06100A"));
        runBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(33), 1f));
        runBtn.setOnClickListener(v -> {
            if (e.needsInput) {
                executeInTermux(e.command, false);
            } else {
                confirmAndExecute(e.title, e.command, true);
            }
        });
        row.addView(runBtn);

        View sp1 = new View(this);
        sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp1);

        Button typeBtn = createActionButton("⌨ Type", COL_SURFACE, COL_TEXT);
        typeBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(33)));
        typeBtn.setPadding(dp(10), 0, dp(10), 0);
        typeBtn.setOnClickListener(v -> executeInTermux(e.command, false));
        row.addView(typeBtn);

        View sp2 = new View(this);
        sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        row.addView(sp2);

        Button copyBtn = createActionButton("📋", COL_SURFACE, COL_TEXT);
        copyBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(33)));
        copyBtn.setOnClickListener(v -> copyToClipboard(e.command));
        row.addView(copyBtn);

        card.addView(row);
        return card;
    }

    // ==================== TAB 4: CUSTOM MACROS & AI SETTINGS ====================
    private View buildCustomAndSettingsTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(12), dp(14), dp(28));
        sv.addView(body);

        // --- Custom Macros section ---
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView mTitle = sectionLabel("⭐ Mere Custom 1-Tap Scripts");
        mTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerRow.addView(mTitle);

        Button addBtn = createActionButton("+ New Script", COL_GREEN, Color.parseColor("#06100A"));
        addBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        addBtn.setPadding(dp(12), 0, dp(12), 0);
        addBtn.setOnClickListener(v -> showMacroEditorDialog(null));
        headerRow.addView(addBtn);
        body.addView(headerRow);

        mMacrosListLayout = new LinearLayout(this);
        mMacrosListLayout.setOrientation(LinearLayout.VERTICAL);
        mMacrosListLayout.setPadding(0, dp(8), 0, dp(16));
        body.addView(mMacrosListLayout);
        renderMacrosList();

        // --- AI Settings card ---
        LinearLayout sCard = new LinearLayout(this);
        sCard.setOrientation(LinearLayout.VERTICAL);
        sCard.setBackground(roundRect(COL_CARD, COL_PURPLE, 14, 1));
        sCard.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView stTitle = new TextView(this);
        stTitle.setText("🤖 Live AI Settings (Optional)");
        stTitle.setTextColor(COL_TEXT);
        stTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        stTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sCard.addView(stTitle);

        TextView stDesc = new TextView(this);
        stDesc.setText("Offline AI bina key ke hamesha kaam karta hai. Agar complex prompts ya error fixing ke liye Live AI chahiye to apni free Gemini API key yahan save karo (sirf phone me local save hoti hai).");
        stDesc.setTextColor(COL_SUBTEXT);
        stDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        stDesc.setPadding(0, dp(4), 0, dp(10));
        sCard.addView(stDesc);

        sCard.addView(sectionLabel("Gemini API Key:"));
        EditText geminiKeyInput = createStyledInput("AIza...");
        geminiKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        geminiKeyInput.setText(mPrefs.getGeminiApiKey());
        sCard.addView(geminiKeyInput);

        sCard.addView(spacedLabel("Gemini Model:"));
        EditText geminiModelInput = createStyledInput(TermuxAiPreferences.DEFAULT_GEMINI_MODEL);
        geminiModelInput.setText(mPrefs.getGeminiModel());
        sCard.addView(geminiModelInput);

        sCard.addView(spacedLabel("OpenAI-Compatible Base URL (optional):"));
        EditText oaiUrlInput = createStyledInput(TermuxAiPreferences.DEFAULT_OPENAI_URL);
        oaiUrlInput.setText(mPrefs.getOpenAiBaseUrl());
        sCard.addView(oaiUrlInput);

        sCard.addView(spacedLabel("OpenAI-Compatible API Key (optional):"));
        EditText oaiKeyInput = createStyledInput("sk-...");
        oaiKeyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        oaiKeyInput.setText(mPrefs.getOpenAiApiKey());
        sCard.addView(oaiKeyInput);

        sCard.addView(spacedLabel("OpenAI-Compatible Model:"));
        EditText oaiModelInput = createStyledInput(TermuxAiPreferences.DEFAULT_OPENAI_MODEL);
        oaiModelInput.setText(mPrefs.getOpenAiModel());
        sCard.addView(oaiModelInput);

        CheckBox showBarCheck = new CheckBox(this);
        showBarCheck.setText("Terminal ke upar quick AI Bar dikhao");
        showBarCheck.setTextColor(COL_TEXT);
        showBarCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        showBarCheck.setChecked(mPrefs.shouldShowAiBar());
        showBarCheck.setPadding(0, dp(10), 0, 0);
        sCard.addView(showBarCheck);

        CheckBox confirmDangerCheck = new CheckBox(this);
        confirmDangerCheck.setText("Dangerous commands (rm -rf / etc.) par confirm dialog dikhao");
        confirmDangerCheck.setTextColor(COL_TEXT);
        confirmDangerCheck.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        confirmDangerCheck.setChecked(mPrefs.shouldConfirmDanger());
        sCard.addView(confirmDangerCheck);

        Button saveBtn = createActionButton("💾  Save Settings", COL_PURPLE, Color.parseColor("#0B0615"));
        LinearLayout.LayoutParams saveLp = matchWrap();
        saveLp.height = dp(42);
        saveLp.setMargins(0, dp(12), 0, 0);
        saveBtn.setLayoutParams(saveLp);
        saveBtn.setOnClickListener(v -> {
            mPrefs.setGeminiApiKey(geminiKeyInput.getText().toString());
            mPrefs.setGeminiModel(geminiModelInput.getText().toString());
            mPrefs.setOpenAiBaseUrl(oaiUrlInput.getText().toString());
            mPrefs.setOpenAiApiKey(oaiKeyInput.getText().toString());
            mPrefs.setOpenAiModel(oaiModelInput.getText().toString());
            mPrefs.setShowAiBar(showBarCheck.isChecked());
            mPrefs.setConfirmDanger(confirmDangerCheck.isChecked());
            mPrefs.setAiMode(TermuxAiPreferences.MODE_AUTO);
            updateModeBadge();
            toast("Settings saved!");
        });
        sCard.addView(saveBtn);

        body.addView(sCard);

        // --- App Update Checker card (Kalidroid-style) ---
        LinearLayout updCard = new LinearLayout(this);
        updCard.setOrientation(LinearLayout.HORIZONTAL);
        updCard.setGravity(Gravity.CENTER_VERTICAL);
        updCard.setBackground(roundRect(COL_CARD, COL_CYAN, 14, 1));
        updCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams uLp = matchWrap();
        uLp.setMargins(0, dp(14), 0, 0);
        updCard.setLayoutParams(uLp);

        LinearLayout uTxt = new LinearLayout(this);
        uTxt.setOrientation(LinearLayout.VERTICAL);
        uTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ut = new TextView(this);
        ut.setText("🔄 Termux AI Updates");
        ut.setTextColor(COL_TEXT);
        ut.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        ut.setTypeface(Typeface.DEFAULT_BOLD);
        uTxt.addView(ut);
        TextView ud = new TextView(this);
        ud.setText("Installed: v" + BuildConfig.VERSION_NAME + " (code " + BuildConfig.VERSION_CODE + ")");
        ud.setTextColor(COL_SUBTEXT);
        ud.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        uTxt.addView(ud);
        updCard.addView(uTxt);

        Button chkUpd = createActionButton("Check", COL_CYAN, Color.parseColor("#041016"));
        chkUpd.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        chkUpd.setPadding(dp(14), 0, dp(14), 0);
        chkUpd.setOnClickListener(v -> checkForUpdatesOnGitHub());
        updCard.addView(chkUpd);
        body.addView(updCard);

        // --- Activity Log section ---
        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        logHeader.setPadding(0, dp(16), 0, dp(6));

        TextView logTitle = sectionLabel("📜 Activity Log (Recent Commands)");
        logTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        logTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        logHeader.addView(logTitle);

        Button clearLogBtn = createActionButton("Clear", COL_SURFACE, COL_RED);
        clearLogBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        clearLogBtn.setPadding(dp(10), 0, dp(10), 0);
        clearLogBtn.setOnClickListener(v -> {
            mPrefs.clearActivityLog();
            switchTab(TAB_CUSTOM);
            toast("Activity Log cleared!");
        });
        logHeader.addView(clearLogBtn);
        body.addView(logHeader);

        List<ActivityLogEntry> logs = mPrefs.getActivityLog();
        if (logs.isEmpty()) {
            body.addView(emptyLabel("Abhi tak koi command Hub se run nahi hui."));
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm", Locale.US);
            int limit = Math.min(logs.size(), 20);
            for (int i = 0; i < limit; i++) {
                ActivityLogEntry entry = logs.get(i);
                LinearLayout lCard = new LinearLayout(this);
                lCard.setOrientation(LinearLayout.VERTICAL);
                lCard.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 10, 1));
                lCard.setPadding(dp(10), dp(8), dp(10), dp(8));
                LinearLayout.LayoutParams lLp = matchWrap();
                lLp.setMargins(0, 0, 0, dp(6));
                lCard.setLayoutParams(lLp);

                TextView lt = new TextView(this);
                lt.setText(entry.title + "  •  " + fmt.format(new Date(entry.timestampMs)));
                lt.setTextColor(COL_TEXT);
                lt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                lt.setTypeface(Typeface.DEFAULT_BOLD);
                lCard.addView(lt);

                TextView lc = new TextView(this);
                lc.setText("$ " + entry.command);
                lc.setTypeface(Typeface.MONOSPACE);
                lc.setTextColor(COL_GREEN);
                lc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                lc.setMaxLines(2);
                lCard.addView(lc);

                LinearLayout lRow = new LinearLayout(this);
                lRow.setOrientation(LinearLayout.HORIZONTAL);
                lRow.setPadding(0, dp(6), 0, 0);

                Button reRun = createActionButton("↻ Re-Run", COL_GREEN, Color.parseColor("#06100A"));
                reRun.setLayoutParams(new LinearLayout.LayoutParams(0, dp(30), 1f));
                reRun.setOnClickListener(v -> confirmAndExecute(entry.title, entry.command, true));
                lRow.addView(reRun);

                View sp = new View(this);
                sp.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
                lRow.addView(sp);

                Button cp = createActionButton("📋 Copy", COL_SURFACE, COL_TEXT);
                cp.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
                cp.setPadding(dp(10), 0, dp(10), 0);
                cp.setOnClickListener(v -> copyToClipboard(entry.command));
                lRow.addView(cp);

                lCard.addView(lRow);
                body.addView(lCard);
            }
        }

        return sv;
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
                int code = conn.getResponseCode();
                if (code != 200) throw new IllegalStateException("HTTP " + code);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONObject o = new JSONObject(sb.toString());
                String latestTag = o.optString("tag_name", "unknown");
                String releaseUrl = o.optString("html_url", "https://github.com/marothiaabhi/TermuxAI/releases");
                new Handler(Looper.getMainLooper()).post(() -> new AlertDialog.Builder(this)
                    .setTitle("Termux AI Updates")
                    .setMessage("Installed: v" + BuildConfig.VERSION_NAME + "\nLatest on GitHub: " + latestTag)
                    .setPositiveButton("Open Releases", (d, w) -> {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)));
                        } catch (Exception e) {
                            copyToClipboard(releaseUrl);
                        }
                    })
                    .setNegativeButton("Close", null)
                    .show());
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() ->
                    toast("Update check failed: " + (e.getMessage() != null ? e.getMessage() : "No internet")));
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void renderMacrosList() {
        if (mMacrosListLayout == null) return;
        mMacrosListLayout.removeAllViews();
        List<CustomMacro> list = mPrefs.getCustomMacros();
        if (list.isEmpty()) {
            mMacrosListLayout.addView(emptyLabel("Abhi koi custom script nahi hai. '+ New Script' dabao!"));
            return;
        }
        for (CustomMacro m : list) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(roundRect(COL_CARD, COL_CARD_BORDER, 12, 1));
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = matchWrap();
            lp.setMargins(0, 0, 0, dp(8));
            card.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText("⚡ " + m.name);
            t.setTextColor(COL_TEXT);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(t);

            if (m.description != null && !m.description.isEmpty()) {
                TextView d = new TextView(this);
                d.setText(m.description);
                d.setTextColor(COL_SUBTEXT);
                d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                d.setPadding(0, dp(2), 0, dp(6));
                card.addView(d);
            }

            TextView code = new TextView(this);
            code.setText(m.script);
            code.setTypeface(Typeface.MONOSPACE);
            code.setTextColor(COL_GREEN);
            code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            code.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 8, 1));
            code.setPadding(dp(8), dp(6), dp(8), dp(6));
            card.addView(code);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(8), 0, 0);

            Button run = createActionButton("▶ Run", COL_GREEN, Color.parseColor("#06100A"));
            run.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
            run.setOnClickListener(v -> confirmAndExecute(m.name, m.script, true));
            row.addView(run);

            View sp1 = new View(this);
            sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
            row.addView(sp1);

            Button edit = createActionButton("Edit", COL_SURFACE, COL_CYAN);
            edit.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
            edit.setPadding(dp(12), 0, dp(12), 0);
            edit.setOnClickListener(v -> showMacroEditorDialog(m));
            row.addView(edit);

            View sp2 = new View(this);
            sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
            row.addView(sp2);

            Button del = createActionButton("🗑", COL_SURFACE, COL_RED);
            del.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(34)));
            del.setOnClickListener(v -> {
                mPrefs.deleteMacro(m.id);
                renderMacrosList();
                toast("Deleted");
            });
            row.addView(del);

            card.addView(row);
            mMacrosListLayout.addView(card);
        }
    }

    private void showMacroEditorDialog(CustomMacro existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(4));

        EditText nameIn = new EditText(this);
        nameIn.setHint("Script name (e.g. My Server)");
        nameIn.setText(existing != null ? existing.name : "");
        form.addView(nameIn);

        EditText descIn = new EditText(this);
        descIn.setHint("Short note (optional)");
        descIn.setText(existing != null ? existing.description : "");
        form.addView(descIn);

        EditText scriptIn = new EditText(this);
        scriptIn.setHint("Commands (multi-line supported)\ne.g. pkg update -y && echo done");
        scriptIn.setMinLines(4);
        scriptIn.setTypeface(Typeface.MONOSPACE);
        scriptIn.setText(existing != null ? existing.script : "");
        form.addView(scriptIn);

        new AlertDialog.Builder(this)
            .setTitle(existing == null ? "New 1-Tap Script" : "Edit Script")
            .setView(form)
            .setPositiveButton("Save", (d, w) -> {
                String n = nameIn.getText().toString().trim();
                String s = scriptIn.getText().toString().trim();
                if (n.isEmpty() || s.isEmpty()) {
                    toast("Name aur command dono zaroori hain");
                    return;
                }
                CustomMacro m = new CustomMacro(
                    existing != null ? existing.id : null,
                    n,
                    descIn.getText().toString().trim(),
                    s
                );
                mPrefs.addOrUpdateMacro(m);
                renderMacrosList();
                toast("Script saved!");
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    // ==================== DIALOGS & EXECUTION ====================
    private void showCommandPreviewDialog(String title, String command) {
        TextView tv = new TextView(this);
        tv.setText("$ " + command);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(Color.parseColor("#00E676"));
        tv.setBackgroundColor(Color.parseColor("#0A0E17"));
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextIsSelectable(true);

        ScrollView sv = new ScrollView(this);
        sv.addView(tv);

        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(sv)
            .setPositiveButton("▶ Run Now", (d, w) -> confirmAndExecute(title, command, true))
            .setNeutralButton("📋 Copy", (d, w) -> copyToClipboard(command))
            .setNegativeButton("Close", null)
            .show();
    }

    private void confirmAndExecute(String title, String command, boolean runNow) {
        if (mPrefs.shouldConfirmDanger() && TermuxAiEngine.isDangerousCommand(command)) {
            new AlertDialog.Builder(this)
                .setTitle("⚠ Safety Warning")
                .setMessage("Yeh command files delete ya disk modify kar sakti hai:\n\n" + command + "\n\nKya aap sach me run karna chahte ho?")
                .setPositiveButton("Haan, Run Karo", (d, w) -> executeInTermuxWithLog(title, command, runNow))
                .setNegativeButton("Cancel", null)
                .show();
        } else {
            executeInTermuxWithLog(title, command, runNow);
        }
    }

    private void executeInTermuxWithLog(String title, String command, boolean runNow) {
        if (runNow) {
            mPrefs.recordActivity(title, command);
        }
        TermuxActivity.executeInTerminal(this, command, runNow);
        finish();
    }

    private void executeInTermux(String command, boolean runNow) {
        executeInTermuxWithLog("Terminal Action", command, runNow);
    }

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Termux AI Command", text));
            toast("Command copied!");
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

    // ==================== UI HELPERS ====================
    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable roundRect(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(strokeDp), stroke);
        return gd;
    }

    private EditText createStyledInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Color.parseColor("#64748B"));
        et.setTextColor(COL_TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        et.setBackground(roundRect(COL_CODE_BG, COL_CARD_BORDER, 10, 1));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        return et;
    }

    private TextView createChip(String label, boolean active, int accent) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(active ? Color.parseColor("#06100A") : COL_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        tv.setBackground(roundRect(active ? accent : COL_CARD, active ? accent : COL_CARD_BORDER, 16, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private Button createActionButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundRect(bg, bg == COL_SURFACE ? COL_CARD_BORDER : bg, 10, 1));
        b.setStateListAnimator(null);
        return b;
    }

    private TextView sectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COL_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private TextView spacedLabel(String text) {
        TextView tv = sectionLabel(text);
        tv.setPadding(0, dp(10), 0, dp(4));
        return tv;
    }

    private TextView emptyLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COL_SUBTEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(16), dp(32), dp(16), dp(32));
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

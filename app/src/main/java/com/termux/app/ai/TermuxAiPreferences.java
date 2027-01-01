package com.termux.app.ai;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local SharedPreferences storage for Abimux AI settings and custom one-tap macros.
 */
public final class TermuxAiPreferences {

    private static final String PREFS_NAME = "termux_ai_prefs";
    private static final String KEY_AI_MODE = "ai_mode"; // auto, offline, gemini, groq, openrouter, ollama, openai
    private static final String KEY_GEMINI_KEY = "gemini_api_key";
    private static final String KEY_GEMINI_MODEL = "gemini_model";
    private static final String KEY_OPENAI_URL = "openai_base_url";
    private static final String KEY_OPENAI_KEY = "openai_api_key";
    private static final String KEY_OPENAI_MODEL = "openai_model";
    private static final String KEY_DOWNLOAD_DIR = "download_dir";
    private static final String KEY_SHOW_AI_BAR = "show_ai_bar";
    private static final String KEY_CONFIRM_DANGER = "confirm_danger";
    private static final String KEY_AUTO_INSTALL_DL = "auto_install_dl";
    private static final String KEY_OPEN_HUD_ON_START = "open_hud_on_start";
    private static final String KEY_VOICE_LANG = "voice_lang";
    private static final String KEY_VOICE_TTS = "voice_tts_enabled";
    private static final String KEY_VOICE_AUTO_RUN = "voice_auto_run";
    private static final String KEY_CUSTOM_MACROS = "custom_macros_json";
    private static final String KEY_ACTIVITY_LOG = "activity_log_json";
    private static final int MAX_ACTIVITY_LOG = 50;

    public static final String MODE_AUTO = "auto";
    public static final String MODE_OFFLINE = "offline";
    public static final String MODE_GEMINI = "gemini";
    public static final String MODE_GROQ = "groq";
    public static final String MODE_OPENROUTER = "openrouter";
    public static final String MODE_OLLAMA = "ollama";
    public static final String MODE_OPENAI = "openai";

    public static final String DEFAULT_DOWNLOAD_DIR = "/sdcard/Download/AbimuxAI";
    public static final String DEFAULT_GEMINI_MODEL = "gemini-2.5-flash";
    public static final String DEFAULT_OPENAI_URL = "https://api.openai.com/v1";
    public static final String DEFAULT_OPENAI_MODEL = "gpt-4o-mini";

    public static final String GROQ_BASE_URL = "https://api.groq.com/openai/v1";
    public static final String GROQ_DEFAULT_MODEL = "llama-3.3-70b-versatile";
    public static final String OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1";
    public static final String OPENROUTER_DEFAULT_MODEL = "meta-llama/llama-3.3-70b-instruct:free";
    public static final String OLLAMA_BASE_URL = "http://127.0.0.1:11434/v1";
    public static final String OLLAMA_DEFAULT_MODEL = "qwen2.5-coder:3b";

    public static final String VOICE_LANG_HI = "hi-IN";
    public static final String VOICE_LANG_EN = "en-IN";

    private final SharedPreferences mPrefs;

    public TermuxAiPreferences(Context context) {
        mPrefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getAiMode() {
        return mPrefs.getString(KEY_AI_MODE, MODE_AUTO);
    }

    public void setAiMode(String mode) {
        mPrefs.edit().putString(KEY_AI_MODE, mode).apply();
    }

    public String getGeminiApiKey() {
        return mPrefs.getString(KEY_GEMINI_KEY, "").trim();
    }

    public void setGeminiApiKey(String key) {
        mPrefs.edit().putString(KEY_GEMINI_KEY, key == null ? "" : key.trim()).apply();
    }

    public String getGeminiModel() {
        String v = mPrefs.getString(KEY_GEMINI_MODEL, DEFAULT_GEMINI_MODEL).trim();
        return v.isEmpty() ? DEFAULT_GEMINI_MODEL : v;
    }

    public void setGeminiModel(String model) {
        mPrefs.edit().putString(KEY_GEMINI_MODEL, model == null ? DEFAULT_GEMINI_MODEL : model.trim()).apply();
    }

    public String getOpenAiBaseUrl() {
        String v = mPrefs.getString(KEY_OPENAI_URL, DEFAULT_OPENAI_URL).trim();
        return v.isEmpty() ? DEFAULT_OPENAI_URL : v;
    }

    public void setOpenAiBaseUrl(String url) {
        mPrefs.edit().putString(KEY_OPENAI_URL, url == null ? DEFAULT_OPENAI_URL : url.trim()).apply();
    }

    public String getOpenAiApiKey() {
        return mPrefs.getString(KEY_OPENAI_KEY, "").trim();
    }

    public void setOpenAiApiKey(String key) {
        mPrefs.edit().putString(KEY_OPENAI_KEY, key == null ? "" : key.trim()).apply();
    }

    public String getOpenAiModel() {
        String v = mPrefs.getString(KEY_OPENAI_MODEL, DEFAULT_OPENAI_MODEL).trim();
        return v.isEmpty() ? DEFAULT_OPENAI_MODEL : v;
    }

    public void setOpenAiModel(String model) {
        mPrefs.edit().putString(KEY_OPENAI_MODEL, model == null ? DEFAULT_OPENAI_MODEL : model.trim()).apply();
    }

    public String getDownloadDir() {
        String v = mPrefs.getString(KEY_DOWNLOAD_DIR, DEFAULT_DOWNLOAD_DIR).trim();
        return v.isEmpty() ? DEFAULT_DOWNLOAD_DIR : v;
    }

    public void setDownloadDir(String dir) {
        mPrefs.edit().putString(KEY_DOWNLOAD_DIR, dir == null ? DEFAULT_DOWNLOAD_DIR : dir.trim()).apply();
    }

    public boolean shouldShowAiBar() {
        return mPrefs.getBoolean(KEY_SHOW_AI_BAR, true);
    }

    public void setShowAiBar(boolean show) {
        mPrefs.edit().putBoolean(KEY_SHOW_AI_BAR, show).apply();
    }

    public boolean shouldConfirmDanger() {
        return mPrefs.getBoolean(KEY_CONFIRM_DANGER, true);
    }

    public void setConfirmDanger(boolean confirm) {
        mPrefs.edit().putBoolean(KEY_CONFIRM_DANGER, confirm).apply();
    }

    public boolean shouldAutoInstallDownloader() {
        return mPrefs.getBoolean(KEY_AUTO_INSTALL_DL, true);
    }

    public void setAutoInstallDownloader(boolean auto) {
        mPrefs.edit().putBoolean(KEY_AUTO_INSTALL_DL, auto).apply();
    }

    public boolean shouldOpenHudOnStart() {
        return mPrefs.getBoolean(KEY_OPEN_HUD_ON_START, true);
    }

    public void setOpenHudOnStart(boolean open) {
        mPrefs.edit().putBoolean(KEY_OPEN_HUD_ON_START, open).apply();
    }

    public String getVoiceLang() {
        String v = mPrefs.getString(KEY_VOICE_LANG, VOICE_LANG_HI).trim();
        return v.isEmpty() ? VOICE_LANG_HI : v;
    }

    public void setVoiceLang(String lang) {
        mPrefs.edit().putString(KEY_VOICE_LANG, lang == null || lang.trim().isEmpty() ? VOICE_LANG_HI : lang.trim()).apply();
    }

    public boolean isVoiceTtsEnabled() {
        return mPrefs.getBoolean(KEY_VOICE_TTS, true);
    }

    public void setVoiceTtsEnabled(boolean enabled) {
        mPrefs.edit().putBoolean(KEY_VOICE_TTS, enabled).apply();
    }

    public boolean isVoiceAutoRunEnabled() {
        return mPrefs.getBoolean(KEY_VOICE_AUTO_RUN, false);
    }

    public void setVoiceAutoRunEnabled(boolean enabled) {
        mPrefs.edit().putBoolean(KEY_VOICE_AUTO_RUN, enabled).apply();
    }

    public List<TermuxAiModels.CustomMacro> getCustomMacros() {
        List<TermuxAiModels.CustomMacro> list = new ArrayList<>();
        String json = mPrefs.getString(KEY_CUSTOM_MACROS, null);
        if (json == null || json.trim().isEmpty()) {
            // Seed helpful starter custom macros
            list.add(new TermuxAiModels.CustomMacro(
                "starter_hello",
                "My Quick Update + Clean",
                "Ek tap me update, upgrade aur unused cache clean karo",
                "pkg update -y && pkg upgrade -y && apt autoremove -y && apt clean && echo 'Done! Termux is fresh.'"
            ));
            list.add(new TermuxAiModels.CustomMacro(
                "starter_workspace",
                "Create Coding Workspace",
                "Projects, scripts aur downloads folders bana kar status dikhao",
                "mkdir -p ~/projects ~/scripts ~/downloads /sdcard/Download/AbimuxAI && ls -la ~"
            ));
            return list;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new TermuxAiModels.CustomMacro(
                    o.optString("id", UUID.randomUUID().toString()),
                    o.optString("name", "Custom Script"),
                    o.optString("description", ""),
                    o.optString("script", "")
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void saveCustomMacros(List<TermuxAiModels.CustomMacro> macros) {
        try {
            JSONArray arr = new JSONArray();
            for (TermuxAiModels.CustomMacro m : macros) {
                JSONObject o = new JSONObject();
                o.put("id", m.id != null ? m.id : UUID.randomUUID().toString());
                o.put("name", m.name != null ? m.name : "Custom Script");
                o.put("description", m.description != null ? m.description : "");
                o.put("script", m.script != null ? m.script : "");
                arr.put(o);
            }
            mPrefs.edit().putString(KEY_CUSTOM_MACROS, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void addOrUpdateMacro(TermuxAiModels.CustomMacro macro) {
        List<TermuxAiModels.CustomMacro> list = getCustomMacros();
        if (macro.id == null || macro.id.isEmpty()) {
            macro.id = UUID.randomUUID().toString();
        }
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (macro.id.equals(list.get(i).id)) {
                list.set(i, macro);
                found = true;
                break;
            }
        }
        if (!found) {
            list.add(0, macro);
        }
        saveCustomMacros(list);
    }

    public void deleteMacro(String id) {
        List<TermuxAiModels.CustomMacro> list = getCustomMacros();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (id.equals(list.get(i).id)) {
                list.remove(i);
            }
        }
        saveCustomMacros(list);
    }

    public List<TermuxAiModels.ActivityLogEntry> getActivityLog() {
        List<TermuxAiModels.ActivityLogEntry> list = new ArrayList<>();
        String json = mPrefs.getString(KEY_ACTIVITY_LOG, null);
        if (json == null || json.trim().isEmpty()) return list;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new TermuxAiModels.ActivityLogEntry(
                    o.optLong("ts", System.currentTimeMillis()),
                    o.optString("title", "Command"),
                    o.optString("cmd", "")
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void recordActivity(String title, String command) {
        if (command == null || command.trim().isEmpty()) return;
        List<TermuxAiModels.ActivityLogEntry> list = getActivityLog();
        list.add(0, new TermuxAiModels.ActivityLogEntry(
            System.currentTimeMillis(),
            (title == null || title.trim().isEmpty()) ? "Run Command" : title.trim(),
            command.trim()
        ));
        while (list.size() > MAX_ACTIVITY_LOG) {
            list.remove(list.size() - 1);
        }
        try {
            JSONArray arr = new JSONArray();
            for (TermuxAiModels.ActivityLogEntry e : list) {
                JSONObject o = new JSONObject();
                o.put("ts", e.timestampMs);
                o.put("title", e.title);
                o.put("cmd", e.command);
                arr.put(o);
            }
            mPrefs.edit().putString(KEY_ACTIVITY_LOG, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void clearActivityLog() {
        mPrefs.edit().remove(KEY_ACTIVITY_LOG).apply();
    }
}

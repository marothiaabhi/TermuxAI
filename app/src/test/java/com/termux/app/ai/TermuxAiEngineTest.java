package com.termux.app.ai;

import com.termux.app.ai.TermuxAiModels.AiCommandSuggestion;
import com.termux.app.ai.TermuxAiModels.CommandEntry;
import com.termux.app.ai.TermuxAiModels.Preset;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Comprehensive verification tests for Abimux AI Hub logic,
 * presets, command library, downloader escaping, and bilingual AI engine.
 */
public class TermuxAiEngineTest {

    @Test
    public void testPresetsIntegrity() {
        List<Preset> presets = TermuxAiData.getPresets();
        assertTrue("Expected at least 35 presets", presets.size() >= 35);

        Set<String> ids = new HashSet<>();
        List<String> validCats = TermuxAiData.getPresetCategories();

        for (Preset p : presets) {
            assertNotNull(p.id);
            assertFalse("Empty id", p.id.trim().isEmpty());
            assertTrue("Duplicate preset id: " + p.id, ids.add(p.id));
            assertNotNull(p.title);
            assertFalse("Empty title for " + p.id, p.title.trim().isEmpty());
            assertNotNull(p.subtitle);
            assertFalse("Empty subtitle for " + p.id, p.subtitle.trim().isEmpty());
            assertNotNull(p.command);
            assertFalse("Empty command for " + p.id, p.command.trim().isEmpty());
            assertTrue("Unknown category: " + p.category, validCats.contains(p.category));
            assertNotNull(p.accentHex);
            assertTrue("Invalid hex color: " + p.accentHex, p.accentHex.matches("^#[0-9A-Fa-f]{6}$"));
        }
    }

    @Test
    public void testCommandLibraryIntegrity() {
        List<CommandEntry> cmds = TermuxAiData.getCommands();
        assertTrue("Expected at least 95 commands", cmds.size() >= 95);

        List<String> validCats = TermuxAiData.getCommandCategories();
        for (CommandEntry c : cmds) {
            assertNotNull(c.command);
            assertFalse("Empty command", c.command.trim().isEmpty());
            assertNotNull(c.title);
            assertFalse("Empty title", c.title.trim().isEmpty());
            assertNotNull(c.description);
            assertFalse("Empty description", c.description.trim().isEmpty());
            assertTrue("Unknown command category: " + c.category, validCats.contains(c.category));
        }
    }

    @Test
    public void testShellQuoteEscapesSingleQuotes() {
        assertEquals("'hello'", TermuxAiData.shellQuote("hello"));
        assertEquals("'it'\"'\"'s safe'", TermuxAiData.shellQuote("it's safe"));
        assertEquals("'$(whoami); rm -rf /'", TermuxAiData.shellQuote("$(whoami); rm -rf /"));
    }

    @Test
    public void testDetectDownloadMode() {
        assertEquals(TermuxAiData.DL_MODE_VIDEO_BEST, TermuxAiData.detectDownloadMode("https://www.youtube.com/watch?v=abc"));
        assertEquals(TermuxAiData.DL_MODE_VIDEO_BEST, TermuxAiData.detectDownloadMode("https://youtu.be/abc"));
        assertEquals(TermuxAiData.DL_MODE_PLAYLIST, TermuxAiData.detectDownloadMode("https://www.youtube.com/playlist?list=PL123"));
        assertEquals(TermuxAiData.DL_MODE_VIDEO_BEST, TermuxAiData.detectDownloadMode("https://www.instagram.com/reel/xyz/"));
        assertEquals(TermuxAiData.DL_MODE_VIDEO_BEST, TermuxAiData.detectDownloadMode("https://x.com/user/status/123"));
        assertEquals(TermuxAiData.DL_MODE_GIT, TermuxAiData.detectDownloadMode("https://github.com/termux/termux-app"));
        assertEquals(TermuxAiData.DL_MODE_GIT, TermuxAiData.detectDownloadMode("https://github.com/termux/termux-app/"));
        assertEquals(TermuxAiData.DL_MODE_GIT, TermuxAiData.detectDownloadMode("https://example.com/repo.git"));
        assertEquals(TermuxAiData.DL_MODE_ARIA2, TermuxAiData.detectDownloadMode("https://example.com/file.zip"));
        assertEquals(TermuxAiData.DL_MODE_ARIA2, TermuxAiData.detectDownloadMode("https://example.com/app.apk"));
        assertEquals(TermuxAiData.DL_MODE_CURL, TermuxAiData.detectDownloadMode("https://example.com/data"));
    }

    @Test
    public void testBuildDownloadCommandModes() {
        String dir = "/sdcard/Download/AbimuxAI";
        String ytMp3 = TermuxAiData.buildDownloadCommand("https://youtu.be/abc", TermuxAiData.DL_MODE_AUDIO_MP3, dir, true);
        assertTrue(ytMp3.contains("yt-dlp -x --audio-format mp3"));
        assertTrue(ytMp3.contains("command -v yt-dlp"));

        String aria = TermuxAiData.buildDownloadCommand("https://example.com/a.zip", TermuxAiData.DL_MODE_ARIA2, dir, false);
        assertTrue(aria.contains("aria2c -x 16 -s 16"));
        assertFalse(aria.contains("pkg install"));

        String git = TermuxAiData.buildDownloadCommand("https://github.com/user/repo", TermuxAiData.DL_MODE_GIT, dir, true);
        assertTrue(git.contains("git clone 'https://github.com/user/repo'"));

        String site = TermuxAiData.buildDownloadCommand("https://example.com", TermuxAiData.DL_MODE_WGET_SITE, dir, true);
        assertTrue(site.contains("wget -mkEpnp"));

        String curl = TermuxAiData.buildDownloadCommand("https://example.com/doc.txt", TermuxAiData.DL_MODE_CURL, dir, true);
        assertTrue(curl.contains("curl -L -C - -O"));
    }

    @Test
    public void testOfflineAiBilingualIntents() {
        String dir = "/sdcard/Download/AbimuxAI";

        assertTrue(TermuxAiEngine.runOffline("python install karo", dir).commands.get(0).command.contains("python"));
        assertTrue(TermuxAiEngine.runOffline("पायथन इंस्टॉल करो", dir).commands.get(0).command.contains("python"));
        assertTrue(TermuxAiEngine.runOffline("node js setup", dir).commands.get(0).command.contains("nodejs-lts"));
        assertTrue(TermuxAiEngine.runOffline("internet speed check", dir).commands.get(0).command.contains("speedtest-cli"));
        assertTrue(TermuxAiEngine.runOffline("fix dpkg error", dir).commands.get(0).command.contains("dpkg --configure -a"));
        assertTrue(TermuxAiEngine.runOffline("yt-dlp error fix", dir).commands.get(0).command.contains("pip install -U yt-dlp"));
        assertTrue(TermuxAiEngine.runOffline("storage permission do", dir).commands.get(0).command.contains("termux-setup-storage"));
        assertTrue(TermuxAiEngine.runOffline("local server 3000 chalu karo", dir).commands.get(0).command.contains("3000"));
        assertTrue(TermuxAiEngine.runOffline("install htop", dir).commands.get(0).command.contains("pkg install -y htop"));

        // URL with trailing period should be cleaned
        TermuxAiEngine.OfflineResult urlRes = TermuxAiEngine.runOffline("Download mp3 https://youtu.be/test123.", dir);
        assertTrue(urlRes.commands.get(0).command.contains("https://youtu.be/test123'"));
        assertTrue(urlRes.commands.get(0).command.contains("--audio-format mp3"));

        // Explicit git clone URL with tree/path
        TermuxAiEngine.OfflineResult cloneRes = TermuxAiEngine.runOffline("git clone https://github.com/org/repo.git", dir);
        assertTrue(cloneRes.commands.get(0).command.contains("git clone"));
    }

    @Test
    public void testExtractCodeBlocks() {
        String md = "Run this:\n```bash\n$ pkg update -y\npkg install git\n```\nThen:\n```sh\ngit --version\n```";
        List<AiCommandSuggestion> cmds = TermuxAiEngine.extractCodeBlocks(md);
        assertEquals(2, cmds.size());
        assertEquals("pkg update -y\npkg install git", cmds.get(0).command);
        assertEquals("git --version", cmds.get(1).command);
    }

    @Test
    public void testDangerousCommandDetection() {
        assertTrue(TermuxAiEngine.isDangerousCommand("rm -rf /"));
        assertTrue(TermuxAiEngine.isDangerousCommand("rm -rf ~"));
        assertTrue(TermuxAiEngine.isDangerousCommand("dd if=/dev/zero of=/dev/sda"));
        assertFalse(TermuxAiEngine.isDangerousCommand("pkg update -y && pkg install python"));
        assertFalse(TermuxAiEngine.isDangerousCommand("rm -f /sdcard/Download/AbimuxAI/*.part"));
    }

    @Test
    public void testLabServicesAndDistros() {
        List<TermuxAiModels.LabService> svcs = TermuxAiData.getLabServices();
        assertTrue("Expected at least 7 lab services", svcs.size() >= 7);
        for (TermuxAiModels.LabService s : svcs) {
            assertFalse("Empty service id", s.id.trim().isEmpty());
            assertFalse("Empty startCmd for " + s.id, s.startCmd.trim().isEmpty());
            assertFalse("Empty stopCmd for " + s.id, s.stopCmd.trim().isEmpty());
            assertFalse("Empty statusCmd for " + s.id, s.statusCmd.trim().isEmpty());
            assertTrue("Invalid accent hex: " + s.accentHex, s.accentHex.matches("^#[0-9A-Fa-f]{6}$"));
        }

        List<TermuxAiModels.DistroEntry> distros = TermuxAiData.getDistros();
        assertTrue("Expected at least 5 distros", distros.size() >= 5);
        for (TermuxAiModels.DistroEntry d : distros) {
            assertTrue(TermuxAiData.buildDistroInstallCmd(d.id).contains("proot-distro install"));
            assertTrue(TermuxAiData.buildDistroLoginCmd(d.id).contains("proot-distro login"));
            assertTrue(TermuxAiData.buildDistroRemoveCmd(d.id).contains("proot-distro remove"));
        }
    }

    @Test
    public void testVmAutoTuning() {
        // Realme 15T 8GB RAM (8192 MB) / 8 cores (2x A76 + 6x A55)
        assertEquals(2048, TermuxAiData.computeSafeQemuRamMb(8192));
        assertEquals(2, TermuxAiData.computeSafeQemuSmp(8));
        // Realme 15T 12GB RAM should cap safely at 2048 MB for TCG stability
        assertEquals(2048, TermuxAiData.computeSafeQemuRamMb(12288));
        // 4GB phone -> 1024 MB safe QEMU RAM
        assertEquals(1024, TermuxAiData.computeSafeQemuRamMb(4096));
        // Low-RAM fallback -> 768 MB minimum
        assertEquals(768, TermuxAiData.computeSafeQemuRamMb(2048));
        assertEquals(1, TermuxAiData.computeSafeQemuSmp(2));
    }

    @Test
    public void testVoiceHelpersAndSafetyGate() {
        assertEquals("python install karo", TermuxAiEngine.normalizeVoiceCommand("Hey Abimux python install karo"));
        assertEquals("python install karo", TermuxAiEngine.normalizeVoiceCommand("Hey Termux python install karo"));
        assertEquals("battery status", TermuxAiEngine.normalizeVoiceCommand("ok gemini battery status"));
        assertEquals("speed test", TermuxAiEngine.normalizeVoiceCommand("jarvis speed test"));
        assertEquals("ls", TermuxAiEngine.normalizeVoiceCommand("ls"));

        String spoken = TermuxAiEngine.cleanSpeechText("Yeh command run karo:\n```bash\npkg install -y python\n```\nVisit https://example.com/docs");
        assertFalse(spoken.contains("pkg install"));
        assertFalse(spoken.contains("https://"));
        assertTrue(spoken.contains("link"));

        // Safe single command allowed ONLY when enabled
        List<AiCommandSuggestion> singleSafe = java.util.Collections.singletonList(
            new AiCommandSuggestion("Battery", "termux-battery-status"));
        assertTrue(TermuxAiEngine.shouldAutoRunVoiceCommand(true, singleSafe));
        assertFalse(TermuxAiEngine.shouldAutoRunVoiceCommand(false, singleSafe));

        // Multiple commands must never auto-run
        List<AiCommandSuggestion> multi = java.util.Arrays.asList(
            new AiCommandSuggestion("A", "echo a"),
            new AiCommandSuggestion("B", "echo b"));
        assertFalse(TermuxAiEngine.shouldAutoRunVoiceCommand(true, multi));

        // Dangerous command must NEVER auto-run even when enabled
        List<AiCommandSuggestion> danger = java.util.Collections.singletonList(
            new AiCommandSuggestion("Wipe", "rm -rf /"));
        assertFalse(TermuxAiEngine.shouldAutoRunVoiceCommand(true, danger));
    }

    @Test
    public void testProviderDetectionAndLocalEndpoints() {
        assertTrue(TermuxAiEngine.isLocalEndpoint("http://127.0.0.1:11434/v1"));
        assertTrue(TermuxAiEngine.isLocalEndpoint("http://localhost:1234/v1"));
        assertTrue(TermuxAiEngine.isLocalEndpoint("http://192.168.1.50:11434/v1"));
        assertTrue(TermuxAiEngine.isLocalEndpoint("http://172.16.0.5:11434/v1"));
        assertFalse(TermuxAiEngine.isLocalEndpoint("http://172.15.0.5:11434/v1"));
        assertFalse(TermuxAiEngine.isLocalEndpoint("https://api.groq.com/openai/v1"));

        assertEquals("Groq AI", TermuxAiEngine.inferProviderTag("https://api.groq.com/openai/v1"));
        assertEquals("OpenRouter AI", TermuxAiEngine.inferProviderTag("https://openrouter.ai/api/v1"));
        assertEquals("Ollama Local", TermuxAiEngine.inferProviderTag("http://127.0.0.1:11434/v1"));
        assertEquals("DeepSeek AI", TermuxAiEngine.inferProviderTag("https://api.deepseek.com/v1"));
        assertEquals("Live AI", TermuxAiEngine.inferProviderTag("https://api.openai.com/v1"));
    }

    @Test
    public void testVoiceFriendlyOfflineIntents() {
        String dir = "/sdcard/Download/AbimuxAI";
        assertTrue(TermuxAiEngine.runOffline("hey abimux battery status check karo", dir).commands.get(0).command.contains("battery"));
        assertTrue(TermuxAiEngine.runOffline("wake lock on karo", dir).commands.get(0).command.contains("termux-wake-lock"));
        assertTrue(TermuxAiEngine.runOffline("open ubuntu", dir).commands.get(0).command.contains("proot-distro login ubuntu"));
        assertTrue(TermuxAiEngine.runOffline("start vnc desktop", dir).commands.get(0).command.contains("vncserver"));
        assertTrue(TermuxAiEngine.runOffline("home backup banao", dir).commands.get(0).command.contains("abimux_home_backup.tar.gz"));
        assertTrue(TermuxAiEngine.runOffline("clear screen", dir).commands.get(0).command.equals("clear"));
    }
}

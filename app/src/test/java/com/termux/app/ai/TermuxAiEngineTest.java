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
 * Comprehensive verification tests for Termux AI Hub logic,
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
        String dir = "/sdcard/Download/TermuxAI";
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
        String dir = "/sdcard/Download/TermuxAI";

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
        assertFalse(TermuxAiEngine.isDangerousCommand("rm -f /sdcard/Download/TermuxAI/*.part"));
    }
}

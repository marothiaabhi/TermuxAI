package com.termux.app.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Data models for the Termux AI One-Tap Hub.
 */
public final class TermuxAiModels {

    private TermuxAiModels() {}

    public static class Preset {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String category;
        public final String badge;
        public final String accentHex;
        public final String command;

        public Preset(String id, String title, String subtitle, String category,
                      String badge, String accentHex, String command) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.category = category;
            this.badge = badge;
            this.accentHex = accentHex;
            this.command = command;
        }
    }

    public static class CommandEntry {
        public final String command;
        public final String title;
        public final String description;
        public final String category;
        public final boolean needsInput;

        public CommandEntry(String command, String title, String description,
                            String category, boolean needsInput) {
            this.command = command;
            this.title = title;
            this.description = description;
            this.category = category;
            this.needsInput = needsInput;
        }
    }

    public static class CustomMacro {
        public String id;
        public String name;
        public String description;
        public String script;

        public CustomMacro(String id, String name, String description, String script) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.script = script;
        }
    }

    public static class AiCommandSuggestion {
        public final String label;
        public final String command;

        public AiCommandSuggestion(String label, String command) {
            this.label = label;
            this.command = command;
        }
    }

    public static class ChatMessage {
        public final boolean isUser;
        public String text;
        public final List<AiCommandSuggestion> commands;
        public boolean isLoading;
        public final String sourceTag;

        public ChatMessage(boolean isUser, String text, List<AiCommandSuggestion> commands,
                           boolean isLoading, String sourceTag) {
            this.isUser = isUser;
            this.text = text;
            this.commands = commands != null ? commands : new ArrayList<>();
            this.isLoading = isLoading;
            this.sourceTag = sourceTag;
        }
    }
}

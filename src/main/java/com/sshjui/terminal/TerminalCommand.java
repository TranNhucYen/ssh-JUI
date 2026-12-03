package com.sshjui.terminal;

import java.util.List;

public final class TerminalCommand {
    private static final List<Suggestion> COMMANDS = List.of(
            new Suggestion("ls", "List directory contents"),
            new Suggestion("grep", "Search text for a pattern"),
            new Suggestion("find", "Find files and directories"),
            new Suggestion("pwd", "Print the current directory"),
            new Suggestion("cd", "Change directory"),
            new Suggestion("cat", "Print file contents"),
            new Suggestion("less", "Read text one page at a time"),
            new Suggestion("head", "Print the first lines of a file"),
            new Suggestion("tail", "Print the last lines of a file"),
            new Suggestion("wc", "Count lines, words, and bytes"),
            new Suggestion("sort", "Sort lines of text"),
            new Suggestion("uniq", "Filter repeated adjacent lines"),
            new Suggestion("echo", "Print text"),
            new Suggestion("df", "Show filesystem disk usage"),
            new Suggestion("du", "Estimate file and directory sizes"));

    public List<Suggestion> suggestions() {
        return COMMANDS;
    }

    public record Suggestion(String name, String description) {
    }
}

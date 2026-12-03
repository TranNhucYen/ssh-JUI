package com.sshjui.terminal;

import com.sshjui.terminal.TerminalCommand.Command;
import com.sshjui.terminal.TerminalCommand.Option;
import com.sshjui.terminal.TerminalCommand.Suggestion;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CommandSuggestions {
  private final List<Command> commands;

  public CommandSuggestions(List<Command> commands) {
    this.commands = commands;
  }

  public Result suggest(String text, int caret) {
    int position = Math.clamp(caret, 0, text.length());
    List<Token> tokens = tokenize(text.substring(0, position));
    boolean editing = position > 0 && !Character.isWhitespace(text.charAt(position - 1));
    Token current = editing && !tokens.isEmpty() ? tokens.removeLast() : null;
    int start = current == null ? position : current.start();
    int end = current == null ? position : current.end();
    while (end < text.length() && !Character.isWhitespace(text.charAt(end))) {
      end++;
    }
    String prefix = current == null ? "" : current.value();
    if (prefix.startsWith("\"") || prefix.startsWith("'")) {
      return new Result(start, end, List.of());
    }

    // A pipe or command separator starts a new command context.
    int segmentStart = 0;
    for (int i = 0; i < tokens.size(); i++) {
      if (Set.of("|", ";", "&&", "||").contains(tokens.get(i).value())) {
        segmentStart = i + 1;
      }
    }
    tokens = tokens.subList(segmentStart, tokens.size());
    if (tokens.isEmpty()) {
      return new Result(start, end, matchingCommands(commands, prefix));
    }

    // sudo consumes its own flags before the command it runs.
    Command sudo = find(commands, "sudo");
    while (sudo != null && !tokens.isEmpty() && tokens.getFirst().value().equals("sudo")) {
      Set<Option> sudoOptions = new HashSet<>();
      boolean sudoExpectsValue = false;
      boolean sudoOptionsEnded = false;
      int next = 1;
      for (; next < tokens.size(); next++) {
        String word = tokens.get(next).value();
        if (sudoExpectsValue) {
          sudoExpectsValue = false;
          continue;
        }
        if (word.equals("--")) {
          sudoOptionsEnded = true;
          next++;
          break;
        }
        Option option = findOption(sudo, word);
        if (option != null) {
          sudoOptions.add(option);
          sudoExpectsValue = option.takesValue() && !word.contains("=");
        } else if (!word.startsWith("-")) {
          break;
        }
      }
      if (next >= tokens.size()) {
        if (sudoExpectsValue || prefix.contains("=")) {
          return new Result(start, end, List.of());
        }
        List<Suggestion> matches = new ArrayList<>();
        if (!prefix.startsWith("-")) {
          matches.addAll(matchingCommands(commands, prefix));
        }
        if (!sudoOptionsEnded && (prefix.isEmpty() || prefix.startsWith("-"))) {
          matches.addAll(matchingOptions(sudo, sudoOptions, prefix));
        }
        return new Result(start, end, List.copyOf(matches));
      }
      tokens = tokens.subList(next, tokens.size());
    }
    if (tokens.isEmpty()) {
      return new Result(start, end, matchingCommands(commands, prefix));
    }

    Command command = find(commands, tokens.getFirst().value());
    if (command == null) {
      return new Result(start, end, List.of());
    }
    Set<Option> used = new HashSet<>();
    boolean expectsValue = false;
    for (int i = 1; i < tokens.size(); i++) {
      String word = tokens.get(i).value();
      if (expectsValue) {
        expectsValue = false;
        continue;
      }
      Option option = findOption(command, word);
      if (option != null) {
        used.add(option);
        expectsValue = option.takesValue() && !word.contains("=");
        continue;
      }
      if (word.startsWith("-")) {
        continue;
      }
      Command subcommand = find(command.subcommands(), word);
      if (subcommand != null) {
        command = subcommand;
        used.clear();
      }
    }
    if (expectsValue || prefix.contains("=")) {
      return new Result(start, end, List.of());
    }

    List<Suggestion> matches = new ArrayList<>();
    if (!prefix.startsWith("-")) {
      matches.addAll(matchingCommands(command.subcommands(), prefix));
    }
    if (prefix.isEmpty() || prefix.startsWith("-")) {
      matches.addAll(matchingOptions(command, used, prefix));
    }
    return new Result(start, end, List.copyOf(matches));
  }

  private static List<Suggestion> matchingOptions(Command command, Set<Option> used, String prefix) {
    List<Suggestion> matches = new ArrayList<>();
    for (Option option : command.options()) {
      if (!used.contains(option)) {
        for (String name : option.names()) {
          if (name.startsWith(prefix)) {
            matches.add(new Suggestion(name, option.description(), option.takesValue()));
          }
        }
      }
    }
    return matches;
  }

  private static List<Suggestion> matchingCommands(List<Command> commands, String prefix) {
    return commands.stream()
        .filter(command -> command.name().startsWith(prefix))
        .map(command -> new Suggestion(command.name(), command.description(), false))
        .toList();
  }

  private static Command find(List<Command> commands, String name) {
    return commands.stream().filter(command -> command.name().equals(name)).findFirst().orElse(null);
  }

  private static Option findOption(Command command, String word) {
    String name = word.contains("=") ? word.substring(0, word.indexOf('=')) : word;
    return command.options().stream().filter(option -> option.names().contains(name))
        .findFirst().orElse(null);
  }

  private static List<Token> tokenize(String text) {
    List<Token> tokens = new ArrayList<>();
    int start = -1;
    char quote = 0;
    boolean escaped = false;
    for (int i = 0; i < text.length(); i++) {
      char character = text.charAt(i);
      if (start < 0) {
        if (Character.isWhitespace(character)) {
          continue;
        }
        start = i;
      }
      if (escaped) {
        escaped = false;
      } else if (character == '\\' && quote != '\'') {
        escaped = true;
      } else if (quote == 0 && (character == '\'' || character == '"')) {
        quote = character;
      } else if (character == quote) {
        quote = 0;
      } else if (quote == 0 && Character.isWhitespace(character)) {
        tokens.add(new Token(start, i, text.substring(start, i)));
        start = -1;
      }
    }
    if (start >= 0) {
      tokens.add(new Token(start, text.length(), text.substring(start)));
    }
    return tokens;
  }

  private record Token(int start, int end, String value) {}

  public record Result(int start, int end, List<Suggestion> suggestions) {}
}

package com.sshjui.terminal;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TerminalCommand {
  private static final List<Command> COMMANDS = load();

  public List<Command> commands() {
    return COMMANDS;
  }

  private static List<Command> load() {
    var gson = new Gson();
    try (var stream = TerminalCommand.class.getResourceAsStream("/commands/index.json")) {
      Objects.requireNonNull(stream, "Missing commands/index.json");
      var catalog = gson.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Catalog.class);
      List<Command> commands = new ArrayList<>();
      for (String file : catalog.commands()) {
        if (!file.matches("[a-z][a-z0-9-]*\\.json")) {
          throw new IllegalArgumentException("Invalid command file: " + file);
        }
        try (var commandStream = TerminalCommand.class.getResourceAsStream("/commands/" + file)) {
          Objects.requireNonNull(commandStream, "Missing command file: " + file);
          commands.add(gson.fromJson(new InputStreamReader(commandStream, StandardCharsets.UTF_8), Command.class));
        }
      }
      return List.copyOf(commands);
    } catch (Exception error) {
      throw new IllegalStateException("Could not load command suggestions", error);
    }
  }

  private record Catalog(List<String> commands) {}

  public record Command(String name, String description, List<Option> options,
                        List<Command> subcommands) {
    public Command {
      options = options == null ? List.of() : List.copyOf(options);
      subcommands = subcommands == null ? List.of() : List.copyOf(subcommands);
    }
  }

  public record Option(List<String> names, String description, boolean takesValue) {
    public Option {
      names = List.copyOf(names);
    }
  }

  public record Suggestion(String name, String description, boolean takesValue) {}
}

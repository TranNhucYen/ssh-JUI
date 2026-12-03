package com.sshjui.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CommandSuggestionsTest {
  private final CommandSuggestions suggestions = new CommandSuggestions(new TerminalCommand().commands());

  @Test
  void loadsSeparateCommandFiles() {
    List<String> names = new TerminalCommand().commands().stream().map(TerminalCommand.Command::name).toList();
    assertTrue(names.containsAll(List.of("ls", "grep", "find", "docker", "sudo")));
    assertEquals(names.size(), names.stream().distinct().count());
  }

  @Test
  void suggestsRootCommandsAndTheirFlags() {
    assertTrue(names("do").contains("docker"));
    assertTrue(names("grep -").containsAll(List.of("-i", "--ignore-case", "--recursive")));
    assertFalse(names("grep -i ").contains("-i"));
  }

  @Test
  void followsDockerSubcommandsAndOptionValues() {
    assertTrue(names("docker ").contains("compose"));
    assertTrue(names("docker compose ").contains("up"));
    assertTrue(names("docker compose up -").contains("--detach"));
    assertTrue(names("docker --context remote compose -f compose.yml up -").contains("--detach"));
    assertTrue(names("docker run --name web --").contains("--rm"));
    assertTrue(names("docker network ").contains("create"));
  }

  @Test
  void suggestsCommandsAndFlagsAfterSudo() {
    assertTrue(names("su").contains("sudo"));
    assertTrue(names("sudo ").containsAll(List.of("ls", "docker")));
    assertTrue(names("sudo -").containsAll(List.of("-u", "--user")));
    assertTrue(names("sudo ls -").contains("--all"));
    assertTrue(names("sudo docker compose up -").contains("--detach"));
    assertTrue(names("sudo -u root docker run --").contains("--name"));
    assertTrue(names("sudo -E grep -").contains("--ignore-case"));
    assertTrue(names("sudo -- find -").contains("-name"));
    assertTrue(names("sudo -- ").contains("docker"));
    assertFalse(names("sudo -- ").contains("--user"));
    assertTrue(names("ls | sudo do").contains("docker"));
  }

  @Test
  void waitsForSudoOptionValue() {
    assertTrue(names("sudo -u ").isEmpty());
    assertTrue(names("sudo --user ro").isEmpty());
    assertTrue(names("sudo -u root ").contains("ls"));
  }

  @Test
  void waitsForFlagValuesAndReplacesOnlyCurrentWord() {
    assertTrue(names("docker run --name ").isEmpty());
    assertTrue(names("docker run --name=web").isEmpty());
    var result = suggestions.suggest("docker run --na", "docker run --na".length());
    assertEquals("docker run ".length(), result.start());
    assertEquals("docker run --na".length(), result.end());
    assertTrue(result.suggestions().stream().anyMatch(s -> s.name().equals("--name") && s.takesValue()));
  }

  private List<String> names(String input) {
    return suggestions.suggest(input, input.length()).suggestions().stream()
        .map(TerminalCommand.Suggestion::name).toList();
  }
}

package com.sshjui.connection;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PrivateKeyInput {
  private static final Pattern PATH = Pattern.compile("path_private_key\\s*=\\s*\"([^\"\\r\\n]+)\"");

  private PrivateKeyInput() {}

  static Key parse(String input) {
    String value = input.strip();
    if (value.isEmpty()) {
      return new Key("", "");
    }
    if (value.startsWith("path_private_key")) {
      Matcher matcher = PATH.matcher(value);
      if (!matcher.matches() || matcher.group(1).isBlank()) {
        throw new IllegalArgumentException("Use path_private_key=\"path/to/key\".");
      }
      return new Key(matcher.group(1), "");
    }
    return new Key("", input);
  }

  static String display(Connection connection) {
    return connection.privateKeyPath().isEmpty()
        ? connection.privateKeyContent()
        : pathText(connection.privateKeyPath());
  }

  static String pathText(String path) {
    return "path_private_key=\"" + path + "\"";
  }

  record Key(String path, String content) {}
}

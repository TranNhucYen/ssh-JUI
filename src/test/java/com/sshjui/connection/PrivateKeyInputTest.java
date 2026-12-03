package com.sshjui.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PrivateKeyInputTest {
  @Test
  void parsesPathSyntaxWithoutReadingTheFile() {
    String path = "C:/keys/id_ed25519";
    assertEquals(new PrivateKeyInput.Key(path, ""),
        PrivateKeyInput.parse("path_private_key=\"" + path + "\""));
    assertEquals("path_private_key=\"" + path + "\"", PrivateKeyInput.pathText(path));
  }

  @Test
  void treatsOtherInputAsKeyContent() {
    String content = "-----BEGIN OPENSSH PRIVATE KEY-----\nexample\n-----END OPENSSH PRIVATE KEY-----\n";
    assertEquals(new PrivateKeyInput.Key("", content), PrivateKeyInput.parse(content));
    assertEquals(new PrivateKeyInput.Key("", "plain content"), PrivateKeyInput.parse("plain content"));
    assertEquals(new PrivateKeyInput.Key("", ""), PrivateKeyInput.parse("  "));
  }

  @Test
  void displaysTheStoredModeAndRejectsMalformedPathSyntax() {
    assertEquals("path_private_key=\"C:/key\"", PrivateKeyInput.display(
        new Connection("Server", "example.com", 22, "admin", "C:/key", "")));
    assertEquals("pasted key", PrivateKeyInput.display(
        new Connection("Server", "example.com", 22, "admin", "", "pasted key")));
    assertThrows(IllegalArgumentException.class, () -> PrivateKeyInput.parse("path_private_key=C:/key"));
  }
}

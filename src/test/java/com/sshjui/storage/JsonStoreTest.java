package com.sshjui.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.sshjui.connection.Connection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonStoreTest {
  @TempDir Path directory;

  @Test
  void savesAndLoadsConnectionsAndSettingsSeparately() throws IOException {
    JsonStore store = new JsonStore(directory.resolve("data"));
    assertEquals(List.of(), store.loadConnections());
    assertEquals(AppSettings.defaults(), store.loadSettings());

    Connection connection = new Connection("Production", "example.com", 2222, "admin",
        "C:\\keys\\id_ed25519", "", "file key secret");
    Connection pastedKey = new Connection("Backup", "backup.example.com", 22, "admin",
        "", "-----BEGIN OPENSSH PRIVATE KEY-----\npasted\n-----END OPENSSH PRIVATE KEY-----\n",
        "pasted key secret");
    AppSettings settings = new AppSettings("Light", "Monospaced", 18);
    store.saveConnections(List.of(connection, pastedKey));
    store.saveSettings(settings);

    assertEquals(List.of(connection, pastedKey), store.loadConnections());
    assertEquals(settings, store.loadSettings());
    assertTrue(Files.exists(directory.resolve("data/connections.json")));
    assertTrue(Files.exists(directory.resolve("data/settings.json")));
    String json = Files.readString(directory.resolve("data/connections.json"));
    var saved = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("connections");
    assertTrue(saved.get(0).getAsJsonObject().has("privateKeyPath"));
    assertFalse(saved.get(0).getAsJsonObject().has("privateKeyContent"));
    assertEquals("file key secret", saved.get(0).getAsJsonObject().get("passphrase").getAsString());
    assertFalse(saved.get(1).getAsJsonObject().has("privateKeyPath"));
    assertTrue(saved.get(1).getAsJsonObject().has("privateKeyContent"));
    assertEquals("pasted key secret", saved.get(1).getAsJsonObject().get("passphrase").getAsString());
  }

  @Test
  void readsConnectionsSavedBeforeKeyContentsWereAdded() throws IOException {
    Path data = Files.createDirectory(directory.resolve("data"));
    Files.writeString(data.resolve("connections.json"), """
        {"connections":[{"name":"Old","host":"example.com","port":22,
        "username":"admin","privateKeyPath":"C:/keys/id_ed25519"}]}
        """, StandardCharsets.UTF_8);

    assertEquals(List.of(new Connection("Old", "example.com", 22, "admin", "C:/keys/id_ed25519", "")),
        new JsonStore(data).loadConnections());
  }

  @Test
  void readsInterimSnakeCaseKeyFields() throws IOException {
    Path data = Files.createDirectory(directory.resolve("data"));
    Files.writeString(data.resolve("connections.json"), """
        {"connections":[{"name":"Old","host":"example.com","port":22,
        "username":"admin","path_private_key":"C:/keys/id_ed25519","private_key":"saved key"}]}
        """, StandardCharsets.UTF_8);

    assertEquals(List.of(new Connection("Old", "example.com", 22, "admin",
        "C:/keys/id_ed25519", "saved key")), new JsonStore(data).loadConnections());
  }

  @Test
  void rejectsMalformedSavedData() throws IOException {
    Path data = Files.createDirectory(directory.resolve("data"));
    Files.writeString(data.resolve("connections.json"), "{broken", StandardCharsets.UTF_8);
    Files.writeString(data.resolve("settings.json"), "{\"theme\":\"Missing\"}", StandardCharsets.UTF_8);
    JsonStore store = new JsonStore(data);

    assertThrows(IOException.class, store::loadConnections);
    assertThrows(IOException.class, store::loadSettings);
    assertEquals("{broken", Files.readString(data.resolve("connections.json")));
  }
}

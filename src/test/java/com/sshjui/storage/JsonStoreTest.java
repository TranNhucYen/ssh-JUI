package com.sshjui.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    Connection connection = new Connection("Production", "example.com", 2222, "admin", "C:\\keys\\id_ed25519");
    AppSettings settings = new AppSettings("Light", "Monospaced", 18);
    store.saveConnections(List.of(connection));
    store.saveSettings(settings);

    assertEquals(List.of(connection), store.loadConnections());
    assertEquals(settings, store.loadSettings());
    assertTrue(Files.exists(directory.resolve("data/connections.json")));
    assertTrue(Files.exists(directory.resolve("data/settings.json")));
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

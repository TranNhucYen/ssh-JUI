package com.sshjui.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.sshjui.connection.Connection;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class JsonStore {
  private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
  private final Path directory;

  public JsonStore(Path directory) {
    this.directory = directory;
  }

  public List<Connection> loadConnections() throws IOException {
    Path file = directory.resolve("connections.json");
    if (!Files.exists(file)) {
      return List.of();
    }
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      ConnectionFile saved = gson.fromJson(reader, ConnectionFile.class);
      if (saved == null || saved.connections() == null || saved.connections().stream()
          .anyMatch(connection -> connection == null || connection.name() == null
              || connection.name().isBlank() || connection.host() == null
              || connection.host().isBlank() || connection.username() == null
              || connection.username().isBlank() || connection.privateKeyPath() == null
              || connection.port() < 1 || connection.port() > 65535)) {
        throw new IOException("Invalid connection data in " + file);
      }
      return List.copyOf(saved.connections());
    } catch (JsonParseException | IllegalStateException error) {
      throw new IOException("Cannot read " + file, error);
    }
  }

  public AppSettings loadSettings() throws IOException {
    Path file = directory.resolve("settings.json");
    if (!Files.exists(file)) {
      return AppSettings.defaults();
    }
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      AppSettings settings = gson.fromJson(reader, AppSettings.class);
      if (settings == null || settings.theme() == null || settings.fontFamily() == null
          || !settings.isValid()) {
        throw new IOException("Invalid settings data in " + file);
      }
      return settings;
    } catch (JsonParseException | IllegalStateException error) {
      throw new IOException("Cannot read " + file, error);
    }
  }

  public void saveConnections(List<Connection> connections) throws IOException {
    write("connections.json", new ConnectionFile(List.copyOf(connections)));
  }

  public void saveSettings(AppSettings settings) throws IOException {
    write("settings.json", settings);
  }

  private void write(String filename, Object value) throws IOException {
    Files.createDirectories(directory);
    Path target = directory.resolve(filename);
    Path temporary = Files.createTempFile(directory, filename, ".tmp");
    try {
      Files.writeString(temporary, gson.toJson(value) + System.lineSeparator(), StandardCharsets.UTF_8);
      try {
        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException error) {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  private record ConnectionFile(List<Connection> connections) {}
}

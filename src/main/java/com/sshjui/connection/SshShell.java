package com.sshjui.connection;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import net.schmizz.sshj.userauth.password.PasswordUtils;

/** One SSH connection and one persistent remote shell. Callbacks run off the JavaFX thread. */
public final class SshShell implements AutoCloseable {
  private final Connection connection;
  private final Runnable onOpen;
  private final Consumer<String> onOutput;
  private final Consumer<String> onClose;
  private final ExecutorService writer = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
  private volatile SSHClient client;
  private volatile OutputStream input;
  private volatile Session.Shell remoteShell;
  private volatile boolean closed;
  private volatile String failureReason;

  public SshShell(Connection connection, Runnable onOpen, Consumer<String> onOutput,
      Consumer<String> onClose) {
    this.connection = connection;
    this.onOpen = onOpen;
    this.onOutput = onOutput;
    this.onClose = onClose;
  }

  public void start() {
    Thread.ofVirtual().start(this::connectAndRead);
  }

  public static void testConnection(Connection connection) throws IOException {
    try (SSHClient ssh = new SSHClient()) {
      ssh.setConnectTimeout(10_000);
      ssh.setTimeout(10_000);
      ssh.loadKnownHosts();
      ssh.connect(connection.host(), connection.port());
      authenticate(ssh, connection);
    }
  }

  private void connectAndRead() {
    String reason = "Remote shell closed.";
    try {
      SSHClient ssh = new SSHClient();
      client = ssh;
      if (closed) {
        return;
      }
      ssh.setConnectTimeout(10_000);
      ssh.loadKnownHosts();
      if (closed) {
        return;
      }
      ssh.connect(connection.host(), connection.port());
      if (closed) {
        return;
      }
      authenticate(ssh, connection);
      if (closed) {
        return;
      }
      Session openedSession = ssh.startSession();
      openedSession.allocatePTY("xterm-256color", 80, 24, 0, 0, Map.of());
      Session.Shell shell = openedSession.startShell();
      remoteShell = shell;
      input = shell.getOutputStream();
      if (closed) {
        return;
      }
      onOpen.run();
      try (InputStream output = shell.getInputStream();
          InputStreamReader reader = new InputStreamReader(output, StandardCharsets.UTF_8)) {
        char[] buffer = new char[4096];
        int count;
        while (!closed && (count = reader.read(buffer)) != -1) {
          onOutput.accept(new String(buffer, 0, count));
        }
      }
    } catch (Exception error) {
      if (!closed) {
        reason = error.getMessage() == null ? error.toString() : error.getMessage();
      }
    } finally {
      close();
      onClose.accept(failureReason == null ? reason : failureReason);
    }
  }

  private static void authenticate(SSHClient ssh, Connection connection) throws IOException {
    if (connection.privateKeyPath().isBlank() && connection.privateKeyContent().isBlank()) {
      throw new IOException("Configure a private key before connecting.");
    }
    String passphrase = connection.passphrase();
    KeyProvider key;
    if (connection.privateKeyPath().isBlank()) {
      key = ssh.loadKeys(connection.privateKeyContent(), null,
          passphrase.isEmpty() ? null : PasswordUtils.createOneOff(passphrase.toCharArray()));
    } else {
      key = passphrase.isEmpty() ? ssh.loadKeys(connection.privateKeyPath())
          : ssh.loadKeys(connection.privateKeyPath(), passphrase.toCharArray());
    }
    ssh.authPublickey(connection.username(), key);
  }

  public void send(String text) {
    send(text.getBytes(StandardCharsets.UTF_8));
  }

  public void send(byte[] bytes) {
    try {
      writer.execute(() -> {
        try {
          OutputStream stream = input;
          if (closed || stream == null) {
            return;
          }
          synchronized (stream) {
            stream.write(bytes);
            stream.flush();
          }
        } catch (IOException error) {
          failureReason = error.getMessage() == null ? "Connection lost." : error.getMessage();
          close();
        }
      });
    } catch (RejectedExecutionException ignored) {
      // A disconnect may race with a queued input event.
    }
  }

  public void resize(int columns, int rows) {
    try {
      writer.execute(() -> {
        Session.Shell shell = remoteShell;
        if (closed || shell == null) {
          return;
        }
        try {
          shell.changeWindowDimensions(columns, rows, 0, 0);
        } catch (IOException error) {
          failureReason = error.getMessage() == null ? "Connection lost." : error.getMessage();
          close();
        }
      });
    } catch (RejectedExecutionException ignored) {
      // The shell was closed while a resize event was queued.
    }
  }

  @Override
  public void close() {
    closed = true;
    writer.shutdownNow();
    SSHClient ssh = client;
    if (ssh != null) {
      try {
        ssh.disconnect();
      } catch (IOException ignored) {
        // Closing a failed connection is best effort.
      }
    }
  }
}

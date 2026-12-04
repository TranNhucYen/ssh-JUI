package com.sshjui.terminal;

import com.jediterm.core.util.TermSize;
import com.jediterm.terminal.TtyConnector;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

/** Bridges SSH shell bytes to JediTerm's terminal emulator. */
final class SshTtyConnector implements TtyConnector {
  private final BlockingQueue<String> output = new LinkedBlockingQueue<>();
  private final CountDownLatch stopped = new CountDownLatch(1);
  private final Consumer<byte[]> input;
  private final Consumer<TermSize> onResize;
  private String pending = "";
  private int pendingOffset;
  private volatile boolean closed;

  SshTtyConnector(Consumer<byte[]> input, Consumer<TermSize> onResize) {
    this.input = input;
    this.onResize = onResize;
  }

  void accept(String text) {
    if (!closed && !text.isEmpty()) {
      output.offer(text);
    }
  }

  @Override
  public int read(char[] buffer, int offset, int length) throws IOException {
    if (length == 0) {
      return 0;
    }
    while (pendingOffset == pending.length()) {
      if (closed && output.isEmpty()) {
        return -1;
      }
      try {
        pending = output.take();
        pendingOffset = 0;
      } catch (InterruptedException error) {
        Thread.currentThread().interrupt();
        throw new IOException("Terminal reader interrupted", error);
      }
    }
    int count = Math.min(length, pending.length() - pendingOffset);
    pending.getChars(pendingOffset, pendingOffset + count, buffer, offset);
    pendingOffset += count;
    return count;
  }

  @Override
  public void write(byte[] bytes) {
    if (!closed) {
      input.accept(bytes.clone());
    }
  }

  @Override
  public void write(String text) {
    write(text.getBytes(StandardCharsets.UTF_8));
  }

  @Override
  public boolean isConnected() {
    return !closed;
  }

  @Override
  public void resize(TermSize size) {
    if (!closed) {
      onResize.accept(size);
    }
  }

  @Override
  public int waitFor() throws InterruptedException {
    stopped.await();
    return 0;
  }

  @Override
  public boolean ready() {
    return pendingOffset < pending.length() || !output.isEmpty();
  }

  @Override
  public String getName() {
    return "SSH shell";
  }

  @Override
  public void close() {
    closed = true;
    stopped.countDown();
    output.offer("");
  }
}

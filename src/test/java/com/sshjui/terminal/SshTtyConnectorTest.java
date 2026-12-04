package com.sshjui.terminal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.jediterm.core.util.TermSize;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SshTtyConnectorTest {
  @Test
  void preservesTerminalControlSequencesAndRawInput() throws Exception {
    AtomicReference<byte[]> sent = new AtomicReference<>();
    AtomicReference<TermSize> resized = new AtomicReference<>();
    SshTtyConnector connector = new SshTtyConnector(sent::set, resized::set);

    String output = "\u001b[31mred\u001b[0m";
    connector.accept(output);
    char[] buffer = new char[output.length()];
    assertEquals(output.length(), connector.read(buffer, 0, buffer.length));
    assertEquals(output, new String(buffer));

    byte[] input = "é".getBytes(StandardCharsets.UTF_8);
    connector.write(input);
    assertArrayEquals(input, sent.get());

    connector.resize(new TermSize(100, 30));
    assertEquals(100, resized.get().getColumns());
    assertEquals(30, resized.get().getRows());

    connector.close();
    assertFalse(connector.isConnected());
    assertEquals(-1, connector.read(buffer, 0, buffer.length));
  }
}

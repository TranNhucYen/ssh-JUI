package com.sshjui.connection;

public record Connection(String name, String host, int port, String username, String privateKeyPath) {
  public String address() {
    if (port == 22) {
      return username + "@" + host;
    }
    String displayHost = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
    return username + "@" + displayHost + ":" + port;
  }
}

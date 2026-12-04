package com.sshjui.connection;

public record Connection(String name, String host, int port, String username, String privateKeyPath,
    String privateKeyContent, String passphrase) {
  public Connection(String name, String host, int port, String username, String privateKeyPath) {
    this(name, host, port, username, privateKeyPath, "", "");
  }

  public Connection(String name, String host, int port, String username, String privateKeyPath,
      String privateKeyContent) {
    this(name, host, port, username, privateKeyPath, privateKeyContent, "");
  }

  public String address() {
    if (port == 22) {
      return username + "@" + host;
    }
    String displayHost = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
    return username + "@" + displayHost + ":" + port;
  }
}

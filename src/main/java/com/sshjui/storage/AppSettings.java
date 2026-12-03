package com.sshjui.storage;

public record AppSettings(String theme, String fontFamily, int fontSize) {
  public static AppSettings defaults() {
    return new AppSettings("Dark", "Consolas", 15);
  }

  public boolean isValid() {
    return (theme.equals("Dark") || theme.equals("Light"))
        && (fontFamily.equals("Consolas") || fontFamily.equals("Courier New")
            || fontFamily.equals("Lucida Console") || fontFamily.equals("Monospaced"))
        && (fontSize == 12 || fontSize == 13 || fontSize == 14 || fontSize == 15
            || fontSize == 16 || fontSize == 18 || fontSize == 20);
  }
}

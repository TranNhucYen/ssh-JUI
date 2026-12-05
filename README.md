# SSH-JUI

A modern SSH client built with Java and JavaFX, featuring an intelligent command editor and a terminal-like interface.

## Screenshot

![SSH-JUI connected terminal](docs/screenshots/terminal.png)

## Features

- SSH authentication using private keys.
- Multiple SSH connection management.
- Persistent SSH sessions.
- Quick switching between active connections.
- Intelligent command autocompletion.
- Command syntax highlighting.
- Context-aware command suggestions.
- Remote file and directory suggestions.
- Command history management.
- Interactive terminal support.
- Modern and customizable user interface.

## Tech Stack

- Java 25
- JavaFX 25
- Gradle
- SSHJ
- JediTerm

## Quick start

Clone the repository and enter the project directory:

```text
git clone https://github.com/TranNhucYen/ssh-JUI.git
cd ssh-JUI
```

On Windows (PowerShell):

```powershell
.\gradlew.bat run
.\gradlew.bat test
```

On Linux or macOS:

```bash
./gradlew run
./gradlew test
```

## Development requirements

- JDK 25

## Local data

- `data/connections.json`: SSH connection name, host, port, username, private
  key path or content, and optional passphrase.
- `data/settings.json`: Theme, font family, and font size.

## Package a portable app

- Windows (PowerShell):

  ```powershell
  .\gradlew.bat packageApp
  ```

- Linux/macOS:

  ```bash
  ./gradlew packageApp
  ```

This builds the app and creates a portable image in `build/package/`. The complete SSH-JUI app is the entire `SSH-JUI/` folder, including its runtime and libraries.

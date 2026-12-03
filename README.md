# SSH-JUI

A modern SSH client built with Java and JavaFX, featuring an intelligent command editor and a terminal-like interface.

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
- JavaFX
- Gradle
- SSHJ

## Project Status

Under active development.

## Local data

Saved SSH profiles and appearance settings are stored in `data/connections.json`
and `data/settings.json`, relative to the directory where the application is
started. The `data/` directory is ignored by Git. Profiles contain the private
key **path**, not the key contents. Changes are written when you save, edit, or
delete a connection or change a setting.

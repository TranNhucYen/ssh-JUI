# Repository Guidelines

## Project Structure

`ssh-JUI` is a single-project Gradle application built with Java 25 and JavaFX 25. The entry point is `com.sshjui.Main`.

- Add application classes under `src/main/java/com/sshjui/`. Use `view/` for the workspace, sidebar, and settings, `connection/` for connection models and controls, `terminal/` for the terminal and command suggestions, and `icons/` for SVG loading.
- Keep stylesheets in `src/main/resources/` and SVG assets in `src/main/resources/icons/`.
- Mirror production packages under `src/test/java/com/sshjui/`.
- Keep Gradle wrapper files in `gradle/wrapper/`.

## Build, Test, and Run

Install JDK 25 and run the checked-in wrapper from the repository root. On macOS or Linux, replace `./gradlew.bat` with `./gradlew`.

- `./gradlew.bat build` compiles the project, runs checks, and assembles build outputs.
- `./gradlew.bat test` runs the unit tests once they are configured and added.
- `./gradlew.bat run` launches the desktop application. Restart it to load changes to Java code or stylesheets.

## Coding Style and Naming

Use two spaces for indentation in Java and Gradle Kotlin DSL files. Use `UpperCamelCase` for Java types, `lowerCamelCase` for methods and fields, and lowercase package names under `com.sshjui`. Match each public type name to its filename. The build currently has no formatter or linter configured.

## Testing Guidelines

The scaffold has no test framework or coverage threshold configured. When adding tests, configure the framework in `build.gradle.kts`, name test classes after the class under test (for example, `ExampleTest.java`), and cover behavior changes and relevant failure cases.

## Commits and Pull Requests

The initial commit uses a short, lowercase, prefixed subject (`init: init project with gradle`). Follow that shape with a prefix that fits your change and a concise summary. In pull requests, explain the change, list the checks you ran, link any related issue, and include screenshots for visible JavaFX changes.

# Repository Guidelines

## Project Structure

`ssh-JUI` is a single-project Gradle scaffold for a JavaFX desktop application. `build.gradle.kts` configures Java 25, JavaFX 25, the Controls and FXML modules, and the planned entry point `com.sshjui.Main`.

- Add application classes under `src/main/java/com/sshjui/`.
- Put FXML, stylesheets, and other classpath assets under `src/main/resources/`.
- Mirror production packages under `src/test/java/com/sshjui/`.
- Keep Gradle wrapper files in `gradle/wrapper/`. The source, test, and resource directories currently contain only placeholders.

## Build, Test, and Run

Install JDK 25 and run the checked-in wrapper from the repository root. On macOS or Linux, replace `./gradlew.bat` with `./gradlew`.

- `./gradlew.bat build` compiles the project, runs checks, and assembles build outputs.
- `./gradlew.bat test` runs the unit tests once they are configured and added.
- `./gradlew.bat run` launches the JavaFX application once `com.sshjui.Main` is implemented.

## Coding Style and Naming

Use four spaces for indentation in Java and Gradle Kotlin DSL files. Use `UpperCamelCase` for Java types, `lowerCamelCase` for methods and fields, and lowercase package names under `com.sshjui`. Match each public type name to its filename. The build currently has no formatter or linter configured.

## Testing Guidelines

The scaffold has no test framework or coverage threshold configured. When adding tests, configure the framework in `build.gradle.kts`, name test classes after the class under test (for example, `ExampleTest.java`), and cover behavior changes and relevant failure cases.

## Commits and Pull Requests

The initial commit uses a short, lowercase, prefixed subject (`init: init project with gradle`). Follow that shape with a prefix that fits your change and a concise summary. In pull requests, explain the change, list the checks you ran, link any related issue, and include screenshots for visible JavaFX changes.

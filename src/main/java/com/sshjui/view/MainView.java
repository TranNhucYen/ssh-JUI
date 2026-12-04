package com.sshjui.view;

import com.sshjui.connection.Connection;
import com.sshjui.connection.ConnectionForm;
import com.sshjui.connection.ConnectionRow;
import com.sshjui.connection.SshShell;
import com.sshjui.icons.Icons;
import com.sshjui.storage.AppSettings;
import com.sshjui.storage.JsonStore;
import com.sshjui.terminal.TerminalView;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.geometry.Pos;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class MainView extends BorderPane implements AutoCloseable {
  private static final String LIGHT_STYLESHEET = Objects.requireNonNull(
      MainView.class.getResource("/ssh-jui-light.css")).toExternalForm();
  private final boolean initialLightTheme;
  private final Map<ConnectionRow, TerminalView> terminals = new HashMap<>();
  private final Map<ConnectionRow, SshShell> shells = new HashMap<>();
  private final Set<ConnectionRow> attemptedConnections = new HashSet<>();

  public MainView() {
    JsonStore storage = new JsonStore(Path.of("data"));
    Load<List<Connection>> savedConnections = loadConnections(storage);
    Load<AppSettings> savedSettings = loadSettings(storage);
    AppSettings[] currentSettings = {savedSettings.value()};
    initialLightTheme = savedSettings.value().theme().equals("Light");
    List<ConnectionRow> connectionRows = new ArrayList<>();

    // Main workspace
    Button sidebarToggle = new Button(null, Icons.load("sidebar.svg"));
    sidebarToggle.getStyleClass().add("icon-button");
    sidebarToggle.setAccessibleText("Hide sidebar");
    Label tabTitle = label("Terminal", "tab-title");
    HBox tabs = new HBox(8, sidebarToggle, tabTitle);
    tabs.getStyleClass().add("tab-bar");

    Label createHint = label(savedConnections.error() == null
        ? "Create a new connection" : savedConnections.error(), "terminal-status");
    createHint.setWrapText(true);
    Button createConnection = new Button(null, Icons.load("plus.svg"));
    createConnection.setAccessibleText("Create a new connection");
    createConnection.getStyleClass().add("form-button");
    HBox emptyWorkspace = new HBox(8, createConnection, createHint);
    emptyWorkspace.setAlignment(Pos.CENTER);
    emptyWorkspace.setFillHeight(false);
    emptyWorkspace.getStyleClass().add("workspace-empty");
    Label disconnectedHint = label("Use Connect in the connection menu to open the terminal.", "terminal-status");
    disconnectedHint.setWrapText(true);
    VBox disconnectedWorkspace = new VBox(disconnectedHint);
    disconnectedWorkspace.getStyleClass().add("workspace-empty");
    BorderPane workspace = new BorderPane(emptyWorkspace);
    workspace.setTop(tabs);
    workspace.getStyleClass().add("workspace");

    // Sidebar
    ToggleGroup connections = new ToggleGroup();
    var sidebar = new SidebarView(widthProperty());
    // Persist sidebar drag-and-drop order alongside the saved connections.
    sidebar.setOnReorder(order -> {
      if (savedConnections.error() != null) {
        showStorageError(savedConnections.error());
        return false;
      }
      String error = saveConnections(storage, order.stream().map(ConnectionRow::connection).toList());
      if (error != null) {
        showStorageError(error);
        return false;
      }
      connectionRows.clear();
      connectionRows.addAll(order);
      return true;
    });
    var settings = new SettingsView(savedSettings.value(), savedSettings.error(), updated -> {
      currentSettings[0] = updated;
      terminals.values().forEach(terminal -> {
        terminal.setAppearance(updated.fontFamily(), updated.fontSize());
        terminal.setLightTheme(updated.theme().equals("Light"));
      });
      setLightTheme(updated.theme().equals("Light"));
      if (savedSettings.error() != null) {
        return savedSettings.error();
      }
      try {
        storage.saveSettings(updated);
      } catch (IOException error) {
        return "Could not save settings: " + error.getMessage();
      }
      return null;
    });
    settings.setVisible(false);
    settings.managedProperty().bind(settings.visibleProperty());
    workspace.visibleProperty().bind(settings.visibleProperty().not());
    workspace.managedProperty().bind(workspace.visibleProperty());
    sidebar.setOnSettings(() -> settings.setVisible(true));
    settings.setOnBack(() -> {
      settings.setVisible(false);
      sidebar.focusSettingsButton();
    });
    setLeft(sidebar);
    setCenter(new StackPane(workspace, settings));
    getStyleClass().add("app-frame");

    // Sidebar visibility
    Tooltip sidebarTooltip = new Tooltip("Hide sidebar");
    sidebarToggle.setTooltip(sidebarTooltip);
    sidebarToggle.setOnAction(event -> {
      boolean showSidebar = !sidebar.isVisible();
      sidebar.setVisible(showSidebar);
      String description = showSidebar ? "Hide sidebar" : "Show sidebar";
      sidebarToggle.setAccessibleText(description);
      sidebarTooltip.setText(description);
    });

    Runnable showSelectedConnection = () -> {
      var selected = connections.getSelectedToggle();
      if (selected == null) {
        tabTitle.setText("Terminal");
        workspace.setCenter(emptyWorkspace);
        return;
      }
      var row = (ConnectionRow) selected.getUserData();
      var connection = row.connection();
      tabTitle.setText(connection.name());
      if (!row.connectedProperty().get() && !row.isConnecting()
          && !attemptedConnections.contains(row)) {
        workspace.setCenter(disconnectedWorkspace);
        return;
      }
      workspace.setCenter(terminals.get(row));
    };
    connections.selectedToggleProperty().addListener((observable, previous, selected) -> {
      if (selected != null) {
        settings.setVisible(false);
        showSelectedConnection.run();
      }
    });

    // Add or edit a connection
    BiConsumer<Connection, Function<Connection, String>> openForm = (connection, onSave) -> {
      settings.setVisible(false);
      tabTitle.setText(connection == null ? "New Connection" : "Edit Connection");
      workspace.setCenter(new ConnectionForm(connection, () -> {
        showSelectedConnection.run();
        if (sidebar.isVisible()) {
          sidebar.focusAddButton();
        } else {
          sidebarToggle.requestFocus();
        }
      }, onSave));
    };
    Consumer<ConnectionRow> edit = row -> openForm.accept(row.connection(), updated -> {
      if (savedConnections.error() != null) {
        return savedConnections.error();
      }
      List<Connection> changed = new ArrayList<>(connectionRows.stream()
          .map(ConnectionRow::connection).toList());
      changed.set(connectionRows.indexOf(row), updated);
      String error = saveConnections(storage, changed);
      if (error != null) {
        return error;
      }
      disconnect(row);
      attemptedConnections.remove(row);
      row.update(updated);
      connections.selectToggle(row.button());
      showSelectedConnection.run();
      return null;
    });
    Consumer<ConnectionRow> delete = row -> {
      if (savedConnections.error() != null) {
        showStorageError(savedConnections.error());
        return;
      }
      List<Connection> remaining = connectionRows.stream().filter(item -> item != row)
          .map(ConnectionRow::connection).toList();
      String error = saveConnections(storage, remaining);
      if (error != null) {
        showStorageError(error);
        return;
      }
      disconnect(row);
      boolean showingDeletedConnection = row.button().isSelected()
          && !(workspace.getCenter() instanceof ConnectionForm);
      boolean editingDeletedConnection = workspace.getCenter() instanceof ConnectionForm form
          && form.edits(row.connection());
      sidebar.removeConnection(row);
      connectionRows.remove(row);
      TerminalView removedTerminal = terminals.remove(row);
      if (removedTerminal != null) {
        removedTerminal.dispose();
      }
      attemptedConnections.remove(row);
      row.button().setToggleGroup(null);
      if (showingDeletedConnection || editingDeletedConnection) {
        showSelectedConnection.run();
      }
      sidebar.focusAddButton();
    };

    Consumer<ConnectionRow> connect = row -> {
      TerminalView terminal = terminals.get(row);
      disconnect(row);
      terminal.clearOutput();
      terminal.setInputEnabled(false);
      terminal.setStatus("Connecting to " + row.connection().address() + "...");
      row.setConnectionState(true, false);
      attemptedConnections.add(row);
      if (!row.button().isSelected()) {
        connections.selectToggle(row.button());
      }
      SshShell[] holder = new SshShell[1];
      SshShell shell = new SshShell(row.connection(),
          () -> Platform.runLater(() -> {
            if (shells.get(row) != holder[0]) {
              return;
            }
            row.setConnectionState(false, true);
            terminal.setStatus("");
            terminal.setInputEnabled(true);
            terminal.focusTerminal();
          }),
          text -> terminal.appendOutput(holder[0], text),
          reason -> Platform.runLater(() -> {
            if (shells.get(row) != holder[0]) {
              return;
            }
            shells.remove(row);
            terminal.finishOutput();
            row.setConnectionState(false, false);
            terminal.setInputEnabled(false);
            terminal.setStatus("Disconnected: " + reason);
            if (row.button().isSelected()) {
              workspace.setCenter(terminal);
            }
          }));
      holder[0] = shell;
      shells.put(row, shell);
      terminal.attachShell(shell);
      showSelectedConnection.run();
      shell.start();
    };
    Consumer<Connection> addRow = connection -> {
      var row = new ConnectionRow(connection, connections, edit, delete, connect, this::disconnect);
      TerminalView terminal = new TerminalView();
      terminal.setAppearance(currentSettings[0].fontFamily(), currentSettings[0].fontSize());
      terminal.setLightTheme(currentSettings[0].theme().equals("Light"));
      terminal.setInputEnabled(false);
      terminals.put(row, terminal);
      row.connectedProperty().addListener((observable, wasConnected, connected) -> {
        if (connected && !row.button().isSelected()) {
          connections.selectToggle(row.button());
        } else if (row.button().isSelected() && (connected || workspace.getCenter() == terminal)) {
          showSelectedConnection.run();
        }
      });
      sidebar.addConnection(row);
      connectionRows.add(row);
    };
    savedConnections.value().forEach(addRow);
    if (!connectionRows.isEmpty()) {
      connections.selectToggle(connectionRows.getFirst().button());
    }

    Runnable addConnection = () -> {
      settings.setVisible(false);
      if (workspace.getCenter() instanceof ConnectionForm) {
        return;
      }
      openForm.accept(null, connection -> {
        if (savedConnections.error() != null) {
          return savedConnections.error();
        }
        List<Connection> changed = new ArrayList<>(connectionRows.stream()
            .map(ConnectionRow::connection).toList());
        changed.add(connection);
        String error = saveConnections(storage, changed);
        if (error != null) {
          return error;
        }
        addRow.accept(connection);
        ConnectionRow row = connectionRows.getLast();
        connections.selectToggle(row.button());
        var focusTarget = sidebar.isVisible() ? row.button() : sidebarToggle;
        focusTarget.requestFocus();
        return null;
      });
    };
    sidebar.setOnAddConnection(addConnection);
    createConnection.setOnAction(event -> addConnection.run());
  }

  public void applySavedTheme() {
    setLightTheme(initialLightTheme);
  }

  private void disconnect(ConnectionRow row) {
    SshShell shell = shells.remove(row);
    if (shell != null) {
      Thread.ofVirtual().start(shell::close);
    }
    row.setConnectionState(false, false);
    TerminalView terminal = terminals.get(row);
    if (terminal != null) {
      terminal.finishOutput();
      terminal.setInputEnabled(false);
      terminal.setStatus("Disconnected.");
    }
  }

  @Override
  public void close() {
    terminals.values().forEach(TerminalView::dispose);
    for (SshShell shell : shells.values()) {
      shell.close();
    }
    shells.clear();
  }

  private static Load<List<Connection>> loadConnections(JsonStore storage) {
    try {
      return new Load<>(storage.loadConnections(), null);
    } catch (IOException error) {
      return new Load<>(List.of(), "Could not load connections: " + error.getMessage());
    }
  }

  private static Load<AppSettings> loadSettings(JsonStore storage) {
    try {
      return new Load<>(storage.loadSettings(), null);
    } catch (IOException error) {
      return new Load<>(AppSettings.defaults(), "Could not load settings: " + error.getMessage());
    }
  }

  private static String saveConnections(JsonStore storage, List<Connection> connections) {
    try {
      storage.saveConnections(connections);
      return null;
    } catch (IOException error) {
      return "Could not save connections: " + error.getMessage();
    }
  }

  private static void showStorageError(String message) {
    new Alert(Alert.AlertType.ERROR, message).showAndWait();
  }

  private record Load<T>(T value, String error) {}

  private void setLightTheme(boolean light) {
    var stylesheets = getScene().getStylesheets();
    if (light && !stylesheets.contains(LIGHT_STYLESHEET)) {
      stylesheets.add(LIGHT_STYLESHEET);
    } else if (!light) {
      stylesheets.remove(LIGHT_STYLESHEET);
    }
  }

  private static Label label(String value, String style) {
    Label label = new Label(value);
    label.getStyleClass().add(style);
    return label;
  }
}

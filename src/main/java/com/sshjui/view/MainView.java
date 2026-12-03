package com.sshjui.view;

import com.sshjui.connection.Connection;
import com.sshjui.connection.ConnectionForm;
import com.sshjui.connection.ConnectionRow;
import com.sshjui.icons.Icons;
import com.sshjui.terminal.TerminalView;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class MainView extends BorderPane {
  private static final String LIGHT_STYLESHEET = Objects.requireNonNull(
      MainView.class.getResource("/ssh-jui-light.css")).toExternalForm();

  public MainView() {
    // Main workspace
    Button sidebarToggle = new Button(null, Icons.load("sidebar.svg"));
    sidebarToggle.getStyleClass().add("icon-button");
    sidebarToggle.setAccessibleText("Hide sidebar");
    Label tabTitle = label("Terminal", "tab-title");
    HBox tabs = new HBox(8, sidebarToggle, tabTitle);
    tabs.getStyleClass().add("tab-bar");

    Label createHint = label("Create a new connection", "terminal-status");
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
    var terminal = new TerminalView();
    BorderPane workspace = new BorderPane(emptyWorkspace);
    workspace.setTop(tabs);
    workspace.getStyleClass().add("workspace");

    // Sidebar
    ToggleGroup connections = new ToggleGroup();
    var sidebar = new SidebarView(widthProperty());
    var settings = new SettingsView(terminal::setAppearance, this::setLightTheme);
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
      if (!row.connectedProperty().get()) {
        workspace.setCenter(disconnectedWorkspace);
        return;
      }
      terminal.setStatus("Connected to " + connection.address());
      workspace.setCenter(terminal);
    };
    connections.selectedToggleProperty().addListener((observable, previous, selected) -> {
      if (selected != null) {
        settings.setVisible(false);
        showSelectedConnection.run();
      }
    });

    // Add or edit a connection
    BiConsumer<Connection, Consumer<Connection>> openForm = (connection, onSave) -> {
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
      row.update(updated);
      connections.selectToggle(row.button());
      showSelectedConnection.run();
    });
    Consumer<ConnectionRow> delete = row -> {
      boolean showingDeletedConnection = row.button().isSelected()
          && !(workspace.getCenter() instanceof ConnectionForm);
      boolean editingDeletedConnection = workspace.getCenter() instanceof ConnectionForm form
          && form.edits(row.connection());
      sidebar.removeConnection(row);
      row.button().setToggleGroup(null);
      if (showingDeletedConnection || editingDeletedConnection) {
        showSelectedConnection.run();
      }
      sidebar.focusAddButton();
    };

    Runnable addConnection = () -> {
      settings.setVisible(false);
      if (workspace.getCenter() instanceof ConnectionForm) {
        return;
      }
      openForm.accept(null, connection -> {
        var row = new ConnectionRow(connection, connections, edit, delete);
        row.connectedProperty().addListener((observable, wasConnected, connected) -> {
          if (connected && !row.button().isSelected()) {
            connections.selectToggle(row.button());
          } else if (row.button().isSelected() && (connected || workspace.getCenter() == terminal)) {
            showSelectedConnection.run();
          }
          if (connected) {
            settings.setVisible(false);
            terminal.focusInput();
          }
        });
        sidebar.addConnection(row);
        connections.selectToggle(row.button());
        var focusTarget = sidebar.isVisible() ? row.button() : sidebarToggle;
        focusTarget.requestFocus();
      });
    };
    sidebar.setOnAddConnection(addConnection);
    createConnection.setOnAction(event -> addConnection.run());
  }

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

package com.sshjui.connection;

import com.sshjui.icons.Icons;
import java.io.File;
import java.util.List;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public final class ConnectionForm extends ScrollPane {
  private static final String NOT_TESTED = "Connection not tested yet.";
  private final Connection original;

  public ConnectionForm(Connection original, Runnable onCancel, Function<Connection, String> onSave) {
    this.original = original;
    Connection initial = original == null ? new Connection("", "", 22, "", "") : original;
    Label title = new Label(original == null ? "Configure a new SSH connection" : "Edit SSH connection");
    title.getStyleClass().add("form-title");
    title.setWrapText(true);

    // Connection input fields
    TextField name = new TextField(initial.name());
    TextField host = new TextField(initial.host());
    host.setPromptText("Hostname or IP address");
    VBox hostField = field("Host", host);
    HBox.setHgrow(hostField, Priority.ALWAYS);

    TextField port = new TextField(Integer.toString(initial.port()));
    VBox portField = field("Port", port);
    portField.setPrefWidth(88);
    portField.setMaxWidth(88);
    HBox address = new HBox(12, hostField, portField);

    TextField username = new TextField(initial.username());
    TextArea privateKey = new TextArea(PrivateKeyInput.display(initial));
    privateKey.setPromptText("path_private_key=\"...\" or private key contents");
    privateKey.setPrefRowCount(1);
    privateKey.setPrefHeight(36);
    privateKey.setMinHeight(36);
    privateKey.setMaxHeight(36);
    privateKey.setWrapText(false);
    privateKey.getStyleClass().add("private-key-input");
    Button browseKey = new Button(null, Icons.load("more.svg"));
    browseKey.getStyleClass().add("private-key-browse");
    browseKey.setAccessibleText("Choose private key file");
    browseKey.setTooltip(new Tooltip("Choose private key file"));
    browseKey.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    browseKey.setOnAction(event -> {
      FileChooser chooser = new FileChooser();
      chooser.setTitle("Choose private key file");
      File selected = chooser.showOpenDialog(getScene().getWindow());
      if (selected != null) {
        privateKey.setText(PrivateKeyInput.pathText(selected.getAbsolutePath()));
        privateKey.positionCaret(privateKey.getLength());
      }
    });
    StackPane privateKeyInput = new StackPane(privateKey, browseKey);
    StackPane.setAlignment(browseKey, Pos.CENTER_RIGHT);
    StackPane.setMargin(browseKey, new Insets(0, 4, 0, 0));
    Label privateKeyLabel = new Label("Private Key");
    privateKeyLabel.getStyleClass().add("form-field-label");
    privateKeyLabel.setLabelFor(privateKey);
    VBox privateKeyField = new VBox(5, privateKeyLabel, privateKeyInput);
    PasswordField passphrase = new PasswordField();
    passphrase.setText(initial.passphrase());
    passphrase.setPromptText("Private key passphrase");

    // Form actions
    Button cancel = new Button("Cancel");
    cancel.getStyleClass().add("form-button");
    cancel.setCancelButton(true);
    cancel.setOnAction(event -> onCancel.run());

    Button test = new Button("Test Connection");
    test.getStyleClass().add("form-button");
    test.setMinWidth(150);
    test.setPrefWidth(150);
    test.setMaxWidth(150);

    // Validation feedback
    Label error = new Label();
    error.getStyleClass().add("form-error");
    error.setWrapText(true);
    error.visibleProperty().bind(error.textProperty().isNotEmpty());
    error.managedProperty().bind(error.visibleProperty());

    Label testStatus = new Label(NOT_TESTED);
    testStatus.getStyleClass().add("form-test-status");
    testStatus.setWrapText(true);
    testStatus.setMinHeight(24);

    Function<Boolean, Connection> readConnection = requireName -> {
      String connectionName = name.getText().strip();
      String connectionHost = host.getText().strip();
      String connectionUsername = username.getText().strip();
      if ((requireName && connectionName.isEmpty()) || connectionHost.isEmpty()
          || connectionUsername.isEmpty()) {
        error.setText(requireName ? "Enter a connection name, host, and username."
            : "Enter a host and username.");
        return null;
      }

      int connectionPort;
      try {
        connectionPort = Integer.parseInt(port.getText().strip());
        if (connectionPort < 1 || connectionPort > 65535) {
          throw new NumberFormatException();
        }
      } catch (NumberFormatException exception) {
        error.setText("Enter a port from 1 to 65535.");
        port.requestFocus();
        return null;
      }

      PrivateKeyInput.Key key;
      try {
        key = PrivateKeyInput.parse(privateKey.getText());
      } catch (IllegalArgumentException exception) {
        error.setText(exception.getMessage());
        privateKey.requestFocus();
        return null;
      }
      if (!requireName && key.path().isBlank() && key.content().isBlank()) {
        error.setText("Configure a private key before testing the connection.");
        privateKey.requestFocus();
        return null;
      }
      error.setText("");
      return new Connection(connectionName, connectionHost, connectionPort,
          connectionUsername, key.path(), key.content(), passphrase.getText());
    };

    long[] revision = {0};
    for (TextInputControl field : List.of(host, port, username, privateKey, passphrase)) {
      field.textProperty().addListener((observable, previous, current) -> {
        revision[0]++;
        testStatus.getStyleClass().removeAll("form-test-error", "form-test-success");
        testStatus.setText(NOT_TESTED);
      });
    }
    test.setOnAction(event -> {
      Connection candidate = readConnection.apply(false);
      if (candidate == null) {
        return;
      }
      long testedRevision = revision[0];
      test.setDisable(true);
      test.setText("Testing...");
      testStatus.getStyleClass().removeAll("form-test-error", "form-test-success");
      testStatus.setText("Connecting and authenticating...");
      Thread.ofVirtual().start(() -> {
        String failure = null;
        try {
          SshShell.testConnection(candidate);
        } catch (Exception exception) {
          failure = exception.getMessage() == null ? exception.toString() : exception.getMessage();
        }
        String result = failure;
        Platform.runLater(() -> {
          test.setDisable(false);
          test.setText("Test Connection");
          if (revision[0] != testedRevision) {
            return;
          }
          testStatus.getStyleClass().add(result == null ? "form-test-success" : "form-test-error");
          testStatus.setText(result == null ? "SSH authentication successful."
              : "Connection test failed: " + result);
        });
      });
    });

    Button save = new Button("Save Connection");
    save.getStyleClass().addAll("form-button", "form-primary-button");
    save.setOnAction(event -> {
      Connection candidate = readConnection.apply(true);
      if (candidate == null) {
        return;
      }
      String saveError = onSave.apply(candidate);
      error.setText(saveError == null ? "" : saveError);
    });

    FlowPane actions = new FlowPane(8, 8, cancel, test, save);
    actions.setAlignment(Pos.CENTER_RIGHT);
    VBox statusAndActions = new VBox(10, testStatus, actions);

    VBox form = new VBox(14, title, field("Connection Name", name), address,
        field("Username", username), privateKeyField, field("Passphrase (optional)", passphrase),
        error, statusAndActions);
    form.getStyleClass().add("connection-form");
    form.setMaxWidth(620);
    form.setMinHeight(Region.USE_PREF_SIZE);
    form.setMaxHeight(Region.USE_PREF_SIZE);

    StackPane container = new StackPane(form);
    container.setAlignment(Pos.CENTER);
    getStyleClass().add("connection-form-scroll");
    setFitToWidth(true);
    setFitToHeight(true);
    setHbarPolicy(ScrollBarPolicy.NEVER);
    setContent(container);
  }

  public boolean edits(Connection connection) {
    return original == connection;
  }

  private static VBox field(String name, TextField input) {
    Label label = new Label(name);
    label.getStyleClass().add("form-field-label");
    label.setLabelFor(input);
    return new VBox(5, label, input);
  }
}

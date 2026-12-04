package com.sshjui.connection;

import com.sshjui.icons.Icons;
import java.util.function.Consumer;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class ConnectionRow extends StackPane {
  private static final PseudoClass CONNECTED = PseudoClass.getPseudoClass("connected");

  private final Label name = new Label();
  private final Label address = new Label();
  private final ToggleButton card = new ToggleButton();
  private final MenuButton menu = new MenuButton();
  private final ReadOnlyBooleanWrapper connected = new ReadOnlyBooleanWrapper();
  private final ReadOnlyBooleanWrapper connecting = new ReadOnlyBooleanWrapper();
  private Connection connection;

  public ConnectionRow(Connection connection, ToggleGroup group,
      Consumer<ConnectionRow> onEdit, Consumer<ConnectionRow> onDelete,
      Consumer<ConnectionRow> onConnect, Consumer<ConnectionRow> onDisconnect) {
    name.getStyleClass().add("connection-title");
    address.getStyleClass().add("connection-address");
    var icon = Icons.load("server.svg");
    icon.getStyleClass().add("connection-icon");
    Label status = new Label();
    status.getStyleClass().add("connection-status");
    status.setMinWidth(Region.USE_PREF_SIZE);
    status.textProperty().bind(Bindings.when(connected).then("Connected")
        .otherwise(Bindings.when(connecting).then("Connecting").otherwise("Disconnected")));
    connected
        .addListener((observable, wasConnected, isConnected) -> status.pseudoClassStateChanged(CONNECTED, isConnected));
    HBox title = new HBox(10, icon, name, status);
    title.setAlignment(Pos.CENTER_LEFT);

    // Sidebar item
    card.setGraphic(new VBox(6, title, address));
    card.getStyleClass().add("connection-card");
    card.setToggleGroup(group);
    card.setOnAction(event -> group.selectToggle(card));
    card.setUserData(this);
    card.setMaxWidth(Double.MAX_VALUE);

    // Item actions menu
    MenuItem connect = new MenuItem("Connect");
    connect.disableProperty().bind(connected.or(connecting));
    connect.setOnAction(event -> onConnect.accept(this));
    MenuItem disconnect = new MenuItem("Disconnect");
    disconnect.disableProperty().bind(connected.not().and(connecting.not()));
    disconnect.setOnAction(event -> onDisconnect.accept(this));
    MenuItem delete = new MenuItem("Delete");
    delete.setOnAction(event -> onDelete.accept(this));
    MenuItem edit = new MenuItem("Edit");
    edit.setOnAction(event -> onEdit.accept(this));
    menu.getItems().addAll(connect, disconnect, delete, edit);
    menu.setGraphic(Icons.load("more.svg"));
    menu.getStyleClass().addAll("icon-button", "connection-menu");
    menu.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    StackPane.setAlignment(menu, Pos.CENTER_RIGHT);
    StackPane.setMargin(menu, new Insets(0, 8, 0, 0));
    getChildren().addAll(card, menu);
    update(connection);
  }

  public ToggleButton button() {
    return card;
  }

  public Connection connection() {
    return connection;
  }

  public ReadOnlyBooleanProperty connectedProperty() {
    return connected.getReadOnlyProperty();
  }

  public boolean isConnecting() {
    return connecting.get();
  }

  public void setConnectionState(boolean isConnecting, boolean isConnected) {
    connecting.set(isConnecting);
    connected.set(isConnected);
  }

  public void update(Connection connection) {
    this.connection = connection;
    name.setText(connection.name());
    address.setText(connection.address());
    card.setAccessibleText(connection.name() + ", " + connection.address());
    menu.setAccessibleText("Actions for " + connection.name());
  }
}

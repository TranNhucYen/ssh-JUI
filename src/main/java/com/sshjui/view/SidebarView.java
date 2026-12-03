package com.sshjui.view;

import com.sshjui.connection.ConnectionRow;
import com.sshjui.icons.Icons;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

final class SidebarView extends StackPane {
    private static final double DEFAULT_WIDTH = 326;
    private static final double MIN_WIDTH = 200;
    private static final double MIN_WORKSPACE_WIDTH = 300;

    private final VBox cards = new VBox(8);
    private final ScrollPane connectionList = new ScrollPane(cards);
    private final Button addButton = new Button(null, Icons.load("plus.svg"));
    private final Button settingsButton = new Button("Settings", Icons.load("settings.svg"));

    SidebarView(ReadOnlyDoubleProperty windowContentWidth) {
        getStyleClass().add("sidebar");
        managedProperty().bind(visibleProperty());

        connectionList.getStyleClass().add("connection-list");
        connectionList.setFitToWidth(true);
        connectionList.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(connectionList, Priority.ALWAYS);

        Label title = new Label("CONNECTIONS");
        title.getStyleClass().add("sidebar-heading");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        addButton.getStyleClass().add("icon-button");
        addButton.setAccessibleText("Add connection");
        HBox heading = new HBox(title, spacer, addButton);
        heading.setAlignment(Pos.CENTER_LEFT);

        settingsButton.getStyleClass().add("settings-button");

        VBox content = new VBox(14, heading, connectionList, new Separator(), settingsButton);
        content.getStyleClass().add("sidebar-content");
        getChildren().addAll(content, resizeHandle(windowContentWidth));
    }

    void setOnAddConnection(Runnable action) {
        addButton.setOnAction(event -> action.run());
    }

    void focusAddButton() {
        addButton.requestFocus();
    }

    void setOnSettings(Runnable action) {
        settingsButton.setOnAction(event -> action.run());
    }

    void focusSettingsButton() {
        settingsButton.requestFocus();
    }

    void addConnection(ConnectionRow row) {
        cards.getChildren().add(row);
        connectionList.setVvalue(connectionList.getVmax());
    }

    void removeConnection(ConnectionRow row) {
        cards.getChildren().remove(row);
    }

    private Region resizeHandle(ReadOnlyDoubleProperty windowContentWidth) {
        // Sidebar resize handle
        Region handle = new Region();
        handle.getStyleClass().add("sidebar-resize-handle");
        handle.setPrefWidth(6);
        handle.setMaxWidth(Region.USE_PREF_SIZE);
        handle.setPickOnBounds(true);
        StackPane.setAlignment(handle, Pos.CENTER_RIGHT);

        var requestedWidth = new SimpleDoubleProperty(DEFAULT_WIDTH);
        var widthLimit = Bindings.max(windowContentWidth.subtract(MIN_WORKSPACE_WIDTH), MIN_WIDTH);
        prefWidthProperty().bind(Bindings.min(requestedWidth, widthLimit));
        setMinWidth(Region.USE_PREF_SIZE);
        setMaxWidth(Region.USE_PREF_SIZE);

        handle.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            double grabOffset = event.getSceneX() - getWidth();
            handle.setOnMouseDragged(drag -> {
                double width = drag.getSceneX() - grabOffset;
                requestedWidth.set(Math.max(MIN_WIDTH, Math.min(width, widthLimit.get())));
                drag.consume();
            });
            event.consume();
        });
        handle.setOnMouseReleased(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                handle.setOnMouseDragged(null);
            }
        });
        return handle;
    }
}

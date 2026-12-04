package com.sshjui.view;

import com.sshjui.connection.ConnectionRow;
import com.sshjui.icons.Icons;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.input.MouseButton;
import javafx.scene.input.DataFormat;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

final class SidebarView extends StackPane {
    private static final double DEFAULT_WIDTH = 326;
    private static final double MIN_WIDTH = 200;
    private static final double MIN_WORKSPACE_WIDTH = 300;
    private static final String ROW_DRAG_MARKER = "ssh-jui-connection-row";

    private final VBox cards = new VBox(8);
    private final ScrollPane connectionList = new ScrollPane(cards);
    private final Button addButton = new Button(null, Icons.load("plus.svg"));
    private final Button settingsButton = new Button("Settings", Icons.load("settings.svg"));
    private Function<List<ConnectionRow>, Boolean> onReorder = rows -> true;
    private ConnectionRow draggedRow;

    SidebarView(ReadOnlyDoubleProperty windowContentWidth) {
        getStyleClass().add("sidebar");
        managedProperty().bind(visibleProperty());

        connectionList.getStyleClass().add("connection-list");
        connectionList.setFitToWidth(true);
        connectionList.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // Scroll toward offscreen connection cards while dragging.
        connectionList.setOnDragOver(event -> {
            if (draggedRow == null || !event.getDragboard().hasString()
                    || !ROW_DRAG_MARKER.equals(event.getDragboard().getString())) {
                return;
            }
            event.acceptTransferModes(TransferMode.MOVE);
            if (event.getY() < 24) {
                connectionList.setVvalue(Math.max(connectionList.getVmin(), connectionList.getVvalue() - 0.04));
            } else if (event.getY() > connectionList.getHeight() - 24) {
                connectionList.setVvalue(Math.min(connectionList.getVmax(), connectionList.getVvalue() + 0.04));
            }
        });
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
        row.getStyleClass().add("connection-row");
        // Start reordering only when dragging the connection card.
        row.button().setOnDragDetected(event -> {
            if (!event.isPrimaryButtonDown()) {
                return;
            }
            draggedRow = row;
            var dragboard = row.button().startDragAndDrop(TransferMode.MOVE);
            dragboard.setContent(Map.of(DataFormat.PLAIN_TEXT, ROW_DRAG_MARKER));
            event.consume();
        });
        row.button().setOnDragDone(event -> {
            draggedRow = null;
            clearDropIndicators();
        });
        row.setOnDragOver(event -> {
            if (draggedRow == null || draggedRow == row || !event.getDragboard().hasString()
                    || !ROW_DRAG_MARKER.equals(event.getDragboard().getString())) {
                return;
            }
            event.acceptTransferModes(TransferMode.MOVE);
            clearDropIndicators();
            row.getStyleClass().add(event.getY() < row.getHeight() / 2
                    ? "drop-before" : "drop-after");
        });
        row.setOnDragExited(event -> row.getStyleClass().removeAll("drop-before", "drop-after"));
        // Save the new order before moving the cards on screen.
        row.setOnDragDropped(event -> {
            boolean moved = false;
            if (draggedRow != null && draggedRow != row && event.getDragboard().hasString()
                    && ROW_DRAG_MARKER.equals(event.getDragboard().getString())) {
                List<ConnectionRow> order = new ArrayList<>();
                cards.getChildren().forEach(item -> order.add((ConnectionRow) item));
                order.remove(draggedRow);
                int target = order.indexOf(row);
                order.add(target + (event.getY() < row.getHeight() / 2 ? 0 : 1), draggedRow);
                if (order.equals(cards.getChildren()) || onReorder.apply(List.copyOf(order))) {
                    cards.getChildren().setAll(order);
                    moved = true;
                }
            }
            clearDropIndicators();
            event.setDropCompleted(moved);
            event.consume();
        });
        cards.getChildren().add(row);
        connectionList.setVvalue(connectionList.getVmax());
    }

    void setOnReorder(Function<List<ConnectionRow>, Boolean> action) {
        onReorder = action;
    }

    void removeConnection(ConnectionRow row) {
        cards.getChildren().remove(row);
    }

    private void clearDropIndicators() {
        cards.getChildren().forEach(item -> item.getStyleClass().removeAll("drop-before", "drop-after"));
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

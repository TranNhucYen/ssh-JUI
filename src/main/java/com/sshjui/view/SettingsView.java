package com.sshjui.view;

import com.sshjui.storage.AppSettings;
import java.util.List;
import java.util.function.Function;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

final class SettingsView extends ScrollPane {
    private final Button back = new Button("Back");

    SettingsView(AppSettings initial, String initialError, Function<AppSettings, String> onChange) {
        getStyleClass().add("settings-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);

        Label title = new Label("Settings");
        title.getStyleClass().add("form-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        back.getStyleClass().add("form-button");
        HBox header = new HBox(10, title, spacer, back);
        header.setAlignment(Pos.CENTER_LEFT);

        ComboBox<String> theme = choices(List.of("Dark", "Light"), initial.theme());

        ComboBox<String> font = choices(
                List.of("Consolas", "Courier New", "Lucida Console", "Monospaced"), initial.fontFamily());
        ComboBox<Integer> size = choices(List.of(12, 13, 14, 15, 16, 18, 20), initial.fontSize());
        Label saveError = new Label();
        saveError.setText(initialError == null ? "" : initialError);
        saveError.getStyleClass().add("form-error");
        saveError.setWrapText(true);
        saveError.visibleProperty().bind(saveError.textProperty().isNotEmpty());
        saveError.managedProperty().bind(saveError.visibleProperty());
        Runnable updateSettings = () -> {
            String error = onChange.apply(new AppSettings(theme.getValue(), font.getValue(), size.getValue()));
            saveError.setText(error == null ? "" : error);
        };
        theme.valueProperty().addListener((observable, previous, selected) -> updateSettings.run());
        font.valueProperty().addListener((observable, previous, selected) -> updateSettings.run());
        size.valueProperty().addListener((observable, previous, selected) -> updateSettings.run());

        VBox content = new VBox(18, header, field("Theme", theme),
                field("Terminal font", font), field("Terminal font size", size), saveError);
        content.getStyleClass().add("settings-view");
        content.setMaxWidth(620);
        StackPane container = new StackPane(content);
        container.setAlignment(Pos.TOP_CENTER);
        setContent(container);
    }

    void setOnBack(Runnable action) {
        back.setOnAction(event -> action.run());
    }

    private static <T> ComboBox<T> choices(List<T> items, T initial) {
        ComboBox<T> choice = new ComboBox<>(FXCollections.observableArrayList(items));
        choice.setValue(initial);
        choice.getStyleClass().add("settings-choice");
        choice.setMaxWidth(Double.MAX_VALUE);
        return choice;
    }

    private static VBox field(String text, ComboBox<?> choice) {
        Label label = new Label(text);
        label.getStyleClass().add("form-field-label");
        label.setLabelFor(choice);
        return new VBox(6, label, choice);
    }
}

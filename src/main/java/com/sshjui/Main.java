package com.sshjui;

import com.sshjui.view.MainView;
import java.util.Objects;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class Main extends Application {
    @Override
    public void start(Stage stage) {
        MainView mainView = new MainView();
        Scene scene = new Scene(mainView, 1100, 560);
        scene.getStylesheets().add(Objects.requireNonNull(
                Main.class.getResource("/ssh-jui.css")).toExternalForm());
        mainView.applySavedTheme();
        stage.setTitle("SSH-JUI");
        stage.setMinWidth(680);
        stage.setMinHeight(450);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> mainView.close());
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

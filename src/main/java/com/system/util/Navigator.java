package com.system.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

public final class Navigator {

    private static Stage mainStage;
    private static final Deque<Scene> history = new ArrayDeque<>();

    private Navigator() { }


    public static void setStage(Stage stage) {
        mainStage = stage;
    }


    public static synchronized void push(String fxmlPath) throws IOException {
        if (mainStage.getScene() != null) {
            history.push(mainStage.getScene());
        }
        mainStage.setScene(loadScene(fxmlPath));
    }



    public static void pop() {
        if (!history.isEmpty()) {
            mainStage.setScene(history.pop());
        }
    }


    private static Scene loadScene(String fxml) throws IOException {
        return new Scene(FXMLLoader.load(Objects.requireNonNull(Navigator.class.getResource(fxml))));
    }

    public static void clear() {
    }
}



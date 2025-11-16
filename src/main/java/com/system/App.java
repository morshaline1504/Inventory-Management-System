package com.system;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.Parent;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import com.system.util.Navigator;

public class App extends Application {
    private static Stage stage;

    @Override
    public void start(Stage primaryStage) {
        try {
            com.system.model.Database.getInstance();

            URL url = getClass().getResource("/com/system/login.fxml");
            System.out.println("FXML URL: " + url);
            if (url == null) {
                throw new RuntimeException("FXML file not found");
            }
            Parent root = FXMLLoader.load(url);
            primaryStage.setScene(new Scene(root));
            primaryStage.show();
            stage = primaryStage;

            Navigator.setStage(primaryStage);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public static void load(String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(Objects.requireNonNull(App.class.getResource(fxmlPath)));
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

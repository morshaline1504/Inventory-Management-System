package com.system.controller;


import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Stack;

public class NavigationController {
    private static NavigationController instance;
    private Stage primaryStage;
    private Stack<SceneInfo> sceneStack;

    private NavigationController() {
        sceneStack = new Stack<>();
    }

    public static NavigationController getInstance() {
        if (instance == null) {
            instance = new NavigationController();
        }
        return instance;
    }



    public void goBack() {
        if (!sceneStack.isEmpty()) {
            SceneInfo previousScene = sceneStack.pop();
            primaryStage.setScene(previousScene.getScene());
            primaryStage.setTitle(previousScene.getTitle());
        }
    }

    private static class SceneInfo {
        private Scene scene;
        private String title;

        public SceneInfo(Scene scene, String title) {
            this.scene = scene;
            this.title = title;
        }

        public Scene getScene() { return scene; }
        public String getTitle() { return title; }
    }
}


























/*

    public void setPrimaryStage(Stage stage) {
        this.primaryStage = stage;
    }

    // নতুন scene এ navigate করার জন্য
    public void navigateToScene(String fxmlPath, String title) {
        try {
            // Current scene টা stack এ save করি
            if (primaryStage.getScene() != null) {
                sceneStack.push(new SceneInfo(primaryStage.getScene(), primaryStage.getTitle()));
            }

            // নতুন scene load করি
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();
            Scene newScene = new Scene(root);

            primaryStage.setScene(newScene);
            primaryStage.setTitle(title);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Back button এর জন্য
    public void goBack() {
        if (!sceneStack.isEmpty()) {
            SceneInfo previousScene = sceneStack.pop();
            primaryStage.setScene(previousScene.getScene());
            primaryStage.setTitle(previousScene.getTitle());
        }
    }

    // Check করার জন্য যে back করা যাবে কিনা
    public boolean canGoBack() {
        return !sceneStack.isEmpty();
    }

    // Stack clear করার জন্য (logout এর সময় use করবেন)
    public void clearHistory() {
        sceneStack.clear();
    }

    // Helper class
    private static class SceneInfo {
        private Scene scene;
        private String title;

        public SceneInfo(Scene scene, String title) {
            this.scene = scene;
            this.title = title;
        }

        public Scene getScene() { return scene; }
        public String getTitle() { return title; }
    }
}

 */
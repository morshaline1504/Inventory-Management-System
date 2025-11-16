package com.system.controller;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import com.system.observer.Observer;

public class NotificationController implements Observer {

    private static NotificationController instance;

    private NotificationController() {}

    public static NotificationController getInstance() {
        if (instance == null) {
            instance = new NotificationController();
        }
        return instance;
    }

    @Override
    public void update(String message) {
        showNotification(message);
    }

    public void showNotification(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Alert: Product Notification");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
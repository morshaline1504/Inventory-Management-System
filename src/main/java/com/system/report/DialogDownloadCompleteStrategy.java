package com.system.report;

public class DialogDownloadCompleteStrategy implements DownloadCompleteStrategy {
    @Override
    public void showDownloadCompleteMessage() {
        javafx.application.Platform.runLater(() -> {
            new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.INFORMATION,
                    "Download complete"
            ).showAndWait();
        });
    }
}
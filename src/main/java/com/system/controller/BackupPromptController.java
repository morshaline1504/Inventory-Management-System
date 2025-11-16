//package com.system.controller;
//
//import com.system.model.Database;
//import javafx.application.Platform;
//import javafx.scene.control.Alert;
//import javafx.scene.control.TextInputDialog;
//
//import java.util.List;
//import java.util.Optional;
//import java.util.function.Consumer;
//
//public class BackupPromptController {
//
//    public static void showBackupPromptWithTimeRange(Consumer<String> callback) {
//        Platform.runLater(() -> {
//            TextInputDialog dialog = new TextInputDialog("2h");
//            dialog.setTitle("Database Backup Data");
//            dialog.setHeaderText("Enter Time Range for Backup Data");
//            dialog.setContentText("Time Range (e.g., 2h, 30m, 1d):");
//
//            Optional<String> result = dialog.showAndWait();
//            result.ifPresent(timeRange -> {
//                if (!timeRange.isBlank()) {
//                    callback.accept(timeRange.trim());
//                }
//            });
//        });
//    }
//
//    public static void showBackupData(String timeRange) {
//        Platform.runLater(() -> {
//            try {
//                List<String> data = Database.getInstance().getBackupData(timeRange);
//                if (data.isEmpty()) {
//                    new Alert(Alert.AlertType.INFORMATION, "No backup found for last " + timeRange).show();
//                    return;
//                }
//
//                StringBuilder sb = new StringBuilder();
//                data.forEach(row -> sb.append(row).append("\n"));
//
//                Alert alert = new Alert(Alert.AlertType.INFORMATION);
//                alert.setTitle("Backup Data");
//                alert.setHeaderText("Orders from last " + timeRange);
//                alert.setContentText(sb.toString());
//                alert.getDialogPane().setMinHeight(400);
//                alert.showAndWait();
//            } catch (Exception e) {
//                e.printStackTrace();
//                new Alert(Alert.AlertType.ERROR, "Failed to load backup: " + e.getMessage()).show();
//            }
//        });
//    }
//}

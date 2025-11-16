package com.system.controller;

import com.system.model.Database;
import com.system.util.Navigator;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Alert.AlertType;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DBRestoreController {

    @FXML private ListView<String> backupListView;
    @FXML private TextField timeRangeField;
    @FXML private Button backButton;
    @FXML
    private void handleLoadBackup() {
        String timeRange = timeRangeField.getText().trim();
        if (timeRange.isEmpty()) {
            showAlert("Input Required", "Please enter a time range (e.g., '2h', '1d', '30m').");
            return;
        }

        loadBackup(timeRange);
    }

    public void loadBackup(String timeRange) {
        try {
            List<String> data = getBackupData(timeRange);

            if (data == null || data.isEmpty()) {
                showAlert("No Data", "No backup data found for the given time range: " + timeRange);
                backupListView.setItems(FXCollections.observableArrayList());
            } else {
                backupListView.setItems(FXCollections.observableArrayList(data));
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Failed to load backup data: " + e.getMessage());
        }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public List<String> getBackupData(String timeRange) {
        try {
            String sqliteInterval = parseTimeRangeToSQLiteInterval(timeRange);

            String sql = """
                SELECT order_id, customer_id, customer_name, product_name, order_date, total_amount
                FROM order_backup
                WHERE backup_time >= datetime('now', ?)
                ORDER BY order_date DESC
            """;

            try (PreparedStatement stmt = Database.getInstance().getConnection().prepareStatement(sql)) {
                stmt.setString(1, sqliteInterval);
                ResultSet rs = stmt.executeQuery();

                List<String> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(String.format("OrderID: %d | Customer: %s | Product: %s | Date: %s | Total: %.2f",
                            rs.getInt("order_id"),
                            rs.getString("customer_name"),
                            rs.getString("product_name"),
                            rs.getString("order_date"),
                            rs.getDouble("total_amount")));
                }
                return rows;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    private String parseTimeRangeToSQLiteInterval(String input) {
        input = input.trim().toLowerCase();
        if (input.endsWith("h")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " hours";
        } else if (input.endsWith("m")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " minutes";
        } else if (input.endsWith("d")) {
            String num = input.replaceAll("[^0-9]", "");
            return "-" + num + " days";
        } else {
            return "-24 hours";
        }
    }

    @FXML
    private void handleBack() {
        try {

            var resource = DBRestoreController.class.getResource("/com/system/owner_dashboard.fxml");
            if (resource == null) {
                showAlert("Resource Error", "owner_dashboard.fxml not found in resources/com/system. Please check the filename and path.");
                return;
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            javafx.stage.Stage stage = (javafx.stage.Stage) backButton.getScene().getWindow();
            stage.getScene().setRoot(root);

        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Loading Error", "Failed to load the dashboard: " + e.getMessage());
        }
    }


}

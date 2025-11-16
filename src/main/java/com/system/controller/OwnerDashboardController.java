package com.system.controller;

import com.system.Session;
import com.system.model.Database;
import com.system.util.Navigator;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class OwnerDashboardController {

    @FXML private TextArea backupTextArea;

    @FXML
    private void openProductView() throws IOException {
        Navigator.push("/com/system/product.fxml");
    }

    @FXML
    private void openCustomerView() throws IOException {
        Navigator.push("/com/system/customer.fxml");
    }

    @FXML
    private void openOrderView() throws IOException {
        Navigator.push("/com/system/order.fxml");
    }

    @FXML
    private void openEmployeeView() throws IOException {
        Navigator.push("/com/system/employee_management.fxml");
    }

    @FXML
    private void openSalesReportView() throws IOException {
        Navigator.push("/com/system/sales_report.fxml");
    }
    @FXML
    private void handleLogoutButton() throws IOException {
        Session.clear();
        Navigator.push("/com/system/login.fxml");
    }


    @FXML
    private void promptBackupYN() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Database Backup");
        alert.setHeaderText("Do you want to see DB backup?");
        alert.setContentText("Click Yes to show backup data or No to skip.");

        ButtonType yesBtn = new ButtonType("Yes");
        ButtonType noBtn = new ButtonType("No");

        alert.getButtonTypes().setAll(yesBtn, noBtn);
        Optional<ButtonType> result = alert.showAndWait();

        if (result.isPresent() && result.get() == yesBtn) {

            TextInputDialog timeDialog = new TextInputDialog("10m");
            timeDialog.setTitle("Backup Time Range");
            timeDialog.setHeaderText("Enter time range (e.g., 10m, 2h, 1d):");
            timeDialog.setContentText("Format: <number><unit> (m=minutes, h=hours, d=days)");

            Optional<String> timeInput = timeDialog.showAndWait();
            timeInput.ifPresent(this::showBackupData);
        }
    }

    private void showBackupData(String timeParam) {
        Database db = Database.getInstance();

        timeParam = timeParam.trim().toLowerCase();

        if (!timeParam.matches("\\d+\\s*[mhd]")) {
            backupTextArea.setText("Invalid format! Use: number + unit (m=minutes, h=hours, d=days)");
            return;
        }

        String dbParam = timeParam.replaceAll("m", " minutes")
                .replaceAll("h", " hours")
                .replaceAll("d", " days");

        db.backupOrders(dbParam);
        List<String> backupData = db.getBackupData(dbParam);

        if (backupData.isEmpty()) {
            backupTextArea.setText("No backup found for the past " + dbParam + ".");
        } else {
            backupTextArea.setText(String.join("\n", backupData));
        }
    }

    @FXML
    private void openBackupFolder() {
        try {
            Path backupDir = Path.of("backup/");
            if (!backupDir.toFile().exists()) {
                backupTextArea.setText("Backup folder does not exist.");
                return;
            }
            Desktop.getDesktop().open(backupDir.toFile());
        } catch (IOException e) {
            e.printStackTrace();
            backupTextArea.setText("Cannot open backup folder.");
        }
    }
}
package com.system.controller;

import com.system.App;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import com.system.model.Database;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void handleLoginOwner() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        Database db = Database.getInstance();

        String role = db.authenticateUser(username, password, "OWNER");

        if (role == null || !role.equalsIgnoreCase("OWNER")) {
            errorLabel.setText("Invalid owner credentials!");
            return;
        }

        com.system.Session.setRole("OWNER");
        App.load("/com/system/owner_dashboard.fxml");
    }

    @FXML
    private void handleLoginEmployee() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        Database db = Database.getInstance();

        String role = db.authenticateUser(username, password, "EMPLOYEE");

        if (role == null || !role.equalsIgnoreCase("EMPLOYEE")) {
            errorLabel.setText("Invalid employee credentials!");
            return;
        }

        com.system.Session.setRole("EMPLOYEE");
        App.load("/com/system/employee_dashboard.fxml");
    }
}




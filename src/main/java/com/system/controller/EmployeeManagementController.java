
package com.system.controller;

import com.system.model.Database;
import com.system.model.Employee;
import com.system.util.Navigator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.*;

public class EmployeeManagementController {

    @FXML private TextField nameField, phoneField, addressField;
    @FXML private TableView<Employee> employeeTable;
    @FXML private TableColumn<Employee, Integer> idColumn;
    @FXML private TableColumn<Employee, String> nameColumn;
    @FXML private TableColumn<Employee, String> phoneColumn;
    @FXML private TableColumn<Employee, String> addressColumn;

    private final ObservableList<Employee> employeeList = FXCollections.observableArrayList();


    private final Connection conn;

    public EmployeeManagementController() {
        Connection temp = null;
        try {
            temp = Database.getInstance().getConnection();
        } catch (Exception e) { // general Exception is fine
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "Cannot connect to database: " + e.getMessage());
            alert.showAndWait();
        }
        conn = temp;
    }


    @FXML
    private void initialize() {

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        addressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));

        employeeTable.setItems(employeeList);
        loadEmployees();
    }

    private void loadEmployees() {
        employeeList.clear();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM employees WHERE status='hired'")) {
            while (rs.next()) {
                employeeList.add(new Employee(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("address"),
                        rs.getString("status")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddEmployee() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String address = addressField.getText().trim();

        // Validation
        if (name.isEmpty()) {
            showAlert("Name field cannot be empty.");
            nameField.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            showAlert("Phone field cannot be empty.");
            phoneField.requestFocus();
            return;
        }

        if (!phone.matches("\\d{11}")) {
            showAlert("Please enter a valid phone number (11 digits).");
            phoneField.requestFocus();
            return;
        }
        if (address.isEmpty()) {
            showAlert("Address field cannot be empty.");
            addressField.requestFocus();
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO employees (name, phone, address, status) VALUES (?, ?, ?, 'hired')")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, address);
            ps.executeUpdate();
            loadEmployees();

            nameField.clear();
            phoneField.clear();
            addressField.clear();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Failed to add employee. Please try again.");
        }
    }


    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }


    @FXML
    private void handleDeleteEmployee() {
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE employees SET status='removed' WHERE id=?")) {
            ps.setInt(1, selected.getId());
            ps.executeUpdate();
            loadEmployees();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    @FXML
    private void goBack() {
        Navigator.pop();
    }
}

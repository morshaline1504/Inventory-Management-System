package com.system.controller;

import com.system.Session;
import com.system.model.Customer;
import com.system.model.Database;
import com.system.util.Navigator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CustomerController {

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TableView<Customer> customerTable;
    @FXML private TableColumn<Customer, Integer> idColumn;
    @FXML private TableColumn<Customer, String> nameColumn;
    @FXML private TableColumn<Customer, String> phoneColumn;
    @FXML private TableColumn<Customer, String> emailColumn;
    @FXML private VBox formBox;
    @FXML private Button deleteButton;

    private final Connection conn;
    private final ObservableList<Customer> customerList = FXCollections.observableArrayList();
    private boolean isEmployee;

    public CustomerController() {
        Connection temp = null;
        try {
            temp = Database.getInstance().getConnection();
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Cannot connect to database: " + e.getMessage()).showAndWait();
        }
        conn = temp;
    }

    @FXML
    public void initialize() {
        isEmployee = "employee".equalsIgnoreCase(Session.getRole());
        configureTable();
        loadCustomers();
        applyRole();
    }

    private void configureTable() {
        idColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getId()).asObject());
        nameColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
        phoneColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getPhone()));
        emailColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getEmail()));
        customerTable.setItems(customerList);
    }

    private void applyRole() {
        if (!isEmployee && formBox != null) {
            formBox.setManaged(false);
            formBox.setVisible(false);
        }
        if (!isEmployee && deleteButton != null) {
            deleteButton.setDisable(true);
        }
    }

    private void loadCustomers() {
        customerList.clear();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM customers");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customerList.add(new Customer(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("email")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddCustomer() {
        if (!isEmployee) return;

        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (name.isEmpty() || phone.isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Name and Phone are required").show();
            return;
        }

        if (!phone.matches("\\d{11}")) {
            new Alert(Alert.AlertType.ERROR, "Enter a valid phone number (11 digits)").show();
            return;
        }

        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO customers (name, phone, email) VALUES (?, ?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, email);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not save customer: " + e.getMessage()).show();
            return;
        }

        loadCustomers();
        nameField.clear();
        phoneField.clear();
        emailField.clear();
    }

    @FXML
    private void handleDeleteCustomer() {
        if (!isEmployee) return;

        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a customer to delete").show();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete customer: " + selected.getName() + "?", ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM customers WHERE id=?")) {
            ps.setInt(1, selected.getId());
            ps.executeUpdate();
            loadCustomers();
            new Alert(Alert.AlertType.INFORMATION, "Customer deleted successfully").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to delete customer: " + e.getMessage()).show();
        }
    }

    @FXML
    private void goBack() {
        Navigator.pop();
    }
}
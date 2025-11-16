package com.system.controller;

import com.system.model.Product;
import com.system.model.Database;
import com.system.util.Navigator;

import com.system.Session;
import com.system.observer.Observer;
import com.system.observer.Subject;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductController implements Subject {

    @FXML private TextField nameField, descriptionField, priceField, stockField;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, Number> serialColumn;
    @FXML private TableColumn<Product, Integer> idColumn;
    @FXML private TableColumn<Product, String> nameColumn;
    @FXML private TableColumn<Product, String> descColumn;
    @FXML private TableColumn<Product, Double> priceColumn;
    @FXML private TableColumn<Product, Integer> stockColumn;
    @FXML private VBox formBox;

    private final ObservableList<Product> productList = FXCollections.observableArrayList();
    private final Connection conn;

    private boolean isOwner;

    private final List<Observer> observerList = new ArrayList<>();

    public ProductController() {
        Connection tempConn = null;
        try {
            tempConn = Database.getInstance().getConnection();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Cannot connect to DB: " + e.getMessage());
        }
        conn = tempConn;
    }

    @FXML
    public void initialize() {
        isOwner = "owner".equalsIgnoreCase(Session.getRole());

        serialColumn.setCellValueFactory(col ->
                new ReadOnlyObjectWrapper<>(productTable.getItems().indexOf(col.getValue()) + 1));

        idColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getId()).asObject());
        nameColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getName()));
        descColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getDescription()));
        priceColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleDoubleProperty(c.getValue().getPrice()).asObject());
        stockColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getStock()).asObject());

        this.registerObserver(NotificationController.getInstance());

        loadProducts();
        productTable.setEditable(false);
        applyRole();
    }

    private void applyRole() {
        if (!isOwner && formBox != null) {
            formBox.setManaged(false);
            formBox.setVisible(false);
        }
    }

    private void loadProducts() {
        productList.clear();
        String query = "SELECT * FROM products";

        try (PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getDouble("price"),
                        rs.getInt("stock")
                );
                productList.add(product);

                if (product.getStock() <=  0) {
                    notifyObservers("Product \"" + product.getName() + "\" has stock 0!");
                }

            }

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
            e.printStackTrace();
        }

        productTable.setItems(productList);
    }

    @FXML
    private void handleAddProduct() {
        if (!isOwner) return;

        String name = nameField.getText();
        String desc = descriptionField.getText();
        double price;
        int stock;

        try {
            price = Double.parseDouble(priceField.getText());
            stock = Integer.parseInt(stockField.getText());
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid Input", "Price and Stock must be numeric.");
            return;
        }

        String insertQuery = "INSERT INTO products (name, description, price, stock) VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(insertQuery)) {
            ps.setString(1, name);
            ps.setString(2, desc);
            ps.setDouble(3, price);
            ps.setInt(4, stock);
            ps.executeUpdate();

        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
            e.printStackTrace();
            return;
        }

        loadProducts();
        clearForm();
    }

    @FXML
    private void handleDeleteProduct() {
        if (!isOwner) return;

        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a product to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle("Confirm Delete");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                String deleteQuery = "DELETE FROM products WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(deleteQuery)) {
                    ps.setInt(1, selected.getId());
                    int affected = ps.executeUpdate();
                    if (affected > 0) {
                        productList.remove(selected);
                        loadProducts();
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Error", "Delete failed.");
                    }
                } catch (SQLException e) {
                    showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }

    @FXML
    private void goBack() {
        Navigator.pop();
    }

    private void clearForm() {
        nameField.clear();
        descriptionField.clear();
        priceField.clear();
        stockField.clear();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @Override
    public void registerObserver(Observer o) {
        observerList.add(o);
    }

    @Override
    public void removeObserver(Observer o) {
        observerList.remove(o);
    }

    @Override
    public void notifyObservers(String message) {
        for (Observer o : observerList) {
            o.update(message);
        }
    }
}
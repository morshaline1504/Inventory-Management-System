package com.system.controller;

import com.system.Session;
import com.system.model.*;
import com.system.util.Navigator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class OrderController {

    private final Database database = Database.getInstance();
    private final ObservableList<Order> orders = FXCollections.observableArrayList();
    private final ObservableList<OrderItem> currentItems = FXCollections.observableArrayList();
    private boolean isOwner;
    private boolean isEmployee;
    private static final DateTimeFormatter DB_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private OrderDraftMemento currentDraftMemento;

    @FXML private TableView<Order> orderTable;
    @FXML private TableColumn<Order, Integer> orderIdColumn;
    @FXML private TableColumn<Order, Integer> customerIdColumn;
    @FXML private TableColumn<Order, String> customerNameColumn;
    @FXML private TableColumn<Order, String> productNameColumn;
    @FXML private TableColumn<Order, LocalDateTime> orderDateColumn;
    @FXML private TableColumn<Order, Double> totalAmountColumn;
    @FXML private ComboBox<String> customerCombo, productCombo;
    @FXML private TextField quantityField;
    @FXML private Label totalLabel, grandTotalLabel;
    @FXML private VBox formBox;
    @FXML private Button addItemButton, createOrderButton, deleteOrderButton,
            saveDraftButton, finalizeDraftButton, nextCustomerButton, backupDatabaseButton;
    @FXML private ListView<OrderItem> orderItemsList;

    @FXML
    public void initialize() {
        isOwner = "owner".equalsIgnoreCase(Session.getRole());
        isEmployee = "employee".equalsIgnoreCase(Session.getRole());
        setupTableColumns();
        orderItemsList.setItems(currentItems);
        if (isEmployee) {
            loadCustomers();
            loadProducts();
            setupEmployeeActions();
        } else if (isOwner) {
            disableFormForOwner();
        }
        loadOrders();
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));

        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        productNameColumn.setCellValueFactory(new PropertyValueFactory<>("productNames"));
        orderDateColumn.setCellValueFactory(new PropertyValueFactory<>("orderDate"));
        totalAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
    }

    private void setupEmployeeActions() {
        addItemButton.setOnAction(e -> addItemToOrder());
        createOrderButton.setOnAction(e -> handleCreateSale());
        deleteOrderButton.setOnAction(e -> handleDeleteOrder());
        saveDraftButton.setOnAction(e -> handleSaveDraft());
        finalizeDraftButton.setOnAction(e -> finalizeDraft());
        nextCustomerButton.setOnAction(e -> handleNextCustomer());
        customerCombo.setOnAction(e -> onCustomerSelected());
    }

    private void disableFormForOwner() {
        formBox.setManaged(false);
        formBox.setVisible(false);
        addItemButton.setDisable(true);
        createOrderButton.setDisable(true);
        deleteOrderButton.setDisable(true);
        saveDraftButton.setDisable(true);
        finalizeDraftButton.setDisable(true);
        nextCustomerButton.setDisable(true);
        if (backupDatabaseButton != null) {
            backupDatabaseButton.setDisable(true);
        }
    }

    private void loadOrders() {
        orders.clear();
        double grandTotal = 0;
        String sql = """
            SELECT o.id, o.customer_id, c.name AS customer_name, o.order_date,
                   (SELECT SUM(quantity*price) FROM order_items WHERE order_id = o.id) AS total
            FROM orders o
            JOIN customers c ON o.customer_id = c.id
            WHERE o.is_draft = 0
            ORDER BY o.order_date DESC
        """;
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = new Order(
                        rs.getInt("id"),
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        LocalDateTime.parse(rs.getString("order_date"), DB_FMT),
                        rs.getDouble("total"),
                        getProductNamesForOrder(rs.getInt("id"))
                );
                orders.add(o);
                grandTotal += o.getTotalAmount();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        orderTable.setItems(orders);
        grandTotalLabel.setText(String.format("Grand Total: $%.2f", grandTotal));
    }

    @FXML
    private void handleDeleteOrder() {
        if (!checkEmployee()) return;
        Order sel = orderTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert("Please select an order to delete."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete Order #" + sel.getId() + "?", ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try (Connection conn = database.getConnection()) {
            conn.setAutoCommit(false);
            try {

                String query = "SELECT product_id, quantity FROM order_items WHERE order_id=?";
                try (PreparedStatement ps = conn.prepareStatement(query)) {
                    ps.setInt(1, sel.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) updateProductStock(rs.getInt("product_id"), rs.getInt("quantity"));
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM order_items WHERE order_id=?")) {
                    ps.setInt(1, sel.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM orders WHERE id=?")) {
                    ps.setInt(1, sel.getId());
                    ps.executeUpdate();
                }
                conn.commit();
                loadOrders();
                showAlert("Order deleted successfully!");
            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
                showAlert("Delete failed: " + ex.getMessage());
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { e.printStackTrace(); showAlert("Database error: " + e.getMessage()); }
    }

    @FXML
    private void finalizeDraft() {
        if (!checkEmployee()) return;
        Order sel = orderTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert("Please select a draft to finalize."); return; }
        try {
            if (currentDraftMemento == null) {
                currentDraftMemento = new OrderDraftMemento(sel.getCustomerId(), new ArrayList<>(currentItems));
            }
            String sqlCheck = "SELECT is_draft FROM orders WHERE id=?";
            try (PreparedStatement ps = database.getConnection().prepareStatement(sqlCheck)) {
                ps.setInt(1, sel.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt("is_draft") != 1) {
                        showAlert("Selected order is not a draft."); return;
                    }
                }
            }
            if (!checkStockForOrder(sel.getId())) {
                showAlert("Insufficient stock. Update quantities before finalizing.");
                return;
            }
            updateOrderToFinal(sel.getId());
            updateStockForOrder(sel.getId());
            showAlert("Draft finalized successfully!");
            currentDraftMemento = null;
            loadOrders();
            Executors.newSingleThreadExecutor().submit(() -> Database.getInstance().performBackup());
        } catch (Exception e) { e.printStackTrace(); showAlert("Error finalizing draft: " + e.getMessage()); }
    }

    private boolean checkStockForOrder(int orderId) throws SQLException {
        String sql = "SELECT oi.product_id, oi.quantity, p.stock FROM order_items oi JOIN products p ON oi.product_id = p.id WHERE oi.order_id=?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int qty = rs.getInt("quantity");
                    int stock = rs.getInt("stock");
                    if (qty > stock) return false;
                }
            }
        }
        return true;
    }

    private void updateOrderToFinal(int orderId) throws SQLException {
        String sql = "UPDATE orders SET is_draft = 0, order_date = ? WHERE id = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setString(1, LocalDateTime.now().format(DB_FMT));
            ps.setInt(2, orderId);
            ps.executeUpdate();
        }
    }

    private void updateStockForOrder(int orderId) throws SQLException {
        String sql = "SELECT product_id, quantity FROM order_items WHERE order_id=?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int productId = rs.getInt("product_id");
                    int qty = rs.getInt("quantity");
                    updateProductStock(productId, -qty); // subtract from stock
                }
            }
        }
    }

    private void loadCustomers() {
        customerCombo.getItems().clear();
        String sql = "SELECT id, name FROM customers";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customerCombo.getItems().add(rs.getInt("id") + " - " + rs.getString("name"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void loadProducts() {
        productCombo.getItems().clear();
        String sql = "SELECT id, name, price FROM products WHERE stock > 0";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                productCombo.getItems().add(
                        rs.getInt("id") + " - " + rs.getString("name") + " ($" + rs.getDouble("price") + ")");
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void addItemToOrder() {
        if (!checkEmployee()) return;
        if (productCombo.getValue() == null || quantityField.getText().isEmpty()) {
            showAlert("Please select a product and enter quantity");
            return;
        }
        try {
            int productId = Integer.parseInt(productCombo.getValue().split(" - ")[0]);
            int qty = Integer.parseInt(quantityField.getText());
            String sql = "SELECT name, price, stock FROM products WHERE id = ?";
            try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { showAlert("Product not found."); return; }
                    int stock = rs.getInt("stock");
                    if (stock <= 0) { showAlert("Product out of stock"); return; }
                    if (qty > stock) { showAlert("Only " + stock + " units available."); return; }
                    OrderItem item = new OrderItem(productId, rs.getString("name"), qty, rs.getDouble("price"));
                    currentItems.add(item);
                    updateTotal();
                    quantityField.clear();
                }
            }
        } catch (NumberFormatException nfe) { showAlert("Quantity must be a number"); }
        catch (SQLException e) { e.printStackTrace(); }
    }


    private void updateTotal() {
        double total = currentItems.stream().mapToDouble(OrderItem::getTotal).sum();
        totalLabel.setText(String.format("Total: $%.2f", total));
        grandTotalLabel.setText(String.format("Grand Total: $%.2f", total));
    }

    @FXML
    private void backupDatabase() {
        Executors.newSingleThreadExecutor().submit(() -> Database.getInstance().performBackup());
        showAlert("Database backup triggered (background).");
    }

    @FXML
    public void handleCreateSale() {
        if (!checkEmployee()) return;
        if (customerCombo.getValue() == null || currentItems.isEmpty()) {
            showAlert("Select customer and add items.");
            return;
        }
        try {
            int customerId = Integer.parseInt(customerCombo.getValue().split(" - ")[0]);
            String customerName = customerCombo.getValue().split(" - ")[1];
            int orderId = createOrder(customerId);
            for (OrderItem it : currentItems) {
                addOrderItem(orderId, it);
                updateProductStock(it.getProductId(), -it.getQuantity());
                OrderDataCollector.getInstance().addOrderData(customerId, customerName,
                        it.getProductId(), it.getProductName(),
                        it.getQuantity(), it.getPrice(), LocalDateTime.now());
            }
            clearOrderForm();
            loadOrders();
            showAlert("Order created successfully!");
            currentDraftMemento = null;
            Executors.newSingleThreadExecutor().submit(() -> Database.getInstance().performBackup());
        } catch (Exception e) { e.printStackTrace(); showAlert("Error: " + e.getMessage()); }
    }

    private void clearOrderForm() {
        currentItems.clear();
        customerCombo.setValue(null);
        productCombo.setValue(null);
        totalLabel.setText("Total: $0.00");
        grandTotalLabel.setText("Grand Total: $0.00");
    }

    @FXML
    private void goBack() { Navigator.pop(); }

    private boolean checkEmployee() {
        if (!isEmployee) { showAlert("Only employees can perform this action."); return false; }
        return true;
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    @FXML
    private void handleNextCustomer() {
        ObservableList<String> items = customerCombo.getItems();
        if (!items.isEmpty()) {
            int nextIndex = (customerCombo.getSelectionModel().getSelectedIndex() + 1) % items.size();
            customerCombo.getSelectionModel().select(nextIndex);
        }
    }

    @FXML
    public void handleSaveDraft() {
        if (!checkEmployee()) return;
        if (customerCombo.getValue() == null || currentItems.isEmpty()) {
            showAlert("Select customer and add items.");
            return;
        }
        try {
            int customerId = Integer.parseInt(customerCombo.getValue().split(" - ")[0]);

            currentDraftMemento = new OrderDraftMemento(customerId, new ArrayList<>(currentItems));
            Integer draftId = getExistingDraftOrderId(customerId);
            int finalDraftId = (draftId != null) ? draftId : createOrderDraft(customerId);
            if (draftId != null) deleteOrderItems(finalDraftId);
            for (OrderItem it : currentItems) addOrderItem(finalDraftId, it);
            showAlert("Draft saved successfully!");
            loadDraftOrders();
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error saving draft: " + e.getMessage());
        }
    }

    private void onCustomerSelected() {
        currentItems.clear();
        totalLabel.setText("Total: $0.00");
        if (customerCombo.getValue() == null) return;
        int customerId = Integer.parseInt(customerCombo.getValue().split(" - ")[0]);
        try {
            Integer draftId = getExistingDraftOrderId(customerId);
            if (draftId != null) {
                loadDraftOrderItems(draftId);
                currentDraftMemento = new OrderDraftMemento(customerId, new ArrayList<>(currentItems));
            }
            if (currentDraftMemento != null && currentDraftMemento.getCustomerId() == customerId) {
                restoreDraftFromMemento(currentDraftMemento);
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void restoreDraftFromMemento(OrderDraftMemento memento) {
        if (memento == null) return;
        for (String item : customerCombo.getItems()) {
            if (item.startsWith(memento.getCustomerId() + " -")) {
                customerCombo.setValue(item);
                break;
            }
        }
        currentItems.clear();
        currentItems.addAll(memento.getOrderItems());
        updateTotal();
    }

    private void loadDraftOrderItems(int orderId) throws SQLException {
        currentItems.clear();
        String sql = "SELECT oi.product_id, p.name, oi.quantity, oi.price " +
                "FROM order_items oi JOIN products p ON oi.product_id = p.id WHERE oi.order_id = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) currentItems.add(
                        new OrderItem(rs.getInt("product_id"), rs.getString("name"),
                                rs.getInt("quantity"), rs.getDouble("price")));
            }
        }
        updateTotal();
        Integer customerId = getCustomerIdForDraft(orderId);
        if (customerId != null) {
            currentDraftMemento = new OrderDraftMemento(customerId, new ArrayList<>(currentItems));
        }
    }

    private Integer getCustomerIdForDraft(int orderId) throws SQLException {
        String sql = "SELECT customer_id FROM orders WHERE id=?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("customer_id");
            }
        }
        return null;
    }

    private void loadDraftOrders() {
        orders.clear();
        String sql = """
            SELECT o.id, o.customer_id, c.name AS customer_name, o.order_date,
                   (SELECT SUM(quantity*price) FROM order_items WHERE order_id = o.id) AS total
            FROM orders o
            JOIN customers c ON o.customer_id = c.id
            WHERE o.is_draft = 1
            ORDER BY o.order_date DESC
        """;
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = new Order(
                        rs.getInt("id"),
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        LocalDateTime.parse(rs.getString("order_date"), DB_FMT),
                        rs.getDouble("total"),
                        getProductNamesForOrder(rs.getInt("id"))
                );
                orders.add(o);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        orderTable.setItems(orders);
    }

    private int createOrder(int customerId) throws SQLException {
        String sql = "INSERT INTO orders (customer_id, order_date, is_draft) VALUES (?, ?, 0)";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, LocalDateTime.now().format(DB_FMT));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Failed to create order");
    }
    private void addOrderItem(int orderId, OrderItem item) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, item.getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setDouble(4, item.getPrice());
            ps.executeUpdate();
        }
    }
    private void deleteOrderItems(int orderId) throws SQLException {
        String sql = "DELETE FROM order_items WHERE order_id=?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }
    private Integer getExistingDraftOrderId(int customerId) throws SQLException {
        String sql = "SELECT id FROM orders WHERE customer_id=? AND is_draft=1 LIMIT 1";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id") : null;
            }
        }
    }
    private int createOrderDraft(int customerId) throws SQLException {
        String sql = "INSERT INTO orders (customer_id, order_date, is_draft) VALUES (?, ?, 1)";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, customerId);
            ps.setString(2, LocalDateTime.now().format(DB_FMT));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Failed to create draft order");
    }
    public List<OrderDataCollector.CollectedOrderItem> loadFromCsv(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file);
        return lines.stream().skip(1).map(line -> {
            String[] parts = line.split(",");
            OrderDataCollector.CollectedOrderItem item = new OrderDataCollector.CollectedOrderItem();
            item.customerId = Integer.parseInt(parts[0]);
            item.customerName = parts[1];
            item.productId = Integer.parseInt(parts[2]);
            item.productName = parts[3];
            item.quantity = Integer.parseInt(parts[4]);
            item.price = Double.parseDouble(parts[5]);
            item.orderDate = LocalDateTime.parse(parts[6], DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return item;
        }).toList();
    }
    private void updateProductStock(int productId, int delta) throws SQLException {
        String sql = "UPDATE products SET stock = stock + ? WHERE id = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
    }
    private String getProductNamesForOrder(int orderId) {
        StringBuilder products = new StringBuilder();
        String sql = "SELECT p.name FROM order_items oi JOIN products p ON oi.product_id = p.id WHERE oi.order_id = ?";
        try (PreparedStatement ps = database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (products.length() > 0) products.append(", ");
                    products.append(rs.getString("name"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return products.toString();
    }
}
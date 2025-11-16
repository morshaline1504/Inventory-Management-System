package com.system.controller;

import com.system.model.Database;
import com.system.model.SaleItem;
import com.system.report.*;
import com.system.util.Navigator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SalesReportController {

    @FXML private TableView<SaleItem> salesTable;
    @FXML private TableColumn<SaleItem, String> customerColumn;
    @FXML private TableColumn<SaleItem, String> productColumn;
    @FXML private TableColumn<SaleItem, Double> priceColumn;
    @FXML private TableColumn<SaleItem, Integer> quantityColumn;
    @FXML private TableColumn<SaleItem, Double> totalColumn;
    @FXML private Label grandTotalLabel;

    private DownloadCompleteStrategy downloadCompleteStrategy = new DialogDownloadCompleteStrategy();

    private final Database database = Database.getInstance();
    private final ObservableList<SaleItem> salesData = FXCollections.observableArrayList();

    public void setDownloadCompleteStrategy(DownloadCompleteStrategy strategy) {
        this.downloadCompleteStrategy = strategy;
    }

    @FXML
    public void initialize() {
        customerColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        productColumn.setCellValueFactory(new PropertyValueFactory<>("productName"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        totalColumn.setCellValueFactory(new PropertyValueFactory<>("total"));
        loadSalesData();
        salesTable.setItems(salesData);
        updateGrandTotal();
    }

    private void loadSalesData() {
        salesData.clear();
        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT c.name AS customer_name, p.name AS product_name, oi.price, oi.quantity " +
                        "FROM order_items oi " +
                        "JOIN products p ON oi.product_id = p.id " +
                        "JOIN orders o ON oi.order_id = o.id " +
                        "JOIN customers c ON o.customer_id = c.id " +
                        "ORDER BY oi.id DESC")) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String customerName = rs.getString("customer_name");
                String productName = rs.getString("product_name");
                double price = rs.getDouble("price");
                int quantity = rs.getInt("quantity");
                salesData.add(new SaleItem(customerName, productName, price, quantity));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateGrandTotal() {
        double total = salesData.stream()
                .mapToDouble(SaleItem::getTotal)
                .sum();
        grandTotalLabel.setText(String.format("$%.2f", total));
    }

    public void refreshData() {
        loadSalesData();
        updateGrandTotal();
    }

    @FXML
    private void goBack() {
        Navigator.pop();
    }

    public void exportReportByType(String filePath, String type) throws Exception {
        ReportFormat format;
        if ("CSV".equalsIgnoreCase(type)) {
            format = new CsvReportFormat();
        } else if ("PDF".equalsIgnoreCase(type)) {
            format = new PdfReportFormat();
        } else {
            throw new IllegalArgumentException("Invalid type");
        }
        ReportGenerator generator = new SalesReportGenerator(format);
        generator.generate(salesData, filePath);
    }

    @FXML
    private void exportReport() {
        try {
            List<String> choices = List.of("CSV", "PDF");
            ChoiceDialog<String> dialog = new ChoiceDialog<>("CSV", choices);
            dialog.setTitle("Export Report");
            dialog.setHeaderText("Choose Export Format");
            dialog.setContentText("Select format:");
            Optional<String> result = dialog.showAndWait();
            if (result.isEmpty()) return;
            String format = result.get();

            String ext;
            if(format.equalsIgnoreCase("CSV")) ext = "*.csv";
            else if(format.equalsIgnoreCase("PDF")) ext = "*.pdf";
            else throw new IllegalArgumentException("Unknown format: " + format);

            FileChooser fileChooser = new FileChooser();
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(format + " files", ext));
            fileChooser.setTitle("Save Sales Report");
            Stage stage = (Stage) salesTable.getScene().getWindow();
            java.io.File file = fileChooser.showSaveDialog(stage);
            if (file == null) return;

            exportReportByType(file.getAbsolutePath(), format);


            downloadCompleteStrategy.showDownloadCompleteMessage();
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Export failed: " + ex.getMessage());
            alert.showAndWait();
            ex.printStackTrace();
        }
    }
}
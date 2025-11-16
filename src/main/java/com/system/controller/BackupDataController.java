//package com.system.controller;
//
//import com.system.model.OrderDataCollector;
//import com.system.model.OrderDataCollector.CollectedOrderItem;
//import javafx.collections.FXCollections;
//import javafx.fxml.FXML;
//import javafx.scene.control.TableColumn;
//import javafx.scene.control.TableView;
//import javafx.scene.control.TextField;
//import javafx.scene.control.cell.PropertyValueFactory;
//
//import java.time.format.DateTimeFormatter;
//import java.util.List;
//import java.util.stream.Collectors;
//
//public class BackupDataController {
//
//    @FXML private TableView<CollectedOrderItem> table;
//    @FXML private TableColumn<CollectedOrderItem, String> timeColumn;
//    @FXML private TableColumn<CollectedOrderItem, Integer> customerIdColumn;
//    @FXML private TableColumn<CollectedOrderItem, String> customerNameColumn;
//    @FXML private TableColumn<CollectedOrderItem, Integer> productIdColumn;
//    @FXML private TableColumn<CollectedOrderItem, String> productNameColumn;
//    @FXML private TableColumn<CollectedOrderItem, Integer> quantityColumn;
//    @FXML private TableColumn<CollectedOrderItem, Double> priceColumn;
//    @FXML private TextField dateSearchField;
//
//    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
//    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
//
//    @FXML
//    public void initialize() {
//
//        timeColumn.setCellValueFactory(cellData ->
//                new javafx.beans.property.SimpleStringProperty(
//                        cellData.getValue().orderDate != null
//                                ? cellData.getValue().orderDate.format(dateTimeFormatter)
//                                : ""
//                ));
//        customerIdColumn.setCellValueFactory(new PropertyValueFactory<>("customerId"));
//        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
//        productIdColumn.setCellValueFactory(new PropertyValueFactory<>("productId"));
//        productNameColumn.setCellValueFactory(new PropertyValueFactory<>("productName"));
//        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
//        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
//
//        loadAllData();
//    }
//
//    private void loadAllData() {
//        table.setItems(FXCollections.observableArrayList(OrderDataCollector.getInstance().getCollectedData()));
//    }
//
//    @FXML
//    private void searchByDate() {
//        String searchDate = dateSearchField.getText().trim();
//        List<CollectedOrderItem> data = OrderDataCollector.getInstance().getCollectedData();
//
//        if (searchDate.isEmpty()) {
//            loadAllData();
//            return;
//        }
//
//        List<CollectedOrderItem> filtered = data.stream()
//                .filter(item -> item.orderDate != null
//                        && item.orderDate.format(dateFormatter).equals(searchDate))
//                .collect(Collectors.toList());
//
//        table.setItems(FXCollections.observableArrayList(filtered));
//    }
//}

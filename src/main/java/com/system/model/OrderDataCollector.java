package com.system.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderDataCollector {
    private static OrderDataCollector instance;
    private final List<CollectedOrderItem> collectedData = new ArrayList<>();

    public static OrderDataCollector getInstance() {
        if (instance == null) instance = new OrderDataCollector();
        return instance;
    }

    public void addOrderData(int customerId, String customerName, int productId, String productName,
                             int quantity, double price, LocalDateTime orderDate) {
        collectedData.add(new CollectedOrderItem(customerId, customerName, productId, productName, quantity, price, orderDate));
    }

    public List<CollectedOrderItem> getCollectedData() { return collectedData; }

    public static class CollectedOrderItem {
        public int customerId;
        public String customerName;
        public int productId;
        public String productName;
        public int quantity;
        public double price;
        public LocalDateTime orderDate;

        public CollectedOrderItem() {}
        public CollectedOrderItem(int cid, String cname, int pid, String pname, int qty, double price, LocalDateTime date) {
            this.customerId = cid; this.customerName = cname; this.productId = pid;
            this.productName = pname; this.quantity = qty; this.price = price; this.orderDate = date;
        }
    }
}

package com.system.model;

public class SaleItem {
    private final String customer;
    private final String product;
    private final double price;
    private final int quantity;

    public SaleItem(String customer, String product, double price, int quantity) {
        this.customer = customer;
        this.product = product;
        this.price = price;
        this.quantity = quantity;
    }

    public String getCustomer() { return customer; }



    public String getCustomerName() { return customer; }

    public String getProduct() { return product; }

    public String getProductName() { return product; }
    public double getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public double getTotal() { return price * quantity; }
}
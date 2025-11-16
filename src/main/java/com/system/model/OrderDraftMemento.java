package com.system.model;

import java.io.Serializable;
import java.util.List;

public class OrderDraftMemento implements Serializable {
    private final int customerId;
    private final List<OrderItem> orderItems;

    public OrderDraftMemento(int customerId, List<OrderItem> orderItems) {
        this.customerId = customerId;
        this.orderItems = orderItems;
    }

    public int getCustomerId() {
        return customerId;
    }

    public List<OrderItem> getOrderItems() {
        return orderItems;
    }
}
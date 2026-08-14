package com.restaurant.billing.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Represents a customer's order: a collection of order items tied to a
 * table / customer, along with metadata used for billing.
 */
public class Order {

    private final int orderId;
    private final String customerName;
    private final String tableNumber;
    private final LocalDateTime createdAt;
    private final List<OrderItem> items;

    public Order(int orderId, String customerName, String tableNumber) {
        this.orderId = orderId;
        this.customerName = customerName;
        this.tableNumber = tableNumber;
        this.createdAt = LocalDateTime.now();
        this.items = new ArrayList<>();
    }

    public int getOrderId() {
        return orderId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Adds an item to the order, merging quantity if it already exists. */
    public void addItem(MenuItem menuItem, int quantity) {
        Optional<OrderItem> existing = items.stream()
                .filter(oi -> oi.getMenuItem().getId() == menuItem.getId())
                .findFirst();

        if (existing.isPresent()) {
            existing.get().addQuantity(quantity);
        } else {
            items.add(new OrderItem(menuItem, quantity));
        }
    }

    public boolean removeItem(int menuItemId) {
        return items.removeIf(oi -> oi.getMenuItem().getId() == menuItemId);
    }

    public double getSubtotal() {
        double total = 0.0;
        for (OrderItem item : items) {
            total += item.getLineTotal();
        }
        return total;
    }
}

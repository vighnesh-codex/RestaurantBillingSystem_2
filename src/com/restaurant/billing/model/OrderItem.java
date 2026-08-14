package com.restaurant.billing.model;

/**
 * Represents a line item within an order: a menu item plus a quantity.
 */
public class OrderItem {

    private final MenuItem menuItem;
    private int quantity;

    public OrderItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.quantity = quantity;
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void addQuantity(int extra) {
        this.quantity += extra;
    }

    public double getLineTotal() {
        return menuItem.getPrice() * quantity;
    }

    @Override
    public String toString() {
        return String.format("%-25s x%-3d Rs.%-8.2f = Rs.%-8.2f",
                menuItem.getName(), quantity, menuItem.getPrice(), getLineTotal());
    }
}

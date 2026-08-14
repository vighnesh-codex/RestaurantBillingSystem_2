package com.restaurant.billing.model;

/**
 * Represents a single item on the restaurant menu.
 */
public class MenuItem {

    private final int id;
    private String name;
    private String category;
    private double price;
    private boolean available;

    public MenuItem(int id, String name, String category, double price, boolean available) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.available = available;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    /** Serializes this item back to a CSV line for persistence. */
    public String toCsvLine() {
        return id + "," + name + "," + category + "," + String.format("%.2f", price) + "," + available;
    }

    @Override
    public String toString() {
        return String.format("[%d] %-25s %-12s Rs.%-8.2f %s",
                id, name, category, price, available ? "" : "(Unavailable)");
    }
}

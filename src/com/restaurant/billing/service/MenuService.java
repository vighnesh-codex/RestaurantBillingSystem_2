package com.restaurant.billing.service;

import com.restaurant.billing.model.MenuItem;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages the restaurant's menu: loading from / saving to disk, lookups,
 * and simple CRUD operations used by the admin ("Manage Menu") flow.
 */
public class MenuService {

    private final Path menuFile;
    private final Map<Integer, MenuItem> itemsById = new LinkedHashMap<>();
    private int nextId = 1;

    public MenuService(String menuFilePath) {
        this.menuFile = Paths.get(menuFilePath);
        loadMenu();
    }

    private void loadMenu() {
        if (!Files.exists(menuFile)) {
            System.out.println("Menu file not found, starting with an empty menu.");
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(menuFile)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) { // skip header row
                    firstLine = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length < 5) continue;
                int id = Integer.parseInt(parts[0].trim());
                String name = parts[1].trim();
                String category = parts[2].trim();
                double price = Double.parseDouble(parts[3].trim());
                boolean available = Boolean.parseBoolean(parts[4].trim());
                MenuItem item = new MenuItem(id, name, category, price, available);
                itemsById.put(id, item);
                nextId = Math.max(nextId, id + 1);
            }
        } catch (IOException e) {
            System.out.println("Error loading menu: " + e.getMessage());
        }
    }

    public void saveMenu() {
        try {
            if (menuFile.getParent() != null) {
                Files.createDirectories(menuFile.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(menuFile)) {
                writer.write("id,name,category,price,available");
                writer.newLine();
                for (MenuItem item : itemsById.values()) {
                    writer.write(item.toCsvLine());
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("Error saving menu: " + e.getMessage());
        }
    }

    public List<MenuItem> getAllItems() {
        return new ArrayList<>(itemsById.values());
    }

    public List<MenuItem> getAvailableItems() {
        return itemsById.values().stream()
                .filter(MenuItem::isAvailable)
                .collect(Collectors.toList());
    }

    public List<String> getCategories() {
        List<String> categories = itemsById.values().stream()
                .map(MenuItem::getCategory)
                .distinct()
                .collect(Collectors.toList());
        Collections.sort(categories);
        return categories;
    }

    public Optional<MenuItem> findById(int id) {
        return Optional.ofNullable(itemsById.get(id));
    }

    public MenuItem addItem(String name, String category, double price) {
        MenuItem item = new MenuItem(nextId++, name, category, price, true);
        itemsById.put(item.getId(), item);
        saveMenu();
        return item;
    }

    public boolean removeItem(int id) {
        boolean removed = itemsById.remove(id) != null;
        if (removed) saveMenu();
        return removed;
    }

    public boolean setAvailability(int id, boolean available) {
        MenuItem item = itemsById.get(id);
        if (item == null) return false;
        item.setAvailable(available);
        saveMenu();
        return true;
    }

    public boolean updatePrice(int id, double newPrice) {
        MenuItem item = itemsById.get(id);
        if (item == null) return false;
        item.setPrice(newPrice);
        saveMenu();
        return true;
    }
}

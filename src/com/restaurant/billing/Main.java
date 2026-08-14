package com.restaurant.billing;

import com.restaurant.billing.model.MenuItem;
import com.restaurant.billing.model.Order;
import com.restaurant.billing.service.BillingService;
import com.restaurant.billing.service.MenuService;
import com.restaurant.billing.util.ConsoleUtil;

import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the Restaurant Billing System CLI.
 *
 * Run with:  java -cp bin com.restaurant.billing.Main
 */
public class Main {

    private static final String MENU_FILE = "data/menu.csv";
    private static final String BILLS_DIR = "bills";
    private static final String SALES_LOG = "data/sales_log.csv";

    private final Scanner scanner = new Scanner(System.in);
    private final MenuService menuService = new MenuService(MENU_FILE);
    private final BillingService billingService = new BillingService(BILLS_DIR, SALES_LOG);

    private int nextOrderId = 1000;

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        printWelcome();
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = ConsoleUtil.readIntInRange(scanner, "Enter choice: ", 1, 5);
            switch (choice) {
                case 1 -> displayMenu();
                case 2 -> takeNewOrder();
                case 3 -> manageMenu();
                case 4 -> billingService.printSalesReport();
                case 5 -> running = false;
                default -> System.out.println("Invalid choice.");
            }
        }
        System.out.println("\nThank you for using Restaurant Billing System. Goodbye!");
    }

    private void printWelcome() {
        System.out.println("============================================");
        System.out.println("     RESTAURANT BILLING SYSTEM (CLI)");
        System.out.println("============================================");
    }

    private void printMainMenu() {
        System.out.println("\n--------------- MAIN MENU ---------------");
        System.out.println("1. View Menu");
        System.out.println("2. New Order / Generate Bill");
        System.out.println("3. Manage Menu (Admin)");
        System.out.println("4. Sales Report");
        System.out.println("5. Exit");
        System.out.println("------------------------------------------");
    }

    // ---------------------------------------------------------------
    // View menu
    // ---------------------------------------------------------------

    private void displayMenu() {
        List<String> categories = menuService.getCategories();
        if (categories.isEmpty()) {
            System.out.println("Menu is currently empty.");
            return;
        }
        System.out.println("\n================= MENU =================");
        for (String category : categories) {
            System.out.println("\n-- " + category + " --");
            for (MenuItem item : menuService.getAllItems()) {
                if (item.getCategory().equals(category)) {
                    System.out.println("  " + item);
                }
            }
        }
        System.out.println("==========================================");
    }

    // ---------------------------------------------------------------
    // New order / billing flow
    // ---------------------------------------------------------------

    private void takeNewOrder() {
        if (menuService.getAvailableItems().isEmpty()) {
            System.out.println("No items available to order. Please add menu items first.");
            return;
        }

        String customerName = ConsoleUtil.readNonEmptyLine(scanner, "Customer name: ");
        String tableNumber = ConsoleUtil.readNonEmptyLine(scanner, "Table number: ");

        Order order = new Order(nextOrderId++, customerName, tableNumber);

        boolean addingItems = true;
        while (addingItems) {
            displayMenu();
            int itemId = ConsoleUtil.readInt(scanner, "\nEnter Item ID to add (0 to finish): ");
            if (itemId == 0) {
                addingItems = false;
                continue;
            }
            var itemOpt = menuService.findById(itemId);
            if (itemOpt.isEmpty()) {
                System.out.println("Item ID not found.");
                continue;
            }
            MenuItem item = itemOpt.get();
            if (!item.isAvailable()) {
                System.out.println("Sorry, \"" + item.getName() + "\" is currently unavailable.");
                continue;
            }
            int qty = ConsoleUtil.readIntInRange(scanner, "Quantity for " + item.getName() + ": ", 1, 100);
            order.addItem(item, qty);
            System.out.println(qty + " x " + item.getName() + " added to order.");

            if (!ConsoleUtil.readYesNo(scanner, "Add another item?")) {
                addingItems = false;
            }
        }

        if (order.isEmpty()) {
            System.out.println("Order cancelled - no items were added.");
            return;
        }

        System.out.println("\nAvailable discount codes: " + BillingService.availableDiscountCodes());
        String discountCode = null;
        if (ConsoleUtil.readYesNo(scanner, "Apply a discount code?")) {
            String code = ConsoleUtil.readNonEmptyLine(scanner, "Enter discount code: ");
            if (BillingService.isValidDiscountCode(code)) {
                discountCode = code;
            } else {
                System.out.println("Invalid/unknown code - no discount applied.");
            }
        }

        String receipt = billingService.generateReceipt(order, discountCode);
        System.out.println("\n" + receipt);
        billingService.persistBill(order, discountCode, receipt);
        System.out.println("Bill saved to " + BILLS_DIR + "/bill_" + order.getOrderId() + ".txt");
    }

    // ---------------------------------------------------------------
    // Admin: manage menu
    // ---------------------------------------------------------------

    private void manageMenu() {
        boolean inMenu = true;
        while (inMenu) {
            System.out.println("\n----------- MANAGE MENU (ADMIN) -----------");
            System.out.println("1. Add New Item");
            System.out.println("2. Remove Item");
            System.out.println("3. Update Price");
            System.out.println("4. Toggle Availability");
            System.out.println("5. View Full Menu");
            System.out.println("6. Back to Main Menu");
            System.out.println("--------------------------------------------");
            int choice = ConsoleUtil.readIntInRange(scanner, "Enter choice: ", 1, 6);

            switch (choice) {
                case 1 -> addMenuItem();
                case 2 -> removeMenuItem();
                case 3 -> updateMenuItemPrice();
                case 4 -> toggleAvailability();
                case 5 -> displayMenu();
                case 6 -> inMenu = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void addMenuItem() {
        String name = ConsoleUtil.readNonEmptyLine(scanner, "Item name: ");
        String category = ConsoleUtil.readNonEmptyLine(scanner, "Category: ");
        double price = ConsoleUtil.readPositiveDouble(scanner, "Price: ");
        MenuItem item = menuService.addItem(name, category, price);
        System.out.println("Added: " + item);
    }

    private void removeMenuItem() {
        int id = ConsoleUtil.readInt(scanner, "Enter Item ID to remove: ");
        if (menuService.removeItem(id)) {
            System.out.println("Item removed.");
        } else {
            System.out.println("Item ID not found.");
        }
    }

    private void updateMenuItemPrice() {
        int id = ConsoleUtil.readInt(scanner, "Enter Item ID to update: ");
        if (menuService.findById(id).isEmpty()) {
            System.out.println("Item ID not found.");
            return;
        }
        double price = ConsoleUtil.readPositiveDouble(scanner, "New price: ");
        menuService.updatePrice(id, price);
        System.out.println("Price updated.");
    }

    private void toggleAvailability() {
        int id = ConsoleUtil.readInt(scanner, "Enter Item ID to toggle availability: ");
        var itemOpt = menuService.findById(id);
        if (itemOpt.isEmpty()) {
            System.out.println("Item ID not found.");
            return;
        }
        boolean newStatus = !itemOpt.get().isAvailable();
        menuService.setAvailability(id, newStatus);
        System.out.println("Item is now " + (newStatus ? "AVAILABLE" : "UNAVAILABLE") + ".");
    }
}

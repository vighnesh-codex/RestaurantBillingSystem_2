package com.restaurant.billing.service;

import com.restaurant.billing.model.Order;
import com.restaurant.billing.model.OrderItem;

import java.io.*;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Handles bill computation (tax + discounts), formatted receipt generation,
 * and persistence of bills / sales log to disk.
 */
public class BillingService {

    private static final double CGST_RATE = 0.025; // 2.5%
    private static final double SGST_RATE = 0.025; // 2.5%

    private static final Map<String, Double> DISCOUNT_CODES = new HashMap<>();
    static {
        DISCOUNT_CODES.put("WELCOME10", 0.10);
        DISCOUNT_CODES.put("FLAT50", 0.05);
        DISCOUNT_CODES.put("VIP20", 0.20);
    }

    private final Path billsDir;
    private final Path salesLog;

    public BillingService(String billsDirPath, String salesLogPath) {
        this.billsDir = Paths.get(billsDirPath);
        this.salesLog = Paths.get(salesLogPath);
        try {
            Files.createDirectories(billsDir);
            if (!Files.exists(salesLog)) {
                if (salesLog.getParent() != null) {
                    Files.createDirectories(salesLog.getParent());
                }
                Files.write(salesLog, "orderId,customer,table,dateTime,subtotal,discount,tax,total\n".getBytes());
            }
        } catch (IOException e) {
            System.out.println("Error initializing billing storage: " + e.getMessage());
        }
    }

    public static boolean isValidDiscountCode(String code) {
        return code != null && DISCOUNT_CODES.containsKey(code.toUpperCase());
    }

    public static double getDiscountRate(String code) {
        if (code == null) return 0.0;
        return DISCOUNT_CODES.getOrDefault(code.toUpperCase(), 0.0);
    }

    public static Set<String> availableDiscountCodes() {
        return DISCOUNT_CODES.keySet();
    }

    /** Computes the full bill breakdown for an order and returns it as a formatted receipt. */
    public String generateReceipt(Order order, String discountCode) {
        double subtotal = order.getSubtotal();
        double discountRate = getDiscountRate(discountCode);
        double discountAmount = subtotal * discountRate;
        double taxableAmount = subtotal - discountAmount;
        double cgst = taxableAmount * CGST_RATE;
        double sgst = taxableAmount * SGST_RATE;
        double total = taxableAmount + cgst + sgst;

        StringBuilder sb = new StringBuilder();
        String line = "------------------------------------------------------------";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

        sb.append(line).append("\n");
        sb.append("               RESTAURANT BILLING SYSTEM\n");
        sb.append(line).append("\n");
        sb.append("Order ID   : ").append(order.getOrderId()).append("\n");
        sb.append("Customer   : ").append(order.getCustomerName()).append("\n");
        sb.append("Table No.  : ").append(order.getTableNumber()).append("\n");
        sb.append("Date/Time  : ").append(order.getCreatedAt().format(fmt)).append("\n");
        sb.append(line).append("\n");
        sb.append(String.format("%-25s %-5s %-10s %-10s%n", "Item", "Qty", "Price", "Total"));
        sb.append(line).append("\n");

        for (OrderItem item : order.getItems()) {
            sb.append(String.format("%-25s %-5d Rs.%-7.2f Rs.%-7.2f%n",
                    item.getMenuItem().getName(),
                    item.getQuantity(),
                    item.getMenuItem().getPrice(),
                    item.getLineTotal()));
        }

        sb.append(line).append("\n");
        sb.append(String.format("%-42s Rs.%.2f%n", "Subtotal", subtotal));
        if (discountRate > 0) {
            sb.append(String.format("%-42s -Rs.%.2f%n",
                    "Discount (" + discountCode.toUpperCase() + " " + (int) (discountRate * 100) + "%)", discountAmount));
        }
        sb.append(String.format("%-42s Rs.%.2f%n", "CGST (2.5%)", cgst));
        sb.append(String.format("%-42s Rs.%.2f%n", "SGST (2.5%)", sgst));
        sb.append(line).append("\n");
        sb.append(String.format("%-42s Rs.%.2f%n", "GRAND TOTAL", total));
        sb.append(line).append("\n");
        sb.append("           Thank you for dining with us!\n");
        sb.append(line).append("\n");

        return sb.toString();
    }

    /** Saves the receipt text to bills/bill_<orderId>.txt and appends a row to the sales log. */
    public void persistBill(Order order, String discountCode, String receiptText) {
        Path billFile = billsDir.resolve("bill_" + order.getOrderId() + ".txt");
        try (BufferedWriter writer = Files.newBufferedWriter(billFile)) {
            writer.write(receiptText);
        } catch (IOException e) {
            System.out.println("Error saving bill file: " + e.getMessage());
        }

        double subtotal = order.getSubtotal();
        double discountRate = getDiscountRate(discountCode);
        double discountAmount = subtotal * discountRate;
        double taxableAmount = subtotal - discountAmount;
        double tax = taxableAmount * (CGST_RATE + SGST_RATE);
        double total = taxableAmount + tax;

        String row = String.join(",",
                String.valueOf(order.getOrderId()),
                order.getCustomerName().replace(",", " "),
                order.getTableNumber(),
                order.getCreatedAt().toString(),
                String.format("%.2f", subtotal),
                String.format("%.2f", discountAmount),
                String.format("%.2f", tax),
                String.format("%.2f", total)) + "\n";

        try {
            Files.write(salesLog, row.getBytes(), StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Error updating sales log: " + e.getMessage());
        }
    }

    /** Reads the sales log and prints a simple summary report. */
    public void printSalesReport() {
        if (!Files.exists(salesLog)) {
            System.out.println("No sales recorded yet.");
            return;
        }
        int orderCount = 0;
        double revenue = 0.0;

        try (BufferedReader reader = Files.newBufferedReader(salesLog)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) { firstLine = false; continue; }
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length < 8) continue;
                orderCount++;
                revenue += Double.parseDouble(parts[7]);
            }
        } catch (IOException e) {
            System.out.println("Error reading sales log: " + e.getMessage());
            return;
        }

        System.out.println("------------------------------------------");
        System.out.println("              SALES REPORT");
        System.out.println("------------------------------------------");
        System.out.printf("Total Orders  : %d%n", orderCount);
        System.out.printf("Total Revenue : Rs.%.2f%n", revenue);
        if (orderCount > 0) {
            System.out.printf("Avg. Bill     : Rs.%.2f%n", revenue / orderCount);
        }
        System.out.println("------------------------------------------");
    }
}

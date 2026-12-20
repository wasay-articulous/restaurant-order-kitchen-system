/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.model.Category;
import com.restaurant.ordersystem.model.MenuItem;
import com.restaurant.ordersystem.view.CustomerFrame;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class CustomerController implements MessageListener {
    private final CustomerFrame view;
    private int tableNumber;
    private final Map<Integer, MenuItem> menu = new LinkedHashMap<>();
    private final Map<Integer, Integer> cart = new LinkedHashMap<>();   // itemId -> qty
    private final Map<Integer, String> courseStatus = new HashMap<>();   // this table's courses -> status
    private boolean billRequested = false;

    public CustomerController(CustomerFrame view, int tableNumber) {
        this.view = view;
        this.tableNumber = tableNumber;
        ServerConnection conn = ServerConnection.getInstance();
        conn.addListener(this);
        conn.send("TABLE|" + tableNumber);
        conn.send("GET_MENU");
        conn.send("GET_ACTIVE");
    }

    public int getTableNumber() { return tableNumber; }

    // Used when a manager re-assigns this tablet to another table
    public void changeTable(int newTable) {
        tableNumber = newTable;
        cart.clear();
        resetVisit();
        view.showCart(cartLines());
        view.clearOrders();
        view.setTableNumber(newTable);
        ServerConnection.getInstance().send("TABLE|" + newTable);
        ServerConnection.getInstance().send("GET_ACTIVE");
    }

    public void addToCart(int itemId, int qty) {
        MenuItem item = menu.get(itemId);
        if (item == null) { view.showStatus("Select an item first"); return; }
        if (!item.isAvailable()) { view.showStatus(item.getName() + " is not available"); return; }
        cart.merge(itemId, qty, Integer::sum);
        view.showStatus(" ");
        view.showCart(cartLines());
    }

    public void removeFromCart(int index) {
        if (index < 0 || index >= cart.size()) return;
        Integer key = new ArrayList<>(cart.keySet()).get(index);
        cart.remove(key);
        view.showCart(cartLines());
    }

    // Sends one course per category (starters, mains, desserts, drinks)
    public void placeOrder() {
        if (cart.isEmpty()) { view.showStatus("Your cart is empty"); return; }
        // An item may have been switched off since it was added: keep the cart and say which one
        for (Integer itemId : cart.keySet()) {
            MenuItem item = menu.get(itemId);
            if (!item.isAvailable()) { view.showStatus(item.getName() + " is no longer available. Please remove it"); return; }
        }
        Map<Category, StringBuilder> byCategory = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            MenuItem item = menu.get(e.getKey());
            StringBuilder sb = byCategory.computeIfAbsent(item.getCategory(), c -> new StringBuilder());
            if (sb.length() > 0) sb.append(",");
            sb.append(e.getKey()).append(":").append(e.getValue());
        }
        for (Map.Entry<Category, StringBuilder> e : byCategory.entrySet()) {
            ServerConnection.getInstance().send("PLACE|" + tableNumber + "|" + e.getKey() + "|" + e.getValue());
        }
        cart.clear();
        view.showCart(cartLines());
        view.showStatus("Order sent!");
    }

    public void cancel(int courseId) {
        if (courseId < 0) { view.showStatus("Select an order to cancel"); return; }
        ServerConnection.getInstance().send("STATUS|" + courseId + "|CANCELLED");
    }

    public void requestBill() {
        ServerConnection.getInstance().send("BILL|" + tableNumber);
    }

    // Bill button: only when something was ordered and all of it is served or cancelled
    private void updateBillButton() {
        boolean allDone = !courseStatus.isEmpty();
        for (String st : courseStatus.values()) {
            if (!st.equals("SERVED") && !st.equals("CANCELLED")) { allDone = false; break; }
        }
        view.setBillEnabled(allDone && !billRequested);
    }

    // New customers at this table: clear everything and allow ordering again
    private void resetVisit() {
        courseStatus.clear();
        billRequested = false;
        view.setOrderingEnabled(true);
        updateBillButton();
    }

    private List<String> cartLines() {
        List<String> lines = new ArrayList<>();
        double total = 0;
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            MenuItem item = menu.get(e.getKey());
            lines.add(item.getName() + " x" + e.getValue() + "   Rs " + (item.getPrice() * e.getValue()));
            total += item.getPrice() * e.getValue();
        }
        if (!cart.isEmpty()) lines.add("Total: Rs " + total);
        return lines;
    }

    // Friendly status text for customers
    private String friendly(String status) {
        switch (status) {
            case "PLACED":    return "Sent to kitchen";
            case "PREPARING": return "Being prepared";
            case "READY":     return "Ready";
            case "SERVING":   return "On its way";
            case "SERVED":    return "Served";
            case "CANCELLED": return "Cancelled";
            default:          return status;
        }
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "MENU": {        // id,name,price,category,needsPrep,available;...
                menu.clear();
                for (String entry : p[1].split(";")) {
                    if (entry.isBlank()) continue;
                    String[] f = entry.split(",");
                    menu.put(Integer.parseInt(f[0]), new MenuItem(Integer.parseInt(f[0]),
                            URLDecoder.decode(f[1], StandardCharsets.UTF_8),   // name is URL-encoded
                            Double.parseDouble(f[2]), Category.valueOf(f[3]),
                            Boolean.parseBoolean(f[4]), Boolean.parseBoolean(f[5])));
                }
                view.showMenu(new ArrayList<>(menu.values()));
                break;
            }
            case "MENU_UPDATE": { // itemId|available
                MenuItem item = menu.get(Integer.parseInt(p[1]));
                if (item != null) {
                    item.setAvailable(Boolean.parseBoolean(p[2]));
                    view.showMenu(new ArrayList<>(menu.values()));
                }
                break;
            }
            case "COURSE_NEW":    // id|table|category|status|needsPrep|items
                if (Integer.parseInt(p[2]) == tableNumber) {
                    courseStatus.put(Integer.parseInt(p[1]), p[4]);
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), p[3], p[6], friendly(p[4]));
                    updateBillButton();
                }
                break;
            case "COURSE_UPDATE": // id|table|status|category|items
                if (Integer.parseInt(p[2]) == tableNumber) {
                    courseStatus.put(Integer.parseInt(p[1]), p[3]);
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), p[4], p[5], friendly(p[3]));
                    updateBillButton();
                }
                break;
            case "BILL_REQUEST":  // table (server accepted the bill request)
                if (Integer.parseInt(p[1]) == tableNumber) {
                    billRequested = true;
                    view.setOrderingEnabled(false);
                    updateBillButton();
                    view.showStatus("A waiter is bringing your bill");
                }
                break;
            case "TABLE_CLOSED":  // table|total
                if (Integer.parseInt(p[1]) == tableNumber) {
                    view.clearOrders();
                    resetVisit();
                    view.showThankYou(Double.parseDouble(p[2]));
                }
                break;
            case "ERROR":
                view.showStatus(p[1]);
                break;
            case "DISCONNECTED":
                view.showStatus("Lost connection to server");
                break;
        }
    }
}
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.view.ManagerFrame;

public class ManagerController implements MessageListener {
    private final ManagerFrame view;

    public ManagerController(ManagerFrame view) {
        this.view = view;
        ServerConnection conn = ServerConnection.getInstance();
        conn.addListener(this);
        conn.send("GET_ACTIVE");
        conn.send("GET_TABLES");
        conn.send("LIST_STAFF");
    }

    private void send(String msg) {
        view.showStatus(" ");
        ServerConnection.getInstance().send(msg);
    }

    public void endTable(Integer tableNumber) {
        if (tableNumber == null) { view.showStatus("Pick a table first"); return; }
        send("CLOSE|" + tableNumber);
    }

    public void addStaff(String username, String password, String role) {
        if (username.isBlank() || password.isBlank()) {
            view.showStatus("Enter a username and password");
            return;
        }
        if (username.contains("|") || password.contains("|") || username.contains(",") || username.contains(";")) {
            view.showStatus("Username/password can't contain | , ;");
            return;
        }
        send("ADD_STAFF|" + username.trim() + "|" + password + "|" + role);
        view.clearStaffForm();
    }

    public void deleteStaff(int staffId) {
        if (staffId < 0) { view.showStatus("Select a staff member first"); return; }
        send("DELETE_STAFF|" + staffId);
    }

    public void addTable(String text) {
        try {
            send("ADD_TABLE|" + Integer.parseInt(text.trim()));
            view.clearTableForm();
        } catch (NumberFormatException e) {
            view.showStatus("Enter a table number");
        }
    }

    public void deleteTable(Integer tableNumber) {
        if (tableNumber == null) { view.showStatus("Select a table first"); return; }
        send("DELETE_TABLE|" + tableNumber);
    }

    private boolean isActive(String status) {
        return !status.equals("SERVED") && !status.equals("CANCELLED");
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "COURSE_NEW":    // id|table|category|status|needsPrep|items
                if (isActive(p[4])) {
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3], p[6], p[4]);
                }
                break;
            case "COURSE_UPDATE": // id|table|status|category|items
                if (isActive(p[3])) {
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[4], p[5], p[3]);
                } else {
                    view.removeCourse(Integer.parseInt(p[1]));
                }
                break;
            case "BILL_REQUEST":
                view.addBillRequest(Integer.parseInt(p[1]));
                break;
            case "TABLE_CLOSED":
                view.tableClosed(Integer.parseInt(p[1]), Double.parseDouble(p[2]));
                break;
            case "TABLES":
                view.setTables(p[1]);
                break;
            case "STAFF_LIST":    // id,username,role;...
                view.clearStaff();
                for (String entry : p[1].split(";")) {
                    if (entry.isBlank()) continue;
                    String[] f = entry.split(",");
                    view.addStaff(Integer.parseInt(f[0]), f[1], f[2]);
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
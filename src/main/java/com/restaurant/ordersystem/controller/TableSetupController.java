/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.client.TableConfig;
import com.restaurant.ordersystem.view.TableSetupDialog;

// One-time tablet setup: a manager logs in and picks this tablet's table number
public class TableSetupController implements MessageListener {
    private final TableSetupDialog view;
    private Integer pendingTable;

    public TableSetupController(TableSetupDialog view) {
        this.view = view;
        ServerConnection.getInstance().addListener(this);
        ServerConnection.getInstance().send("GET_TABLES");
    }

    public void confirm(String username, String password, Integer table) {
        if (table == null) { view.showStatus("Pick a table"); return; }
        if (username.isBlank() || password.isBlank()) { view.showStatus("Manager login required"); return; }
        if (username.contains("|") || password.contains("|")) { view.showStatus("Invalid characters"); return; }
        pendingTable = table;
        ServerConnection.getInstance().send("LOGIN|" + username + "|" + password);
    }

    public void close() {
        ServerConnection.getInstance().removeListener(this);
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "TABLES":
                view.setTables(p[1]);
                break;
            case "LOGIN_FAIL":
                view.showStatus("Wrong username or password");
                break;
            case "LOGIN_OK":
                // The tablet must not stay logged in as staff
                ServerConnection.getInstance().send("LOGOUT");
                if (p[1].equals("MANAGER") && pendingTable != null) {
                    TableConfig.save(pendingTable);
                    close();
                    view.done(pendingTable);
                } else {
                    view.showStatus("Only a manager can set up a tablet");
                }
                break;
            case "ERROR":   // e.g. the database is down during the manager login
                view.showStatus(p[1]);
                break;
            case "DISCONNECTED":
                view.showStatus("Lost connection to server");
                break;
        }
    }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.view.LoginFrame;

public class LoginController implements MessageListener {
    private final LoginFrame view;

    public LoginController(LoginFrame view) {
        this.view = view;
        ServerConnection.getInstance().addListener(this);
    }

    public void login(String username, String password) {
        if (username.isBlank() || password.isBlank()) {
            view.showStatus("Enter username and password");
            return;
        }
        if (username.contains("|") || password.contains("|")) {
            view.showStatus("Invalid characters");
            return;
        }
        ServerConnection.getInstance().send("LOGIN|" + username + "|" + password);
    }

    @Override
    public void onMessage(String message) {
        if (message.equals("LOGIN_FAIL")) {
            view.showStatus("Wrong username or password");
        } else if (message.startsWith("LOGIN_OK|")) {
            String[] p = message.split("\\|");
            ServerConnection.getInstance().removeListener(this);
            view.openRoleScreen(p[1], p[2]);   // role, username
        } else if (message.startsWith("ERROR|")) {
            view.showStatus(message.substring(6));   // e.g. the database is down
        } else if (message.equals("DISCONNECTED")) {
            view.showStatus("Lost connection to server");
        }
    }
}

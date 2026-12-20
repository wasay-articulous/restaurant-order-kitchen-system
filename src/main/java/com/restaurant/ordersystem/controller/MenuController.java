/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.view.MenuPanel;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

// Shared by the kitchen and manager screens: switch menu items on/off
public class MenuController implements MessageListener {
    private final MenuPanel view;

    public MenuController(MenuPanel view) {
        this.view = view;
        ServerConnection.getInstance().addListener(this);
        ServerConnection.getInstance().send("GET_MENU");
    }

    public void toggle(int itemId, boolean currentlyAvailable) {
        if (itemId < 0) return;
        ServerConnection.getInstance().send("AVAILABLE|" + itemId + "|" + !currentlyAvailable);
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "MENU":          // id,name,price,category,needsPrep,available;...
                view.clear();
                for (String entry : p[1].split(";")) {
                    if (entry.isBlank()) continue;
                    String[] f = entry.split(",");
                    view.addItem(Integer.parseInt(f[0]), URLDecoder.decode(f[1], StandardCharsets.UTF_8),   // name is URL-encoded
                                 f[3], Double.parseDouble(f[2]),
                                 Boolean.parseBoolean(f[5]));
                }
                break;
            case "MENU_UPDATE":   // itemId|available
                view.setAvailable(Integer.parseInt(p[1]), Boolean.parseBoolean(p[2]));
                break;
        }
    }
}

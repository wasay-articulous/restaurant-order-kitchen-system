/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.view.KitchenFrame;

public class KitchenController implements MessageListener {
    private final KitchenFrame view;

    public KitchenController(KitchenFrame view) {
        this.view = view;
        ServerConnection.getInstance().addListener(this);
        ServerConnection.getInstance().send("GET_ACTIVE");  // load current orders
    }

    public void changeStatus(int courseId, String status) {
        if (courseId < 0) {
            view.showStatus("Select an order first");
            return;
        }
        view.showStatus(" ");
        ServerConnection.getInstance().send("STATUS|" + courseId + "|" + status);
    }

    // Kitchen only cares about courses that are Placed or Preparing
    private boolean isKitchenStatus(String s) {
        return s.equals("PLACED") || s.equals("PREPARING");
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "COURSE_NEW":   // id|table|category|status|needsPrep|items
                if (isKitchenStatus(p[4])) {
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3], p[6], p[4]);
                }
                break;
            case "COURSE_UPDATE": // id|table|status
                if (isKitchenStatus(p[3])) view.updateStatus(Integer.parseInt(p[1]), p[3]);
                else view.removeCourse(Integer.parseInt(p[1]));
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

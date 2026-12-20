/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.controller;

import com.restaurant.ordersystem.client.MessageListener;
import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.view.WaiterFrame;

public class WaiterController implements MessageListener {
    private final WaiterFrame view;

    public WaiterController(WaiterFrame view) {
        this.view = view;
        ServerConnection.getInstance().addListener(this);
        ServerConnection.getInstance().send("GET_ACTIVE");
        ServerConnection.getInstance().send("GET_TABLES");
    }

    public void changeStatus(int courseId, String status) {
        if (courseId < 0) {
            view.showStatus("Select an order first");
            return;
        }
        view.showStatus(" ");
        ServerConnection.getInstance().send("STATUS|" + courseId + "|" + status);
    }

    public void endTable(Integer tableNumber) {
        if (tableNumber == null) {
            view.showStatus("Pick a table first");
            return;
        }
        view.showStatus(" ");
        ServerConnection.getInstance().send("CLOSE|" + tableNumber);
    }

    // Waiter only cares about food that's Ready or being served
    private boolean isWaiterStatus(String s) {
        return s.equals("READY") || s.equals("SERVING");
    }

    @Override
    public void onMessage(String message) {
        String[] p = message.split("\\|", -1);
        switch (p[0]) {
            case "COURSE_NEW":    // id|table|category|status|needsPrep|items
                if (isWaiterStatus(p[4])) {
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3], p[6], p[4]);
                }
                break;
            case "COURSE_UPDATE": // id|table|status|category|items
                if (isWaiterStatus(p[3])) {
                    view.addOrUpdateCourse(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[4], p[5], p[3]);
                } else {
                    view.removeCourse(Integer.parseInt(p[1]));
                }
                break;
            case "TABLES":        // 1,2,3,4
                view.setTables(p[1]);
                break;
            case "BILL_REQUEST":  // table
                view.addBillRequest(Integer.parseInt(p[1]));
                break;
            case "TABLE_CLOSED":  // table|total
                view.tableClosed(Integer.parseInt(p[1]), Double.parseDouble(p[2]));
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

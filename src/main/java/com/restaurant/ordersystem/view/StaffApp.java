/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.client.ServerConnection;
import javax.swing.JOptionPane;

// Launcher for staff screens (manager, kitchen, waiter)
public class StaffApp {
    public static void main(String[] args) {
        try {
            ServerConnection.getInstance().connect();
                        // If this account gets deleted while logged in, close the app
            ServerConnection.getInstance().addListener(message -> {
                if (message.equals("FORCED_LOGOUT")) {
                    JOptionPane.showMessageDialog(null, "Your account was removed by the manager.");
                    System.exit(0);
                }
            });
            java.awt.EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Can't reach the server. Is it running?");
        }
    }
}

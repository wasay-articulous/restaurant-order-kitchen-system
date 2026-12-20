/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.client.ServerConnection;
import com.restaurant.ordersystem.client.TableConfig;
import javax.swing.*;

// Launcher for a customer tablet
public class CustomerApp {
    public static void main(String[] args) {
        try {
            ServerConnection.getInstance().connect();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Can't reach the server. Is it running?");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            int table = TableConfig.load();
            if (table <= 0) {
                // First launch: a manager sets which table this tablet is
                table = new TableSetupDialog(null).showAndWait();
                if (table <= 0) System.exit(0);
            }
            new CustomerFrame(table).setVisible(true);
        });
    }
}

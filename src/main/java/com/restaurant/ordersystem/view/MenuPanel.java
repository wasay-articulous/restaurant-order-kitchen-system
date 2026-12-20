/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.MenuController;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Menu availability switches, used inside the kitchen and manager screens
public class MenuPanel extends JPanel {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Item", "Category", "Price", "Available"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton btnToggle = new JButton("Switch Available On/Off");
    private final MenuController controller;

    public MenuPanel() {
        super(new BorderLayout());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnToggle);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        controller = new MenuController(this);
        btnToggle.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) return;
            controller.toggle((int) model.getValueAt(row, 0), model.getValueAt(row, 4).equals("Yes"));
        });
    }

    public void clear() {
        model.setRowCount(0);
    }

    public void addItem(int id, String name, String category, double price, boolean available) {
        model.addRow(new Object[]{id, name, category, price, available ? "Yes" : "No"});
    }

    public void setAvailable(int id, boolean available) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if ((int) model.getValueAt(i, 0) == id) model.setValueAt(available ? "Yes" : "No", i, 4);
        }
    }
}
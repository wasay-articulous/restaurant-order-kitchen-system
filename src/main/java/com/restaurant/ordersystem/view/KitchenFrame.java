/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.KitchenController;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class KitchenFrame extends JFrame {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Course #", "Table", "Category", "Items", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton btnStart = new JButton("Start");
    private final JButton btnReady = new JButton("Ready");
    private final JButton btnReject = new JButton("Reject");
    private final JLabel lblStatus = new JLabel(" ");
    private final KitchenController controller;

    public KitchenFrame(String username) {
        super("Kitchen - " + username);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(3).setPreferredWidth(350);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnStart);
        buttons.add(btnReady);
        buttons.add(btnReject);
        buttons.add(lblStatus);
        lblStatus.setForeground(Color.RED);

        JPanel ordersTab = new JPanel(new BorderLayout());
        ordersTab.add(new JScrollPane(table), BorderLayout.CENTER);
        ordersTab.add(buttons, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Orders", ordersTab);
        tabs.addTab("Menu", new MenuPanel());
        add(tabs);

        controller = new KitchenController(this);
        btnStart.addActionListener(e -> controller.changeStatus(getSelectedCourseId(), "PREPARING"));
        btnReady.addActionListener(e -> controller.changeStatus(getSelectedCourseId(), "READY"));
        btnReject.addActionListener(e -> controller.changeStatus(getSelectedCourseId(), "CANCELLED"));

        setSize(850, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    private int getSelectedCourseId() {
        int row = table.getSelectedRow();
        return row < 0 ? -1 : (int) model.getValueAt(row, 0);
    }

    private int findRow(int courseId) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if ((int) model.getValueAt(i, 0) == courseId) return i;
        }
        return -1;
    }

    public void addOrUpdateCourse(int id, int tableNo, String category, String items, String status) {
        int row = findRow(id);
        if (row < 0) model.addRow(new Object[]{id, tableNo, category, items, status});
        else model.setValueAt(status, row, 4);
    }

    public void updateStatus(int id, String status) {
        int row = findRow(id);
        if (row >= 0) model.setValueAt(status, row, 4);
    }

    public void removeCourse(int id) {
        int row = findRow(id);
        if (row >= 0) model.removeRow(row);
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }
}
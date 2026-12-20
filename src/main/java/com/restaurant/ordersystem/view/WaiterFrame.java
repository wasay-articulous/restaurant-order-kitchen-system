/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.WaiterController;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class WaiterFrame extends JFrame {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Course #", "Table", "Category", "Items", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final DefaultListModel<String> billModel = new DefaultListModel<>();
    private final JList<String> billList = new JList<>(billModel);
    private final JButton btnPickUp = new JButton("Pick Up");
    private final JButton btnServed = new JButton("Served");
    private final JComboBox<Integer> cmbTable = new JComboBox<>();
    private final JButton btnEnd = new JButton("End Table");
    private final JLabel lblStatus = new JLabel(" ");
    private final WaiterController controller;

    public WaiterFrame(String username) {
        super("Waiter - " + username);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(3).setPreferredWidth(350);

        JPanel billPanel = new JPanel(new BorderLayout());
        billPanel.setBorder(BorderFactory.createTitledBorder("Bill Requests"));
        billPanel.add(new JScrollPane(billList), BorderLayout.CENTER);
        billPanel.setPreferredSize(new Dimension(200, 0));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnPickUp);
        buttons.add(btnServed);
        buttons.add(new JLabel("   Table:"));
        buttons.add(cmbTable);
        buttons.add(btnEnd);
        buttons.add(lblStatus);
        lblStatus.setForeground(Color.RED);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(billPanel, BorderLayout.EAST);
        add(buttons, BorderLayout.SOUTH);

        controller = new WaiterController(this);
        btnPickUp.addActionListener(e -> controller.changeStatus(getSelectedCourseId(), "SERVING"));
        btnServed.addActionListener(e -> controller.changeStatus(getSelectedCourseId(), "SERVED"));
        btnEnd.addActionListener(e -> controller.endTable((Integer) cmbTable.getSelectedItem()));

        setSize(1000, 450);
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

    public void removeCourse(int id) {
        int row = findRow(id);
        if (row >= 0) model.removeRow(row);
    }

    public void setTables(String csv) {
        cmbTable.removeAllItems();
        for (String t : csv.split(",")) if (!t.isBlank()) cmbTable.addItem(Integer.parseInt(t));
    }

    public void addBillRequest(int tableNo) {
        String entry = "Table " + tableNo;
        if (!billModel.contains(entry)) billModel.addElement(entry);
    }

    public void tableClosed(int tableNo, double total) {
        billModel.removeElement("Table " + tableNo);
        JOptionPane.showMessageDialog(this, "Table " + tableNo + " closed. Bill: Rs " + total);
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }
}

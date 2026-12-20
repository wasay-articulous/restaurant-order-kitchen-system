/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.ManagerController;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ManagerFrame extends JFrame {
    // Overview tab
    private final DefaultTableModel ordersModel = new DefaultTableModel(
            new String[]{"Course #", "Table", "Category", "Items", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable ordersTable = new JTable(ordersModel);
    private final DefaultListModel<String> billModel = new DefaultListModel<>();
    private final JComboBox<Integer> cmbEndTable = new JComboBox<>();
    private final JButton btnEnd = new JButton("End Table");

    // Staff tab
    private final DefaultTableModel staffModel = new DefaultTableModel(
            new String[]{"ID", "Username", "Role"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable staffTable = new JTable(staffModel);
    private final JTextField txtNewUser = new JTextField(10);
    private final JTextField txtNewPass = new JTextField(10);
    private final JComboBox<String> cmbRole = new JComboBox<>(new String[]{"WAITER", "KITCHEN", "MANAGER"});
    private final JButton btnAddStaff = new JButton("Add");
    private final JButton btnDeleteStaff = new JButton("Delete Selected");

    // Tables tab
    private final DefaultListModel<Integer> tablesModel = new DefaultListModel<>();
    private final JList<Integer> tablesList = new JList<>(tablesModel);
    private final JTextField txtNewTable = new JTextField(5);
    private final JButton btnAddTable = new JButton("Add Table");
    private final JButton btnDeleteTable = new JButton("Delete Selected");

    private final JLabel lblStatus = new JLabel(" ");
    private final ManagerController controller;

    public ManagerFrame(String username) {
        super("Manager - " + username);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Overview", buildOverviewTab());
        tabs.addTab("Menu", new MenuPanel());
        tabs.addTab("Staff", buildStaffTab());
        tabs.addTab("Tables", buildTablesTab());

        lblStatus.setForeground(Color.RED);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        add(tabs, BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        controller = new ManagerController(this);
        btnEnd.addActionListener(e -> controller.endTable((Integer) cmbEndTable.getSelectedItem()));
        btnAddStaff.addActionListener(e -> controller.addStaff(txtNewUser.getText(), txtNewPass.getText(),
                                                               (String) cmbRole.getSelectedItem()));
        btnDeleteStaff.addActionListener(e -> {
            int row = staffTable.getSelectedRow();
            controller.deleteStaff(row < 0 ? -1 : (int) staffModel.getValueAt(row, 0));
        });
        btnAddTable.addActionListener(e -> controller.addTable(txtNewTable.getText()));
        btnDeleteTable.addActionListener(e -> controller.deleteTable(tablesList.getSelectedValue()));

        setSize(1000, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    private JPanel buildOverviewTab() {
        ordersTable.setRowHeight(24);
        ordersTable.getColumnModel().getColumn(3).setPreferredWidth(350);

        JPanel billPanel = new JPanel(new BorderLayout());
        billPanel.setBorder(BorderFactory.createTitledBorder("Bill Requests"));
        billPanel.add(new JScrollPane(new JList<>(billModel)), BorderLayout.CENTER);
        billPanel.setPreferredSize(new Dimension(200, 0));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(new JLabel("Table:"));
        buttons.add(cmbEndTable);
        buttons.add(btnEnd);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(ordersTable), BorderLayout.CENTER);
        panel.add(billPanel, BorderLayout.EAST);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStaffTab() {
        staffTable.setRowHeight(24);
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Username:"));
        form.add(txtNewUser);
        form.add(new JLabel("Password:"));
        form.add(txtNewPass);
        form.add(new JLabel("Role:"));
        form.add(cmbRole);
        form.add(btnAddStaff);
        form.add(btnDeleteStaff);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(staffTable), BorderLayout.CENTER);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildTablesTab() {
        tablesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Table number:"));
        form.add(txtNewTable);
        form.add(btnAddTable);
        form.add(btnDeleteTable);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(tablesList), BorderLayout.CENTER);
        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    // ---------- Called by the controller ----------

    private int findRow(int courseId) {
        for (int i = 0; i < ordersModel.getRowCount(); i++) {
            if ((int) ordersModel.getValueAt(i, 0) == courseId) return i;
        }
        return -1;
    }

    public void addOrUpdateCourse(int id, int tableNo, String category, String items, String status) {
        int row = findRow(id);
        if (row < 0) ordersModel.addRow(new Object[]{id, tableNo, category, items, status});
        else ordersModel.setValueAt(status, row, 4);
    }

    public void removeCourse(int id) {
        int row = findRow(id);
        if (row >= 0) ordersModel.removeRow(row);
    }

    public void addBillRequest(int tableNo) {
        String entry = "Table " + tableNo;
        if (!billModel.contains(entry)) billModel.addElement(entry);
    }

    public void tableClosed(int tableNo, double total) {
        billModel.removeElement("Table " + tableNo);
        JOptionPane.showMessageDialog(this, "Table " + tableNo + " closed. Bill: Rs " + total);
    }

    public void setTables(String csv) {
        cmbEndTable.removeAllItems();
        tablesModel.clear();
        for (String t : csv.split(",")) {
            if (t.isBlank()) continue;
            int n = Integer.parseInt(t);
            cmbEndTable.addItem(n);
            tablesModel.addElement(n);
        }
    }

    public void clearStaff() {
        staffModel.setRowCount(0);
    }

    public void addStaff(int id, String username, String role) {
        staffModel.addRow(new Object[]{id, username, role});
    }

    public void clearStaffForm() {
        txtNewUser.setText("");
        txtNewPass.setText("");
    }

    public void clearTableForm() {
        txtNewTable.setText("");
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }
}

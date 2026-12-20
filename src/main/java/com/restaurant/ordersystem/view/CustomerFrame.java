/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.CustomerController;
import com.restaurant.ordersystem.model.MenuItem;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// The tablet on each table (guest, no login)
public class CustomerFrame extends JFrame {
    private final JLabel lblTable = new JLabel();
    private final JButton btnSetup = new JButton("Setup");

    private final DefaultTableModel menuModel = new DefaultTableModel(
            new String[]{"ID", "Item", "Category", "Price (Rs)", "Available"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable menuTable = new JTable(menuModel);
    private final JSpinner spnQty = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private final JButton btnAdd = new JButton("Add to Cart");

    private final DefaultListModel<String> cartModel = new DefaultListModel<>();
    private final JList<String> cartList = new JList<>(cartModel);
    private final JButton btnRemove = new JButton("Remove");
    private final JButton btnPlace = new JButton("Place Order");

    private final DefaultTableModel ordersModel = new DefaultTableModel(
            new String[]{"Order #", "Course", "Items", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable ordersTable = new JTable(ordersModel);
    private final JButton btnCancel = new JButton("Cancel Selected");
    private final JButton btnBill = new JButton("Request Bill");
    private final JLabel lblStatus = new JLabel(" ");

    private final CustomerController controller;

    public CustomerFrame(int tableNumber) {
        super("Restaurant Menu");

        // Top: big table number (the tablet's idle display) + small setup button
        lblTable.setFont(lblTable.getFont().deriveFont(Font.BOLD, 26f));
        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        top.add(lblTable, BorderLayout.WEST);
        top.add(btnSetup, BorderLayout.EAST);
        btnSetup.setFont(btnSetup.getFont().deriveFont(10f));

        // Left: menu
        menuTable.setRowHeight(24);
        menuTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        menuTable.getColumnModel().getColumn(0).setPreferredWidth(30);
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addRow.add(new JLabel("Qty:"));
        addRow.add(spnQty);
        addRow.add(btnAdd);
        JPanel menuPanel = new JPanel(new BorderLayout());
        menuPanel.setBorder(BorderFactory.createTitledBorder("Menu"));
        menuPanel.add(new JScrollPane(menuTable), BorderLayout.CENTER);
        menuPanel.add(addRow, BorderLayout.SOUTH);

        // Right: cart
        JPanel cartButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cartButtons.add(btnRemove);
        cartButtons.add(btnPlace);
        JPanel cartPanel = new JPanel(new BorderLayout());
        cartPanel.setBorder(BorderFactory.createTitledBorder("Your Cart"));
        cartPanel.add(new JScrollPane(cartList), BorderLayout.CENTER);
        cartPanel.add(cartButtons, BorderLayout.SOUTH);
        cartPanel.setPreferredSize(new Dimension(300, 0));

        JPanel middle = new JPanel(new BorderLayout());
        middle.add(menuPanel, BorderLayout.CENTER);
        middle.add(cartPanel, BorderLayout.EAST);

        // Bottom: this table's orders and their live status
        ordersTable.setRowHeight(24);
        ordersTable.getColumnModel().getColumn(2).setPreferredWidth(350);
        JPanel orderButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        orderButtons.add(btnCancel);
        orderButtons.add(btnBill);
        orderButtons.add(lblStatus);
        lblStatus.setForeground(new Color(0, 100, 180));
        JPanel ordersPanel = new JPanel(new BorderLayout());
        ordersPanel.setBorder(BorderFactory.createTitledBorder("Your Orders"));
        ordersPanel.add(new JScrollPane(ordersTable), BorderLayout.CENTER);
        ordersPanel.add(orderButtons, BorderLayout.SOUTH);
        ordersPanel.setPreferredSize(new Dimension(0, 220));

        add(top, BorderLayout.NORTH);
        add(middle, BorderLayout.CENTER);
        add(ordersPanel, BorderLayout.SOUTH);

        setTableNumber(tableNumber);
        controller = new CustomerController(this, tableNumber);

        btnAdd.addActionListener(e -> {
            int row = menuTable.getSelectedRow();
            controller.addToCart(row < 0 ? -1 : (int) menuModel.getValueAt(row, 0), (Integer) spnQty.getValue());
        });
        btnRemove.addActionListener(e -> controller.removeFromCart(cartList.getSelectedIndex()));
        btnPlace.addActionListener(e -> controller.placeOrder());
        btnCancel.addActionListener(e -> {
            int row = ordersTable.getSelectedRow();
            controller.cancel(row < 0 ? -1 : (int) ordersModel.getValueAt(row, 0));
        });
        btnBill.addActionListener(e -> controller.requestBill());
        btnBill.setEnabled(false);   // only after everything ordered is served
        btnSetup.addActionListener(e -> {
            int t = new TableSetupDialog(this).showAndWait();
            if (t > 0) controller.changeTable(t);
        });

        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    // ---------- Called by the controller ----------

    public void setTableNumber(int tableNumber) {
        lblTable.setText("Table " + tableNumber);
        setTitle("Restaurant Menu - Table " + tableNumber);
    }

    public void showMenu(List<MenuItem> items) {
        // Remember the customer's selected item, so a menu update from the kitchen doesn't clear it
        int selected = menuTable.getSelectedRow();
        Object selectedId = selected < 0 ? null : menuModel.getValueAt(selected, 0);
        menuModel.setRowCount(0);
        for (MenuItem m : items) {
            menuModel.addRow(new Object[]{m.getId(), m.getName(), m.getCategory(), m.getPrice(),
                                          m.isAvailable() ? "Yes" : "No"});
            if (Integer.valueOf(m.getId()).equals(selectedId)) {
                int row = menuModel.getRowCount() - 1;
                menuTable.setRowSelectionInterval(row, row);
            }
        }
    }

    public void showCart(List<String> lines) {
        cartModel.clear();
        for (String l : lines) cartModel.addElement(l);
    }

    private int findRow(int courseId) {
        for (int i = 0; i < ordersModel.getRowCount(); i++) {
            if ((int) ordersModel.getValueAt(i, 0) == courseId) return i;
        }
        return -1;
    }

    public void addOrUpdateCourse(int id, String category, String items, String status) {
        int row = findRow(id);
        if (row < 0) ordersModel.addRow(new Object[]{id, category, items, status});
        else ordersModel.setValueAt(status, row, 3);
    }

    public void clearOrders() {
        ordersModel.setRowCount(0);
    }

    public void showThankYou(double total) {
        JOptionPane.showMessageDialog(this, "Your bill: Rs " + total + "\nThank you for dining with us!");
        lblStatus.setText(" ");
    }

    public void setBillEnabled(boolean enabled) {
        btnBill.setEnabled(enabled);
    }

    // After the bill is requested, the table can't order more until the waiter closes it
    public void setOrderingEnabled(boolean enabled) {
        btnAdd.setEnabled(enabled);
        btnRemove.setEnabled(enabled);
        btnPlace.setEnabled(enabled);
        btnCancel.setEnabled(enabled);
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }
}
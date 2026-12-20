/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.TableSetupController;
import java.awt.*;
import javax.swing.*;

// One-time tablet setup: manager logs in and picks the table number
public class TableSetupDialog extends JDialog {
    private final JTextField txtUsername = new JTextField(12);
    private final JPasswordField txtPassword = new JPasswordField(12);
    private final JComboBox<Integer> cmbTable = new JComboBox<>();
    private final JButton btnSave = new JButton("Save");
    private final JLabel lblStatus = new JLabel(" ");
    private final TableSetupController controller;
    private int chosenTable = -1;

    public TableSetupDialog(Frame owner) {
        super(owner, "Tablet Setup (Manager)", true);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Manager username"), c);
        c.gridx = 1;              form.add(txtUsername, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Password"), c);
        c.gridx = 1;              form.add(txtPassword, c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("This tablet is table"), c);
        c.gridx = 1;              form.add(cmbTable, c);
        c.gridx = 1; c.gridy = 3; form.add(btnSave, c);
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; form.add(lblStatus, c);
        lblStatus.setForeground(Color.RED);

        add(form);
        controller = new TableSetupController(this);
        btnSave.addActionListener(e -> controller.confirm(txtUsername.getText().trim(),
                new String(txtPassword.getPassword()), (Integer) cmbTable.getSelectedItem()));
        getRootPane().setDefaultButton(btnSave);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { controller.close(); }
        });
        pack();
        setLocationRelativeTo(owner);
    }

    // Shows the dialog and waits; returns the chosen table, or -1 if cancelled
    public int showAndWait() {
        setVisible(true);
        return chosenTable;
    }

    public void setTables(String csv) {
        cmbTable.removeAllItems();
        for (String t : csv.split(",")) if (!t.isBlank()) cmbTable.addItem(Integer.parseInt(t));
    }

    public void done(int table) {
        chosenTable = table;
        dispose();
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }
}

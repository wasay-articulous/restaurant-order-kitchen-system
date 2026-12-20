/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.view;

import com.restaurant.ordersystem.controller.LoginController;
import java.awt.*;
import javax.swing.*;

public class LoginFrame extends JFrame {
    private final JTextField txtUsername = new JTextField(15);
    private final JPasswordField txtPassword = new JPasswordField(15);
    private final JButton btnLogin = new JButton("Login");
    private final JLabel lblStatus = new JLabel(" ");
    private final LoginController controller;

    public LoginFrame() {
        super("Staff Login");
        controller = new LoginController(this);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Username"), c);
        c.gridx = 1;              form.add(txtUsername, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Password"), c);
        c.gridx = 1;              form.add(txtPassword, c);
        c.gridx = 1; c.gridy = 2; form.add(btnLogin, c);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; form.add(lblStatus, c);

        lblStatus.setForeground(Color.RED);

        // Button click (and Enter key) just hands off to the controller
        btnLogin.addActionListener(e -> controller.login(txtUsername.getText().trim(),
                                                         new String(txtPassword.getPassword())));
        getRootPane().setDefaultButton(btnLogin);

        add(form);
        pack();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }

    public void showStatus(String text) {
        lblStatus.setText(text);
    }

    public void openRoleScreen(String role, String username) {
        switch (role) {
            case "KITCHEN": new KitchenFrame(username).setVisible(true); break;
            case "WAITER":  new WaiterFrame(username).setVisible(true);  break;
            case "MANAGER": new ManagerFrame(username).setVisible(true); break;
            default: return;
        }
        dispose();   // close the login window
    }
}
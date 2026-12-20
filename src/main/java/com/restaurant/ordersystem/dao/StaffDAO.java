/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.dao;

import com.restaurant.ordersystem.model.Role;
import com.restaurant.ordersystem.model.Staff;
import com.restaurant.ordersystem.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StaffDAO {

    // Returns the staff member if username + password match, otherwise null.
    // The password is compared in Java, not SQL: MySQL's default collation ignores
    // case and accents, so "ADMIN123" would match "admin123"
    public Staff login(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password, role FROM staff WHERE username = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString("password").equals(password)) {
                    return new Staff(rs.getInt("id"), rs.getString("username"),
                                     Role.valueOf(rs.getString("role")));
                }
            }
        }
        return null;
    }

    public List<Staff> getAllStaff() throws SQLException {
        List<Staff> list = new ArrayList<>();
        String sql = "SELECT id, username, role FROM staff ORDER BY role, username";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Staff(rs.getInt("id"), rs.getString("username"),
                                   Role.valueOf(rs.getString("role"))));
            }
        }
        return list;
    }

    public void addStaff(String username, String password, Role role) throws SQLException {
        String sql = "INSERT INTO staff (username, password, role) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, role.name());
            ps.executeUpdate();
        }
    }

    public void deleteStaff(int id) throws SQLException {
        String sql = "DELETE FROM staff WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}

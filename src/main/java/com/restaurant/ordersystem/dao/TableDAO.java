/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.dao;

import com.restaurant.ordersystem.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TableDAO {

    public List<Integer> getTableNumbers() throws SQLException {
        List<Integer> list = new ArrayList<>();
        String sql = "SELECT table_number FROM restaurant_tables ORDER BY table_number";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(rs.getInt(1));
        }
        return list;
    }

    public void addTable(int tableNumber) throws SQLException {
        String sql = "INSERT INTO restaurant_tables (table_number) VALUES (?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableNumber);
            ps.executeUpdate();
        }
    }

    // Fails if the table has order history (the database's foreign key blocks it)
    public void deleteTable(int tableNumber) throws SQLException {
        String sql = "DELETE FROM restaurant_tables WHERE table_number = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tableNumber);
            ps.executeUpdate();
        }
    }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.dao;

import com.restaurant.ordersystem.model.Category;
import com.restaurant.ordersystem.model.MenuItem;
import com.restaurant.ordersystem.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MenuDAO {

    public List<MenuItem> getAllItems() throws SQLException {
        List<MenuItem> items = new ArrayList<>();
        String sql = "SELECT * FROM menu_items";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new MenuItem(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getDouble("price"),
                    Category.valueOf(rs.getString("category")),
                    rs.getBoolean("needs_preparing"),
                    rs.getBoolean("available")));
            }
        }
        return items;
    }

    public void setAvailable(int itemId, boolean available) throws SQLException {
        String sql = "UPDATE menu_items SET available = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setInt(2, itemId);
            ps.executeUpdate();
        }
    }
}

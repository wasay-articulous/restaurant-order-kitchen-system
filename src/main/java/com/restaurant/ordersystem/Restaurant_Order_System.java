/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.restaurant.ordersystem;

import com.restaurant.ordersystem.util.DBConnection;
import java.sql.*;

public class Restaurant_Order_System {
    public static void main(String[] args) {
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT name, price FROM menu_items")) {
            while (rs.next()) {
                System.out.println(rs.getString("name") + " - " + rs.getDouble("price"));
            }
        } catch (SQLException e) {
            System.out.println("DB error: " + e.getMessage());
        }
    }
}

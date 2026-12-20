/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.dao;

import com.restaurant.ordersystem.model.*;
import com.restaurant.ordersystem.util.DBConnection;
import java.sql.*;

public class OrderDAO {

    // Creates a new order (table visit), returns its auto-generated ID
    public int createOrder(int tableNumber) throws SQLException {
        String sql = "INSERT INTO orders (table_id) "
                   + "SELECT id FROM restaurant_tables WHERE table_number = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, tableNumber);
            if (ps.executeUpdate() == 0) throw new SQLException("Table " + tableNumber + " doesn't exist");
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // Saves a course and all its items as ONE transaction (all or nothing)
    public void saveCourse(Course course) throws SQLException {
        String courseSql = "INSERT INTO courses (order_id, category, status) VALUES (?, ?, ?)";
        String itemSql = "INSERT INTO course_items (course_id, menu_item_id, quantity, price) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getInstance().getConnection()) {
            conn.setAutoCommit(false); // start transaction: hold saves as pending
            try {
                int courseId;
                try (PreparedStatement ps = conn.prepareStatement(courseSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, course.getOrderId());
                    ps.setString(2, course.getCategory().name());
                    ps.setString(3, course.getStatus().name());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        courseId = rs.getInt(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
                    for (CourseItem item : course.getItems()) {
                        ps.setInt(1, courseId);
                        ps.setInt(2, item.getMenuItem().getId());
                        ps.setInt(3, item.getQuantity());
                        ps.setDouble(4, item.getPrice());
                        ps.executeUpdate();
                    }
                }
                conn.commit();        // everything worked: make it real
                course.setId(courseId);
            } catch (SQLException e) {
                conn.rollback();      // something failed: undo everything
                throw e;
            }
        }
    }

    public void updateCourseStatus(int courseId, CourseStatus status) throws SQLException {
        String sql = "UPDATE courses SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, courseId);
            ps.executeUpdate();
        }
    }

    public void closeOrder(int orderId) throws SQLException {
        String sql = "UPDATE orders SET status = 'CLOSED', closed_at = NOW() WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }
}
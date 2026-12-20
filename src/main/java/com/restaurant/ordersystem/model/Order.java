/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import java.util.ArrayList;
import java.util.List;

public class Order {
    private int id;
    private int tableNumber;
    private OrderStatus status;
    private List<Course> courses = new ArrayList<>();
    private boolean billRequested = false;

    public Order(int id, int tableNumber) {
        this.id = id;
        this.tableNumber = tableNumber;
        this.status = OrderStatus.OPEN;
    }

    public synchronized void addCourse(Course course) { courses.add(course); }

    // End button is allowed only when every course is served or cancelled
    public synchronized boolean canClose() {
        for (Course c : courses) {
            CourseStatus s = c.getStatus();
            if (s != CourseStatus.SERVED && s != CourseStatus.CANCELLED) return false;
        }
        return true;
    }

    // Bill can be requested once everything is served or cancelled; after that no new orders
    public synchronized boolean requestBill() {
        if (courses.isEmpty() || !canClose()) return false;
        billRequested = true;
        return true;
    }

    public synchronized boolean isBillRequested() { return billRequested; }

    public synchronized boolean close() {
        if (status == OrderStatus.CLOSED || !canClose()) return false;
        status = OrderStatus.CLOSED;
        return true;
    }

    public synchronized double getTotal() {
        double total = 0;
        for (Course c : courses) total += c.getTotal();
        return total;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTableNumber() { return tableNumber; }
    public synchronized OrderStatus getStatus() { return status; }
    public synchronized List<Course> getCourses() { return new ArrayList<>(courses); }
}
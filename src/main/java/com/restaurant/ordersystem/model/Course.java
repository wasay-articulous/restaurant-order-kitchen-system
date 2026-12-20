/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import java.util.ArrayList;
import java.util.List;

public class Course {
    private int id;
    private int orderId;
    private Category category;
    private CourseStatus status;
    private List<CourseItem> items = new ArrayList<>();

    public Course(int id, int orderId, Category category) {
        this.id = id;
        this.orderId = orderId;
        this.category = category;
        this.status = CourseStatus.PLACED;
    }

    public void addItem(CourseItem item) { items.add(item); }

    // True if any item in this course has to be prepared
    public boolean needsPreparing() {
        for (CourseItem item : items) {
            if (item.getMenuItem().needsPreparing()) return true;
        }
        return false;
    }

    // Checks the rules without changing anything
    public synchronized boolean canChangeTo(CourseStatus next) {
        if (!status.canMoveTo(next)) return false;
        // PLACED -> READY only for courses that need no preparing
        return !(status == CourseStatus.PLACED && next == CourseStatus.READY && needsPreparing());
    }

    // The lock: only one thread can change status at a time
    public synchronized boolean changeStatus(CourseStatus next) {
        if (!canChangeTo(next)) return false;
        status = next;
        return true;
    }

    public double getTotal() {
        if (status == CourseStatus.CANCELLED) return 0;
        double total = 0;
        for (CourseItem item : items) total += item.getSubtotal();
        return total;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getOrderId() { return orderId; }
    public Category getCategory() { return category; }
    public synchronized CourseStatus getStatus() { return status; }
    public List<CourseItem> getItems() { return items; }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.server;

import com.restaurant.ordersystem.dao.*;
import com.restaurant.ordersystem.model.*;
import java.sql.SQLException;
import java.util.*;

public class RestaurantService {
    private final MenuDAO menuDAO = new MenuDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final StaffDAO staffDAO = new StaffDAO();
    private final TableDAO tableDAO = new TableDAO();

    private final Map<Integer, MenuItem> menu = new LinkedHashMap<>();
    private final Map<Integer, Order> openOrders = new HashMap<>();  // tableNumber -> order
    private final Map<Integer, Course> courses = new HashMap<>();    // courseId -> course

    public RestaurantService() throws SQLException {
        for (MenuItem item : menuDAO.getAllItems()) menu.put(item.getId(), item);
    }

    // ---------- Staff ----------

    public Staff login(String username, String password) throws SQLException {
        return staffDAO.login(username, password);
    }
        // True if the table has an order and everything in it is served or cancelled
    public synchronized boolean requestBill(int tableNumber) {
        Order order = openOrders.get(tableNumber);
        return order != null && order.requestBill();
    }

    public List<Staff> getAllStaff() throws SQLException {
        return staffDAO.getAllStaff();
    }

    public void addStaff(String username, String password, Role role) throws SQLException {
        staffDAO.addStaff(username, password, role);
    }

    public void deleteStaff(int id) throws SQLException {
        staffDAO.deleteStaff(id);
    }

    // ---------- Tables ----------

    public List<Integer> getTableNumbers() throws SQLException {
        return tableDAO.getTableNumbers();
    }

    public void addTable(int tableNumber) throws SQLException {
        tableDAO.addTable(tableNumber);
    }

    public synchronized void deleteTable(int tableNumber) throws SQLException {
        if (openOrders.containsKey(tableNumber))
            throw new IllegalStateException("Table " + tableNumber + " has an open order");
        tableDAO.deleteTable(tableNumber);
    }

    // ---------- Menu ----------

    public synchronized Collection<MenuItem> getMenu() {
        return new ArrayList<>(menu.values());
    }

    public synchronized void setAvailable(int itemId, boolean available) throws SQLException {
        MenuItem item = menu.get(itemId);
        if (item == null) throw new IllegalArgumentException("No such menu item");
        menuDAO.setAvailable(itemId, available);
        item.setAvailable(available);
    }

    // ---------- Orders ----------

    // Finds the table's open order, or creates one (locked so two orders can't be made)
    private synchronized Order getOrCreateOrder(int tableNumber) throws SQLException {
        Order order = openOrders.get(tableNumber);
        if (order == null) {
            int id = orderDAO.createOrder(tableNumber);
            order = new Order(id, tableNumber);
            openOrders.put(tableNumber, order);
        }
        return order;
    }

    // itemQty: menuItemId -> quantity
    public Course placeCourse(int tableNumber, Category category, Map<Integer, Integer> itemQty)
            throws SQLException {
        if (itemQty.isEmpty()) throw new IllegalArgumentException("No items in order");

        Course course;
        synchronized (this) {
            for (Map.Entry<Integer, Integer> e : itemQty.entrySet()) {
                MenuItem item = menu.get(e.getKey());
                if (item == null || !item.isAvailable())
                    throw new IllegalArgumentException("Item not available");
                if (item.getCategory() != category)
                    throw new IllegalArgumentException(item.getName() + " is not a " + category);
                if (e.getValue() <= 0)
                    throw new IllegalArgumentException("Quantity must be at least 1");
            }
        }
                Order order = getOrCreateOrder(tableNumber);
        course = new Course(0, order.getId(), category);
        synchronized (this) {
            for (Map.Entry<Integer, Integer> e : itemQty.entrySet()) {
                course.addItem(new CourseItem(menu.get(e.getKey()), e.getValue()));
            }
        }
        // Drinks that need no preparing skip straight to Ready
        if (!course.needsPreparing()) course.changeStatus(CourseStatus.READY);

        // Check + save + add as ONE locked step on this order, so the waiter can't
        // close the table (or the bill be requested) halfway through
        synchronized (order) {
            if (order.getStatus() == OrderStatus.CLOSED)
                throw new IllegalStateException("Table was just closed. Please place the order again");
            if (order.isBillRequested())
                throw new IllegalStateException("Bill already requested for this table");
            orderDAO.saveCourse(course);   // transaction
            order.addCourse(course);
        }
        synchronized (this) { courses.put(course.getId(), course); }
        return course;
    }

    // Returns true if the change was allowed. Locked per course: check, save to the
    // database, and only then change memory, so a failed save leaves nothing half-done
    public boolean changeStatus(int courseId, CourseStatus next) throws SQLException {
        Course course;
        synchronized (this) { course = courses.get(courseId); }
        if (course == null) return false;
        synchronized (course) {
            if (!course.canChangeTo(next)) return false;
            orderDAO.updateCourseStatus(courseId, next);   // database first
            course.changeStatus(next);                     // then memory
            return true;
        }
    }

    // Closes the visit; returns the bill total, or -1 if not allowed
    public synchronized double closeTable(int tableNumber) throws SQLException {
        Order order = openOrders.get(tableNumber);
        if (order == null) return -1;
        synchronized (order) {   // no new course can be added while we close
            if (order.getStatus() == OrderStatus.CLOSED || !order.canClose()) return -1;
            orderDAO.closeOrder(order.getId());   // database first
            order.close();                        // then memory
        }
        openOrders.remove(tableNumber);
        for (Course c : order.getCourses()) courses.remove(c.getId());
        return order.getTotal();
    }

    public synchronized Course getCourse(int id) {
        return courses.get(id);
    }

    public synchronized int getTableOf(int courseId) {
        Course c = courses.get(courseId);
        if (c == null) return -1;
        for (Order o : openOrders.values()) if (o.getId() == c.getOrderId()) return o.getTableNumber();
        return -1;
    }

    // A table's whole current visit (served and cancelled too), for a tablet that restarts mid-visit
    public synchronized List<Course> getTableCourses(int tableNumber) {
        Order order = openOrders.get(tableNumber);
        return order == null ? new ArrayList<>() : order.getCourses();
    }

    // Tables waiting for their bill, for screens that open after the request was made
    public synchronized List<Integer> getBillRequestedTables() {
        List<Integer> list = new ArrayList<>();
        for (Order o : openOrders.values()) if (o.isBillRequested()) list.add(o.getTableNumber());
        return list;
    }

    // Every course that is still in progress
    public synchronized List<Course> getActiveCourses() {
        List<Course> list = new ArrayList<>();
        for (Order o : openOrders.values()) {
            for (Course c : o.getCourses()) {
                CourseStatus s = c.getStatus();
                if (s != CourseStatus.SERVED && s != CourseStatus.CANCELLED) list.add(c);
            }
        }
        return list;
    }
}

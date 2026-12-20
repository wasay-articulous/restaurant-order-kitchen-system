/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.server;

import com.restaurant.ordersystem.model.*;
import java.io.*;
import java.net.Socket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final OrderServer server;
    private final RestaurantService service;
    private final PrintWriter out;

    // Who is on the other end: a logged-in staff member, or a guest tablet
        private volatile Role role = null; // null = guest (customer tablet)
    private volatile int staffId = -1;
    private int tableNumber = -1;      // set by a tablet with TABLE|n

    public ClientHandler(Socket socket, OrderServer server, RestaurantService service) throws IOException {
        this.socket = socket;
        this.server = server;
        this.service = service;
        // Ready to send before this client is added to the broadcast list
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            String line;
            while ((line = in.readLine()) != null) {   // waits (sleeps) until a message arrives
                handle(line);
            }
        } catch (IOException e) {
            // screen closed or connection dropped
        } finally {
            server.removeClient(this);
            try { socket.close(); } catch (IOException ignored) { }
        }
    }

    // Locked so two threads can't write to this screen at the same time
    public synchronized void send(String message) {
        out.println(message);
    }

        public synchronized int getStaffId() {
        return staffId;
    }

    public synchronized void forceLogout() {
        role = null;
        staffId = -1;
        send("FORCED_LOGOUT");
    } 
    
    private void error(String text) {
        if (text == null) text = "Something went wrong";
        // Must stay ONE line: database errors can contain line breaks, and | is our separator
        send("ERROR|" + text.split("\\R", 2)[0].replace("|", "/"));
    }

    private boolean isRole(Role... allowed) {
        for (Role r : allowed) if (role == r) return true;
        return false;
    }

    // Who may change a course to which status
    private boolean canChange(CourseStatus next, int courseTable) {
        Role r = role;   // read once: a forced logout can't change it halfway through
        if (r == null) return next == CourseStatus.CANCELLED && courseTable == tableNumber;
        switch (r) {
            case MANAGER: return true;
            case KITCHEN: return next == CourseStatus.PREPARING || next == CourseStatus.READY
                                 || next == CourseStatus.CANCELLED;
            case WAITER:  return next == CourseStatus.SERVING || next == CourseStatus.SERVED
                                 || next == CourseStatus.CANCELLED;
            default:      return false;
        }
    }

    private String itemNames(Course c) {
        StringBuilder names = new StringBuilder();
        for (CourseItem ci : c.getItems()) {
            if (names.length() > 0) names.append(", ");
            names.append(ci.getMenuItem().getName().replace("|", "/"))   // | is our separator
                 .append(" x").append(ci.getQuantity());
        }
        return names.toString();
    }

    private String courseMessage(Course c, int table) {
        return "COURSE_NEW|" + c.getId() + "|" + table + "|" + c.getCategory() + "|"
               + c.getStatus() + "|" + c.needsPreparing() + "|" + itemNames(c);
    }

    private String tablesMessage() throws Exception {
        StringBuilder sb = new StringBuilder("TABLES|");
        List<Integer> tables = service.getTableNumbers();
        for (int i = 0; i < tables.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(tables.get(i));
        }
        return sb.toString();
    }

    private void sendStaffList() throws Exception {
        StringBuilder sb = new StringBuilder("STAFF_LIST|");
        for (Staff s : service.getAllStaff()) {
            sb.append(s.getId()).append(",").append(s.getUsername()).append(",")
              .append(s.getRole()).append(";");
        }
        send(sb.toString());
    }

    private void handle(String line) {
        String[] p = line.split("\\|", -1);
        try {
            switch (p[0]) {

                // ---------- Login / identity ----------
                case "LOGIN": {   // LOGIN|username|password
                    Staff s = service.login(p[1], p[2]);
                    if (s == null) {
                        send("LOGIN_FAIL");
                    } else {
                        role = s.getRole();
                        staffId = s.getId();
                        send("LOGIN_OK|" + s.getRole() + "|" + s.getUsername());
                    }
                    break;
                }
                case "LOGOUT": {
                    role = null;
                    staffId = -1;
                    send("LOGGED_OUT");
                    break;
                }
                case "TABLE": {   // TABLE|n  (a customer tablet says which table it is)
                    tableNumber = Integer.parseInt(p[1]);
                    send("TABLE_OK|" + tableNumber);
                    break;
                }

                // ---------- Reading data ----------
                case "GET_MENU": {
                    StringBuilder sb = new StringBuilder("MENU|");
                    for (MenuItem m : service.getMenu()) {
                        // Name is URL-encoded so a , ; or | in it can't break the message
                        sb.append(m.getId()).append(",")
                          .append(URLEncoder.encode(m.getName(), StandardCharsets.UTF_8)).append(",")
                          .append(m.getPrice()).append(",").append(m.getCategory()).append(",")
                          .append(m.needsPreparing()).append(",").append(m.isAvailable()).append(";");
                    }
                    send(sb.toString());
                    break;
                }
                case "GET_ACTIVE": {
                    for (Course c : service.getActiveCourses()) {
                        send(courseMessage(c, service.getTableOf(c.getId())));
                    }
                    // A tablet that restarts mid-visit also needs its served/cancelled courses (for the Bill button)
                    if (role == null && tableNumber > 0) {
                        for (Course c : service.getTableCourses(tableNumber)) {
                            CourseStatus s = c.getStatus();
                            if (s == CourseStatus.SERVED || s == CourseStatus.CANCELLED) send(courseMessage(c, tableNumber));
                        }
                    }
                    // Screens opened after a bill was requested still need to see it
                    for (int t : service.getBillRequestedTables()) send("BILL_REQUEST|" + t);
                    break;
                }
                case "GET_TABLES": {
                    send(tablesMessage());
                    break;
                }

                // ---------- Orders ----------
                case "PLACE": {   // PLACE|table|category|itemId:qty,itemId:qty
                    int table = Integer.parseInt(p[1]);
                    if (role == null && table != tableNumber) { error("This tablet is not table " + table); break; }
                    if (role == Role.KITCHEN) { error("Kitchen can't place orders"); break; }
                    Category cat = Category.valueOf(p[2]);
                    Map<Integer, Integer> items = new HashMap<>();
                    for (String pair : p[3].split(",")) {
                        String[] iq = pair.split(":");
                        items.merge(Integer.parseInt(iq[0]), Integer.parseInt(iq[1]), Integer::sum);
                    }
                    Course c = service.placeCourse(table, cat, items);
                    server.broadcast(courseMessage(c, table));
                    break;
                }
                case "STATUS": {  // STATUS|courseId|NEWSTATUS
                    int courseId = Integer.parseInt(p[1]);
                    CourseStatus next = CourseStatus.valueOf(p[2]);
                    Course c = service.getCourse(courseId);
                    if (c == null) { error("No such active order"); break; }
                    int table = service.getTableOf(courseId);
                    if (!canChange(next, table)) { error("You are not allowed to do that"); break; }
                    if (service.changeStatus(courseId, next)) {
                        server.broadcast("COURSE_UPDATE|" + courseId + "|" + table + "|"
                                         + next + "|" + c.getCategory() + "|" + itemNames(c));
                    } else {
                        error("Status change not allowed (someone may have already done it)");
                    }
                    break;
                }
                case "BILL": {    // BILL|table
                    int table = Integer.parseInt(p[1]);
                    if (role == null && table != tableNumber) { error("This tablet is not table " + table); break; }
                    if (!service.requestBill(table)) { error("Bill is available once all your food has been served"); break; }
                    server.broadcast("BILL_REQUEST|" + table);
                    break;
                }             
                case "CLOSE": {   // CLOSE|table
                    if (!isRole(Role.WAITER, Role.MANAGER)) { error("Only waiters and the manager can end a table"); break; }
                    int table = Integer.parseInt(p[1]);
                    double total = service.closeTable(table);
                    if (total < 0) error("Table " + table + " can't be closed yet (nothing open, or food still in progress)");
                    else server.broadcast("TABLE_CLOSED|" + table + "|" + total);
                    break;
                }

                // ---------- Menu availability ----------
                case "AVAILABLE": {   // AVAILABLE|itemId|true/false
                    if (!isRole(Role.KITCHEN, Role.MANAGER)) { error("Not allowed"); break; }
                    int itemId = Integer.parseInt(p[1]);
                    boolean avail = Boolean.parseBoolean(p[2]);
                    service.setAvailable(itemId, avail);
                    server.broadcast("MENU_UPDATE|" + itemId + "|" + avail);
                    break;
                }

                // ---------- Manager: staff accounts ----------
                case "LIST_STAFF": {
                    if (!isRole(Role.MANAGER)) { error("Manager only"); break; }
                    sendStaffList();
                    break;
                }
                case "ADD_STAFF": {   // ADD_STAFF|username|password|ROLE
                    if (!isRole(Role.MANAGER)) { error("Manager only"); break; }
                    if (p[1].isBlank() || p[2].isBlank()) { error("Username and password required"); break; }
                    // Checked here too, not just on the manager screen: , and ; would break STAFF_LIST
                    if (p[1].contains(",") || p[1].contains(";")) { error("Username can't contain , or ;"); break; }
                    // Same limits as the database columns
                    if (p[1].trim().length() > 50 || p[2].length() > 100) { error("Username max 50 characters, password max 100"); break; }
                    try {
                        service.addStaff(p[1].trim(), p[2], Role.valueOf(p[3]));
                    } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                        error("Username '" + p[1].trim() + "' already exists");
                        break;
                    }
                    sendStaffList();
                    break;
                }
                case "DELETE_STAFF": {   // DELETE_STAFF|id
                    if (!isRole(Role.MANAGER)) { error("Manager only"); break; }
                    int id = Integer.parseInt(p[1]);
                    if (id == staffId) { error("You can't delete your own account"); break; }
                    service.deleteStaff(id);
                    server.kickStaff(id);
                    sendStaffList();
                    break;
                }

                // ---------- Manager: tables ----------
                case "ADD_TABLE": {   // ADD_TABLE|n
                    if (!isRole(Role.MANAGER)) { error("Manager only"); break; }
                    int n = Integer.parseInt(p[1]);
                    if (n <= 0) { error("Table number must be positive"); break; }
                    try {
                        service.addTable(n);
                    } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                        error("Table " + n + " already exists");
                        break;
                    }
                    server.broadcast(tablesMessage());
                    break;
                }
                case "DELETE_TABLE": {   // DELETE_TABLE|n
                    if (!isRole(Role.MANAGER)) { error("Manager only"); break; }
                    int n = Integer.parseInt(p[1]);
                    try {
                        service.deleteTable(n);
                    } catch (java.sql.SQLIntegrityConstraintViolationException e) {
                        error("Table " + n + " has order history and can't be deleted");
                        break;
                    }
                    server.broadcast(tablesMessage());
                    break;
                }

                default:
                    error("Unknown command");
            }
        } catch (NumberFormatException e) {
            error("Invalid number");
        } catch (ArrayIndexOutOfBoundsException e) {
            error("Message is missing parts");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }
}

# Restaurant Order and Kitchen Communication Application

A real-time system that connects the restaurant floor and the kitchen. Customers order from a tablet on their table, the kitchen display shows new orders instantly, waiters see food that is ready to serve, and the manager oversees everything: tables, staff, the menu and the bills. Every screen updates live when anything changes.

The same screens are also available as a web app, so phones, tablets and laptops on the same WiFi can join from a browser without installing anything. Swing screens and web screens work together and see each other's changes live.

Built with **Java Swing** (screens), **Java Sockets** (live communication between screens and the server), **MySQL** (storage) and the **MVC** pattern. The web app uses plain **HTML, CSS and JavaScript**, served by **Javalin** with a **WebSocket** that speaks the same text protocol as the sockets.

## Team

- Abdul Wasay (20231-33842)
- Waniya Bushra (20231-35176)
- Rafay Sohail (20231-33961)

Course: Software Construction and Development Lab (SEC-311), IoBM, Fall 2026
Instructor: Sir Mustafa

## Requirements

- JDK 21
- Maven (or Apache NetBeans 21, which includes it)
- MySQL Server 8.0

## Setup

1. Run `schema.sql` in MySQL Workbench. It creates the `restaurant_db` database, its tables and the starting data (staff, tables and menu).
2. Copy `db.properties.example` to `db.properties` and set your MySQL password in it. This file stays on your machine and is never committed.
3. Build with `mvn clean package`, or **Clean and Build** in NetBeans.

## Running

Run the programs from the project folder, so that `db.properties` is found (NetBeans does this by default). The Swing screens run on the same machine as the server and connect through `localhost`.

1. `com.restaurant.ordersystem.server.OrderServer`: start this first. It listens on port 5000 for the Swing screens and on port 8080 for the web app.
2. `com.restaurant.ordersystem.view.StaffApp`: staff login; opens the kitchen, waiter or manager screen.
3. `com.restaurant.ordersystem.view.CustomerApp`: the table tablet. On first launch a manager logs in and assigns the table number.
4. `com.restaurant.ordersystem.view.SimulatorApp`: concurrency demo that fires simultaneous orders and race tests. It can also open new staff and tablet screens.

In NetBeans, right-click a class and choose **Run File**. From a terminal: `mvn exec:java -Dexec.mainClass=com.restaurant.ordersystem.server.OrderServer` (and the same for the other classes).

## Web app

When the server starts it prints the address of the web app, for example:

```
Web UI: http://192.168.0.107:8080  (on this computer: http://localhost:8080)
Server started on port 5000
```

- On the server computer, open `http://localhost:8080` in a browser.
- On another phone, tablet or laptop, connect to the **same WiFi** as the server computer and open `http://<server-ip>:8080`, using the address the server printed.
- The start page has two buttons: **Customer tablet** and **Staff login**.
  - **Customer tablet**: a manager logs in once to choose the table number. The browser remembers it, so bookmark the page. The gear button changes the table (manager login again).
  - **Staff login**: opens the kitchen, waiter or manager screen for that account.
- If the server restarts, open pages show "Reconnecting..." and recover by themselves. Staff stay signed in as long as the page isn't reloaded.

If another device can't open the page:

- The first time the server runs, Windows may ask whether Java can use the network. Allow it on **private** networks.
- Some networks, such as university or public WiFi, block devices from talking to each other. Use a phone hotspot instead: connect the server computer and the other devices to the hotspot and use the new address the server prints.
- Make sure nothing else is using port 8080. If it is, the server still starts for the Swing screens and prints "Web UI failed to start".

The web app needs no internet connection; everything is served by the server computer.

### Default logins

| Role | Username | Password |
|---|---|---|
| Manager | `admin` | `admin123` |
| Kitchen | `kitchen1` | `kitchen123` |
| Waiter | `waiter1` | `waiter123` |

Passwords are case-sensitive.

## Project structure

`src/main/java/com/restaurant/ordersystem/`

- `model`: domain classes (Order, Course, CourseItem, MenuItem, Staff) and the status rules; a course's status changes under a lock.
- `dao`: database access with JDBC prepared statements; a course and its items are saved in one transaction.
- `util`: `DBConnection`, which reads `db.properties` and opens MySQL connections.
- `server`: `OrderServer` (one thread per connected Swing screen), `ClientHandler` (message protocol and permissions, shared by socket and web connections), `RestaurantService` (business rules) and `WebServer` (serves the web app and its WebSocket at `/ws`). `ClientConnection` is the small interface a handler sends through, with `SocketConnection` and `WebSocketConnection` as its two kinds.
- `client`: `ServerConnection` (each app's socket connection to the server) and `TableConfig` (remembers a tablet's table number).
- `controller`: one controller per screen; turns button clicks into messages and server messages into screen updates.
- `view`: the Swing screens and the launchers (`StaffApp`, `CustomerApp`, `SimulatorApp`).

`src/main/resources/public/`: the web app.

- `index.html` (start page), `tablet.html` / `tablet.js` (customer tablet) and `staff.html` (staff login and screens).
- `kitchen.js`, `waiter.js`, `manager.js` and `staff-common.js`: the staff screens.
- `socket.js`: the WebSocket connection, with automatic reconnect.
- `ui.js`: shared helpers (prices, status badges, messages, dialogs) and `styles.css`: all the styling.

## Tests

`mvn test` runs the JUnit 5 tests.

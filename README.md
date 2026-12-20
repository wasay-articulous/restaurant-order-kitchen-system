# Restaurant Order and Kitchen Communication Application

A real-time system that connects the restaurant floor and the kitchen. Customers order from a tablet on their table, the kitchen display shows new orders instantly, waiters see food that is ready to serve, and the manager oversees everything: tables, staff, the menu and the bills. Every screen updates live when anything changes.

Built with **Java Swing** (screens), **Java Sockets** (live communication between screens and the server), **MySQL** (storage) and the **MVC** pattern.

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

Run the programs from the project folder, so that `db.properties` is found (NetBeans does this by default). Everything runs on one machine through `localhost`.

1. `com.restaurant.ordersystem.server.OrderServer`: start this first.
2. `com.restaurant.ordersystem.view.StaffApp`: staff login; opens the kitchen, waiter or manager screen.
3. `com.restaurant.ordersystem.view.CustomerApp`: the table tablet. On first launch a manager logs in and assigns the table number.
4. `com.restaurant.ordersystem.view.SimulatorApp`: concurrency demo that fires simultaneous orders and race tests. It can also open new staff and tablet screens.

In NetBeans, right-click a class and choose **Run File**. From a terminal: `mvn exec:java -Dexec.mainClass=com.restaurant.ordersystem.server.OrderServer` (and the same for the other classes).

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
- `server`: `OrderServer` (one thread per connected screen), `ClientHandler` (message protocol and permissions) and `RestaurantService` (business rules).
- `client`: `ServerConnection` (each app's socket connection to the server) and `TableConfig` (remembers a tablet's table number).
- `controller`: one controller per screen; turns button clicks into messages and server messages into screen updates.
- `view`: the Swing screens and the launchers (`StaffApp`, `CustomerApp`, `SimulatorApp`).

## Tests

`mvn test` runs the JUnit 5 tests.

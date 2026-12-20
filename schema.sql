-- Restaurant Order and Kitchen Communication Application: database setup
-- Structure generated from the real restaurant_db (SHOW CREATE DATABASE / SHOW CREATE TABLE).
-- Run once on a fresh MySQL 8.0 server, e.g. in MySQL Workbench.

CREATE DATABASE `restaurant_db` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `restaurant_db`;

CREATE TABLE `staff` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `role` enum('MANAGER','KITCHEN','WAITER') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `restaurant_tables` (
  `id` int NOT NULL AUTO_INCREMENT,
  `table_number` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `table_number` (`table_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `menu_items` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `price` decimal(10,2) NOT NULL,
  `category` enum('STARTER','MAIN','DESSERT','DRINK') NOT NULL,
  `needs_preparing` tinyint(1) NOT NULL DEFAULT '1',
  `available` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `orders` (
  `id` int NOT NULL AUTO_INCREMENT,
  `table_id` int NOT NULL,
  `status` enum('OPEN','CLOSED') NOT NULL DEFAULT 'OPEN',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `closed_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `table_id` (`table_id`),
  CONSTRAINT `orders_ibfk_1` FOREIGN KEY (`table_id`) REFERENCES `restaurant_tables` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `courses` (
  `id` int NOT NULL AUTO_INCREMENT,
  `order_id` int NOT NULL,
  `category` enum('STARTER','MAIN','DESSERT','DRINK') NOT NULL,
  `status` enum('PLACED','PREPARING','READY','SERVING','SERVED','CANCELLED') NOT NULL DEFAULT 'PLACED',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `order_id` (`order_id`),
  CONSTRAINT `courses_ibfk_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `course_items` (
  `id` int NOT NULL AUTO_INCREMENT,
  `course_id` int NOT NULL,
  `menu_item_id` int NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  `price` decimal(10,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `course_id` (`course_id`),
  KEY `menu_item_id` (`menu_item_id`),
  CONSTRAINT `course_items_ibfk_1` FOREIGN KEY (`course_id`) REFERENCES `courses` (`id`),
  CONSTRAINT `course_items_ibfk_2` FOREIGN KEY (`menu_item_id`) REFERENCES `menu_items` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Starting data (default logins are listed in README.md)
INSERT INTO staff (username, password, role) VALUES ('admin','admin123','MANAGER'),('kitchen1','kitchen123','KITCHEN'),('waiter1','waiter123','WAITER'),('kitchen2','kitchen123','KITCHEN'),('waiter2','waiter123','WAITER'),('waiter3','waiter123','WAITER');
INSERT INTO restaurant_tables (table_number) VALUES (1),(2),(3),(4);
INSERT INTO menu_items (name, price, category, needs_preparing) VALUES ('Chicken Soup',450,'STARTER',TRUE),('Spring Rolls',400,'STARTER',TRUE),('Chicken Tikka Pizza',1600,'MAIN',TRUE),('Beef Burger',950,'MAIN',TRUE),('Chicken Biryani',750,'MAIN',TRUE),('Brownie',500,'DESSERT',TRUE),('Kheer',350,'DESSERT',TRUE),('Mango Shake',450,'DRINK',TRUE),('Cold Drink',150,'DRINK',FALSE),('Water',100,'DRINK',FALSE);

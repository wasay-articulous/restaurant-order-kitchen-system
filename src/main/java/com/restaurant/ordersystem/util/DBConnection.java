/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.util;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static DBConnection instance;

    // The MySQL login is kept out of the code: it's read from this file in the working directory
    private static final Path CONFIG_FILE = Paths.get("db.properties");
    private Properties config;   // loaded once, on first use

    private DBConnection() { }

    // Singleton: only one DBConnection object ever exists
    public static synchronized DBConnection getInstance() {
        if (instance == null) instance = new DBConnection();
        return instance;
    }

    // Reads db.properties the first time it's needed (keys: db.url, db.user, db.password)
    private synchronized Properties config() throws SQLException {
        if (config == null) {
            if (!Files.exists(CONFIG_FILE)) {
                throw new SQLException("db.properties not found: copy db.properties.example and set your MySQL password");
            }
            Properties p = new Properties();
            try (Reader in = Files.newBufferedReader(CONFIG_FILE)) {
                p.load(in);
            } catch (IOException e) {
                throw new SQLException("Couldn't read db.properties: " + e.getMessage(), e);
            }
            config = p;
        }
        return config;
    }

    // Each call gives a fresh connection, so threads don't share one
    public Connection getConnection() throws SQLException {
        Properties p = config();
        return DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.user"),
                                           p.getProperty("db.password"));
    }
}

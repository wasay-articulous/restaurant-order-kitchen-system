/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.client;

import java.io.*;
import java.nio.file.*;

// Remembers which table this tablet is, in a small local file
public class TableConfig {
    private static final Path FILE = Paths.get("tablet_config.txt");

    public static int load() {
        try {
            if (Files.exists(FILE)) return Integer.parseInt(Files.readString(FILE).trim());
        } catch (IOException | NumberFormatException e) {
            // missing or broken file: treat as not set up
        }
        return -1;
    }

    public static void save(int tableNumber) {
        try {
            Files.writeString(FILE, String.valueOf(tableNumber));
        } catch (IOException e) {
            System.out.println("Couldn't save table number: " + e.getMessage());
        }
    }
}

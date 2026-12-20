/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

public class MenuItem {
    private int id;
    private String name;
    private double price;
    private Category category;
    private boolean needsPreparing;
    private boolean available;

    public MenuItem(int id, String name, double price, Category category,
                    boolean needsPreparing, boolean available) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.needsPreparing = needsPreparing;
        this.available = available;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public Category getCategory() { return category; }
    public boolean needsPreparing() { return needsPreparing; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}

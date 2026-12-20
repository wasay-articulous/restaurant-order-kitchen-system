/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class CourseTest {
    private final MenuItem burger = new MenuItem(4, "Beef Burger", 950, Category.MAIN, true, true);
    private final MenuItem coldDrink = new MenuItem(9, "Cold Drink", 150, Category.DRINK, false, true);

    @Test
    void newCourseStartsAsPlaced() {
        Course c = new Course(1, 1, Category.MAIN);
        assertEquals(CourseStatus.PLACED, c.getStatus());
    }

    @Test
    void foodCannotSkipToReady() {
        Course c = new Course(1, 1, Category.MAIN);
        c.addItem(new CourseItem(burger, 1));
        assertFalse(c.changeStatus(CourseStatus.READY));
        assertEquals(CourseStatus.PLACED, c.getStatus());
    }

    @Test
    void drinkWithNoPreparingCanSkipToReady() {
        Course c = new Course(1, 1, Category.DRINK);
        c.addItem(new CourseItem(coldDrink, 2));
        assertTrue(c.changeStatus(CourseStatus.READY));
    }

    @Test
    void cannotCancelOnceKitchenStarted() {
        Course c = new Course(1, 1, Category.MAIN);
        c.addItem(new CourseItem(burger, 1));
        assertTrue(c.changeStatus(CourseStatus.PREPARING));
        assertFalse(c.changeStatus(CourseStatus.CANCELLED));
    }

    @Test
    void totalUsesQuantityAndIsZeroWhenCancelled() {
        Course c = new Course(1, 1, Category.MAIN);
        c.addItem(new CourseItem(burger, 2));
        assertEquals(1900, c.getTotal());
        c.changeStatus(CourseStatus.CANCELLED);
        assertEquals(0, c.getTotal());
    }
}

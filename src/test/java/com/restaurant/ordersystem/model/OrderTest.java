/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class OrderTest {
    private final MenuItem burger = new MenuItem(4, "Beef Burger", 950, Category.MAIN, true, true);
    private final MenuItem brownie = new MenuItem(6, "Brownie", 500, Category.DESSERT, true, true);

    private Course served(MenuItem item, int qty) {
        Course c = new Course(0, 1, item.getCategory());
        c.addItem(new CourseItem(item, qty));
        c.changeStatus(CourseStatus.PREPARING);
        c.changeStatus(CourseStatus.READY);
        c.changeStatus(CourseStatus.SERVING);
        c.changeStatus(CourseStatus.SERVED);
        return c;
    }

    @Test
    void cannotCloseWhileFoodInProgress() {
        Order o = new Order(1, 5);
        Course c = new Course(1, 1, Category.MAIN);
        c.addItem(new CourseItem(burger, 1));
        o.addCourse(c);
        assertFalse(o.canClose());
        assertFalse(o.close());
    }

    @Test
    void closesWhenEverythingServedOrCancelled() {
        Order o = new Order(1, 5);
        o.addCourse(served(burger, 1));
        Course cancelled = new Course(2, 1, Category.DESSERT);
        cancelled.addItem(new CourseItem(brownie, 1));
        cancelled.changeStatus(CourseStatus.CANCELLED);
        o.addCourse(cancelled);
        assertTrue(o.close());
        assertEquals(OrderStatus.CLOSED, o.getStatus());
    }

    @Test
    void cannotCloseTwice() {
        Order o = new Order(1, 5);
        o.addCourse(served(burger, 1));
        assertTrue(o.close());
        assertFalse(o.close());
    }

    @Test
    void billSkipsCancelledCourses() {
        Order o = new Order(1, 5);
        o.addCourse(served(burger, 2));     // 1900
        o.addCourse(served(brownie, 1));    // 500
        Course cancelled = new Course(3, 1, Category.DESSERT);
        cancelled.addItem(new CourseItem(brownie, 3));
        cancelled.changeStatus(CourseStatus.CANCELLED);
        o.addCourse(cancelled);             // 0
        assertEquals(2400, o.getTotal());
    }
}

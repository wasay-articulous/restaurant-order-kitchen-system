/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.RepeatedTest;

public class ConcurrencyTest {
    private final MenuItem burger = new MenuItem(4, "Beef Burger", 950, Category.MAIN, true, true);

    private Course readyCourse() {
        Course c = new Course(1, 1, Category.MAIN);
        c.addItem(new CourseItem(burger, 1));
        c.changeStatus(CourseStatus.PREPARING);
        c.changeStatus(CourseStatus.READY);
        return c;
    }

    // Many waiters tap "Pick Up" on the same food at the same moment: exactly one must win
    @RepeatedTest(20)
    void onlyOneWaiterCanPickUp() throws InterruptedException {
        Course course = readyCourse();
        int waiters = 10;
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(waiters);
        AtomicInteger winners = new AtomicInteger();   // test helper only

        for (int i = 0; i < waiters; i++) {
            new Thread(() -> {
                try {
                    go.await();
                    if (course.changeStatus(CourseStatus.SERVING)) winners.incrementAndGet();
                } catch (InterruptedException ignored) {
                } finally {
                    done.countDown();
                }
            }).start();
        }
        go.countDown();      // release all threads together
        done.await();

        assertEquals(1, winners.get());
        assertEquals(CourseStatus.SERVING, course.getStatus());
    }

    // Customer cancels while kitchen starts: exactly one of them wins
    @RepeatedTest(20)
    void cancelVsStartOnlyOneWins() throws InterruptedException {
        Course course = new Course(1, 1, Category.MAIN);
        course.addItem(new CourseItem(burger, 1));
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger winners = new AtomicInteger();

        Runnable cancel = () -> {
            try { go.await(); if (course.changeStatus(CourseStatus.CANCELLED)) winners.incrementAndGet(); }
            catch (InterruptedException ignored) { } finally { done.countDown(); }
        };
        Runnable start = () -> {
            try { go.await(); if (course.changeStatus(CourseStatus.PREPARING)) winners.incrementAndGet(); }
            catch (InterruptedException ignored) { } finally { done.countDown(); }
        };
        new Thread(cancel).start();
        new Thread(start).start();
        go.countDown();
        done.await();

        assertEquals(1, winners.get());
        CourseStatus s = course.getStatus();
        assertTrue(s == CourseStatus.CANCELLED || s == CourseStatus.PREPARING);
    }
}

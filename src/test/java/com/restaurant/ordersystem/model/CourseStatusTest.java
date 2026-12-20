/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.restaurant.ordersystem.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class CourseStatusTest {

    @Test
    void normalFlowIsAllowed() {
        assertTrue(CourseStatus.PLACED.canMoveTo(CourseStatus.PREPARING));
        assertTrue(CourseStatus.PREPARING.canMoveTo(CourseStatus.READY));
        assertTrue(CourseStatus.READY.canMoveTo(CourseStatus.SERVING));
        assertTrue(CourseStatus.SERVING.canMoveTo(CourseStatus.SERVED));
    }

    @Test
    void cancelOnlyWhilePlaced() {
        assertTrue(CourseStatus.PLACED.canMoveTo(CourseStatus.CANCELLED));
        assertFalse(CourseStatus.PREPARING.canMoveTo(CourseStatus.CANCELLED));
        assertFalse(CourseStatus.READY.canMoveTo(CourseStatus.CANCELLED));
    }

    @Test
    void cannotSkipOrGoBackwards() {
        assertFalse(CourseStatus.PLACED.canMoveTo(CourseStatus.SERVED));
        assertFalse(CourseStatus.READY.canMoveTo(CourseStatus.PREPARING));
        assertFalse(CourseStatus.SERVING.canMoveTo(CourseStatus.READY));
    }

    @Test
    void finalStatusesCannotChange() {
        for (CourseStatus next : CourseStatus.values()) {
            assertFalse(CourseStatus.SERVED.canMoveTo(next));
            assertFalse(CourseStatus.CANCELLED.canMoveTo(next));
        }
    }
}

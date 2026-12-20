/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package com.restaurant.ordersystem.model;

public enum CourseStatus {
    PLACED, PREPARING, READY, SERVING, SERVED, CANCELLED;

    // Which status changes are allowed
    public boolean canMoveTo(CourseStatus next) {
        switch (this) {
            case PLACED:    return next == PREPARING || next == READY || next == CANCELLED;
            case PREPARING: return next == READY;
            case READY:     return next == SERVING;
            case SERVING:   return next == SERVED;
            default:        return false; // SERVED and CANCELLED are final
        }
    }
}

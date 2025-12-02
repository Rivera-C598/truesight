package com.truesight.core;

import java.time.LocalTime;

public class TimeCalculatorTest {
    public static void main(String[] args) {
        testCalculateHours();
        testCalculateTotalHours();
    }

    private static void testCalculateHours() {
        LocalTime start = LocalTime.of(7, 38, 10);
        LocalTime end = LocalTime.of(12, 52, 15);
        double hours = TimeCalculator.calculateHours(start, end);
        System.out.println("Test 1 (7:38:10 - 12:52:15): " + hours + " hours");
        // Expected: approx 5.23 hours
    }

    private static void testCalculateTotalHours() {
        LocalTime amIn = LocalTime.of(7, 38, 10);
        LocalTime amOut = LocalTime.of(12, 52, 15);
        LocalTime pmIn = LocalTime.of(12, 52, 23);
        LocalTime pmOut = LocalTime.of(18, 38, 57);
        
        double total = TimeCalculator.calculateTotalHours(amIn, amOut, pmIn, pmOut);
        System.out.println("Test 2 (Total Day): " + total + " hours");
        // Expected: approx 11 hours
    }
}

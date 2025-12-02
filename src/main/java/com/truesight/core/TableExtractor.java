package com.truesight.core;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts structured table data from OCR text specifically for DTR forms
 */
public class TableExtractor {
    
    // Patterns for time extraction (handles various formats)
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2})[:.]?(\\d{2})[:.]?(\\d{2})");
    private static final Pattern LINE_PATTERN = Pattern.compile(
        "(\\d+)\\s+\\w+\\s+(.+)"  // Day number, day name, then rest of line
    );
    
    /**
     * Extract attendance records from OCR text with intelligent parsing
     */
    public static List<AttendanceRecord> extractFromDTR(String ocrText) {
        List<AttendanceRecord> records = new ArrayList<>();
        
        String[] lines = ocrText.split("\\r?\\n");
        int currentYear = LocalDate.now().getYear();
        int currentMonth = LocalDate.now().getMonthValue();
        
        System.out.println("=== Parsing DTR Text ===");
        
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.length() < 5) continue;
            
            // Skip header lines
            if (line.toLowerCase().contains("arrival") || 
                line.toLowerCase().contains("departure") ||
                line.toLowerCase().contains("official") ||
                line.toLowerCase().contains("undertime") ||
                line.toLowerCase().contains("late")) {
                continue;
            }
            
            // Match day number at start of line
            Matcher dayMatcher = Pattern.compile("^(\\d+)\\s+").matcher(line);
            if (!dayMatcher.find()) continue;
            
            try {
                int dayNum = Integer.parseInt(dayMatcher.group(1));
                
                // Extract ALL times from the entire line (regardless of spacing/formatting)
                List<LocalTime> times = extractAllTimes(line);
                
                // Cloud Vision often gives clean output - 4 times per row
                // Format: Day DayName AM_In AM_Out PM_In PM_Out
                LocalTime amArrival = times.size() > 0 ? times.get(0) : null;
                LocalTime amDeparture = times.size() > 1 ? times.get(1) : null;
                LocalTime pmArrival = times.size() > 2 ? times.get(2) : null;
                LocalTime pmDeparture = times.size() > 3 ? times.get(3) : null;
                
                // Skip if no times found at all
                if (amArrival == null && amDeparture == null && pmArrival == null && pmDeparture == null) {
                    continue;
                }
                
                LocalDate date = LocalDate.of(currentYear, currentMonth, dayNum);
                
                AttendanceRecord record = new AttendanceRecord(
                    date, amArrival, amDeparture, pmArrival, pmDeparture
                );
                
                records.add(record);
                
                System.out.printf("✓ Day %d: AM(%s→%s) PM(%s→%s) | Times found: %d | Line: %s%n",
                    dayNum, 
                    formatTime(amArrival), formatTime(amDeparture),
                    formatTime(pmArrival), formatTime(pmDeparture),
                    times.size(),
                    line.substring(0, Math.min(60, line.length()))
                );
                
            } catch (Exception e) {
                System.err.println("Failed to parse line: " + line + " | Error: " + e.getMessage());
            }
        }
        
        System.out.println("=== Total records extracted: " + records.size() + " ===");
        return records;
    }
    
    /**
     * Extract all time values from a text line
     */
    private static List<LocalTime> extractAllTimes(String text) {
        List<LocalTime> times = new ArrayList<>();
        Matcher matcher = TIME_PATTERN.matcher(text);
        
        while (matcher.find()) {
            try {
                int hour = Integer.parseInt(matcher.group(1));
                int minute = Integer.parseInt(matcher.group(2));
                int second = Integer.parseInt(matcher.group(3));
                
                // Validate time ranges
                if (hour >= 0 && hour <= 23 && minute >= 0 && minute <= 59 && second >= 0 && second <= 59) {
                    times.add(LocalTime.of(hour, minute, second));
                }
            } catch (Exception e) {
                // Skip invalid times
            }
        }
        
        return times;
    }
    
    private static String formatTime(LocalTime time) {
        return time != null ? time.toString() : "---";
    }
}

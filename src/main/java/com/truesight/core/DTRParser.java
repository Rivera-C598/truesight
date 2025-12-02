package com.truesight.core;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DTRParser {

    public List<AttendanceRecord> parseDTR(String ocrText) {
        // Use the new TableExtractor for better accuracy
        List<AttendanceRecord> records = TableExtractor.extractFromDTR(ocrText);
        
        // Fallback to legacy parsing if extraction fails
        if (records.isEmpty()) {
            System.out.println("TableExtractor found no records, trying legacy parser...");
            records = legacyParse(ocrText);
        }
        
        return records;
    }
    
    /**
     * Legacy parsing method (kept as fallback)
     */
    private List<AttendanceRecord> legacyParse(String ocrText) {
        List<AttendanceRecord> records = new ArrayList<>();
        
        // Basic parsing logic based on the provided image format
        // Lines look like: "1 Mon 7:38:10 12:52:15 12:52:23 18:38:57"
        // Regex to capture: DayNum DayName Time1 Time2 Time3 Time4
        // Note: OCR might be messy, so we need to be robust.
        
        String[] lines = ocrText.split("\n");
        Pattern pattern = Pattern.compile("(\\d+)\\s+\\w+\\s+(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?");

        int currentYear = LocalDate.now().getYear();
        int currentMonth = LocalDate.now().getMonthValue(); // Assumption: DTR is for current month

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.trim());
            if (matcher.find()) {
                try {
                    int day = Integer.parseInt(matcher.group(1));
                    LocalTime amIn = parseTime(matcher.group(2));
                    LocalTime amOut = parseTime(matcher.group(3));
                    LocalTime pmIn = parseTime(matcher.group(4));
                    LocalTime pmOut = parseTime(matcher.group(5));

                    LocalDate date = LocalDate.of(currentYear, currentMonth, day);
                    records.add(new AttendanceRecord(date, amIn, amOut, pmIn, pmOut));
                } catch (Exception e) {
                    // Skip malformed lines
                    System.err.println("Failed to parse line: " + line);
                }
            }
        }
        return records;
    }

    private LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return null;
        try {
            return LocalTime.parse(timeStr);
        } catch (Exception e) {
            return null;
        }
    }
}

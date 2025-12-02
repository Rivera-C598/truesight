package com.truesight.core;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DTRParser {
    
    private ScheduleService scheduleService;
    private int userId;

    public DTRParser() {
        // Default constructor for backward compatibility
    }
    
    public DTRParser(ScheduleService scheduleService, int userId) {
        this.scheduleService = scheduleService;
        this.userId = userId;
    }

    public List<AttendanceRecord> parseDTR(String ocrText) {
        return parseDTR(ocrText, LocalDate.now().getYear(), LocalDate.now().getMonthValue());
    }
    
    public List<AttendanceRecord> parseDTR(String ocrText, int year, int month) {
        // Use SmartDTRExtractor if we have schedule information
        if (scheduleService != null && userId > 0) {
            System.out.println("🧠 Using Smart DTR Extractor with schedule context");
            SmartDTRExtractor extractor = new SmartDTRExtractor(scheduleService, userId, year, month);
            return extractor.extract(ocrText);
        }
        
        // Fallback to TableExtractor without schedule context
        System.out.println("📋 Using Table Extractor (no schedule context)");
        List<AttendanceRecord> records = TableExtractor.extractFromDTR(ocrText);
        
        // Fallback to legacy parsing if extraction fails
        if (records.isEmpty()) {
            System.out.println("TableExtractor found no records, trying legacy parser...");
            records = legacyParse(ocrText, year, month);
        }
        
        return records;
    }
    
    /**
     * Legacy parsing method (kept as fallback)
     */
    private List<AttendanceRecord> legacyParse(String ocrText, int year, int month) {
        List<AttendanceRecord> records = new ArrayList<>();
        
        // Basic parsing logic based on the provided image format
        // Lines look like: "1 Mon 7:38:10 12:52:15 12:52:23 18:38:57"
        // Regex to capture: DayNum DayName Time1 Time2 Time3 Time4
        // Note: OCR might be messy, so we need to be robust.
        
        String[] lines = ocrText.split("\n");
        Pattern pattern = Pattern.compile("(\\d+)\\s+\\w+\\s+(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?\\s*(\\d{1,2}:\\d{2}:\\d{2})?");

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.trim());
            if (matcher.find()) {
                try {
                    int day = Integer.parseInt(matcher.group(1));
                    LocalTime amIn = parseTime(matcher.group(2));
                    LocalTime amOut = parseTime(matcher.group(3));
                    LocalTime pmIn = parseTime(matcher.group(4));
                    LocalTime pmOut = parseTime(matcher.group(5));

                    LocalDate date = LocalDate.of(year, month, day);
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

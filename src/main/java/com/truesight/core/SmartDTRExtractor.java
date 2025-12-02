package com.truesight.core;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Smart DTR extractor that uses day numbers as anchors and schedule context
 * to intelligently extract attendance data from OCR text.
 */
public class SmartDTRExtractor {
    
    private final ScheduleService scheduleService;
    private final int userId;
    private final int year;
    private final int month;
    
    // Enhanced regex patterns for robust extraction
    
    // Pattern: Day number (1-31) - more strict, must be at line start
    private static final Pattern DAY_NUMBER_PATTERN = Pattern.compile("^\\s*(\\d{1,2})\\s+", Pattern.MULTILINE);
    
    // Pattern: Day names (handles OCR errors like "Weg", "Thy", "Sart")
    private static final Pattern DAY_NAME_PATTERN = Pattern.compile(
        "\\b(Mon|Monday|Tue|Tuesday|Weg|Wea|Wed|Wednesday|Thy|Thu|Thur|Thursday|" +
        "Fri|Friday|Fr|Sat|Saturday|Sart|Sun|Sunday)\\b", 
        Pattern.CASE_INSENSITIVE
    );
    
    // Pattern: Time extraction - VERY lenient (handles various separators and OCR errors)
    // Matches: 7:38:10, 12:52:65, 7-38-10, 12.52.15, 7'38, etc.
    private static final Pattern TIME_PATTERN = Pattern.compile(
        "(\\d{1,2})[:.;,\\-'\"](\\d{1,2})(?:[:.;,\\-'\"](\\d{1,2}))?\\b"
    );
    
    // Pattern: Common OCR errors for numbers
    private static final Pattern OCR_ERROR_PATTERN = Pattern.compile(
        "^\\s*([<>?!|lSsOoI])\\s+(Mon|Tue|Wed|Thu|Fri|Sat|Sun|Weg|Thy|Sart)",
        Pattern.CASE_INSENSITIVE
    );
    
    public SmartDTRExtractor(ScheduleService scheduleService, int userId, int year, int month) {
        this.scheduleService = scheduleService;
        this.userId = userId;
        this.year = year;
        this.month = month;
    }
    
    /**
     * Extract attendance records from OCR text using day-number anchoring
     */
    public List<AttendanceRecord> extract(String ocrText) {
        System.out.println("\n=== SMART DTR EXTRACTION START ===");
        System.out.println("Context: " + year + "-" + String.format("%02d", month));
        
        // Create template with all days in the month
        int daysInMonth = getDaysInMonth();
        System.out.println("📅 Creating template for " + daysInMonth + " days");
        
        // Initialize template: create empty records for all days
        List<AttendanceRecord> template = createMonthTemplate(daysInMonth);
        
        // Clean noise
        String cleaned = cleanNoise(ocrText);
        
        // Process line by line, looking for day numbers
        String[] lines = cleaned.split("\\n");
        
        int lastDetectedDay = 0; // Track sequence
        
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            
            // Try to detect day number (including OCR errors)
            Integer dayNum = detectDayNumber(line, lastDetectedDay);
            
            if (dayNum == null || dayNum < 1 || dayNum > daysInMonth) {
                continue;
            }
            
            System.out.println("\n📅 Processing Day " + dayNum + ": " + line);
            lastDetectedDay = dayNum;
            
            // Extract ALL times from this line AND continuation lines (GREEDY COLLECTION)
            List<LocalTime> times = extractTimes(line);
            
            // 🎯 GREEDY MODE: Keep collecting times from next lines until we hit a new day number or run out
            int linesConsumed = 0; // Track how many lines we consumed
            int lookAheadLimit = 5; // Check up to 5 lines ahead for scattered times
            
            for (int j = 1; j <= lookAheadLimit && i + j < lines.length; j++) {
                String nextLine = lines[i + j].trim();
                if (nextLine.isEmpty()) {
                    linesConsumed++; // Count empty lines too
                    continue;
                }
                
                // Stop if we hit a new day number
                if (detectDayNumber(nextLine, lastDetectedDay) != null) {
                    System.out.println("   🛑 Hit next day number, stopping greedy search");
                    break;
                }
                
                // Otherwise, extract times from this line
                List<LocalTime> moreTimes = extractTimes(nextLine);
                if (!moreTimes.isEmpty()) {
                    System.out.println("   ⏰ Found " + moreTimes.size() + " more times on line +" + j + ": " + nextLine);
                    times.addAll(moreTimes);
                    linesConsumed++; // Mark this line as consumed
                } else {
                    // No times on this line, but keep looking (might be scattered)
                    linesConsumed++;
                }
                
                // Stop if we have 4 times (full day)
                if (times.size() >= 4) {
                    System.out.println("   ✅ Collected all 4 times, stopping greedy search");
                    break;
                }
            }
            
            // Skip all the lines we consumed
            i += linesConsumed;
            
            if (times.isEmpty()) {
                System.out.println("   ⚠️  No valid times found - keeping empty slot");
                continue;
            }
            
            System.out.println("   🎯 TOTAL EXTRACTED: " + times.size() + " times → " + times);
            
            // Get user's schedule for this day
            DayOfWeek dayOfWeek = getExpectedDayOfWeek(dayNum);
            Schedule schedule = scheduleService.getSchedule(userId, dayOfWeek);
            
            // Fill template slot with extracted data
            AttendanceRecord record = createRecord(dayNum, dayOfWeek, times, schedule);
            if (record != null) {
                template.set(dayNum - 1, record); // Replace template slot
                System.out.println("   ✅ Filled slot: " + formatRecord(record));
            }
        }
        
        // Return only non-empty records (or keep all for full month view)
        List<AttendanceRecord> result = new ArrayList<>();
        for (AttendanceRecord record : template) {
            // Include record if it has at least one time
            if (record.getAmArrival() != null || record.getAmDeparture() != null ||
                record.getPmArrival() != null || record.getPmDeparture() != null) {
                result.add(record);
            }
        }
        
        System.out.println("\n=== EXTRACTION COMPLETE: " + result.size() + " records (out of " + daysInMonth + " days) ===\n");
        
        return result;
    }
    
    /**
     * Create empty template for all days in the month
     */
    private List<AttendanceRecord> createMonthTemplate(int daysInMonth) {
        List<AttendanceRecord> template = new ArrayList<>();
        
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = LocalDate.of(year, month, day);
            AttendanceRecord emptyRecord = new AttendanceRecord(date, null, null, null, null);
            template.add(emptyRecord);
        }
        
        return template;
    }
    
    /**
     * Get number of days in the current month
     */
    private int getDaysInMonth() {
        LocalDate date = LocalDate.of(year, month, 1);
        return date.lengthOfMonth();
    }
    
    /**
     * Smart day number detection - handles OCR errors like "<" instead of "2"
     */
    private Integer detectDayNumber(String line, int lastDetectedDay) {
        // First, try normal detection (digit at start)
        Matcher dayMatcher = Pattern.compile("^(\\d{1,2})\\s+").matcher(line);
        if (dayMatcher.find()) {
            int detected = Integer.parseInt(dayMatcher.group(1));
            
            // Validate against sequence (warn if gap detected)
            if (lastDetectedDay > 0 && detected > lastDetectedDay + 1) {
                System.out.println("   ⚠️  Gap detected: jumped from day " + lastDetectedDay + " to " + detected);
            }
            
            return detected;
        }
        
        // If not found, check for OCR errors at the start of line
        // Common errors: < (for 2), > (for 7), ? (for 7), l (for 1), S (for 5), etc.
        Matcher errorMatcher = Pattern.compile("^([<>?!|lSsOo])\\s+(Mon|Tue|Wed|Thu|Fri|Sat|Sun|Weg|Thy|Sart)").matcher(line);
        if (errorMatcher.find()) {
            String errorChar = errorMatcher.group(1);
            String dayName = errorMatcher.group(2);
            int expectedNext = lastDetectedDay + 1;
            
            // Double-check with day name
            DayOfWeek expectedDayOfWeek = getExpectedDayOfWeek(expectedNext);
            String expectedDayName = formatDayName(expectedDayOfWeek);
            
            if (dayName.toUpperCase().startsWith(expectedDayName.substring(0, 3))) {
                System.out.println("   🔧 OCR Error: '" + errorChar + "' detected, confirmed by day name '" + dayName + "' → day " + expectedNext);
                return expectedNext;
            } else {
                System.out.println("   ⚠️  Day name mismatch: expected " + expectedDayName + ", got " + dayName);
                return expectedNext; // Still try to fix
            }
        }
        
        // Check if line has day name without number - infer from sequence
        Matcher dayNameOnly = Pattern.compile("^\\s*(Mon|Tue|Wed|Thu|Fri|Sat|Sun|Weg|Thy|Sart)\\s+\\d").matcher(line);
        if (dayNameOnly.find() && lastDetectedDay > 0) {
            int expectedNext = lastDetectedDay + 1;
            System.out.println("   🔧 Missing day number, inferring day " + expectedNext);
            return expectedNext;
        }
        
        return null;
    }
    
    /**
     * Format day of week for comparison
     */
    private String formatDayName(DayOfWeek dayOfWeek) {
        if (dayOfWeek == null) return "Unknown";
        
        switch (dayOfWeek) {
            case MONDAY: return "Monday";
            case TUESDAY: return "Tuesday";
            case WEDNESDAY: return "Wednesday";
            case THURSDAY: return "Thursday";
            case FRIDAY: return "Friday";
            case SATURDAY: return "Saturday";
            case SUNDAY: return "Sunday";
            default: return "Unknown";
        }
    }
    
    /**
     * Remove noise keywords and headers
     */
    private String cleanNoise(String text) {
        String[] noise = {
            "(?i)Official\\s+hours?.*",
            "(?i)Official\\s+Time.*",
            "(?i)UNDERTIME",
            "(?i)LATE",
            "(?i)\\bUT\\b",
            "(?i)ARRIVAL",
            "(?i)DEPARTURE",
            "(?i)TOTAL",
            "(?i)\\bDAY\\b"
        };
        
        for (String pattern : noise) {
            text = text.replaceAll(pattern, " ");
        }
        
        return text;
    }
    
    /**
     * Extract all valid times from a line - LENIENT parsing
     */
    private List<LocalTime> extractTimes(String line) {
        List<LocalTime> times = new ArrayList<>();
        Matcher matcher = TIME_PATTERN.matcher(line);
        
        while (matcher.find()) {
            try {
                int hour = Integer.parseInt(matcher.group(1));
                String minStr = matcher.group(2);
                
                // Handle OCR errors in minutes (e.g., "52:65" -> "52:15")
                int minute = Integer.parseInt(minStr);
                if (minute > 59) minute = minute % 60; // Fix OCR errors like "65"
                
                // Seconds are optional - ignore if invalid
                int second = 0;
                if (matcher.group(3) != null) {
                    try {
                        second = Integer.parseInt(matcher.group(3));
                        if (second > 59) second = 0; // Ignore bad seconds
                    } catch (Exception e) {
                        second = 0;
                    }
                }
                
                // Validate hour
                if (hour >= 0 && hour <= 23 && minute >= 0 && minute <= 59) {
                    LocalTime time = LocalTime.of(hour, minute, second);
                    times.add(time);
                    System.out.println("   ⏰ Found time: " + time);
                } else {
                    System.out.println("   ❌ Invalid time: " + hour + ":" + minute);
                }
                
            } catch (Exception e) {
                // Skip malformed times
                System.out.println("   ⚠️  Skipped malformed time: " + matcher.group());
            }
        }
        
        return times;
    }
    
    /**
     * Create attendance record using REALITY-BASED time assignment with schedule as HINT only
     * Rules:
     * 1. Extract ALL 4 times from raw data (don't stop early)
     * 2. Use 24-hour clock COMMON SENSE: 12:00+ = PM, <12:00 = AM
     * 3. Look for PAIRS: if we find start, we MUST find end
     * 4. Schedule is only a HINT - don't ignore reality!
     */
    private AttendanceRecord createRecord(int dayNum, DayOfWeek dayOfWeek, List<LocalTime> times, Schedule schedule) {
        LocalDate date = LocalDate.of(year, month, dayNum);
        
        LocalTime amArrival = null;
        LocalTime amDeparture = null;
        LocalTime pmArrival = null;
        LocalTime pmDeparture = null;
        
        // Get schedule as HINT (not law!)
        boolean scheduleHasAM = schedule != null && schedule.getAmStart() != null;
        boolean scheduleHasPM = schedule != null && schedule.getPmStart() != null;
        
        System.out.println("   📋 Schedule HINT: AM=" + scheduleHasAM + ", PM=" + scheduleHasPM);
        System.out.println("   🎯 Extracted times: " + times.size() + " → " + times);
        
        // REALITY-BASED ASSIGNMENT using COMMON SENSE
        
        if (times.size() >= 4) {
            // 🎯 IDEAL: Full day with 4 times (AM In, AM Out, PM In, PM Out)
            amArrival = times.get(0);
            amDeparture = times.get(1);
            pmArrival = times.get(2);
            pmDeparture = times.get(3);
            System.out.println("   ✅ Full day: AM(" + amArrival + " → " + amDeparture + ") | PM(" + pmArrival + " → " + pmDeparture + ")");
            
        } else if (times.size() == 3) {
            // 🍱 3 times - check for lunch transition pattern
            LocalTime t1 = times.get(0);
            LocalTime t2 = times.get(1);
            LocalTime t3 = times.get(2);
            
            long gap23 = java.time.Duration.between(t2, t3).abs().toMinutes();
            
            // Lunch pattern: times 2&3 are close (within 5 min) around noon
            if (gap23 <= 5 && t2.getHour() >= 12 && t2.getHour() <= 13) {
                amArrival = t1;
                amDeparture = t2;  // Lunch out
                pmArrival = t3;    // Lunch in
                System.out.println("   🍱 Lunch transition: AM(" + t1 + " → " + t2 + ") | PM(" + t3 + " → ?)");
            } else {
                // No lunch pattern - use time-of-day logic
                // If t1 is early morning (<12) and t2 is around lunch, and t3 is afternoon
                amArrival = t1;
                amDeparture = t2;
                pmArrival = t3;
                System.out.println("   📊 Standard 3-time: AM(" + t1 + " → " + t2 + ") | PM(" + t3 + " → ?)");
            }
            
        } else if (times.size() == 2) {
            // 🧠 COMMON SENSE: Use 24-hour clock to determine AM vs PM
            LocalTime t1 = times.get(0);
            LocalTime t2 = times.get(1);
            
            int h1 = t1.getHour();
            int h2 = t2.getHour();
            
            // Logic: If BOTH times are 12:00+ (12-23), it's a PM shift
            // If FIRST time is <12:00 (0-11), it's an AM shift
            // Exception: If times span lunch (e.g., 11:00 and 13:00), split them
            
            if (h1 >= 12 && h2 >= 12) {
                // BOTH in PM range → PM shift
                pmArrival = t1;
                pmDeparture = t2;
                System.out.println("   🌆 PM shift (both >= 12:00): PM(" + t1 + " → " + t2 + ")");
                
            } else if (h1 < 12 && h2 < 12) {
                // BOTH in AM range → AM shift
                amArrival = t1;
                amDeparture = t2;
                System.out.println("   🌅 AM shift (both < 12:00): AM(" + t1 + " → " + t2 + ")");
                
            } else {
                // Spans lunch (e.g., 10:00 and 14:00)
                // First is AM, second could be PM or lunch out
                if (h2 >= 13) {
                    // Likely PM start (came back after lunch)
                    amArrival = t1;
                    pmArrival = t2;
                    System.out.println("   🍱 Split shift: AM(" + t1 + " → ?) | PM(" + t2 + " → ?)");
                } else {
                    // Probably AM shift ending around noon
                    amArrival = t1;
                    amDeparture = t2;
                    System.out.println("   🌅 AM shift ending at lunch: AM(" + t1 + " → " + t2 + ")");
                }
            }
            
            // 🔍 OVERRIDE: If schedule says PM only, force to PM
            if (!scheduleHasAM && scheduleHasPM && amArrival != null && pmArrival == null) {
                System.out.println("   ⚠️  Schedule override: Moving AM times to PM (schedule is PM-only)");
                pmArrival = amArrival;
                pmDeparture = amDeparture;
                amArrival = null;
                amDeparture = null;
            }
            
        } else if (times.size() == 1) {
            // Single time - use schedule hint or time-of-day
            LocalTime t1 = times.get(0);
            
            if (t1.getHour() >= 12) {
                pmArrival = t1;
                System.out.println("   🌆 Single PM time: " + t1);
            } else {
                amArrival = t1;
                System.out.println("   🌅 Single AM time: " + t1);
            }
        }
        
        // Create record only if at least one time exists
        if (amArrival != null || amDeparture != null || pmArrival != null || pmDeparture != null) {
            return new AttendanceRecord(
                date,
                amArrival,
                amDeparture,
                pmArrival,
                pmDeparture
            );
        }
        
        return null;
    }
    
    /**
     * Get expected day of week for a given day number in the month
     */
    private DayOfWeek getExpectedDayOfWeek(int dayNum) {
        try {
            LocalDate date = LocalDate.of(year, month, dayNum);
            return date.getDayOfWeek();
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Format record for logging
     */
    private String formatRecord(AttendanceRecord record) {
        return String.format("%s | AM: %s-%s | PM: %s-%s",
            record.getDate(),
            format(record.getAmArrival()),
            format(record.getAmDeparture()),
            format(record.getPmArrival()),
            format(record.getPmDeparture())
        );
    }
    
    private String format(LocalTime time) {
        return time == null ? "---" : time.toString();
    }
}

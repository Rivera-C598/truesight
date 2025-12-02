# Smart DTR Extractor - How It Works

## 🎯 Core Principle: Template-Based + Smart Recovery

The extractor creates a **30/31 day template** based on the month, then fills it with OCR data. It can **auto-recover** missing day numbers using sequence inference.

## 📋 Extraction Strategy

### 1. **Template Creation**
```java
November 2025 → 30 days
Creates 30 empty slots:
  Day 1  (Nov 1, 2025 - Friday)    → empty
  Day 2  (Nov 2, 2025 - Saturday)  → empty
  Day 3  (Nov 3, 2025 - Sunday)    → empty
  ...
  Day 30 (Nov 30, 2025 - Sunday)   → empty
```

### 2. **Smart Day Number Detection**

#### Normal Detection:
```
Line: "1 Mon 7:38:10 12:52:15"
      ^
      Detected: Day 1 ✅
```

#### OCR Error Recovery:
```
Line: "< Tue 12:58:56 17:48:47"
      ^
      OCR Error: '<' detected
      Last processed: Day 1
      Expected next: Day 2
      Day name check: Tuesday ✅ (matches calendar)
      → Auto-corrected to Day 2 ✅
```

#### Missing Number Recovery:
```
Line: "Tue 12:58:56 17:48:47"
      (no number at all)
      Last processed: Day 1
      Expected next: Day 2
      → Inferred as Day 2 ✅
```

### 3. **Common OCR Errors Handled**

| OCR Reads | Actually | Recovery Method |
|-----------|----------|-----------------|
| `<` | `2` | Sequence + day name validation |
| `>` | `7` | Sequence + day name validation |
| `?` | `7` | Sequence + day name validation |
| `l` | `1` | Sequence + day name validation |
| `S` | `5` | Sequence + day name validation |
| `O` | `0` | Sequence + day name validation |
| (missing) | any | Sequence tracking |

### 4. **Validation with Day Names**

The extractor cross-checks inferred day numbers against calendar:

```
Detected: Day 2 (inferred from '<')
Calendar: November 2, 2025 = Saturday
OCR says: "Tue"
Expected: "Sat"

→ ⚠️ Mismatch warning, but still uses Day 2
   (DTR might be from different month/year)
```

### 2. **Lenient Time Parsing**
Pattern: `(\\d{1,2})[:.;,\\-'](\\d{1,2})(?:[:.;,\\-'](\\d{1,2}))?`

**Handles OCR Errors:**
- `12:52:65` → Converts to `12:52:05` (fixes invalid seconds)
- `7:38-10` → Parses as `07:38:10` (accepts dashes)
- `12.52.15` → Parses as `12:52:15` (accepts dots)
- Missing seconds → Defaults to `00`

**What Gets Extracted:**
```
1 Mon 7:38:10 12:52:15 12:52:23 18:38:57
      ^^^^^^^  ^^^^^^^^ ^^^^^^^^ ^^^^^^^^
      Time 1   Time 2   Time 3   Time 4
```

### 3. **Schedule-Aware Assignment**

The extractor checks your work schedule to determine how to assign times:

#### Scenario A: AM + PM Schedule (Mon-Fri typical)
```
Times found: [7:38:10, 12:52:15, 12:52:23, 18:38:57]
Assignment:
  AM Arrival   = 7:38:10   (1st time)
  AM Departure = 12:52:15  (2nd time)
  PM Arrival   = 12:52:23  (3rd time)
  PM Departure = 18:38:57  (4th time)
```

#### Scenario B: AM Only Schedule
```
Times found: [7:38:10, 12:52:15, 12:52:23, 18:38:57]
Assignment:
  AM Arrival   = 7:38:10   (1st time)
  AM Departure = 12:52:15  (2nd time)
  PM Arrival   = null      (ignored)
  PM Departure = null      (ignored)
```

#### Scenario C: PM Only Schedule
```
Times found: [12:52:23, 18:38:57]
Assignment:
  AM Arrival   = null      (no AM schedule)
  AM Departure = null      (no AM schedule)
  PM Arrival   = 12:52:23  (1st time)
  PM Departure = 18:38:57  (2nd time)
```

#### Scenario D: No Schedule Set (Default)
```
If 4 times found  → Assume AM + PM (split 2-2)
If 2 times found  → Assume AM only
If 1 time found   → Assume AM Arrival only
```

## 🧹 Noise Removal

Before processing, these keywords are removed:
- "Official hours of arrival and departure"
- "Official Time"
- "UNDERTIME", "LATE", "UT"
- "ARRIVAL", "DEPARTURE"
- "AM", "PM", "DAY"

## 📅 Date Construction

For day number `5` in month `11` (November) year `2025`:
```
LocalDate.of(2025, 11, 5) → 2025-11-05
```

The extractor calculates the correct day of week:
```
Day 1 = November 1, 2025 = Saturday
Day 2 = November 2, 2025 = Sunday
Day 3 = November 3, 2025 = Monday
...
```

### 5. **Template Filling**

```
Initial template (30 days, all empty):
  Day 1  → null
  Day 2  → null
  Day 3  → null
  ...

After OCR extraction:
  Day 1  → 07:38:10, 12:52:15, 12:52:23, 18:38:57 ✅
  Day 2  → 12:58:56, 17:48:47 (PM only) ✅
  Day 3  → 07:22:21, 12:12:48, 12:12:56, 16:13:23 ✅
  Day 4  → 06:57:31, 12:45:34 (AM only) ✅
  Day 5  → 07:10:13, 12:03:54, 12:04:02, 17:54:05 ✅
  Day 6  → null (weekend - no data)
  Day 7  → null (weekend - no data)
  Day 8  → 07:40:20, 12:03:19, 12:03:28, 16:41:16 ✅
  ...

Final output: Returns only non-empty days (19 records)
```

## 🔍 Debug Output Example

```
=== SMART DTR EXTRACTION START ===
Context: 2025-11
📅 Creating template for 30 days

📅 Processing Day 1: 1 Mon 7:38:10 12:52:65 12:52:33 18:38:57
   ⏰ Found time: 07:38:10
   ⏰ Found time: 12:52:05  (fixed: 65 → 05)
   ⏰ Found time: 12:52:33
   ⏰ Found time: 18:38:57
   📋 Schedule: AM=true, PM=true
   ✅ Filled slot: 2025-11-01 | AM: 07:38:10-12:52:05 | PM: 12:52:33-18:38:57

📅 Processing Day 2: < Tue 12:58:56 17:48:47
   🔧 OCR Error: '<' detected, confirmed by day name 'Tue' → day 2
   ⏰ Found time: 12:58:56
   ⏰ Found time: 17:48:47
   📋 Schedule: AM=false, PM=true
   ✅ Filled slot: 2025-11-02 | AM: ------- | PM: 12:58:56-17:48:47

📅 Processing Day 3: 3 Wed 7:22:21 12:12:48 12:12:56 16:13:23
   ⏰ Found time: 07:22:21
   ⏰ Found time: 12:12:48
   ⏰ Found time: 12:12:56
   ⏰ Found time: 16:13:23
   📋 Schedule: AM=true, PM=true
   ✅ Filled slot: 2025-11-03 | AM: 07:22:21-12:12:48 | PM: 12:12:56-16:13:23

=== EXTRACTION COMPLETE: 19 records (out of 30 days) ===
```

## ✅ Key Improvements

1. **Template-Based** - Creates 30/31 day structure based on month (Feb = 28/29)
2. **Smart Recovery** - Fixes OCR errors like `<` → `2`, `?` → `7`
3. **Sequence Tracking** - Knows what day to expect next
4. **Day Name Validation** - Cross-checks with calendar (Nov 2 = Saturday?)
5. **Gap Detection** - Warns if days are skipped (Day 1 → Day 5)
6. **Correct Dates** - Uses month/year context for real dates
7. **Error Tolerance** - Handles time OCR mistakes (65 seconds → 05)
8. **Schedule Integration** - Respects work schedule for time assignment
9. **Flexible Parsing** - Works with HH:MM:SS or just HH:MM
10. **Clean Output** - Returns only days with data (excludes empty weekends)

## 🎨 UI Integration

The DTR Review Dialog now shows:
- **Left Panel**: Extracted table (editable)
- **Right Panel**: Raw OCR text (for debugging)
- **Top**: Month/Year selector + Re-process button

You can adjust the month/year and click "Re-process" to re-extract with new context!

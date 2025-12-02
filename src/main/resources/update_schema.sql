USE truesight;

-- Run these commands to update your existing 'attendance_records' table
-- WARNING: This assumes you don't need to preserve the exact data in 'time_in'/'time_out' 
-- or that you are okay with clearing those columns.

-- 1. Add new columns for attendance records (if not exists)
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS am_in TIME;
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS am_out TIME;
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS pm_in TIME;
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS pm_out TIME;

-- 2. Drop old columns (if they exist)
ALTER TABLE attendance_records DROP COLUMN IF EXISTS time_in;
ALTER TABLE attendance_records DROP COLUMN IF EXISTS time_out;

-- 3. Update schedules table to support AM/PM shifts
-- First backup existing data
CREATE TABLE IF NOT EXISTS schedules_backup AS SELECT * FROM schedules;

-- Drop and recreate schedules table with proper structure
DROP TABLE IF EXISTS schedules;
CREATE TABLE schedules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    day_of_week VARCHAR(10) NOT NULL, -- MONDAY, TUESDAY, etc.
    am_start TIME,
    am_end TIME,
    pm_start TIME,
    pm_end TIME,
    is_active BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    UNIQUE KEY unique_user_day (user_id, day_of_week)
);

-- If you had old data in schedules_backup, you can migrate it:
-- INSERT INTO schedules (user_id, day_of_week, am_start, pm_end)
-- SELECT user_id, day_of_week, start_time, end_time FROM schedules_backup;

-- 4. Create DTR metadata table to track saved DTRs
CREATE TABLE IF NOT EXISTS dtr_metadata (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    dtr_name VARCHAR(100) NOT NULL,
    month INT NOT NULL,
    year INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    UNIQUE KEY unique_user_dtr (user_id, dtr_name)
);

-- 5. Add dtr_id to attendance_records to link them to a specific DTR
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS dtr_id INT;
ALTER TABLE attendance_records ADD CONSTRAINT fk_dtr_metadata 
    FOREIGN KEY (dtr_id) REFERENCES dtr_metadata(id) ON DELETE CASCADE;


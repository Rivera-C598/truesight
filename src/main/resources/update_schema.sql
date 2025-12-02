USE truesight;

-- Run these commands to update your existing 'attendance_records' table
-- WARNING: This assumes you don't need to preserve the exact data in 'time_in'/'time_out' 
-- or that you are okay with clearing those columns.

-- 1. Add new columns
ALTER TABLE attendance_records ADD COLUMN am_in TIME;
ALTER TABLE attendance_records ADD COLUMN am_out TIME;
ALTER TABLE attendance_records ADD COLUMN pm_in TIME;
ALTER TABLE attendance_records ADD COLUMN pm_out TIME;

-- 2. (Optional) Migrate old data if you want to keep it
-- Example: Move time_in to am_in and time_out to pm_out
-- UPDATE attendance_records SET am_in = time_in, pm_out = time_out;

-- 3. Drop old columns
ALTER TABLE attendance_records DROP COLUMN time_in;
ALTER TABLE attendance_records DROP COLUMN time_out;

# TrueSight - Employee DTR System

A Java-based Daily Time Record (DTR) management system with OCR capabilities for automated attendance tracking.

## Features

- **User Authentication** - Secure login and registration
- **OCR Processing** - Extract attendance data from DTR images using Google Cloud Vision API
- **Schedule Management** - Configure AM/PM work schedules by day of week
- **DTR Calculation** - Automated hour calculations based on employee schedules
- **Database Storage** - MySQL database for persistent data storage
- **Mobile Camera Support** - Upload DTR photos directly from mobile devices

## Requirements

- Java 21+
- Maven 3.6+
- MySQL 8.0+
- Google Cloud Vision API credentials (optional, for OCR)

## Setup

1. **Database Setup**
   ```bash
   mysql -u root -p < src/main/resources/schema.sql
   ```

2. **Configure Database**
   - Update connection details in service classes if needed
   - Default: `localhost:3306/truesight`, user: `root`, no password

3. **Build & Run**
   ```bash
   mvn clean compile
   mvn exec:java -Dexec.mainClass="com.truesight.Main"
   ```

## Usage

1. Register a new user account
2. Set up your work schedule
3. Upload DTR images for processing
4. Review and save extracted attendance data
5. View saved DTRs with calculated hours

## License

MIT License

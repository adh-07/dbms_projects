# Quick Start Guide

## 1. Setup (5 minutes)

### Download Required Libraries
1. PostgreSQL JDBC Driver:
   - Visit: https://jdbc.postgresql.org/download/
   - Download: `postgresql-42.7.1.jar`
   - Place in: `lib/postgresql-42.7.1.jar`

2. JavaFX SDK:
   - Visit: https://gluonhq.com/products/javafx/
   - Download JavaFX SDK for your OS
   - Extract and set: `JAVAFX_HOME=C:\path\to\javafx-sdk-17`

### Setup Database
```sql
-- Create database
CREATE DATABASE bttracker;

-- Connect to database
\c bttracker

-- Run schema
\i sql/schema.sql
```

## 2. Build (1 minute)

**Windows:**
```cmd
set JAVAFX_HOME=C:\path\to\javafx-sdk-17
build.bat
```

**Linux/macOS:**
```bash
export JAVAFX_HOME=/path/to/javafx-sdk-17
chmod +x build.sh
./build.sh
```

## 3. Run (30 seconds)

**Terminal 1 - Start Backend:**
```cmd
run-backend.bat    (Windows)
./run-backend.sh   (Linux/macOS)
```

**Terminal 2 - Start UI:**
```cmd
run-ui.bat         (Windows)
./run-ui.sh        (Linux/macOS)
```

## 4. Use

1. UI will show demo devices automatically
2. Select a device from dropdown
3. Watch proximity gauge update in real-time
4. View RSSI chart for signal history
5. Click "Update Calibration" to adjust distance calculation

## Default Configuration

- Database: `localhost:5432/bttracker`
- Username: `postgres`
- Password: `postgres`
- API Port: `8080`
- Update Interval: `2 seconds`

To change, edit `run-backend.bat` or `run-backend.sh`

---

See README.md for complete documentation.

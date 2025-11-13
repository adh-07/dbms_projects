# Testing Guide - Bluetooth Device Tracker

## Test Levels

### 1. Unit Tests

#### Test: RssiToDistanceConverter
```java
// Test distance calculation
RssiToDistanceConverter converter = new RssiToDistanceConverter();
CalibrationSettings cal = new CalibrationSettings(-59, 2.0);

// At 1 meter, RSSI = -59, distance should be ~1.0m
int rssi = -59;
double distance = converter.estimateDistance(rssi, cal);
assert Math.abs(distance - 1.0) < 0.1 : "Expected ~1.0m, got " + distance;

// At 2 meters, RSSI should be lower (e.g., -65)
rssi = -65;
distance = converter.estimateDistance(rssi, cal);
assert distance > 1.5 && distance < 3.0 : "Expected 1.5-3.0m, got " + distance;

// Test proximity labels
assert converter.toProximityLabel(0.5).equals("Very Near");
assert converter.toProximityLabel(1.5).equals("Near");
assert converter.toProximityLabel(3.0).equals("Medium");
assert converter.toProximityLabel(6.0).equals("Far");
```

#### Test: PostgresRepository
```java
// Setup test database
PostgresRepository repo = new PostgresRepository(
    "jdbc:postgresql://localhost:5432/bttracker_test",
    "postgres", "postgres"
);

// Test device upsert
BluetoothDeviceInfo device = new BluetoothDeviceInfo(
    "00:11:22:33:44:55", "TestDevice", true
);
repo.upsertDevice(device);

// Verify device was saved
List<BluetoothDeviceInfo> devices = repo.getAllDevices();
assert devices.size() > 0;
assert devices.get(0).getId().equals("00:11:22:33:44:55");

// Test scan event logging
repo.insertScanEvent("00:11:22:33:44:55", -65, 2.3);
List<PostgresRepository.ScanEventLog> logs = repo.getRecentLogs("00:11:22:33:44:55", 10);
assert logs.size() == 1;
assert logs.get(0).rssi == -65;

// Test calibration
repo.updateCalibration(-55, 2.5);
CalibrationSettings cal = repo.getCalibration();
assert cal.getRssiAt1m() == -55;
assert Math.abs(cal.getPathLossExponent() - 2.5) < 0.01;
```

### 2. Integration Tests

#### Test: REST API Endpoints

**Setup:**
```bash
# Start backend
java -cp "bttracker-backend.jar:lib/postgresql.jar" com.bttracker.backend.Main
```

**Test Scripts:**

```bash
# Test 1: Get devices
curl http://localhost:8080/api/devices
# Expected: [{"id":"00:11:22:33:44:55","name":"DemoDevice","connected":true}]

# Test 2: Get RSSI
curl http://localhost:8080/api/device/00:11:22:33:44:55/rssi
# Expected: {"id":"...","rssi":-65,"distance":2.3,"proximity":"Near","timestamp":"..."}

# Test 3: Get logs
curl "http://localhost:8080/api/logs?deviceId=00:11:22:33:44:55&limit=5"
# Expected: [{"id":"...","rssi":-65,"distance":2.3,"timestamp":"..."}]

# Test 4: Get calibration
curl http://localhost:8080/api/calibration
# Expected: {"rssiAt1m":-59,"pathLossExponent":2.0}

# Test 5: Update calibration
curl -X POST http://localhost:8080/api/calibration \
  -H "Content-Type: application/json" \
  -d '{"rssiAt1m":-55,"pathLossExponent":2.5}'
# Expected: {"status":"ok"}

# Verify calibration updated
curl http://localhost:8080/api/calibration
# Expected: {"rssiAt1m":-55,"pathLossExponent":2.5}
```

#### Test: Database Persistence

```sql
-- Connect to database
psql -U postgres -d bttracker

-- Verify devices table
SELECT * FROM devices;
-- Should show devices from mock adapter

-- Verify scan events
SELECT device_id, rssi, distance, ts 
FROM scan_events 
ORDER BY ts DESC 
LIMIT 10;
-- Should show recent scans

-- Verify calibration
SELECT * FROM calibration_settings;
-- Should show current settings

-- Check event count
SELECT device_id, COUNT(*) as event_count
FROM scan_events
GROUP BY device_id;
-- Should show accumulating events
```

### 3. End-to-End Tests

#### Test Scenario 1: Basic Workflow

1. **Start Backend**
   ```bash
   run-backend.bat
   ```
   - ✅ Verify console shows "Backend started successfully"
   - ✅ Verify "API: http://localhost:8080" message

2. **Start UI**
   ```bash
   run-ui.bat
   ```
   - ✅ Verify window opens
   - ✅ Verify dropdown shows devices

3. **Select Device**
   - ✅ Click dropdown, select "00:11:22:33:44:55 - DemoDevice"
   - ✅ Verify event log shows "Selected device: ..."

4. **Observe Updates**
   - ✅ Wait 2-4 seconds
   - ✅ Verify RSSI label updates (e.g., "RSSI: -65 dBm")
   - ✅ Verify distance label updates (e.g., "Distance: 2.34 m")
   - ✅ Verify proximity gauge needle moves
   - ✅ Verify proximity label shows (Very Near/Near/Medium/Far)
   - ✅ Verify chart shows data points

5. **Calibration**
   - ✅ Change "RSSI@1m" to -55
   - ✅ Change "Path Loss Exp" to 2.5
   - ✅ Click "Update Calibration"
   - ✅ Verify event log shows "Calibration updated"
   - ✅ Verify distance values change on next update

#### Test Scenario 2: Real Bluetooth (if available)

1. **Pair Bluetooth Device**
   - Pair headphones/speaker/phone with laptop
   - Ensure device stays connected

2. **Switch to Real Adapter**
   - Modify `Main.java` to use `WindowsBluetoothAdapter` (or platform-specific)
   - Rebuild: `build.bat`
   - Start backend: `run-backend.bat`

3. **Verify Real Device**
   - ✅ Device appears in UI dropdown
   - ✅ RSSI shows real values (not random)
   - ✅ RSSI changes when moving device

4. **Distance Test**
   - Place device at 1 meter
   - Record average RSSI
   - Update calibration with this value
   - Move device to 2 meters
   - ✅ Verify distance estimate is close to 2m
   - Move device to 5 meters
   - ✅ Verify distance estimate increases

### 4. Performance Tests

#### Test: Backend Performance

```bash
# Monitor CPU and memory
# Windows: Task Manager
# Linux: htop or top
# macOS: Activity Monitor

# Run backend for 10 minutes
# Expected:
#   CPU: < 5% (idle), < 20% (during scans)
#   Memory: < 100 MB
#   No memory leaks (should stabilize)
```

#### Test: Database Performance

```sql
-- Insert 10,000 scan events
DO $$
BEGIN
  FOR i IN 1..10000 LOOP
    INSERT INTO scan_events (device_id, rssi, distance, ts)
    VALUES ('00:11:22:33:44:55', -60 - (random() * 20)::int, random() * 5, NOW() - (i || ' seconds')::interval);
  END LOOP;
END $$;

-- Test query performance
EXPLAIN ANALYZE
SELECT device_id, rssi, distance, ts 
FROM scan_events 
WHERE device_id = '00:11:22:33:44:55'
ORDER BY ts DESC 
LIMIT 50;

-- Expected: < 10ms execution time (with index)
```

#### Test: UI Responsiveness

1. **Chart Performance**
   - Let chart accumulate 100+ points
   - ✅ Verify UI remains responsive
   - ✅ Verify chart renders without lag
   - ✅ Verify old points are removed (max 50)

2. **Rapid Updates**
   - Change monitor interval to 500ms
   - ✅ Verify UI updates smoothly
   - ✅ Verify no missed updates
   - ✅ Verify no UI freezing

### 5. Error Handling Tests

#### Test: Database Connection Failure

```bash
# Stop PostgreSQL
# Windows: net stop postgresql
# Linux: sudo systemctl stop postgresql

# Start backend
run-backend.bat

# Expected: Error message, graceful failure
```

#### Test: Invalid Calibration

```bash
# Try to set invalid calibration
curl -X POST http://localhost:8080/api/calibration \
  -H "Content-Type: application/json" \
  -d '{"rssiAt1m":"invalid","pathLossExponent":"abc"}'

# Expected: Error response
```

#### Test: Device Not Found

```bash
curl http://localhost:8080/api/device/INVALID_ID/rssi

# Expected: 404 error
```

### 6. Acceptance Criteria Checklist

#### Functional Requirements
- [ ] Application scans and lists paired Bluetooth devices
- [ ] Application reads RSSI from connected devices
- [ ] RSSI is converted to distance using path-loss formula
- [ ] Distance is accurate within ±30% (after calibration)
- [ ] Proximity gauge displays 4 zones (Very Near, Near, Medium, Far)
- [ ] Gauge needle updates in real-time
- [ ] RSSI time-series chart displays last 50 readings
- [ ] Chart updates every 2 seconds
- [ ] Device connect/disconnect events are logged
- [ ] Calibration settings can be updated via UI
- [ ] Calibration settings persist in database
- [ ] REST API exposes all required endpoints
- [ ] All endpoints return valid JSON
- [ ] Database stores scan events indefinitely
- [ ] Application works without Maven/Gradle

#### Non-Functional Requirements
- [ ] Build completes using javac + jar commands
- [ ] Application runs on Windows
- [ ] Application runs on Linux (with platform adapter)
- [ ] Application runs on macOS (with platform adapter)
- [ ] UI response time < 100ms for user interactions
- [ ] Backend handles 100+ scan events without performance degradation
- [ ] Database queries execute in < 10ms
- [ ] Memory usage stays under 200 MB
- [ ] No memory leaks during 1-hour run
- [ ] Application recovers gracefully from database disconnection
- [ ] Invalid input is handled with error messages

#### Documentation
- [ ] README includes architecture diagram
- [ ] README includes API specification
- [ ] README documents RSSI formula
- [ ] README includes calibration procedure
- [ ] README includes build instructions
- [ ] README includes run instructions
- [ ] README includes cross-platform guidance
- [ ] README includes security considerations
- [ ] README includes testing plan
- [ ] README includes troubleshooting guide
- [ ] Quick start guide is available
- [ ] Platform-specific implementation guide is available

### 7. Regression Tests

**After any code change, run:**

1. **Build Test**
   ```bash
   build.bat  # Should complete without errors
   ```

2. **Backend Test**
   ```bash
   run-backend.bat  # Should start successfully
   curl http://localhost:8080/api/devices  # Should return devices
   ```

3. **UI Test**
   ```bash
   run-ui.bat  # Should open window
   # Manually verify: dropdown, gauge, chart all work
   ```

4. **Database Test**
   ```sql
   SELECT COUNT(*) FROM scan_events;  # Should increase over time
   ```

### 8. Test Automation (Optional)

For automated testing, create a test script:

**test.bat (Windows):**
```batch
@echo off
echo === Running Tests ===

echo [1/4] Building...
call build.bat
if %ERRORLEVEL% NEQ 0 exit /b 1

echo [2/4] Starting backend...
start /B run-backend.bat
timeout /t 5

echo [3/4] Testing API...
curl http://localhost:8080/api/devices > nul
if %ERRORLEVEL% NEQ 0 (
    echo FAIL: API not responding
    exit /b 1
)
echo PASS: API responding

echo [4/4] Stopping backend...
taskkill /F /IM java.exe /T

echo === All Tests Passed ===
```

---

## Test Report Template

```
Test Report - Bluetooth Device Tracker
Date: _______________
Tester: _____________
Platform: ___________

Unit Tests:
  [ ] RssiToDistanceConverter - PASS/FAIL
  [ ] PostgresRepository - PASS/FAIL
  [ ] MockBluetoothAdapter - PASS/FAIL

Integration Tests:
  [ ] REST API - PASS/FAIL
  [ ] Database Persistence - PASS/FAIL

End-to-End Tests:
  [ ] Basic Workflow - PASS/FAIL
  [ ] Real Bluetooth - PASS/FAIL (N/A if no hardware)

Performance Tests:
  [ ] Backend Performance - PASS/FAIL
  [ ] Database Performance - PASS/FAIL
  [ ] UI Responsiveness - PASS/FAIL

Error Handling:
  [ ] Database Failure - PASS/FAIL
  [ ] Invalid Input - PASS/FAIL

Acceptance Criteria:
  [ ] All functional requirements - PASS/FAIL
  [ ] All non-functional requirements - PASS/FAIL
  [ ] All documentation - PASS/FAIL

Issues Found:
1. ___________________________
2. ___________________________
3. ___________________________

Overall Result: PASS / FAIL
```

---

**End of Testing Guide**

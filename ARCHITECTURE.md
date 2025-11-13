# Architecture Diagram

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        USER INTERFACE LAYER                      │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │              JavaFX Desktop Application                   │  │
│  │                                                            │  │
│  │  ├─ Device Selector (ComboBox)                           │  │
│  │  ├─ Proximity Gauge (Custom Canvas Widget)               │  │
│  │  ├─ RSSI Display (Label)                                 │  │
│  │  ├─ Distance Display (Label)                             │  │
│  │  ├─ Time Series Chart (LineChart)                        │  │
│  │  ├─ Event Log (TextArea)                                 │  │
│  │  └─ Calibration Controls (TextField + Button)            │  │
│  └──────────────────────────────────────────────────────────┘  │
│                              │                                   │
│                              │ HTTP GET/POST                     │
│                              ▼                                   │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                      REST API LAYER (Port 8080)                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │            com.sun.net.httpserver.HttpServer              │  │
│  │                                                            │  │
│  │  Endpoints:                                               │  │
│  │  ├─ GET  /api/devices                                     │  │
│  │  ├─ GET  /api/device/{id}/rssi                            │  │
│  │  ├─ GET  /api/logs?deviceId={id}&limit={n}               │  │
│  │  ├─ GET  /api/calibration                                 │  │
│  │  └─ POST /api/calibration                                 │  │
│  └──────────────────────────────────────────────────────────┘  │
│                              │                                   │
│                              ▼                                   │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                       BUSINESS LOGIC LAYER                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │            DeviceMonitorService                           │  │
│  │                                                            │  │
│  │  ├─ Periodic scanning (every 2s)                         │  │
│  │  ├─ Device discovery                                      │  │
│  │  ├─ RSSI reading                                          │  │
│  │  ├─ Distance calculation                                  │  │
│  │  └─ Event persistence                                     │  │
│  └──────────────────────────────────────────────────────────┘  │
│           │                    │                    │            │
│           ▼                    ▼                    ▼            │
│  ┌────────────────┐  ┌──────────────────┐  ┌──────────────┐   │
│  │ Bluetooth      │  │ RssiToDistance   │  │ Postgres     │   │
│  │ Adapter        │  │ Converter        │  │ Repository   │   │
│  │                │  │                  │  │              │   │
│  │ • isSupported  │  │ • Formula:       │  │ • upsert     │   │
│  │ • listDevices  │  │   d = 10^((R1-R) │  │ • insert     │   │
│  │ • readRssi     │  │       /(10*n))   │  │ • query      │   │
│  └────────────────┘  └──────────────────┘  └──────────────┘   │
│           │                                         │            │
│           ▼                                         ▼            │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                      PLATFORM / DATA LAYER                       │
│                                                                   │
│  ┌──────────────────────┐         ┌──────────────────────────┐ │
│  │  Platform Bluetooth  │         │   PostgreSQL Database    │ │
│  │                      │         │                          │ │
│  │  Windows:            │         │  Tables:                 │ │
│  │  • Bluecove          │         │  ├─ devices              │ │
│  │  • Windows BT API    │         │  ├─ scan_events          │ │
│  │                      │         │  └─ calibration_settings │ │
│  │  Linux:              │         │                          │ │
│  │  • BlueZ via D-Bus   │         │  JDBC Driver:            │ │
│  │                      │         │  postgresql-42.7.1.jar   │ │
│  │  macOS:              │         │                          │ │
│  │  • IOBluetooth       │         │  Port: 5432              │ │
│  │                      │         │                          │ │
│  │  Mock (Testing):     │         │                          │ │
│  │  • Simulated data    │         │                          │ │
│  └──────────────────────┘         └──────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

## Component Diagram

```
┌────────────────────────────────────────────────────────────┐
│                    Core Domain Models                       │
├────────────────────────────────────────────────────────────┤
│  BluetoothDeviceInfo  │  RssiReading  │  CalibrationSettings │
│  • id: String         │  • deviceId   │  • rssiAt1m: int     │
│  • name: String       │  • rssi: int  │  • pathLossExp: double│
│  • connected: boolean │  • timestamp  │                      │
└────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────┐
│                    Core Services                            │
├────────────────────────────────────────────────────────────┤
│  BluetoothAdapter (interface)                              │
│  ├─ MockBluetoothAdapter (implementation)                  │
│  ├─ WindowsBluetoothAdapter (optional)                     │
│  ├─ LinuxBluetoothAdapter (optional)                       │
│  └─ MacOSBluetoothAdapter (optional)                       │
│                                                             │
│  RssiToDistanceConverter                                   │
│  • estimateDistance(rssi, calibration): double             │
│  • toProximityLabel(distance): String                      │
│                                                             │
│  PostgresRepository                                         │
│  • upsertDevice(device): void                              │
│  • insertScanEvent(id, rssi, distance): void               │
│  • getRecentLogs(id, limit): List<ScanEventLog>            │
│  • getCalibration(): CalibrationSettings                   │
│  • updateCalibration(rssi, exp): void                      │
└────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────┐
│                    Backend Layer                            │
├────────────────────────────────────────────────────────────┤
│  DeviceMonitorService                                      │
│  • startMonitoring(intervalMs): void                       │
│  • stop(): void                                            │
│  • getDevices(): List<BluetoothDeviceInfo>                 │
│  • getCurrentRssi(deviceId): Optional<RssiReading>         │
│  • getLogs(deviceId, limit): List<ScanEventLog>            │
│  • getCalibration(): CalibrationSettings                   │
│  • updateCalibration(rssi, exp): void                      │
│                                                             │
│  RestApiServer                                             │
│  • start(): void                                           │
│  • stop(): void                                            │
│  • handleGetDevices(exchange): void                        │
│  • handleGetDeviceRssi(exchange): void                     │
│  • handleGetLogs(exchange): void                           │
│  • handleCalibration(exchange): void                       │
│                                                             │
│  Main                                                       │
│  • main(args): void                                        │
└────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────┐
│                    UI Layer                                 │
├────────────────────────────────────────────────────────────┤
│  ProximityGauge (extends Canvas)                           │
│  • setValue(value, label): void                            │
│  • draw(): void                                            │
│                                                             │
│  MainApplication (extends Application)                     │
│  • start(stage): void                                      │
│  • loadDevices(): void                                     │
│  • updateRssiData(): void                                  │
│  • loadCalibration(): void                                 │
│  • updateCalibration(): void                               │
│  • startAutoUpdate(): void                                 │
│  • cleanup(): void                                         │
└────────────────────────────────────────────────────────────┘
```

## Data Flow Diagram

```
┌──────────┐
│  User    │
└────┬─────┘
     │ 1. Selects device
     ▼
┌─────────────────┐
│   JavaFX UI     │
└────┬────────────┘
     │ 2. HTTP GET /api/device/{id}/rssi
     ▼
┌─────────────────┐
│  REST API       │
└────┬────────────┘
     │ 3. getCurrentRssi(deviceId)
     ▼
┌──────────────────────┐
│ DeviceMonitorService │
└────┬─────────────────┘
     │ 4. readRssi(deviceId)
     ▼
┌─────────────────┐
│ BluetoothAdapter│◄─────── Platform BT API
└────┬────────────┘
     │ 5. Returns RssiReading(-65 dBm)
     ▼
┌──────────────────────┐
│ DeviceMonitorService │
└────┬─────────────────┘
     │ 6. getCalibration()
     ▼
┌─────────────────┐
│ PostgresRepo    │◄─────── PostgreSQL
└────┬────────────┘
     │ 7. Returns CalibrationSettings
     ▼
┌──────────────────────┐
│ RssiToDistance       │
│ Converter            │
│ distance = 10^       │
│   ((R1-R)/(10*n))    │
└────┬─────────────────┘
     │ 8. Returns distance (2.3m)
     ▼
┌──────────────────────┐
│ DeviceMonitorService │
│ + toProximityLabel   │
└────┬─────────────────┘
     │ 9. insertScanEvent()
     ▼
┌─────────────────┐
│ PostgresRepo    │──────► PostgreSQL (persists)
└────┬────────────┘
     │ 10. JSON Response
     │     {"rssi":-65,"distance":2.3,"proximity":"Near"}
     ▼
┌─────────────────┐
│  REST API       │
└────┬────────────┘
     │ 11. HTTP 200 OK + JSON
     ▼
┌─────────────────┐
│   JavaFX UI     │
│ • Updates gauge │
│ • Updates chart │
│ • Logs event    │
└─────────────────┘
```

## Database Schema Diagram

```
┌─────────────────────────────────────┐
│           devices                    │
├─────────────────────────────────────┤
│ id (PK)          TEXT                │
│ name             TEXT                │
│ connected        BOOLEAN             │
│ last_seen        TIMESTAMP WITH TZ   │
└─────────────────────────────────────┘
                │
                │ 1:N
                │
                ▼
┌─────────────────────────────────────┐
│         scan_events                  │
├─────────────────────────────────────┤
│ id (PK)          BIGSERIAL           │
│ device_id (FK)   TEXT                │
│ rssi             INTEGER             │
│ distance         DOUBLE PRECISION    │
│ ts               TIMESTAMP WITH TZ   │
│                                      │
│ INDEX: (device_id, ts DESC)          │
└─────────────────────────────────────┘

┌─────────────────────────────────────┐
│    calibration_settings              │
├─────────────────────────────────────┤
│ id (PK)              SMALLINT        │
│ rssi_at_1m           INTEGER         │
│ path_loss_exponent   DOUBLE PRECISION│
│ updated_at           TIMESTAMP WITH TZ│
│                                      │
│ Singleton: id always = 1             │
└─────────────────────────────────────┘
```

## Deployment Diagram

```
┌────────────────────────────────────────────────────────┐
│                  Developer Machine                      │
│                                                         │
│  ┌──────────────────────────────────────────────────┐ │
│  │  Windows / Linux / macOS                         │ │
│  │                                                   │ │
│  │  ┌─────────────────┐    ┌────────────────────┐  │ │
│  │  │  Backend Process │    │   UI Process       │  │ │
│  │  │  (Java 11+)      │    │   (JavaFX)         │  │ │
│  │  │                  │    │                    │  │ │
│  │  │  Port: 8080      │◄───┤  HTTP Client       │  │ │
│  │  │                  │    │                    │  │ │
│  │  └────────┬─────────┘    └────────────────────┘  │ │
│  │           │                                       │ │
│  │           │ JDBC                                  │ │
│  │           ▼                                       │ │
│  │  ┌─────────────────┐                             │ │
│  │  │  PostgreSQL     │                             │ │
│  │  │  Database       │                             │ │
│  │  │  Port: 5432     │                             │ │
│  │  └─────────────────┘                             │ │
│  │                                                   │ │
│  │  ┌─────────────────┐                             │ │
│  │  │  Bluetooth      │                             │ │
│  │  │  Hardware       │                             │ │
│  │  └─────────────────┘                             │ │
│  └──────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────┘

Build Artifacts:
├─ bttracker-backend.jar  (Backend server)
├─ bttracker-ui.jar       (JavaFX application)
└─ lib/
   └─ postgresql-42.7.1.jar

Dependencies:
├─ JDK 11+ (with javac, jar, java)
├─ JavaFX SDK 17+
└─ PostgreSQL 12+
```

## Class Hierarchy

```
java.lang.Object
├─ com.bttracker.core.BluetoothDeviceInfo
├─ com.bttracker.core.RssiReading
├─ com.bttracker.core.CalibrationSettings
├─ com.bttracker.core.RssiToDistanceConverter
├─ com.bttracker.core.PostgresRepository
│  └─ PostgresRepository.ScanEventLog (inner class)
├─ com.bttracker.backend.DeviceMonitorService
├─ com.bttracker.backend.RestApiServer
└─ com.bttracker.backend.Main

java.lang.Interface
└─ com.bttracker.core.BluetoothAdapter
   ├─ MockBluetoothAdapter (implements)
   ├─ WindowsBluetoothAdapter (implements, optional)
   ├─ LinuxBluetoothAdapter (implements, optional)
   └─ MacOSBluetoothAdapter (implements, optional)

javafx.scene.canvas.Canvas
└─ com.bttracker.ui.ProximityGauge (extends)

javafx.application.Application
└─ com.bttracker.ui.MainApplication (extends)
```

---

## Build and Runtime Flow

```
Source Code
    │
    ▼
┌────────────────┐
│ javac (compile)│
│ -d build       │
│ -cp lib/*.jar  │
└───────┬────────┘
        │
        ▼
  .class files
    │
    ▼
┌────────────────┐
│ jar (package)  │
│ cfe *.jar      │
└───────┬────────┘
        │
        ▼
  Executable JARs
  ├─ bttracker-backend.jar
  └─ bttracker-ui.jar
        │
        ▼
┌────────────────┐
│ java (run)     │
│ -cp jar:lib/*  │
└───────┬────────┘
        │
        ▼
  Running Application
```

---

**End of Architecture Documentation**

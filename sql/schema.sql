-- Bluetooth Device Tracker Database Schema
-- PostgreSQL 12+

CREATE TABLE IF NOT EXISTS devices (
    id TEXT PRIMARY KEY,            -- MAC address or BLE UUID
    name TEXT NOT NULL,
    connected BOOLEAN NOT NULL DEFAULT FALSE,
    last_seen TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS scan_events (
    id BIGSERIAL PRIMARY KEY,
    device_id TEXT NOT NULL REFERENCES devices(id),
    rssi INTEGER NOT NULL,
    distance DOUBLE PRECISION,
    ts TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS calibration_settings (
    id SMALLINT PRIMARY KEY DEFAULT 1,
    rssi_at_1m INTEGER NOT NULL,          -- e.g., -59
    path_loss_exponent DOUBLE PRECISION NOT NULL, -- e.g., 2.0
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_scan_events_device_ts ON scan_events(device_id, ts DESC);

-- Insert default calibration settings
INSERT INTO calibration_settings (id, rssi_at_1m, path_loss_exponent, updated_at)
VALUES (1, -59, 2.0, NOW())
ON CONFLICT (id) DO NOTHING;
-- Bluetooth Device Tracker Database Schema
-- PostgreSQL 12+

CREATE TABLE IF NOT EXISTS devices (
    id TEXT PRIMARY KEY,            -- MAC address or BLE UUID
    name TEXT NOT NULL,
    connected BOOLEAN NOT NULL DEFAULT FALSE,
    last_seen TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS scan_events (
    id BIGSERIAL PRIMARY KEY,
    device_id TEXT NOT NULL REFERENCES devices(id),
    rssi INTEGER NOT NULL,
    distance DOUBLE PRECISION,
    ts TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS calibration_settings (
    id SMALLINT PRIMARY KEY DEFAULT 1,
    rssi_at_1m INTEGER NOT NULL,          -- e.g., -59
    path_loss_exponent DOUBLE PRECISION NOT NULL, -- e.g., 2.0
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_scan_events_device_ts ON scan_events(device_id, ts DESC);

-- Insert default calibration settings
INSERT INTO calibration_settings (id, rssi_at_1m, path_loss_exponent, updated_at)
VALUES (1, -59, 2.0, NOW())
ON CONFLICT (id) DO NOTHING;

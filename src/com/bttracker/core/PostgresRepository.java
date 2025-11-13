package com.bttracker.core;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresRepository {
    private final String url;
    private final String user;
    private final String password;

    public PostgresRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public void upsertDevice(BluetoothDeviceInfo device) throws SQLException {
        String sql = "INSERT INTO devices (id, name, connected, last_seen) VALUES (?, ?, ?, NOW()) " +
                     "ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, connected = EXCLUDED.connected, last_seen = NOW()";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, device.getId());
            ps.setString(2, device.getName());
            ps.setBoolean(3, device.isConnected());
            ps.executeUpdate();
        }
    }

    public void insertScanEvent(String deviceId, int rssi, double distance) throws SQLException {
        String sql = "INSERT INTO scan_events (device_id, rssi, distance, ts) VALUES (?, ?, ?, NOW())";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, deviceId);
            ps.setInt(2, rssi);
            ps.setDouble(3, distance);
            ps.executeUpdate();
        }
    }

    public List<ScanEventLog> getRecentLogs(String deviceId, int limit) throws SQLException {
        String sql = "SELECT device_id, rssi, distance, ts FROM scan_events WHERE device_id = ? ORDER BY ts DESC LIMIT ?";
        List<ScanEventLog> logs = new ArrayList<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, deviceId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new ScanEventLog(
                        rs.getString("device_id"),
                        rs.getInt("rssi"),
                        rs.getDouble("distance"),
                        rs.getTimestamp("ts").toInstant()
                    ));
                }
            }
        }
        return logs;
    }

    public CalibrationSettings getCalibration() throws SQLException {
        String sql = "SELECT rssi_at_1m, path_loss_exponent FROM calibration_settings WHERE id = 1";
        try (Connection c = connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return new CalibrationSettings(rs.getInt("rssi_at_1m"), rs.getDouble("path_loss_exponent"));
            }
        }
        return new CalibrationSettings(-59, 2.0); // default
    }

    public void updateCalibration(int rssiAt1m, double pathLossExponent) throws SQLException {
        String sql = "INSERT INTO calibration_settings (id, rssi_at_1m, path_loss_exponent, updated_at) " +
                     "VALUES (1, ?, ?, NOW()) ON CONFLICT (id) DO UPDATE SET rssi_at_1m = EXCLUDED.rssi_at_1m, " +
                     "path_loss_exponent = EXCLUDED.path_loss_exponent, updated_at = NOW()";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, rssiAt1m);
            ps.setDouble(2, pathLossExponent);
            ps.executeUpdate();
        }
    }

    public List<BluetoothDeviceInfo> getAllDevices() throws SQLException {
        String sql = "SELECT id, name, connected FROM devices ORDER BY last_seen DESC";
        List<BluetoothDeviceInfo> devices = new ArrayList<>();
        try (Connection c = connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                devices.add(new BluetoothDeviceInfo(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getBoolean("connected")
                ));
            }
        }
        return devices;
    }

    public static class ScanEventLog {
        public final String deviceId;
        public final int rssi;
        public final double distance;
        public final Instant timestamp;

        public ScanEventLog(String deviceId, int rssi, double distance, Instant timestamp) {
            this.deviceId = deviceId;
            this.rssi = rssi;
            this.distance = distance;
            this.timestamp = timestamp;
        }
    }
}

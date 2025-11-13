package com.bttracker.core;

public class RssiReading {
    private final String deviceId;
    private final int rssi;
    private final long timestampMillis;

    public RssiReading(String deviceId, int rssi, long timestampMillis) {
        this.deviceId = deviceId;
        this.rssi = rssi;
        this.timestampMillis = timestampMillis;
    }

    public String getDeviceId() { return deviceId; }
    public int getRssi() { return rssi; }
    public long getTimestampMillis() { return timestampMillis; }
}

package com.bttracker.core;

public class BluetoothDeviceInfo {
    private final String id;
    private final String name;
    private final boolean connected;

    public BluetoothDeviceInfo(String id, String name, boolean connected) {
        this.id = id;
        this.name = name;
        this.connected = connected;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public boolean isConnected() { return connected; }
}

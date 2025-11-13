package com.bttracker.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Mock implementation for testing without real Bluetooth hardware.
 * Simulates a single device with fluctuating RSSI.
 */
public class MockBluetoothAdapter implements BluetoothAdapter {
    private final Random rand = new Random();

    @Override
    public boolean isSupported() { 
        return true; 
    }

    @Override
    public List<BluetoothDeviceInfo> listConnectedDevices() {
        List<BluetoothDeviceInfo> list = new ArrayList<>();
        list.add(new BluetoothDeviceInfo("00:11:22:33:44:55", "DemoDevice", true));
        list.add(new BluetoothDeviceInfo("AA:BB:CC:DD:EE:FF", "TestHeadphones", true));
        return list;
    }

    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        // Simulate RSSI between -50 and -79 dBm
        int rssi = -50 - rand.nextInt(30);
        return Optional.of(new RssiReading(deviceId, rssi, System.currentTimeMillis()));
    }
}

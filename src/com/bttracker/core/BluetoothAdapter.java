package com.bttracker.core;

import java.util.List;
import java.util.Optional;

/**
 * Platform-abstraction for Bluetooth operations.
 * 
 * Platform-specific implementations:
 * - Windows: Use tinyb (Intel's Bluetooth library) or JNI wrapper for Windows Bluetooth API
 * - Linux: Use BlueZ via D-Bus (tinyb or bluez-dbus-java)
 * - macOS: Use IOBluetooth framework via JNI
 * - Android: Use android.bluetooth.BluetoothAdapter (requires Android SDK)
 */
public interface BluetoothAdapter {
    boolean isSupported();
    List<BluetoothDeviceInfo> listConnectedDevices();
    Optional<RssiReading> readRssi(String deviceId);
}

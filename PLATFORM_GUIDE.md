# Platform-Specific Bluetooth Implementation Guide

## Overview
The application uses a `BluetoothAdapter` interface to abstract platform-specific Bluetooth operations. This guide explains how to implement real Bluetooth support for each platform.

---

## Windows Implementation

### Option 1: Bluecove (Recommended for Desktop)

**Download:**
- JAR: http://bluecove.org/
- File: `bluecove-2.1.1.jar` and `bluecove-gpl-2.1.1.jar`
- Place in `lib/` folder

**Implementation:**
```java
package com.bttracker.core;

import javax.bluetooth.*;
import javax.microedition.io.Connector;
import javax.microedition.io.StreamConnection;
import java.io.IOException;
import java.util.*;

public class WindowsBluetoothAdapter implements BluetoothAdapter {
    private LocalDevice localDevice;
    
    public WindowsBluetoothAdapter() throws BluetoothStateException {
        localDevice = LocalDevice.getLocalDevice();
    }
    
    @Override
    public boolean isSupported() {
        return localDevice != null;
    }
    
    @Override
    public List<BluetoothDeviceInfo> listConnectedDevices() {
        List<BluetoothDeviceInfo> devices = new ArrayList<>();
        try {
            RemoteDevice[] remoteDevices = localDevice.getDiscoveryAgent()
                .retrieveDevices(DiscoveryAgent.PREKNOWN);
            
            if (remoteDevices != null) {
                for (RemoteDevice rd : remoteDevices) {
                    String name = rd.getFriendlyName(false);
                    String address = rd.getBluetoothAddress();
                    devices.add(new BluetoothDeviceInfo(address, name, true));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return devices;
    }
    
    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        // Note: JSR-82 doesn't expose RSSI directly
        // For Windows, you need to use native code or estimate
        // This is a limitation of bluecove
        return Optional.empty();
    }
}
```

**Limitations:**
- Bluecove (JSR-82) doesn't expose RSSI values
- For real RSSI, you need Windows Bluetooth API via JNI

### Option 2: Windows Bluetooth API via JNI

**Create Native Wrapper (C++):**
```cpp
// WindowsBluetooth.cpp
#include <jni.h>
#include <windows.h>
#include <bluetoothapis.h>

#pragma comment(lib, "Bthprops.lib")

JNIEXPORT jint JNICALL Java_com_bttracker_core_WindowsBluetoothAdapter_getRssiNative
  (JNIEnv *env, jobject obj, jstring deviceAddress) {
    
    // Convert device address
    const char* addr = env->GetStringUTFChars(deviceAddress, 0);
    
    // Query RSSI using Windows API
    BLUETOOTH_DEVICE_INFO deviceInfo = {0};
    deviceInfo.dwSize = sizeof(BLUETOOTH_DEVICE_INFO);
    
    // ... Windows API calls to get RSSI ...
    
    jint rssi = -65; // Return actual RSSI
    
    env->ReleaseStringUTFChars(deviceAddress, addr);
    return rssi;
}
```

**Build Native Library:**
```cmd
cl /I"%JAVA_HOME%\include" /I"%JAVA_HOME%\include\win32" /LD WindowsBluetooth.cpp
```

**Java Wrapper:**
```java
public class WindowsBluetoothAdapter implements BluetoothAdapter {
    static {
        System.loadLibrary("WindowsBluetooth");
    }
    
    private native int getRssiNative(String deviceAddress);
    
    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        int rssi = getRssiNative(deviceId);
        return Optional.of(new RssiReading(deviceId, rssi, System.currentTimeMillis()));
    }
}
```

---

## Linux Implementation

### Using BlueZ and bluez-dbus-java

**Download:**
- Repository: https://github.com/hypfvieh/bluez-dbus
- Add to `lib/`: `bluez-dbus-0.1.4.jar` and dependencies

**Implementation:**
```java
package com.bttracker.core;

import org.bluez.*;
import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.exceptions.DBusException;
import java.util.*;

public class LinuxBluetoothAdapter implements BluetoothAdapter {
    private DBusConnection dbusConn;
    
    public LinuxBluetoothAdapter() throws DBusException {
        dbusConn = DBusConnection.getConnection(DBusConnection.DBusBusType.SYSTEM);
    }
    
    @Override
    public boolean isSupported() {
        return dbusConn != null;
    }
    
    @Override
    public List<BluetoothDeviceInfo> listConnectedDevices() {
        List<BluetoothDeviceInfo> devices = new ArrayList<>();
        try {
            BluetoothAdapter adapter = dbusConn.getRemoteObject(
                "org.bluez", "/org/bluez/hci0", BluetoothAdapter.class);
            
            List<String> devicePaths = adapter.GetDevices();
            for (String path : devicePaths) {
                BluetoothDevice device = dbusConn.getRemoteObject(
                    "org.bluez", path, BluetoothDevice.class);
                
                Map<String, Variant> props = device.GetProperties();
                String address = props.get("Address").getValue().toString();
                String name = props.get("Name").getValue().toString();
                boolean connected = (Boolean) props.get("Connected").getValue();
                
                if (connected) {
                    devices.add(new BluetoothDeviceInfo(address, name, connected));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return devices;
    }
    
    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        try {
            String devicePath = "/org/bluez/hci0/dev_" + deviceId.replace(":", "_");
            BluetoothDevice device = dbusConn.getRemoteObject(
                "org.bluez", devicePath, BluetoothDevice.class);
            
            Map<String, Variant> props = device.GetProperties();
            Short rssi = (Short) props.get("RSSI").getValue();
            
            return Optional.of(new RssiReading(deviceId, rssi.intValue(), 
                System.currentTimeMillis()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
```

**Prerequisites:**
```bash
# Install BlueZ
sudo apt-get install bluez

# Add user to bluetooth group
sudo usermod -a -G bluetooth $USER

# Restart session
```

---

## macOS Implementation

### Using IOBluetooth Framework via JNI

**Create Native Wrapper (Objective-C):**
```objc
// MacOSBluetooth.m
#import <Foundation/Foundation.h>
#import <IOBluetooth/IOBluetooth.h>
#import <jni.h>

JNIEXPORT jint JNICALL Java_com_bttracker_core_MacOSBluetoothAdapter_getRssiNative
  (JNIEnv *env, jobject obj, jstring deviceAddress) {
    
    NSString *addr = [NSString stringWithUTF8String:
        (*env)->GetStringUTFChars(env, deviceAddress, 0)];
    
    IOBluetoothDevice *device = [IOBluetoothDevice deviceWithAddressString:addr];
    
    if (device && [device isConnected]) {
        BluetoothHCIRSSIValue rssi = [device rawRSSI];
        return (jint)rssi;
    }
    
    return -100; // Error value
}
```

**Build Native Library:**
```bash
clang -dynamiclib -framework IOBluetooth -framework Foundation \
      -I$JAVA_HOME/include -I$JAVA_HOME/include/darwin \
      -o libMacOSBluetooth.dylib MacOSBluetooth.m
```

**Java Wrapper:**
```java
public class MacOSBluetoothAdapter implements BluetoothAdapter {
    static {
        System.loadLibrary("MacOSBluetooth");
    }
    
    private native int getRssiNative(String deviceAddress);
    private native String[] listDevicesNative();
    
    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        int rssi = getRssiNative(deviceId);
        if (rssi != -100) {
            return Optional.of(new RssiReading(deviceId, rssi, 
                System.currentTimeMillis()));
        }
        return Optional.empty();
    }
}
```

---

## Android Implementation

**Prerequisites:**
- Android SDK
- Build with Gradle (not manual javac)

**Implementation:**
```java
package com.bttracker.core;

import android.bluetooth.*;
import android.content.Context;
import java.util.*;

public class AndroidBluetoothAdapter implements BluetoothAdapter {
    private android.bluetooth.BluetoothAdapter btAdapter;
    private Context context;
    
    public AndroidBluetoothAdapter(Context context) {
        this.context = context;
        btAdapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
    }
    
    @Override
    public boolean isSupported() {
        return btAdapter != null;
    }
    
    @Override
    public List<BluetoothDeviceInfo> listConnectedDevices() {
        List<BluetoothDeviceInfo> devices = new ArrayList<>();
        
        Set<android.bluetooth.BluetoothDevice> pairedDevices = 
            btAdapter.getBondedDevices();
        
        for (android.bluetooth.BluetoothDevice device : pairedDevices) {
            devices.add(new BluetoothDeviceInfo(
                device.getAddress(),
                device.getName(),
                device.getBondState() == android.bluetooth.BluetoothDevice.BOND_BONDED
            ));
        }
        return devices;
    }
    
    @Override
    public Optional<RssiReading> readRssi(String deviceId) {
        // For BLE devices, you can read RSSI during scan
        // For Classic Bluetooth, RSSI requires active connection
        
        // This requires BLE scan callback implementation
        // See Android documentation for BluetoothLeScanner
        
        return Optional.empty();
    }
}
```

**Permissions (AndroidManifest.xml):**
```xml
<uses-permission android:name="android.permission.BLUETOOTH"/>
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN"/>
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>
<uses-permission android:name="android.permission.BLUETOOTH_SCAN"/>
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT"/>
```

---

## Platform Auto-Detection

**Update Main.java:**
```java
public static void main(String[] args) {
    String os = System.getProperty("os.name").toLowerCase();
    BluetoothAdapter btAdapter;
    
    try {
        if (os.contains("win")) {
            System.out.println("Using Windows Bluetooth adapter");
            btAdapter = new WindowsBluetoothAdapter();
        } else if (os.contains("nux")) {
            System.out.println("Using Linux BlueZ adapter");
            btAdapter = new LinuxBluetoothAdapter();
        } else if (os.contains("mac")) {
            System.out.println("Using macOS IOBluetooth adapter");
            btAdapter = new MacOSBluetoothAdapter();
        } else {
            System.out.println("Using Mock adapter (no real Bluetooth)");
            btAdapter = new MockBluetoothAdapter();
        }
    } catch (Exception e) {
        System.err.println("Failed to initialize Bluetooth: " + e.getMessage());
        System.out.println("Falling back to Mock adapter");
        btAdapter = new MockBluetoothAdapter();
    }
    
    // Continue with normal initialization...
}
```

---

## Testing Real Bluetooth

### Test Checklist:
1. ✅ Pair Bluetooth device with system
2. ✅ Verify device appears in system Bluetooth settings
3. ✅ Run application with platform-specific adapter
4. ✅ Check device appears in dropdown
5. ✅ Verify RSSI updates (not -100 or error value)
6. ✅ Move device and observe RSSI changes

### Debug Tips:
```java
// Add logging to adapter
@Override
public Optional<RssiReading> readRssi(String deviceId) {
    try {
        int rssi = getRssiNative(deviceId);
        System.out.println("RSSI for " + deviceId + ": " + rssi + " dBm");
        return Optional.of(new RssiReading(deviceId, rssi, System.currentTimeMillis()));
    } catch (Exception e) {
        System.err.println("Failed to read RSSI: " + e.getMessage());
        return Optional.empty();
    }
}
```

---

## Recommended Approach

1. **Start with Mock:** Test entire system with `MockBluetoothAdapter`
2. **Add Platform Support:** Implement adapter for your target platform
3. **Test Incrementally:** Start with device listing, then add RSSI
4. **Handle Errors:** Gracefully fall back to mock if real BT fails

---

## Additional Resources

- **Windows BT API:** https://docs.microsoft.com/en-us/windows/win32/bluetooth/bluetooth-start-page
- **BlueZ Documentation:** http://www.bluez.org/
- **IOBluetooth:** https://developer.apple.com/documentation/iobluetooth
- **Android Bluetooth:** https://developer.android.com/guide/topics/connectivity/bluetooth
- **Bluecove:** http://bluecove.org/

---

**End of Platform Guide**

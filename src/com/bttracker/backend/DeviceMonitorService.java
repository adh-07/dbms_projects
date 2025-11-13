package com.bttracker.backend;

import com.bttracker.core.*;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;

/**
 * Core service that monitors Bluetooth devices and logs RSSI readings.
 */
public class DeviceMonitorService {
    private final BluetoothAdapter btAdapter;
    private final PostgresRepository repository;
    private final RssiToDistanceConverter converter;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public DeviceMonitorService(BluetoothAdapter btAdapter, PostgresRepository repository) {
        this.btAdapter = btAdapter;
        this.repository = repository;
        this.converter = new RssiToDistanceConverter();
    }

    public void startMonitoring(long intervalMs) {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                List<BluetoothDeviceInfo> devices = btAdapter.listConnectedDevices();
                for (BluetoothDeviceInfo dev : devices) {
                    repository.upsertDevice(dev);
                    Optional<RssiReading> reading = btAdapter.readRssi(dev.getId());
                    if (reading.isPresent()) {
                        CalibrationSettings cal = repository.getCalibration();
                        double distance = converter.estimateDistance(reading.get().getRssi(), cal);
                        repository.insertScanEvent(dev.getId(), reading.get().getRssi(), distance);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, intervalMs, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        scheduler.shutdown();
    }

    public List<BluetoothDeviceInfo> getDevices() throws Exception {
        return repository.getAllDevices();
    }

    public Optional<RssiReading> getCurrentRssi(String deviceId) {
        return btAdapter.readRssi(deviceId);
    }

    public List<PostgresRepository.ScanEventLog> getLogs(String deviceId, int limit) throws Exception {
        return repository.getRecentLogs(deviceId, limit);
    }

    public CalibrationSettings getCalibration() throws Exception {
        return repository.getCalibration();
    }

    public void updateCalibration(int rssiAt1m, double pathLossExponent) throws Exception {
        repository.updateCalibration(rssiAt1m, pathLossExponent);
    }
}

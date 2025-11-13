package com.bttracker.core;

/**
 * Converts RSSI to distance using the path-loss model:
 * 
 * Formula: distance(m) = 10^((RSSI_at_1m - RSSI) / (10 * n))
 * 
 * Where:
 *   - RSSI_at_1m: calibrated RSSI value at 1 meter
 *   - RSSI: measured RSSI value
 *   - n: path loss exponent (1.6-3.5, typically 2.0 for free space)
 * 
 * Proximity zones:
 *   - Very Near: < 0.8 m
 *   - Near: 0.8 - 2.0 m
 *   - Medium: 2.0 - 5.0 m
 *   - Far: > 5.0 m
 */
public class RssiToDistanceConverter {
    
    public double estimateDistance(int rssi, CalibrationSettings settings) {
        double numerator = settings.getRssiAt1m() - rssi;
        double denominator = 10.0 * settings.getPathLossExponent();
        double exponent = numerator / denominator;
        return Math.pow(10.0, exponent);
    }

    public String toProximityLabel(double distanceMeters) {
        if (distanceMeters < 0.8) return "Very Near";
        if (distanceMeters < 2.0) return "Near";
        if (distanceMeters < 5.0) return "Medium";
        return "Far";
    }
}

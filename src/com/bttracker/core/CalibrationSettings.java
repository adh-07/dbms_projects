package com.bttracker.core;

public class CalibrationSettings {
    private final int rssiAt1m;
    private final double pathLossExponent;

    public CalibrationSettings(int rssiAt1m, double pathLossExponent) {
        this.rssiAt1m = rssiAt1m;
        this.pathLossExponent = pathLossExponent;
    }

    public int getRssiAt1m() { return rssiAt1m; }
    public double getPathLossExponent() { return pathLossExponent; }
}

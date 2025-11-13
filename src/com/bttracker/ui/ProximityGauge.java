package com.bttracker.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/**
 * Custom JavaFX control that displays a circular proximity gauge with a needle.
 */
public class ProximityGauge extends Canvas {
    private double value = 0; // 0-100 (0=Very Near, 100=Far)
    private String proximityLabel = "Unknown";

    public ProximityGauge(double width, double height) {
        super(width, height);
        draw();
    }

    public void setValue(double value, String label) {
        this.value = Math.max(0, Math.min(100, value));
        this.proximityLabel = label;
        draw();
    }

    private void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double width = getWidth();
        double height = getHeight();
        
        // Clear
        gc.clearRect(0, 0, width, height);
        
        // Draw gauge background
        double centerX = width / 2;
        double centerY = height / 2;
        double radius = Math.min(width, height) / 2 - 20;
        
        // Draw arc segments (colored zones)
        drawArc(gc, centerX, centerY, radius, 180, 45, Color.GREEN);      // Very Near
        drawArc(gc, centerX, centerY, radius, 225, 45, Color.LIGHTGREEN); // Near
        drawArc(gc, centerX, centerY, radius, 270, 45, Color.ORANGE);     // Medium
        drawArc(gc, centerX, centerY, radius, 315, 45, Color.RED);        // Far
        
        // Draw tick marks
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(2);
        for (int i = 0; i <= 4; i++) {
            double angle = Math.toRadians(180 + i * 45);
            double x1 = centerX + (radius - 10) * Math.cos(angle);
            double y1 = centerY + (radius - 10) * Math.sin(angle);
            double x2 = centerX + radius * Math.cos(angle);
            double y2 = centerY + radius * Math.sin(angle);
            gc.strokeLine(x1, y1, x2, y2);
        }
        
        // Draw labels
        gc.setFill(Color.BLACK);
        gc.setFont(Font.font(10));
        gc.fillText("Very Near", centerX - radius + 5, centerY + 15);
        gc.fillText("Near", centerX - 40, centerY - radius + 20);
        gc.fillText("Medium", centerX, centerY - radius + 20);
        gc.fillText("Far", centerX + radius - 25, centerY + 15);
        
        // Draw needle
        double needleAngle = Math.toRadians(180 + (value / 100.0) * 180);
        double needleLength = radius - 15;
        double needleX = centerX + needleLength * Math.cos(needleAngle);
        double needleY = centerY + needleLength * Math.sin(needleAngle);
        
        gc.setStroke(Color.DARKRED);
        gc.setLineWidth(3);
        gc.strokeLine(centerX, centerY, needleX, needleY);
        
        // Draw center circle
        gc.setFill(Color.DARKGRAY);
        gc.fillOval(centerX - 8, centerY - 8, 16, 16);
        
        // Draw proximity label
        gc.setFill(Color.BLACK);
        gc.setFont(Font.font(16));
        gc.fillText(proximityLabel, centerX - 30, centerY + 40);
    }

    private void drawArc(GraphicsContext gc, double x, double y, double radius, double startAngle, double extent, Color color) {
        gc.setFill(color);
        gc.fillArc(x - radius, y - radius, radius * 2, radius * 2, startAngle, extent, javafx.scene.shape.ArcType.ROUND);
    }
}

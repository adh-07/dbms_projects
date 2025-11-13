package com.bttracker.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * JavaFX UI for Bluetooth Device Tracker.
 * Displays device info, proximity gauge, RSSI chart, and calibration controls.
 */
public class MainApplication extends Application {
    private static final String API_BASE = "http://localhost:8080";
    private ComboBox<String> deviceSelector;
    private Label rssiLabel;
    private Label distanceLabel;
    private ProximityGauge gauge;
    private LineChart<Number, Number> rssiChart;
    private XYChart.Series<Number, Number> rssiSeries;
    private TextArea eventLog;
    private TextField rssiAt1mField;
    private TextField pathLossField;
    private ScheduledExecutorService updateScheduler;
    private int dataPointCounter = 0;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Bluetooth Device Tracker");
        
        // Main layout
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));
        
        // Top: Device selector
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Label deviceLabel = new Label("Select Device:");
        deviceSelector = new ComboBox<>();
        deviceSelector.setPrefWidth(200);
        deviceSelector.setOnAction(e -> onDeviceSelected());
        Button refreshBtn = new Button("Refresh Devices");
        refreshBtn.setOnAction(e -> loadDevices());
        topBar.getChildren().addAll(deviceLabel, deviceSelector, refreshBtn);
        root.setTop(topBar);
        
        // Center: Proximity gauge and RSSI info
        VBox centerBox = new VBox(15);
        centerBox.setAlignment(Pos.CENTER);
        
        gauge = new ProximityGauge(300, 200);
        
        rssiLabel = new Label("RSSI: -- dBm");
        rssiLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        distanceLabel = new Label("Distance: -- m");
        distanceLabel.setStyle("-fx-font-size: 16px;");
        
        centerBox.getChildren().addAll(gauge, rssiLabel, distanceLabel);
        root.setCenter(centerBox);
        
        // Right: RSSI time series chart
        VBox rightBox = new VBox(10);
        rightBox.setPrefWidth(350);
        Label chartLabel = new Label("RSSI History");
        chartLabel.setStyle("-fx-font-weight: bold;");
        
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time (s)");
        NumberAxis yAxis = new NumberAxis(-100, -30, 10);
        yAxis.setLabel("RSSI (dBm)");
        rssiChart = new LineChart<>(xAxis, yAxis);
        rssiChart.setTitle("Signal Strength Over Time");
        rssiChart.setCreateSymbols(false);
        rssiChart.setLegendVisible(false);
        rssiSeries = new XYChart.Series<>();
        rssiChart.getData().add(rssiSeries);
        
        rightBox.getChildren().addAll(chartLabel, rssiChart);
        root.setRight(rightBox);
        
        // Bottom: Event log and calibration
        VBox bottomBox = new VBox(10);
        
        Label eventLabel = new Label("Event Log:");
        eventLabel.setStyle("-fx-font-weight: bold;");
        eventLog = new TextArea();
        eventLog.setPrefHeight(100);
        eventLog.setEditable(false);
        
        HBox calibrationBox = new HBox(10);
        calibrationBox.setAlignment(Pos.CENTER_LEFT);
        Label calLabel = new Label("Calibration:");
        calLabel.setStyle("-fx-font-weight: bold;");
        Label rssi1mLabel = new Label("RSSI@1m:");
        rssiAt1mField = new TextField("-59");
        rssiAt1mField.setPrefWidth(60);
        Label pathLossLabel = new Label("Path Loss Exp:");
        pathLossField = new TextField("2.0");
        pathLossField.setPrefWidth(60);
        Button calibrateBtn = new Button("Update Calibration");
        calibrateBtn.setOnAction(e -> updateCalibration());
        calibrationBox.getChildren().addAll(calLabel, rssi1mLabel, rssiAt1mField, pathLossLabel, pathLossField, calibrateBtn);
        
        bottomBox.getChildren().addAll(eventLabel, eventLog, calibrationBox);
        root.setBottom(bottomBox);
        
        Scene scene = new Scene(root, 900, 650);
        primaryStage.setScene(scene);
        primaryStage.show();
        
        // Initialize
        loadDevices();
        loadCalibration();
        startAutoUpdate();
        
        primaryStage.setOnCloseRequest(e -> cleanup());
    }

    private void loadDevices() {
        new Thread(() -> {
            try {
                String response = httpGet(API_BASE + "/api/devices");
                Platform.runLater(() -> {
                    deviceSelector.getItems().clear();
                    // Simple JSON parsing
                    String[] devices = response.split("\\},\\{");
                    for (String dev : devices) {
                        String id = extractValue(dev, "id");
                        String name = extractValue(dev, "name");
                        if (!id.isEmpty()) {
                            deviceSelector.getItems().add(id + " - " + name);
                        }
                    }
                    if (!deviceSelector.getItems().isEmpty()) {
                        deviceSelector.getSelectionModel().select(0);
                        onDeviceSelected();
                    }
                    logEvent("Devices loaded: " + deviceSelector.getItems().size());
                });
            } catch (Exception e) {
                Platform.runLater(() -> logEvent("Error loading devices: " + e.getMessage()));
            }
        }).start();
    }

    private void onDeviceSelected() {
        String selected = deviceSelector.getValue();
        if (selected != null) {
            logEvent("Selected device: " + selected);
            rssiSeries.getData().clear();
            dataPointCounter = 0;
        }
    }

    private void updateRssiData() {
        String selected = deviceSelector.getValue();
        if (selected == null) return;
        
        String deviceId = selected.split(" - ")[0];
        new Thread(() -> {
            try {
                String response = httpGet(API_BASE + "/api/device/" + deviceId + "/rssi");
                Platform.runLater(() -> {
                    int rssi = Integer.parseInt(extractValue(response, "rssi"));
                    double distance = Double.parseDouble(extractValue(response, "distance"));
                    String proximity = extractValue(response, "proximity");
                    
                    rssiLabel.setText("RSSI: " + rssi + " dBm");
                    distanceLabel.setText(String.format("Distance: %.2f m", distance));
                    
                    // Update gauge (map proximity to 0-100)
                    double gaugeValue = 0;
                    switch (proximity) {
                        case "Very Near": gaugeValue = 10; break;
                        case "Near": gaugeValue = 35; break;
                        case "Medium": gaugeValue = 65; break;
                        case "Far": gaugeValue = 90; break;
                    }
                    gauge.setValue(gaugeValue, proximity);
                    
                    // Update chart
                    rssiSeries.getData().add(new XYChart.Data<>(dataPointCounter++, rssi));
                    if (rssiSeries.getData().size() > 50) {
                        rssiSeries.getData().remove(0);
                    }
                });
            } catch (Exception e) {
                // Silently ignore update errors
            }
        }).start();
    }

    private void loadCalibration() {
        new Thread(() -> {
            try {
                String response = httpGet(API_BASE + "/api/calibration");
                Platform.runLater(() -> {
                    rssiAt1mField.setText(extractValue(response, "rssiAt1m"));
                    pathLossField.setText(extractValue(response, "pathLossExponent"));
                    logEvent("Calibration loaded");
                });
            } catch (Exception e) {
                Platform.runLater(() -> logEvent("Error loading calibration: " + e.getMessage()));
            }
        }).start();
    }

    private void updateCalibration() {
        new Thread(() -> {
            try {
                String json = String.format("{\"rssiAt1m\":%s,\"pathLossExponent\":%s}",
                    rssiAt1mField.getText(), pathLossField.getText());
                httpPost(API_BASE + "/api/calibration", json);
                Platform.runLater(() -> logEvent("Calibration updated"));
            } catch (Exception e) {
                Platform.runLater(() -> logEvent("Error updating calibration: " + e.getMessage()));
            }
        }).start();
    }

    private void startAutoUpdate() {
        updateScheduler = Executors.newScheduledThreadPool(1);
        updateScheduler.scheduleAtFixedRate(() -> {
            Platform.runLater(this::updateRssiData);
        }, 0, 2, TimeUnit.SECONDS);
    }

    private void cleanup() {
        if (updateScheduler != null) {
            updateScheduler.shutdown();
        }
    }

    private void logEvent(String message) {
        String timestamp = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        eventLog.appendText("[" + timestamp + "] " + message + "\n");
    }

    private String httpGet(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null) {
            response.append(line);
        }
        in.close();
        return response.toString();
    }

    private void httpPost(String urlString, String body) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        conn.getOutputStream().write(body.getBytes());
        conn.getOutputStream().flush();
        conn.getResponseCode(); // Trigger request
        conn.disconnect();
    }

    private String extractValue(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*([^,}]+)";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).trim().replace("\"", "");
        }
        return "";
    }

    public static void main(String[] args) {
        launch(args);
    }
}

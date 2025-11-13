package com.bttracker.backend;

import com.sun.net.httpserver.*;
import com.bttracker.core.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Simple REST API using JDK's built-in HttpServer (no external dependencies).
 * 
 * Endpoints:
 *   GET  /api/devices
 *   GET  /api/device/{id}/rssi
 *   GET  /api/logs?deviceId={id}&limit={n}
 *   GET  /api/calibration
 *   POST /api/calibration
 */
public class RestApiServer {
    private final DeviceMonitorService service;
    private final RssiToDistanceConverter converter = new RssiToDistanceConverter();
    private HttpServer server;

    public RestApiServer(DeviceMonitorService service, int port) throws IOException {
        this.service = service;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        setupRoutes();
    }

    private void setupRoutes() {
        server.createContext("/api/devices", this::handleGetDevices);
        server.createContext("/api/device/", this::handleGetDeviceRssi);
        server.createContext("/api/logs", this::handleGetLogs);
        server.createContext("/api/calibration", this::handleCalibration);
    }

    public void start() {
        server.setExecutor(null);
        server.start();
        System.out.println("REST API started on port " + server.getAddress().getPort());
    }

    public void stop() {
        server.stop(0);
    }

    private void handleGetDevices(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        try {
            List<BluetoothDeviceInfo> devices = service.getDevices();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < devices.size(); i++) {
                BluetoothDeviceInfo d = devices.get(i);
                json.append("{\"id\":\"").append(d.getId()).append("\",\"name\":\"")
                    .append(d.getName()).append("\",\"connected\":").append(d.isConnected()).append("}");
                if (i < devices.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } catch (Exception e) {
            sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private void handleGetDeviceRssi(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        String deviceId = path.substring("/api/device/".length()).replace("/rssi", "");
        
        try {
            Optional<RssiReading> reading = service.getCurrentRssi(deviceId);
            if (!reading.isPresent()) {
                sendResponse(exchange, 404, "{\"error\":\"Device not found or no RSSI available\"}");
                return;
            }
            CalibrationSettings cal = service.getCalibration();
            double distance = converter.estimateDistance(reading.get().getRssi(), cal);
            String proximity = converter.toProximityLabel(distance);
            
            String json = String.format(
                "{\"id\":\"%s\",\"rssi\":%d,\"distance\":%.2f,\"proximity\":\"%s\",\"timestamp\":\"%s\"}",
                deviceId, reading.get().getRssi(), distance, proximity,
                java.time.Instant.ofEpochMilli(reading.get().getTimestampMillis()).toString()
            );
            sendResponse(exchange, 200, json);
        } catch (Exception e) {
            sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private void handleGetLogs(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        String query = exchange.getRequestURI().getQuery();
        String deviceId = null;
        int limit = 50;
        
        if (query != null) {
            for (String param : query.split("&")) {
                String[] kv = param.split("=");
                if (kv.length == 2) {
                    if ("deviceId".equals(kv[0])) deviceId = kv[1];
                    if ("limit".equals(kv[0])) limit = Integer.parseInt(kv[1]);
                }
            }
        }
        
        if (deviceId == null) {
            sendResponse(exchange, 400, "{\"error\":\"deviceId parameter required\"}");
            return;
        }
        
        try {
            List<PostgresRepository.ScanEventLog> logs = service.getLogs(deviceId, limit);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < logs.size(); i++) {
                PostgresRepository.ScanEventLog log = logs.get(i);
                json.append(String.format(
                    "{\"id\":\"%s\",\"rssi\":%d,\"distance\":%.2f,\"timestamp\":\"%s\"}",
                    log.deviceId, log.rssi, log.distance, log.timestamp.toString()
                ));
                if (i < logs.size() - 1) json.append(",");
            }
            json.append("]");
            sendResponse(exchange, 200, json.toString());
        } catch (Exception e) {
            sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private void handleCalibration(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            try {
                CalibrationSettings cal = service.getCalibration();
                String json = String.format(
                    "{\"rssiAt1m\":%d,\"pathLossExponent\":%.2f}",
                    cal.getRssiAt1m(), cal.getPathLossExponent()
                );
                sendResponse(exchange, 200, json);
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        } else if ("POST".equals(exchange.getRequestMethod())) {
            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                // Simple JSON parsing (in production, use a proper JSON library)
                int rssiAt1m = Integer.parseInt(extractJsonValue(body, "rssiAt1m"));
                double pathLossExponent = Double.parseDouble(extractJsonValue(body, "pathLossExponent"));
                service.updateCalibration(rssiAt1m, pathLossExponent);
                sendResponse(exchange, 200, "{\"status\":\"ok\"}");
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        } else {
            sendResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
        }
    }

    private String extractJsonValue(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*([^,}]+)";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).trim().replace("\"", "");
        }
        return "";
    }

    private void sendResponse(HttpExchange exchange, int status, String response) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length());
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes(StandardCharsets.UTF_8));
        os.close();
    }
}

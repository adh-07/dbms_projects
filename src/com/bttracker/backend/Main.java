package com.bttracker.backend;

import com.bttracker.core.*;

/**
 * Main entry point for the backend server.
 * Starts the Bluetooth monitoring service and REST API.
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("=== Bluetooth Device Tracker Backend ===");
        
        // Configuration (can be externalized to config file)
        String dbUrl = System.getProperty("db.url", "jdbc:postgresql://localhost:5432/bttracker");
        String dbUser = System.getProperty("db.user", "postgres");
        String dbPassword = System.getProperty("db.password", "postgres");
        int apiPort = Integer.parseInt(System.getProperty("api.port", "8080"));
        long monitorInterval = Long.parseLong(System.getProperty("monitor.interval", "2000"));
        
        try {
            // Load PostgreSQL driver
            Class.forName("org.postgresql.Driver");
            
            // Initialize components
            PostgresRepository repository = new PostgresRepository(dbUrl, dbUser, dbPassword);
            BluetoothAdapter btAdapter = new MockBluetoothAdapter(); // Replace with platform-specific adapter
            
            if (!btAdapter.isSupported()) {
                System.err.println("Bluetooth not supported on this platform");
                System.exit(1);
            }
            
            DeviceMonitorService monitorService = new DeviceMonitorService(btAdapter, repository);
            RestApiServer apiServer = new RestApiServer(monitorService, apiPort);
            
            // Start services
            monitorService.startMonitoring(monitorInterval);
            apiServer.start();
            
            System.out.println("Backend started successfully");
            System.out.println("API: http://localhost:" + apiPort);
            System.out.println("Monitoring interval: " + monitorInterval + "ms");
            System.out.println("Press Ctrl+C to stop...");
            
            // Keep running
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down...");
                monitorService.stop();
                apiServer.stop();
            }));
            
            Thread.currentThread().join();
            
        } catch (Exception e) {
            System.err.println("Failed to start backend: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}

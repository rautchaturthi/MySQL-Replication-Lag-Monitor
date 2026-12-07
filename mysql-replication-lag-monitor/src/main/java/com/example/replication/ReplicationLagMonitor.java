package com.example.replication;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Checks MySQL replica lag once per minute.
 * If lag is greater than the configured threshold (or the replica cannot be
 * checked), the active application connection target switches to the master.
 *
 * Credentials and JDBC URLs are read from environment variables.
 */
public class ReplicationLagMonitor {

    private static final int LAG_THRESHOLD_SECONDS = 30;
    private static final long POLL_INTERVAL_MILLIS = 60_000L;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static String activeTarget = "REPLICA";

    public static void main(String[] args) {
        String replicaUrl = requiredEnv("REPLICA_JDBC_URL");
        String masterUrl = requiredEnv("MASTER_JDBC_URL");
        String username = requiredEnv("DB_USERNAME");
        String password = requiredEnv("DB_PASSWORD");

        System.out.println("MySQL Replication Lag Monitor started.");
        System.out.println("Lag threshold: " + LAG_THRESHOLD_SECONDS + " seconds");
        System.out.println("Polling interval: 60 seconds");

        while (true) {
            try {
                Integer lag = readReplicaLag(replicaUrl, username, password);

                if (lag == null) {
                    log("Replica lag is NULL (replication status unavailable). Switching to MASTER.");
                    switchToMaster(masterUrl, username, password);
                } else {
                    log("Seconds_Behind_Master = " + lag + " seconds");

                    if (lag > LAG_THRESHOLD_SECONDS) {
                        log("Lag exceeds " + LAG_THRESHOLD_SECONDS + " seconds. Switching to MASTER.");
                        switchToMaster(masterUrl, username, password);
                    } else {
                        switchToReplica(replicaUrl, username, password);
                    }
                }
            } catch (Exception e) {
                log("Could not read replica status: " + e.getMessage());
                log("Failing over to MASTER.");
                switchToMaster(masterUrl, username, password);
            }

            try {
                Thread.sleep(POLL_INTERVAL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log("Monitor interrupted. Shutting down.");
                break;
            }
        }
    }

    private static Integer readReplicaLag(String url, String username, String password)
            throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            // MySQL versions before the terminology change support SHOW SLAVE STATUS.
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("SHOW SLAVE STATUS")) {
                if (resultSet.next()) {
                    return readInteger(resultSet, "Seconds_Behind_Master");
                }
            } catch (SQLException oldCommandError) {
                // MySQL 8.0.22+ uses SHOW REPLICA STATUS and renamed the column.
                try (Statement statement = connection.createStatement();
                     ResultSet resultSet = statement.executeQuery("SHOW REPLICA STATUS")) {
                    if (resultSet.next()) {
                        return readInteger(resultSet, "Seconds_Behind_Source");
                    }
                } catch (SQLException newCommandError) {
                    newCommandError.addSuppressed(oldCommandError);
                    throw newCommandError;
                }
            }
        }
        throw new SQLException("No replication status row returned. Is this server configured as a replica?");
    }

    private static Integer readInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    /**
     * Demonstrates that the application can establish a connection to the
     * selected database endpoint. In a real application, route queries and
     * transactions through a shared connection manager/data source.
     */
    private static void switchToMaster(String url, String username, String password) {
        if ("MASTER".equals(activeTarget)) {
            log("Already using MASTER.");
            return;
        }
        if (testConnection(url, username, password)) {
            activeTarget = "MASTER";
            log("Active database target is now MASTER.");
        } else {
            log("ERROR: Master connection also failed. No healthy database target is available.");
        }
    }

    private static void switchToReplica(String url, String username, String password) {
        if ("REPLICA".equals(activeTarget)) {
            log("Replica lag is within limit; continuing to use REPLICA.");
            return;
        }
        if (testConnection(url, username, password)) {
            activeTarget = "REPLICA";
            log("Replica lag is within limit. Active database target switched back to REPLICA.");
        } else {
            log("Replica is within lag limit but its connection test failed; remaining on MASTER.");
        }
    }

    private static boolean testConnection(String url, String username, String password) {
        try (Connection ignored = DriverManager.getConnection(url, username, password)) {
            return true;
        } catch (SQLException e) {
            log("Connection test failed: " + e.getMessage());
            return false;
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + name);
        }
        return value;
    }

    private static void log(String message) {
        System.out.println("[" + LocalDateTime.now().format(TIME) + "] " + message);
    }
}

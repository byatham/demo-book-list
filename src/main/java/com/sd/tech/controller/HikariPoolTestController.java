package com.sd.tech.controller;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Map;

@RestController
@RequestMapping("/api/sre/hikari")
public class HikariPoolTestController {

    private final HikariDataSource dataSource;

    public HikariPoolTestController(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    // 1. Monitor HikariCP pool status
    @GetMapping("/status")
    public Map<String, Object> poolStatus() {

        HikariPoolMXBean pool =
                dataSource.getHikariPoolMXBean();

        return Map.of(
                "poolName", dataSource.getPoolName(),
                "activeConnections", pool.getActiveConnections(),
                "idleConnections", pool.getIdleConnections(),
                "totalConnections", pool.getTotalConnections(),
                "threadsAwaitingConnection",
                    pool.getThreadsAwaitingConnection(),
                "maximumPoolSize",
                    dataSource.getMaximumPoolSize()
        );
    }

    // 2. Hold database connection deliberately
    @GetMapping("/hold")
    public ResponseEntity<?> holdConnection(
            @RequestParam(defaultValue = "20") int seconds) {

        if (seconds < 1 || seconds > 30) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Seconds must be between 1 and 30")
            );
        }

        long start = System.currentTimeMillis();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("SELECT pg_sleep(?)")) {

            statement.setInt(1, seconds);
            statement.execute();

            long duration =
                    System.currentTimeMillis() - start;

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "Connection released",
                    "durationMs", duration
            ));

        } catch (Exception e) {

            return ResponseEntity.status(
                    HttpStatus.SERVICE_UNAVAILABLE
            ).body(Map.of(
                    "status", "FAILED",
                    "error", e.getMessage()
            ));
        }
    }
}
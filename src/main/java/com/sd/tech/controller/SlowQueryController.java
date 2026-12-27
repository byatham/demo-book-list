package com.sd.tech.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Map;

import javax.sql.DataSource;

@RestController
@RequestMapping("/api/test")
public class SlowQueryController {

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;


    public SlowQueryController(JdbcTemplate jdbcTemplate, DataSource dataSource
) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource=dataSource;
    }

    @GetMapping("/slow-query")
    public ResponseEntity<Map<String, Object>> slowQuery(
            @RequestParam(defaultValue = "10") int seconds) {

        if (seconds < 1 || seconds > 30) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Seconds must be between 1 and 30"));
        }

        long startTime = System.currentTimeMillis();

        try {
            jdbcTemplate.queryForObject(
                    "SELECT pg_sleep(?)",
                    Object.class,
                    seconds
            );

            long duration = System.currentTimeMillis() - startTime;

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "Slow query completed",
                    "requestedDelaySeconds", seconds,
                    "executionTimeMs", duration
            ));

        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "FAILED",
                    "error", ex.getMessage()
            ));
        }
    }
    
    @GetMapping("/hold-connection")
    public ResponseEntity<?> holdConnection(
            @RequestParam(defaultValue = "20") int seconds) {

        if (seconds < 1 || seconds > 30) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Use 1 to 30 seconds"));
        }

        long start = System.currentTimeMillis();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("SELECT pg_sleep(?)")) {

            statement.setInt(1, seconds);
            statement.execute();

            long duration = System.currentTimeMillis() - start;

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "durationMs", duration,
                    "message", "Connection released successfully"
            ));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "FAILED",
                    "error", e.getMessage()
            ));
        }
    }
}
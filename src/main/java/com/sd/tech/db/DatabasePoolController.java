package com.sd.tech.db;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@RestController
@RequestMapping("/api/sre/db-pool")
public class DatabasePoolController {

    private final HikariDataSource dataSource;

    public DatabasePoolController(DataSource dataSource) throws SQLException {
        this.dataSource = dataSource.unwrap(HikariDataSource.class);
    }

    @GetMapping("/hold")
    public String holdConnection(
            @RequestParam(defaultValue = "20") int seconds) {

        if (seconds < 1 || seconds > 60) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seconds must be between 1 and 60"
            );
        }

        try (Connection connection = dataSource.getConnection()) {

            Thread.sleep(seconds * 1000L);

            return "Connection released after " + seconds + " seconds";

        } catch (SQLException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Database connection acquisition failed: " + e.getMessage()
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Request interrupted"
            );
        }
    }

    @GetMapping("/status")
    public PoolStatus status() {

        HikariPoolMXBean pool = dataSource.getHikariPoolMXBean();

        return new PoolStatus(
                pool.getActiveConnections(),
                pool.getIdleConnections(),
                pool.getTotalConnections(),
                pool.getThreadsAwaitingConnection(),
                dataSource.getMaximumPoolSize()
        );
    }

    public record PoolStatus(
            int activeConnections,
            int idleConnections,
            int totalConnections,
            int waitingThreads,
            int maximumPoolSize
    ) {}
}

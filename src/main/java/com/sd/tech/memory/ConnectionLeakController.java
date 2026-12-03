package com.sd.tech.memory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

@RestController
@RequestMapping("/api/connection")
@Slf4j
public class ConnectionLeakController {

    private final DataSource dataSource;

    // Retain connections intentionally for demonstration
    private static final ConcurrentLinkedQueue<Connection>
            LEAKED_CONNECTIONS = new ConcurrentLinkedQueue<>();

    public ConnectionLeakController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostMapping("/leak")
    public Map<String, Object> createConnectionLeak()
            throws SQLException {

        Connection connection = dataSource.getConnection();

        // Intentionally NOT closing the connection
        LEAKED_CONNECTIONS.add(connection);

        log.warn("Connection leaked. Total retained connections: {}",
                LEAKED_CONNECTIONS.size());

        return Map.of(
                "message", "Connection acquired but not released",
                "leakedConnections", LEAKED_CONNECTIONS.size()
        );
    }

    @GetMapping("/status")
    public Map<String, Object> connectionStatus() {

        return Map.of(
                "leakedConnections", LEAKED_CONNECTIONS.size()
        );
    }
}

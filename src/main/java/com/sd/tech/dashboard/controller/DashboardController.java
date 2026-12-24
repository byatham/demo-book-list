package com.sd.tech.dashboard.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sd.tech.dashboard.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final Logger log =
            LoggerFactory.getLogger(DashboardController.class);

    private final DashboardService dashboardService;

    public DashboardController(
            DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboard() {

        long start = System.nanoTime();

        log.info("HTTP_REQUEST_STARTED | method=GET | endpoint=/api/dashboard");

        try {

            Map<String, Object> response =
                    dashboardService.getDashboard();

            long duration =
                    (System.nanoTime() - start) / 1_000_000;

            log.info(
                "HTTP_REQUEST_COMPLETED | method=GET | endpoint=/api/dashboard | status=200 | durationMs={}",
                duration
            );

            return ResponseEntity.ok(response);

        } catch (Exception exception) {

            long duration =
                    (System.nanoTime() - start) / 1_000_000;

            log.error(
                "HTTP_REQUEST_FAILED | method=GET | endpoint=/api/dashboard | status=500 | durationMs={}",
                duration,
                exception
            );

            throw exception;
        }
    }

    // SRE failure simulation endpoint
    @GetMapping("/null")
    public String getNullPointer() {

        log.warn(
            "SRE_FAILURE_SIMULATION_STARTED | type=NULL_POINTER | endpoint=/api/dashboard/null"
        );

        try {

            String name = null;

            return name.toLowerCase();

        } catch (NullPointerException exception) {

            log.error(
                "SRE_FAILURE_SIMULATION_TRIGGERED | type=NULL_POINTER | endpoint=/api/dashboard/null",
                exception
            );

            throw exception;
        }
    }
}

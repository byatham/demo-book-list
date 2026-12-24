package com.sd.tech.dashboard.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

@Service
public class DashboardService {

    private static final Logger log =
            LoggerFactory.getLogger(DashboardService.class);

    private final RestClient restClient;
    private final Executor dashboardExecutor;

    public DashboardService(
            RestClient.Builder builder,
            @Qualifier("dashboardExecutor")
            Executor dashboardExecutor) {

        this.restClient = builder.build();
        this.dashboardExecutor = dashboardExecutor;
    }

    public Map<String, Object> getDashboard() {

        long requestStart = System.nanoTime();

        log.info("DASHBOARD_REQUEST_STARTED | thread={}",
                Thread.currentThread().getName());

        try {

            CompletableFuture<JsonNode> weather =
                    CompletableFuture.supplyAsync(
                        () -> fetch("WEATHER", () ->
                            restClient.get()
                                .uri("https://api.open-meteo.com/v1/forecast"
                                    + "?latitude=17.3850&longitude=78.4867"
                                    + "&current=temperature_2m,"
                                    + "relative_humidity_2m,wind_speed_10m")
                                .retrieve()
                                .body(JsonNode.class)),
                        dashboardExecutor
                    );

            CompletableFuture<JsonNode> airQuality =
                    CompletableFuture.supplyAsync(
                        () -> fetch("AIR_QUALITY", () ->
                            restClient.get()
                                .uri("https://air-quality-api.open-meteo.com"
                                    + "/v1/air-quality"
                                    + "?latitude=17.3850&longitude=78.4867"
                                    + "&current=us_aqi,pm2_5")
                                .retrieve()
                                .body(JsonNode.class)),
                        dashboardExecutor
                    );

            CompletableFuture<JsonNode> bitcoin =
                    CompletableFuture.supplyAsync(
                        () -> fetch("BITCOIN", () ->
                            restClient.get()
                                .uri("https://api.coingecko.com/api/v3"
                                    + "/simple/price"
                                    + "?ids=bitcoin&vs_currencies=usd")
                                .retrieve()
                                .body(JsonNode.class)),
                        dashboardExecutor
                    );

            CompletableFuture<JsonNode> currency =
                    CompletableFuture.supplyAsync(
                        () -> fetch("CURRENCY", () ->
                            restClient.get()
                                .uri("https://open.er-api.com/v6/latest/USD")
                                .retrieve()
                                .body(JsonNode.class)),
                        dashboardExecutor
                    );

            log.info("DASHBOARD_EXTERNAL_CALLS_SUBMITTED | count=4");

            CompletableFuture.allOf(
                    weather, airQuality, bitcoin, currency
            ).join();

            Map<String, Object> response =
                    new LinkedHashMap<>();

            response.put("city", "Hyderabad");
            response.put("weather", weather.join());
            response.put("airQuality", airQuality.join());
            response.put("bitcoin", bitcoin.join());
            response.put("currency", currency.join());
            response.put("status", "SUCCESS");
            response.put("timestamp", Instant.now());

            long duration =
                    (System.nanoTime() - requestStart) / 1_000_000;

            log.info(
                "DASHBOARD_REQUEST_COMPLETED | status=SUCCESS | durationMs={}",
                duration
            );

            return response;

        } catch (Exception exception) {

            long duration =
                    (System.nanoTime() - requestStart) / 1_000_000;

            log.error(
                "DASHBOARD_REQUEST_FAILED | durationMs={} | error={}",
                duration,
                exception.getMessage(),
                exception
            );

            throw exception;
        }
    }

    private JsonNode fetch(
            String apiName,
            Supplier<JsonNode> operation) {

        long start = System.nanoTime();

        log.info(
            "EXTERNAL_API_STARTED | api={} | thread={}",
            apiName,
            Thread.currentThread().getName()
        );

        try {

            JsonNode result = operation.get();

            long duration =
                    (System.nanoTime() - start) / 1_000_000;

            log.info(
                "EXTERNAL_API_COMPLETED | api={} | status=SUCCESS | durationMs={}",
                apiName,
                duration
            );

            return result;

        } catch (Exception exception) {

            long duration =
                    (System.nanoTime() - start) / 1_000_000;

            log.error(
                "EXTERNAL_API_FAILED | api={} | durationMs={} | error={}",
                apiName,
                duration,
                exception.getMessage(),
                exception
            );

            throw exception;
        }
    }
}

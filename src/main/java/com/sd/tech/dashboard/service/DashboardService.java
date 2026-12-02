package com.sd.tech.dashboard.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

@Service
public class DashboardService {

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

        CompletableFuture<JsonNode> weather =
            CompletableFuture.supplyAsync(() ->
                restClient.get()
                    .uri("https://api.open-meteo.com/v1/forecast"
                        + "?latitude=17.3850&longitude=78.4867"
                        + "&current=temperature_2m,"
                        + "relative_humidity_2m,wind_speed_10m")
                    .retrieve()
                    .body(JsonNode.class),
                dashboardExecutor);

        CompletableFuture<JsonNode> airQuality =
            CompletableFuture.supplyAsync(() ->
                restClient.get()
                    .uri("https://air-quality-api.open-meteo.com"
                        + "/v1/air-quality"
                        + "?latitude=17.3850&longitude=78.4867"
                        + "&current=us_aqi,pm2_5")
                    .retrieve()
                    .body(JsonNode.class),
                dashboardExecutor);

        CompletableFuture<JsonNode> bitcoin =
            CompletableFuture.supplyAsync(() ->
                restClient.get()
                    .uri("https://api.coingecko.com/api/v3"
                        + "/simple/price"
                        + "?ids=bitcoin&vs_currencies=usd")
                    .retrieve()
                    .body(JsonNode.class),
                dashboardExecutor);

        CompletableFuture<JsonNode> currency =
            CompletableFuture.supplyAsync(() ->
                restClient.get()
                    .uri("https://open.er-api.com/v6/latest/USD")
                    .retrieve()
                    .body(JsonNode.class),
                dashboardExecutor);

        // Wait until all four APIs complete
        CompletableFuture.allOf(
            weather, airQuality, bitcoin, currency
        ).join();

        // Combine all responses
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("city", "Hyderabad");
        //response.put("dateTime", LocalDateTime.now());
        response.put("weather", weather.join());
        response.put("airQuality", airQuality.join());
        response.put("bitcoin", bitcoin.join());
        response.put("currency", currency.join());

        response.put("status", "SUCCESS");
        response.put("timestamp", Instant.now());

        return response;
    }
}

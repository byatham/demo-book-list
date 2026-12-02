package com.sd.tech.service;

import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;

import java.time.Duration;

@Service
@Slf4j
public class UpstreamService {

    private final RestTemplate restTemplate;

    public UpstreamService(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(3))
                .build();
    }

    @Retry(name = "upstreamService")
    @CircuitBreaker(
        name = "upstreamService",
        fallbackMethod = "fallback"
    )
    public String callUpstream(String scenario) {

        String url = switch (scenario) {
            case "slow" -> "https://httpbin.org/delay/5";
            case "failure" -> "https://httpbin.org/status/503";
            default -> "https://httpbin.org/get";
        };

        log.info("Calling upstream API: {}", url);

        return restTemplate.getForObject(url, String.class);
    }

    public String fallback(String scenario, Throwable ex) {
        log.error("Upstream failure: {}", ex.getMessage());

        return """
                {
                  "status": "FALLBACK",
                  "message": "Upstream service unavailable"
                }
                """;
    }
}
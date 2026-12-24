package com.sd.tech.service;

import org.springframework.stereotype.Service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;

@Service
public class ResilienceLabService {

    @Retry(name = "upstreamService")
    @CircuitBreaker(
        name = "upstreamService",
        fallbackMethod = "fallback"
    )
    @RateLimiter(name = "upstreamService")
    @Bulkhead(name = "upstreamService")
    public String execute(boolean fail) {

        if (fail) {
            throw new IllegalStateException(
                "Simulated downstream failure"
            );
        }

        return "Downstream operation successful";
    }

    public String fallback(
            boolean fail,
            Throwable exception) {

        return "FALLBACK: Downstream unavailable";
    }
}

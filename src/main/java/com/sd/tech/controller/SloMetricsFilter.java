package com.sd.tech.controller;

import java.time.Duration;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@Component
public class SloMetricsFilter extends OncePerRequestFilter {

    private final MeterRegistry registry;

    public SloMetricsFilter(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        long start = System.nanoTime();

        try {
            chain.doFilter(request, response);
        } finally {

            long duration = System.nanoTime() - start;

            Object pattern = request.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
            );

            String route = pattern == null
                    ? "unmatched"
                    : pattern.toString();

            int status = response.getStatus();

            String outcome =
                    status < 400 || status == 404
                    ? "good"
                    : "bad";

            Timer.builder("sre.http.server.requests")
                .tag("method", request.getMethod())
                .tag("route", route)
                .tag("outcome", outcome)
                .register(registry)
                .record(Duration.ofNanos(duration));
        }
    }
}

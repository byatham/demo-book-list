package com.sd.tech.controller;


import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String id = request.getHeader("X-Correlation-ID");

        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
        }

        try {
            MDC.put("correlationId", id);
            response.setHeader("X-Correlation-ID", id);

            filterChain.doFilter(request, response);

        } finally {
            MDC.remove("correlationId");
        }
    }
}

package com.sd.tech.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/upstream")
@RequiredArgsConstructor
public class UpstreamController {

    private final com.sd.tech.service.UpstreamService upstreamService;

    // Test healthy upstream
    @GetMapping("/success")
    public String success() {
        return upstreamService.callUpstream("success");
    }

    // Test HTTP 503 failure
    @GetMapping("/failure")
    public String failure() {
        return upstreamService.callUpstream("failure");
    }

    // Test slow response and timeout
    @GetMapping("/slow")
    public String slow() {
        return upstreamService.callUpstream("slow");
    }
}
package com.sd.tech.controller;


import org.springframework.web.bind.annotation.*;

import com.sd.tech.service.ResilienceLabService;

@RestController
@RequestMapping("/api/sre/resilience")
public class ResilienceLabController {

    private final ResilienceLabService service;

    public ResilienceLabController(
            ResilienceLabService service) {
        this.service = service;
    }

    @GetMapping("/execute")
    public String execute(
            @RequestParam(defaultValue = "false")
            boolean fail) {

        return service.execute(fail);
    }
}

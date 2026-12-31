package com.sd.tech.controller;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sre/cpu")
public class CpuLoadController {

    @GetMapping("/spike")
    public String generateCpuLoad(
            @RequestParam(defaultValue = "10") int seconds) {

        if (seconds < 1 || seconds > 30) {
            throw new IllegalArgumentException(
                    "Seconds must be between 1 and 30");
        }

        long endTime = System.nanoTime()
                + seconds * 1_000_000_000L;

        long counter = 0;

        while (System.nanoTime() < endTime) {
            counter += Math.sqrt(counter + 12345);
        }

        return "CPU load generated for "
                + seconds + " seconds. Counter=" + counter;
    }
}
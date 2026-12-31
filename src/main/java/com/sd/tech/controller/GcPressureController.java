package com.sd.tech.controller;

import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;

@RestController
@RequestMapping("/sre/gc")
public class GcPressureController {

    private final MemoryMXBean memoryBean =
            ManagementFactory.getMemoryMXBean();

    // Generate temporary objects to simulate GC pressure
    @GetMapping("/allocate")
    public Map<String, Object> allocate(
            @RequestParam(defaultValue = "10") int mb) {

        if (mb < 1 || mb > 64) {
            throw new IllegalArgumentException(
                    "Allocation must be between 1 and 64 MB");
        }

        MemoryUsage before = memoryBean.getHeapMemoryUsage();

        // Keep objects alive during allocation.
        // They become eligible for GC after this method returns.
        List<byte[]> allocations = new ArrayList<>();

        int blocks = mb * 8; // 8 blocks of 128 KB = 1 MB

        for (int i = 0; i < blocks; i++) {

            byte[] block = new byte[128 * 1024];

            block[0] = 1;
            block[block.length - 1] = 1;

            allocations.add(block);
        }

        MemoryUsage after = memoryBean.getHeapMemoryUsage();

        return Map.of(
                "message", "GC pressure simulation completed",
                "allocatedMB", mb,
                "heapUsedBeforeMB",
                before.getUsed() / (1024 * 1024),
                "heapUsedAfterMB",
                after.getUsed() / (1024 * 1024),
                "heapMaxMB",
                after.getMax() / (1024 * 1024)
        );
    }

    // Check current heap memory
    @GetMapping("/heap")
    public Map<String, Object> heap() {

        MemoryUsage usage = memoryBean.getHeapMemoryUsage();

        return Map.of(
                "heapUsedMB",
                usage.getUsed() / (1024 * 1024),
                "heapCommittedMB",
                usage.getCommitted() / (1024 * 1024),
                "heapMaxMB",
                usage.getMax() / (1024 * 1024),
                "heapUsagePercentage",
                Math.round(
                    (double) usage.getUsed() * 100 /
                    usage.getMax()
                )
        );
    }
}

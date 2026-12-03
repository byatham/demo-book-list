package com.sd.tech.memory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sre/memory")
@Slf4j
public class MemoryExhaustionController {

    // Static reference retains allocated objects.
    private static final List<byte[]> MEMORY_LEAK =
            Collections.synchronizedList(new ArrayList<>());

    private static long totalAllocatedMB = 0;

    /**
     * Deliberately consumes and retains heap memory.
     *
     * Example:
     * POST /api/sre/memory/consume?mb=4
     */
    @PostMapping("/consume")
    public Map<String, Object> consumeMemory(
            @RequestParam(defaultValue = "4") int mb) {

        if (mb < 1 || mb > 16) {
            throw new IllegalArgumentException(
                    "mb must be between 1 and 16");
        }

        // Allocate memory and retain the reference.
        byte[] memory = new byte[mb * 1024 * 1024];

        // Touch every page to ensure memory is actually used.
        for (int i = 0; i < memory.length; i += 4096) {
            memory[i] = 1;
        }

        MEMORY_LEAK.add(memory);
        totalAllocatedMB += mb;

        log.warn(
                "MEMORY LEAK SIMULATION: Allocated={} MB, Retained objects={}",
                totalAllocatedMB,
                MEMORY_LEAK.size()
        );

        return Map.of(
                "message", "Memory allocated and retained",
                "allocatedMBThisRequest", mb,
                "totalRetainedMB", totalAllocatedMB,
                "retainedObjects", MEMORY_LEAK.size()
        );
    }

    @GetMapping("/status")
    public Map<String, Object> memoryStatus() {

        Runtime runtime = Runtime.getRuntime();

        long usedMemory =
                (runtime.totalMemory() - runtime.freeMemory())
                        / (1024 * 1024);

        return Map.of(
                "heapUsedMB", usedMemory,
                "heapTotalMB", runtime.totalMemory() / (1024 * 1024),
                "heapMaxMB", runtime.maxMemory() / (1024 * 1024),
                "retainedObjects", MEMORY_LEAK.size(),
                "retainedMB", totalAllocatedMB
        );
    }
}

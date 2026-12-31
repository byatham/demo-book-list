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

	private static final List<byte[]> MEMORY_LEAK =
	        Collections.synchronizedList(new ArrayList<>());

	private static final int BLOCK_SIZE = 128 * 1024; // 128 KB

	private static long totalAllocatedMB = 0;

	@PostMapping("/consume")
	public Map<String, Object> consumeMemory(
	        @RequestParam(defaultValue = "4") int mb) {

	    if (mb < 1 || mb > 32) {
	        throw new IllegalArgumentException(
	                "mb must be between 1 and 32");
	    }

	    int numberOfBlocks = mb * 1024 * 1024 / BLOCK_SIZE;

	    synchronized (MEMORY_LEAK) {

	        for (int i = 0; i < numberOfBlocks; i++) {

	            byte[] memory = new byte[BLOCK_SIZE];

	            // Touch allocated memory.
	            for (int j = 0; j < memory.length; j += 4096) {
	                memory[j] = 1;
	            }

	            MEMORY_LEAK.add(memory);
	        }

	        totalAllocatedMB += mb;

	        log.warn(
	            "MEMORY SIMULATION: Allocated={} MB, Retained objects={}",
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
    
    @PostMapping("/release")
    public Map<String, Object> releaseMemory() {

        synchronized (MEMORY_LEAK) {

            int releasedObjects = MEMORY_LEAK.size();
            long releasedMB = totalAllocatedMB;

            MEMORY_LEAK.clear();
            totalAllocatedMB = 0;

            log.warn(
                "MEMORY RELEASED: Objects={}, MB={}",
                releasedObjects,
                releasedMB
            );

            return Map.of(
                "message", "Memory references released",
                "releasedObjects", releasedObjects,
                "releasedMB", releasedMB
            );
        }
    }
}

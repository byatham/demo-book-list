package com.sd.tech.memory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/memory")
@Slf4j
public class MemoryLeakController {

    private static final List<String> usersCache =
            new ArrayList<>();

    @GetMapping("/leak")
    public Map<String, Object> getUsers() {

        for (int i = 0; i < 100; i++) {
            usersCache.add(UUID.randomUUID().toString());
        }

        log.info("Total cached entries: {}", usersCache.size());

        return Map.of(
                "message", "Users added",
                "totalEntries", usersCache.size()
        );
    }


    @GetMapping("/leakCount")
    public int getCacheCount() {

        return usersCache.size();
    }
}
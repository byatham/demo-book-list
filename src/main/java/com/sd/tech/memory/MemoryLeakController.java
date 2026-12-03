package com.sd.tech.memory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
    public List<String> getUsers() {

        usersCache.addAll(
            Arrays.asList("Balu", "Yatham", "Hyderabad")
        );

        log.info("Users added. Total cached entries: {}",
                usersCache.size());

        return usersCache;
    }

    @GetMapping("/leakCount")
    public int getCacheCount() {

        return usersCache.size();
    }
}
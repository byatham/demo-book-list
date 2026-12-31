package com.sd.tech.memory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/thread")
@Slf4j
public class ThreadLeakController {

    private static final AtomicInteger THREAD_COUNTER =
            new AtomicInteger(0);

    private static final Map<Integer, Thread> THREADS =
            new ConcurrentHashMap<>();

    @PostMapping("/leak")
    public Map<String, Object> createThreads(
            @RequestParam(defaultValue = "10") int count) {

        // Safety limit for local experimentation
        if (count < 1 || count > 50) {
            throw new IllegalArgumentException(
                    "Count must be between 1 and 50");
        }

        for (int i = 0; i < count; i++) {

            int threadId = THREAD_COUNTER.incrementAndGet();

            Thread thread = new Thread(() -> {
                try {
                    log.info("Thread started: {}",
                            Thread.currentThread().getName());

                    // Intentionally keep thread alive
                    new CountDownLatch(1).await();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "leak-thread-" + threadId);

            THREADS.put(threadId, thread);
            thread.start();
        }

        return Map.of(
                "message", "Threads created successfully",
                "newThreads", count,
                "totalLeakedThreads", THREADS.size()
        );
    }

    @GetMapping("/count")
    public Map<String, Object> threadCount() {

        long aliveThreads = THREADS.values()
                .stream()
                .filter(Thread::isAlive)
                .count();

        return Map.of(
                "trackedThreads", THREADS.size(),
                "aliveThreads", aliveThreads,
                "totalJvmThreads",
                Thread.getAllStackTraces().size()
        );
    }
    
    @GetMapping("/thread-leak")
    public String createThreads() {

        for (int i = 0; i < 100; i++) {

            new Thread(() -> {
                try {
                    Thread.sleep(Long.MAX_VALUE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();

        }

        return "100 threads created";
    }

}

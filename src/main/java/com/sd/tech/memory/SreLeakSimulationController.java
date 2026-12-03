package com.sd.tech.memory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

@RestController
@RequestMapping("/api/sre/leaks")
@Slf4j
public class SreLeakSimulationController {

    // 1. File descriptor leak
    private final List<ServerSocket> openSockets = new CopyOnWriteArrayList<>();

    // 2. Socket leak
    private final List<SocketPair> socketPairs = new CopyOnWriteArrayList<>();

    // 3. Executor / task queue growth
    private final BlockingQueue<Runnable> taskQueue =
            new LinkedBlockingQueue<>();

    private final ThreadPoolExecutor executor =
            new ThreadPoolExecutor(
                    2, 2, 0, TimeUnit.SECONDS,
                    taskQueue
            );

    // 4. Off-heap memory pressure
    private final List<ByteBuffer> directBuffers =
            new CopyOnWriteArrayList<>();

    // 5. Cache growth
    private final Map<String, String> cache =
            new ConcurrentHashMap<>();

    // 6. Disk growth
    private final List<Path> generatedFiles =
            new CopyOnWriteArrayList<>();

    private final Path diskDirectory =
            Paths.get(System.getProperty("java.io.tmpdir"),
                    "sre-leak-lab");

    // --------------------------------------------------
    // 1. FILE DESCRIPTOR LEAK
    // --------------------------------------------------

    @PostMapping("/file-descriptor")
    public Map<String, Object> fileDescriptorLeak(
            @RequestParam(defaultValue = "1") int count)
            throws IOException {

        validateCount(count, 1, 10);

        for (int i = 0; i < count; i++) {
            ServerSocket socket = new ServerSocket(0);
            openSockets.add(socket);
        }

        log.warn("Open server sockets: {}", openSockets.size());

        return Map.of(
                "experiment", "File descriptor leak",
                "openDescriptorsHeld", openSockets.size()
        );
    }

    // --------------------------------------------------
    // 2. SOCKET LEAK
    // --------------------------------------------------

    @PostMapping("/socket")
    public Map<String, Object> socketLeak(
            @RequestParam(defaultValue = "1") int count)
            throws IOException {

        validateCount(count, 1, 10);

        for (int i = 0; i < count; i++) {
            ServerSocket server = new ServerSocket(0);

            try {
                java.net.Socket client =
                        new java.net.Socket(
                                "127.0.0.1",
                                server.getLocalPort());

                java.net.Socket accepted = server.accept();

                socketPairs.add(
                        new SocketPair(server, client, accepted));
            } catch (IOException ex) {
                server.close();
                throw ex;
            }
        }

        log.warn("Retained socket pairs: {}", socketPairs.size());

        return Map.of(
                "experiment", "Socket leak",
                "retainedSocketPairs", socketPairs.size()
        );
    }

    // --------------------------------------------------
    // 3. EXECUTOR / TASK QUEUE GROWTH
    // --------------------------------------------------

    @PostMapping("/executor")
    public Map<String, Object> executorLeak(
            @RequestParam(defaultValue = "10") int count) {

        validateCount(count, 1, 100);

        for (int i = 0; i < count; i++) {
            executor.submit(() -> {
                try {
                    Thread.sleep(TimeUnit.MINUTES.toMillis(5));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        log.warn("Executor active={}, queued={}",
                executor.getActiveCount(),
                executor.getQueue().size());

        return Map.of(
                "experiment", "Executor queue growth",
                "activeThreads", executor.getActiveCount(),
                "queuedTasks", executor.getQueue().size()
        );
    }

    // --------------------------------------------------
    // 4. OFF-HEAP MEMORY PRESSURE
    // --------------------------------------------------

    @PostMapping("/off-heap")
    public Map<String, Object> offHeapLeak(
            @RequestParam(defaultValue = "1") int blocks) {

        validateCount(blocks, 1, 4);

        for (int i = 0; i < blocks; i++) {
            // Each block is 1 MB
            ByteBuffer buffer = ByteBuffer.allocateDirect(1024 * 1024);
            buffer.putInt(123);
            directBuffers.add(buffer);
        }

        log.warn("Direct buffers retained: {}", directBuffers.size());

        return Map.of(
                "experiment", "Off-heap memory pressure",
                "retainedBlocks", directBuffers.size(),
                "approximateMB", directBuffers.size()
        );
    }

    // --------------------------------------------------
    // 5. CACHE GROWTH
    // --------------------------------------------------

    @PostMapping("/cache")
    public Map<String, Object> cacheLeak(
            @RequestParam(defaultValue = "1000") int count) {

        validateCount(count, 1, 10000);

        for (int i = 0; i < count; i++) {
            String key = UUID.randomUUID().toString();
            String value = UUID.randomUUID() + "-" + UUID.randomUUID();
            cache.put(key, value);
        }

        log.warn("Cache entries retained: {}", cache.size());

        return Map.of(
                "experiment", "Cache growth",
                "cacheEntries", cache.size()
        );
    }

    // --------------------------------------------------
    // 6. DISK / TEMP FILE GROWTH
    // --------------------------------------------------

    @PostMapping("/disk")
    public Map<String, Object> diskLeak(
            @RequestParam(defaultValue = "1") int count)
            throws IOException {

        validateCount(count, 1, 5);

        Files.createDirectories(diskDirectory);

        // Each file is 1 MB
        byte[] data = new byte[1024 * 1024];
        new Random().nextBytes(data);

        for (int i = 0; i < count; i++) {
            Path file = Files.createTempFile(
                    diskDirectory, "sre-test-", ".log");

            Files.write(file, data);
            generatedFiles.add(file);
        }

        log.warn("Generated test files: {}", generatedFiles.size());

        return Map.of(
                "experiment", "Disk growth",
                "generatedFiles", generatedFiles.size(),
                "approximateMB", generatedFiles.size()
        );
    }

    // --------------------------------------------------
    // STATUS
    // --------------------------------------------------

    @GetMapping("/status")
    public Map<String, Object> status() {

        return Map.of(
                "openDescriptorsHeld", openSockets.size(),
                "retainedSocketPairs", socketPairs.size(),
                "executorActiveThreads", executor.getActiveCount(),
                "executorQueuedTasks", executor.getQueue().size(),
                "retainedDirectBuffers", directBuffers.size(),
                "cacheEntries", cache.size(),
                "generatedFiles", generatedFiles.size()
        );
    }

    // --------------------------------------------------
    // CLEANUP
    // --------------------------------------------------

    @DeleteMapping("/cleanup")
    public Map<String, String> cleanup() throws IOException {

        // Close file descriptors
        for (ServerSocket socket : openSockets) {
            socket.close();
        }
        openSockets.clear();

        // Close socket pairs
        for (SocketPair pair : socketPairs) {
            pair.close();
        }
        socketPairs.clear();

        // Stop executor tasks
        executor.getQueue().clear();
        executor.purge();
        executor.shutdownNow();

        // Release references to direct buffers
        directBuffers.clear();

        // Clear cache
        cache.clear();

        // Remove generated files
        for (Path file : generatedFiles) {
            Files.deleteIfExists(file);
        }
        generatedFiles.clear();

        log.info("SRE leak experiment cleanup completed");

        return Map.of(
                "message",
                "Cleanup completed. Restart the application to reset the executor."
        );
    }

    private void validateCount(int count, int min, int max) {
        if (count < min || count > max) {
            throw new IllegalArgumentException(
                    "count must be between " + min + " and " + max);
        }
    }

    private record SocketPair(
            ServerSocket server,
            java.net.Socket client,
            java.net.Socket accepted) {

        void close() throws IOException {
            client.close();
            accepted.close();
            server.close();
        }
    }
}

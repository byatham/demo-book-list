package com.sd.tech.controller;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/practice")
public class RestPracticeController {

    // =====================================================
    // 1. IN-MEMORY DATA
    // =====================================================

    private final Map<Long, User> users = new ConcurrentHashMap<>();

    private final Map<String, PaymentResponse> payments =
            new ConcurrentHashMap<>();

    private final Map<Long, ResourceData> resources =
            new ConcurrentHashMap<>();

    private final Map<String, RateLimitData> rateLimits =
            new ConcurrentHashMap<>();

    private final Map<String, Job> jobs = new ConcurrentHashMap<>();

    private final AtomicLong userId = new AtomicLong(3);

    private final AtomicInteger retryCounter = new AtomicInteger(0);

    // Simple circuit breaker state
    private final AtomicInteger circuitFailures = new AtomicInteger(0);
    private volatile long circuitOpenUntil = 0;

    private static final int CIRCUIT_FAILURE_THRESHOLD = 3;
    private static final long CIRCUIT_OPEN_TIME_MS = 15000;
  

    public RestPracticeController() {

		users.put(1L, new User(1L, "Balaiah",
                "balaiah@gmail.com", "Hyderabad"));

        users.put(2L, new User(2L, "Rahul",
                "rahul@gmail.com", "Bangalore"));

        users.put(3L, new User(3L, "Krishna",
                "krishna@gmail.com", "Chennai"));

        resources.put(1L, new ResourceData(
                1L, "Original Resource", 1));
    }

    // =====================================================
    // 2. HTTP METHODS: GET, POST, PUT, PATCH, DELETE
    // =====================================================

    // GET
    @GetMapping("/users")
    public Collection<User> getUsers() {
        return users.values();
    }

    // GET by ID
    @GetMapping("/users/{id}")
    public User getUser(@PathVariable Long id) {

        User user = users.get(id);

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        return user;
    }

    // POST
    @PostMapping("/users")
    public ResponseEntity<User> createUser(
            @Valid @RequestBody UserRequest request) {

        long id = userId.incrementAndGet();

        User user = new User(
                id,
                request.name(),
                request.email(),
                request.city()
        );

        users.put(id, user);

        return ResponseEntity
                .created(java.net.URI.create("/api/practice/users/" + id))
                .body(user);
    }

    // PUT - Full replacement
    @PutMapping("/users/{id}")
    public User updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest request) {

        if (!users.containsKey(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        User updated = new User(
                id,
                request.name(),
                request.email(),
                request.city()
        );

        users.put(id, updated);

        return updated;
    }

    // PATCH - Partial update
    @PatchMapping("/users/{id}")
    public User patchUser(
            @PathVariable Long id,
            @RequestBody Map<String, String> updates) {

        User existing = users.get(id);

        if (existing == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "User not found");
        }

        User updated = new User(
                id,
                updates.getOrDefault("name", existing.name()),
                updates.getOrDefault("email", existing.email()),
                updates.getOrDefault("city", existing.city())
        );

        users.put(id, updated);

        return updated;
    }

    // DELETE
    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id) {

        if (users.remove(id) == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    // =====================================================
    // 3. IDEMPOTENCY
    // =====================================================

    @PostMapping("/payments")
    public ResponseEntity<PaymentResponse> makePayment(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody PaymentRequest request) {

        synchronized (payments) {

            PaymentResponse existing = payments.get(key);

            if (existing != null) {
                return ResponseEntity.ok(existing);
            }

            PaymentResponse response = new PaymentResponse(
                    UUID.randomUUID().toString(),
                    request.amount(),
                    "SUCCESS"
            );

            payments.put(key, response);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(response);
        }
    }

    // =====================================================
    // 4. ETAG AND OPTIMISTIC CONCURRENCY
    // =====================================================

    @GetMapping("/resources/{id}")
    public ResponseEntity<ResourceData> getResource(
            @PathVariable Long id) {

        ResourceData data = resources.get(id);

        if (data == null) {
            return ResponseEntity.notFound().build();
        }

        String etag = "\"v" + data.version() + "\"";

        return ResponseEntity.ok()
                .eTag(etag)
                .body(data);
    }

    @PutMapping("/resources/{id}")
    public ResponseEntity<?> updateResource(
            @PathVariable Long id,
            @RequestHeader("If-Match") String ifMatch,
            @RequestBody ResourceRequest request) {

        synchronized (resources) {

            ResourceData existing = resources.get(id);

            if (existing == null) {
                return ResponseEntity.notFound().build();
            }

            String currentETag = "\"v" + existing.version() + "\"";

            if (!currentETag.equals(ifMatch)) {
                return ResponseEntity
                        .status(HttpStatus.PRECONDITION_FAILED)
                        .body("Resource version conflict");
            }

            ResourceData updated = new ResourceData(
                    id,
                    request.name(),
                    existing.version() + 1
            );

            resources.put(id, updated);

            return ResponseEntity.ok()
                    .eTag("\"v" + updated.version() + "\"")
                    .body(updated);
        }
    }

    // =====================================================
    // 5. OFFSET PAGINATION
    // =====================================================

    @GetMapping("/users/page")
    public List<User> offsetPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "2") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid pagination");
        }

        List<User> sorted = users.values().stream()
                .sorted(Comparator.comparing(User::id))
                .collect(Collectors.toList());

        int start = page * size;

        if (start >= sorted.size()) {
            return List.of();
        }

        return sorted.subList(
                start,
                Math.min(start + size, sorted.size())
        );
    }

    // =====================================================
    // 6. CURSOR PAGINATION
    // =====================================================

    @GetMapping("/users/cursor")
    public List<User> cursorPagination(
            @RequestParam(defaultValue = "0") Long afterId,
            @RequestParam(defaultValue = "2") int limit) {

        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid limit");
        }

        return users.values().stream()
                .filter(user -> user.id() > afterId)
                .sorted(Comparator.comparing(User::id))
                .limit(limit)
                .collect(Collectors.toList());
    }


    // =====================================================
    // 8. HTTP CACHING - ETAG
    // =====================================================

    @GetMapping("/cache")
    public ResponseEntity<Map<String, Object>> cacheApi(
            @RequestHeader(
                    value = HttpHeaders.IF_NONE_MATCH,
                    required = false) String ifNoneMatch) {

        String etag = "\"products-v1\"";

        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .eTag(etag)
                    .build();
        }

        return ResponseEntity.ok()
                .eTag(etag)
                .cacheControl(CacheControl.maxAge(
                        java.time.Duration.ofSeconds(300)))
                .body(Map.of(
                        "products", List.of("Laptop", "Mobile", "Tablet"),
                        "generatedAt", Instant.now().toString()
                ));
    }

    // =====================================================
    // 9. ASYNCHRONOUS REQUEST-REPLY
    // =====================================================

    @PostMapping("/jobs")
    public ResponseEntity<?> createJob() {

        String jobId = UUID.randomUUID().toString();

        jobs.put(jobId, new Job(jobId, "PROCESSING", null));

        CompletableFuture.runAsync(() -> {

            try {
                Thread.sleep(10000);

                jobs.put(jobId, new Job(
                        jobId,
                        "COMPLETED",
                        "Document processed successfully"
                ));

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                jobs.put(jobId, new Job(
                        jobId, "FAILED", "Job interrupted"
                ));
            }
        });

        return ResponseEntity.accepted().body(
                Map.of(
                        "jobId", jobId,
                        "status", "PROCESSING",
                        "statusUrl", "/api/practice/jobs/" + jobId
                )
        );
    }

    @GetMapping("/jobs/{jobId}")
    public Job getJob(@PathVariable String jobId) {

        Job job = jobs.get(jobId);

        if (job == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Job not found");
        }

        return job;
    }

    // =====================================================
    // 10. CORRELATION ID
    // =====================================================

    @GetMapping("/correlation")
    public Map<String, String> correlation(
            @RequestHeader(
                    value = "X-Correlation-ID",
                    required = false) String correlationId) {

        String id = correlationId == null ||
                correlationId.isBlank()
                ? UUID.randomUUID().toString()
                : correlationId;

        return Map.of(
                "correlationId", id,
                "message", "Track this ID in application logs"
        );
    }

    // =====================================================
    // 11. ERROR HANDLING
    // =====================================================

    @GetMapping("/errors/{type}")
    public String error(@PathVariable String type) {

        switch (type.toLowerCase()) {

            case "400" -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid request");

            case "401" -> throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Unauthorized");

            case "403" -> throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied");

            case "404" -> throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Resource not found");

            case "500" -> throw new RuntimeException(
                    "Simulated internal server error");

            default -> {
                return "No error triggered";
            }
        }
    }

    // =====================================================
    // 12. TIMEOUT SIMULATION
    // =====================================================

    @GetMapping("/timeout")
    public String timeout(
            @RequestParam(defaultValue = "5000") long delayMs)
            throws InterruptedException {

        if (delayMs < 0 || delayMs > 30000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid delay");
        }

        Thread.sleep(delayMs);

        return "Completed after " + delayMs + " milliseconds";
    }

    // =====================================================
    // 13. RETRY SIMULATION
    // =====================================================

    @GetMapping("/retry")
    public Map<String, Object> retry(
            @RequestParam(defaultValue = "2") int failCount,
            @RequestParam(defaultValue = "3") int maxAttempts)
            throws InterruptedException {

        if (failCount < 0 || failCount > 10 ||
                maxAttempts < 1 || maxAttempts > 10) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid retry parameters");
        }

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            retryCounter.incrementAndGet();

            if (attempt > failCount) {
                return Map.of(
                        "status", "SUCCESS",
                        "attempts", attempt,
                        "message", "Operation succeeded"
                );
            }

            Thread.sleep(500);
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "All retry attempts failed");
    }

    // =====================================================
    // 14. CIRCUIT BREAKER SIMULATION
    // =====================================================

    @GetMapping("/circuit-breaker")
    public ResponseEntity<?> circuitBreaker(
            @RequestParam(defaultValue = "true") boolean fail) {

        long now = System.currentTimeMillis();

        if (now < circuitOpenUntil) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Circuit breaker OPEN");
        }

        if (fail) {

            int failures = circuitFailures.incrementAndGet();

            if (failures >= CIRCUIT_FAILURE_THRESHOLD) {

                circuitOpenUntil =
                        now + CIRCUIT_OPEN_TIME_MS;

                return ResponseEntity
                        .status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body("Circuit breaker OPEN after failures");
            }

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Simulated downstream failure: " + failures);
        }

        circuitFailures.set(0);
        circuitOpenUntil = 0;

        return ResponseEntity.ok(
                "Downstream service recovered");
    }

    // =====================================================
    // 15. CONTENT NEGOTIATION
    // =====================================================

    @GetMapping(
            value = "/content",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> jsonContent() {

        return Map.of(
                "message", "This is JSON response"
        );
    }

    @GetMapping(
            value = "/content",
            produces = MediaType.TEXT_PLAIN_VALUE)
    public String textContent() {

        return "This is plain text response";
    }

    // =====================================================
    // 16. API VERSIONING
    // =====================================================

    @GetMapping("/v1/info")
    public Map<String, Object> apiV1() {

        return Map.of(
                "version", "v1",
                "message", "Old customer API",
                "customerName", "Balaiah"
        );
    }

    @GetMapping("/v2/info")
    public Map<String, Object> apiV2() {

        return Map.of(
                "version", "v2",
                "message", "New customer API",
                "customer", Map.of(
                        "id", 101,
                        "name", "Balaiah",
                        "city", "Hyderabad"
                )
        );
    }

    // =====================================================
    // DTOs / RECORDS
    // =====================================================

    public record User(
            Long id,
            String name,
            String email,
            String city
    ) {}

    public record UserRequest(
            @NotBlank String name,
            @NotBlank String email,
            @NotBlank String city
    ) {}

    public record PaymentRequest(
            @Positive double amount
    ) {}

    public record PaymentResponse(
            String transactionId,
            double amount,
            String status
    ) {}

    public record ResourceData(
            Long id,
            String name,
            int version
    ) {}

    public record ResourceRequest(String name) {}

    public record RateLimitData(
            long windowStart,
            int count
    ) {}

    public record Job(
            String jobId,
            String status,
            String result
    ) {}
}

